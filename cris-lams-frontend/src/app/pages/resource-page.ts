import { ChangeDetectionStrategy, Component, computed, effect, inject, signal, untracked } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { catchError, forkJoin, map, of } from 'rxjs';
import { ApiService, errorMessage } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Field, RESOURCES } from '../core/resources';
import { ToastService } from '../core/toast.service';
import { fmtDate, fmtDateTime, fmtMoney, fmtNumber, labelize, linkedAssetId, saveBlob, toneFor } from '../core/format';
import { Icon } from '../shared/icon';

type Panel = 'view' | 'create' | 'edit' | null;

interface Related {
  loading: boolean;
  encroachments: any[];
  documents: any[];
  vacant: any | null;
}

function unitText(unit: unknown): string {
  return String(unit ?? '').replace(/_/g, ' ').toLowerCase();
}

function capitalise(text: string): string {
  return text.charAt(0).toUpperCase() + text.slice(1);
}

/**
 * One screen for every module that follows the same list / add / edit / delete
 * pattern. It reads its columns and form fields from core/resources.ts.
 */
@Component({
  selector: 'app-resource-page',
  imports: [ReactiveFormsModule, RouterLink, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './resource-page.html',
  styleUrl: './resource-page.scss',
  host: { '(document:keydown.escape)': 'onEscape()' },
})
export class ResourcePage {
  private route = inject(ActivatedRoute);
  private api = inject(ApiService);
  private toast = inject(ToastService);
  protected readonly auth = inject(AuthService);

  protected readonly cfg = toSignal(this.route.data.pipe(map((d) => RESOURCES[d['resource']])), {
    requireSync: true,
  });

  protected readonly rows = signal<any[]>([]);
  protected readonly assets = signal<any[]>([]);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);

  protected readonly query = signal('');
  protected readonly statusFilter = signal('');
  /** Wayleaves only: show active wayleaves that expire within this many days. */
  protected readonly expiringDays = signal('');
  protected readonly sortKey = signal<string | null>(null);
  protected readonly sortDir = signal<'asc' | 'desc'>('asc');
  protected readonly page = signal(1);
  protected readonly pageSize = 12;

  protected readonly panel = signal<Panel>(null);
  protected readonly active = signal<any | null>(null);
  protected readonly form = signal(new FormGroup<Record<string, FormControl<any>>>({}));
  protected readonly formError = signal<string | null>(null);
  protected readonly saving = signal(false);
  protected readonly toDelete = signal<any | null>(null);
  protected readonly deleting = signal(false);
  protected readonly related = signal<Related | null>(null);

  protected readonly fmtDateTime = fmtDateTime;
  protected readonly labelize = labelize;
  protected readonly toneFor = toneFor;
  protected readonly capitalise = capitalise;
  protected readonly skeletonRows = [1, 2, 3, 4, 5, 6];

  constructor() {
    effect(() => {
      this.cfg();
      untracked(() => {
        this.query.set('');
        this.statusFilter.set('');
        this.expiringDays.set('');
        this.sortKey.set(null);
        this.page.set(1);
        this.closePanel();
        this.toDelete.set(null);
        this.reload();
      });
    });
  }

  // ---- derived lists -----------------------------------------------------

  protected readonly columns = computed(() => this.cfg().fields.filter((f) => f.column));

  private readonly assetMap = computed(() => new Map(this.assets().map((a) => [Number(a.id), a])));

  protected readonly statuses = computed(() => {
    const key = this.cfg().statusKey;
    if (!key) return [] as string[];
    return [...new Set(this.rows().map((r) => r[key]).filter(Boolean))].sort() as string[];
  });

  protected readonly filtered = computed(() => {
    const cfg = this.cfg();
    const q = this.query().trim().toLowerCase();
    const status = this.statusFilter();
    let list = this.rows();

    if (status && cfg.statusKey) {
      list = list.filter((r) => r[cfg.statusKey!] === status);
    }
    if (q) {
      list = list.filter((r) =>
        cfg.fields
          .map((f) => this.display(r, f))
          .join(' ')
          .toLowerCase()
          .includes(q),
      );
    }
    const key = this.sortKey();
    if (key) {
      const field = cfg.fields.find((f) => f.key === key);
      if (field) {
        const dir = this.sortDir() === 'asc' ? 1 : -1;
        list = [...list].sort((a, b) => this.compare(this.sortValue(a, field), this.sortValue(b, field)) * dir);
      }
    }
    return list;
  });

  protected readonly pageCount = computed(() => Math.max(1, Math.ceil(this.filtered().length / this.pageSize)));
  protected readonly currentPage = computed(() => Math.min(this.page(), this.pageCount()));
  protected readonly visible = computed(() => {
    const p = this.currentPage();
    return this.filtered().slice((p - 1) * this.pageSize, p * this.pageSize);
  });
  protected readonly rangeText = computed(() => {
    const total = this.filtered().length;
    if (!total) return '';
    const from = (this.currentPage() - 1) * this.pageSize + 1;
    const to = Math.min(total, this.currentPage() * this.pageSize);
    return `${from} to ${to} of ${total}`;
  });

  // ---- loading -----------------------------------------------------------

  protected reload(): void {
    const cfg = this.cfg();
    this.loading.set(true);
    this.loadError.set(null);
    const needsAssets = cfg.fields.some((f) => f.type === 'asset');
    forkJoin({
      rows:
        cfg.key === 'wayleaves' && this.expiringDays()
          ? this.api.list('wayleaves/expiring', { days: this.expiringDays() })
          : this.api.list(cfg.path),
      assets: needsAssets ? this.api.list('land-assets').pipe(catchError(() => of([] as any[]))) : of([] as any[]),
    }).subscribe({
      next: ({ rows, assets }) => {
        this.rows.set(rows);
        this.assets.set(cfg.key === 'land-assets' ? rows : assets);
        this.loading.set(false);
      },
      error: (err) => {
        this.loadError.set(errorMessage(err, 'The list could not be loaded.'));
        this.loading.set(false);
      },
    });
  }

  // ---- cell values -------------------------------------------------------

  protected val(row: any, key: string): any {
    return key === 'landAssetId' ? linkedAssetId(row) : row?.[key];
  }

  protected assetLabel(row: any): string {
    const id = linkedAssetId(row);
    const code = row?.assetCode ?? row?.landAssetCode ?? row?.landAsset?.assetCode ?? (id !== null ? this.assetMap().get(id)?.assetCode : null);
    return code ?? (id !== null ? `Asset #${id}` : '-');
  }

  protected assetOption(asset: any): string {
    const where = [asset.station, asset.plotNumber ? `plot ${asset.plotNumber}` : ''].filter(Boolean).join(', ');
    return where ? `${asset.assetCode} (${where})` : String(asset.assetCode ?? `Asset #${asset.id}`);
  }

  protected display(row: any, f: Field): string {
    if (f.type === 'asset') return this.assetLabel(row);
    const v = this.val(row, f.key);
    if (v === null || v === undefined || v === '') return '-';
    if (f.type === 'date') return fmtDate(v);
    if (f.money) return fmtMoney(v);
    if (f.type === 'number') {
      const unit = f.unitKey ? unitText(row?.[f.unitKey]) : '';
      return fmtNumber(v) + (unit ? ` ${unit}` : '');
    }
    return String(v);
  }

  protected caseList(cases: any[]): string {
    return cases.map((e) => e.caseNumber ?? `#${e.id}`).join(', ');
  }

  protected vacantText(vacant: any): string {
    const unit = unitText(vacant?.areaUnit);
    return `${fmtNumber(vacant?.availableArea)}${unit ? ' ' + unit : ''} available`;
  }

  protected recordName(row: any): string {
    const key = this.cfg().titleField;
    if (key === 'landAssetId') return this.assetLabel(row);
    return String(row?.[key] ?? `Record #${row?.id}`);
  }

  protected rowTone(row: any): string {
    const key = this.cfg().statusKey;
    return key && row?.[key] ? toneFor(row[key]) : 'none';
  }

  private sortValue(row: any, f: Field): string | number {
    if (f.type === 'asset') return this.assetLabel(row).toLowerCase();
    const v = this.val(row, f.key);
    if (v === null || v === undefined || v === '') return '';
    if (f.type === 'number') return Number(v);
    return String(v).toLowerCase();
  }

  private compare(a: string | number, b: string | number): number {
    if (a === '' && b !== '') return 1;
    if (b === '' && a !== '') return -1;
    if (typeof a === 'number' && typeof b === 'number') return a - b;
    return String(a).localeCompare(String(b), undefined, { numeric: true });
  }

  // ---- toolbar -----------------------------------------------------------

  protected onQuery(value: string): void {
    this.query.set(value);
    this.page.set(1);
  }

  protected onExpiring(value: string): void {
    this.expiringDays.set(value);
    this.page.set(1);
    this.reload();
  }

  protected onStatus(value: string): void {
    this.statusFilter.set(value);
    this.page.set(1);
  }

  protected clearFilters(): void {
    this.query.set('');
    this.statusFilter.set('');
    this.page.set(1);
  }

  protected toggleSort(key: string): void {
    if (this.sortKey() === key) {
      this.sortDir.set(this.sortDir() === 'asc' ? 'desc' : 'asc');
    } else {
      this.sortKey.set(key);
      this.sortDir.set('asc');
    }
  }

  protected sortState(key: string): 'ascending' | 'descending' | null {
    if (this.sortKey() !== key) return null;
    return this.sortDir() === 'asc' ? 'ascending' : 'descending';
  }

  protected go(delta: number): void {
    this.page.set(Math.min(this.pageCount(), Math.max(1, this.currentPage() + delta)));
  }

  protected exportCsv(): void {
    const cfg = this.cfg();
    const quote = (s: string) => `"${s.replace(/"/g, '""')}"`;
    const header = cfg.fields.map((f) => quote(f.label)).join(',');
    const lines = this.filtered().map((r) =>
      cfg.fields
        .map((f) => {
          const v = f.type === 'asset' ? this.assetLabel(r) : this.val(r, f.key);
          return quote(v === null || v === undefined ? '' : String(v));
        })
        .join(','),
    );
    const blob = new Blob(['﻿' + [header, ...lines].join('\r\n')], { type: 'text/csv;charset=utf-8' });
    saveBlob(blob, `${cfg.key}-${new Date().toISOString().slice(0, 10)}.csv`);
  }

  // ---- drawer ------------------------------------------------------------

  protected openView(row: any): void {
    this.active.set(row);
    this.panel.set('view');
    this.loadRelated(row);
  }

  protected openCreate(): void {
    this.active.set(null);
    this.form.set(this.buildForm(null));
    this.formError.set(null);
    this.panel.set('create');
  }

  protected openEdit(row: any): void {
    this.active.set(row);
    this.form.set(this.buildForm(row));
    this.formError.set(null);
    this.panel.set('edit');
  }

  protected closePanel(): void {
    this.panel.set(null);
    this.active.set(null);
    this.related.set(null);
    this.formError.set(null);
  }

  protected onEscape(): void {
    if (this.toDelete()) this.toDelete.set(null);
    else if (this.panel() && !this.saving()) this.closePanel();
  }

  private buildForm(row: any | null) {
    const controls: Record<string, FormControl<any>> = {};
    for (const f of this.cfg().fields) {
      let v = row ? this.val(row, f.key) : '';
      if (v === null || v === undefined) v = '';
      if (f.type === 'date' && v) v = String(v).slice(0, 10);
      controls[f.key] = new FormControl<any>(v, f.required ? [Validators.required] : []);
    }
    return new FormGroup(controls);
  }

  protected invalid(key: string): boolean {
    const c = this.form().get(key);
    return !!c && c.touched && c.invalid;
  }

  private payload(editing: boolean): Record<string, unknown> {
    const raw = this.form().getRawValue();
    const out: Record<string, unknown> = {};
    for (const f of this.cfg().fields) {
      const v = raw[f.key];
      if (v === '' || v === null || v === undefined) {
        if (editing) out[f.key] = null;
        continue;
      }
      out[f.key] = f.type === 'number' || f.type === 'asset' ? Number(v) : typeof v === 'string' ? v.trim() : v;
    }
    return out;
  }

  protected save(): void {
    const form = this.form();
    if (form.invalid) {
      form.markAllAsTouched();
      this.formError.set('Fill in the fields marked with *.');
      return;
    }
    const cfg = this.cfg();
    const editing = this.panel() === 'edit';
    const body = this.payload(editing);
    this.saving.set(true);
    this.formError.set(null);

    const request = editing ? this.api.update(cfg.path, this.active()!.id, body) : this.api.create(cfg.path, body);
    request.subscribe({
      next: () => {
        this.saving.set(false);
        this.toast.ok(`${capitalise(cfg.singular)} ${editing ? 'saved' : 'added'}.`);
        this.closePanel();
        this.reload();
      },
      error: (err) => {
        this.saving.set(false);
        this.formError.set(errorMessage(err));
      },
    });
  }

  // ---- delete ------------------------------------------------------------

  protected doDelete(): void {
    const row = this.toDelete();
    if (!row) return;
    const cfg = this.cfg();
    this.deleting.set(true);
    this.api.remove(cfg.path, row.id).subscribe({
      next: () => {
        this.deleting.set(false);
        this.toDelete.set(null);
        this.closePanel();
        this.toast.ok(`${capitalise(cfg.singular)} deleted.`);
        this.reload();
      },
      error: (err) => {
        this.deleting.set(false);
        this.toDelete.set(null);
        this.toast.error(errorMessage(err, `The ${cfg.singular} could not be deleted.`));
      },
    });
  }

  // ---- records linked to a land asset -----------------------------------

  private loadRelated(row: any): void {
    if (this.cfg().key !== 'land-assets') {
      this.related.set(null);
      return;
    }
    this.related.set({ loading: true, encroachments: [], documents: [], vacant: null });
    forkJoin({
      encroachments: this.api.list('encroachments').pipe(catchError(() => of([] as any[]))),
      documents: this.api.list('documents', { landAssetId: row.id }).pipe(catchError(() => of([] as any[]))),
      vacant: this.api.list('vacant-lands').pipe(catchError(() => of([] as any[]))),
    }).subscribe((r) => {
      if (this.active()?.id !== row.id) return;
      this.related.set({
        loading: false,
        encroachments: r.encroachments.filter((e) => linkedAssetId(e) === Number(row.id)),
        documents: r.documents,
        vacant: r.vacant.find((v) => linkedAssetId(v) === Number(row.id)) ?? null,
      });
    });
  }
}
