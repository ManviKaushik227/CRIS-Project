import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, errorMessage } from '../core/api.service';
import { ToastService } from '../core/toast.service';
import { filenameFromHeader, saveBlob } from '../core/format';
import { Icon } from '../shared/icon';

interface ReportInfo {
  key: string;
  title: string;
  filters: string[];
  requiredFilters: string[];
}

interface Column {
  key: string;
  label: string;
}

interface ReportResult {
  title: string;
  count: number;
  message: string | null;
  columns: Column[];
  rows: Record<string, string>[];
}

const FILTER_LABELS: Record<string, string> = { applnid: 'Application ID' };
const HINTS: Record<string, string> = {
  'application-timeline': 'Step-by-step progress of one application. Enter its Application ID.',
  'raised-bills': 'Installment bills that have been raised.',
  'bills-due': 'Installment bills that are due for payment.',
  'agreements-due': 'Agreements that are due for renewal.',
};

/**
 * LSPS reports. The backend calls the LSPS API fresh on every View, Excel and PDF request.
 * Nothing is stored here: the table only lives in this page until it is closed or replaced.
 */
@Component({
  selector: 'app-lsps-reports',
  imports: [FormsModule, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './lsps-reports.html',
  styleUrl: './lsps-reports.scss',
})
export class LspsReports implements OnInit {
  private api = inject(ApiService);
  private toast = inject(ToastService);

  protected readonly reports = signal<ReportInfo[]>([]);
  protected readonly menuLoading = signal(true);
  protected readonly menuError = signal<string | null>(null);

  protected readonly selectedKey = signal<string | null>(null);
  protected readonly filters = signal<Record<string, string>>({});
  protected readonly result = signal<ReportResult | null>(null);
  protected readonly fetchedAt = signal<Date | null>(null);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly busy = signal<'excel' | 'pdf' | null>(null);

  protected readonly query = signal('');
  protected readonly sortKey = signal<string | null>(null);
  protected readonly sortDir = signal<'asc' | 'desc'>('asc');
  protected readonly page = signal(1);
  protected readonly pageSize = 25;

  protected readonly selected = computed(() => this.reports().find((r) => r.key === this.selectedKey()) ?? null);
  protected readonly hint = (key: string) => HINTS[key] ?? '';
  protected readonly filterLabel = (name: string) => FILTER_LABELS[name] ?? name;

  protected readonly missingRequired = computed(() => {
    const r = this.selected();
    if (!r) return true;
    const f = this.filters();
    return r.requiredFilters.some((name) => !(f[name] ?? '').trim());
  });

  protected readonly filteredRows = computed(() => {
    const res = this.result();
    if (!res) return [];
    const q = this.query().trim().toLowerCase();
    let rows = res.rows;
    if (q) {
      rows = rows.filter((row) => Object.values(row).some((v) => String(v).toLowerCase().includes(q)));
    }
    const key = this.sortKey();
    if (key) {
      const dir = this.sortDir() === 'asc' ? 1 : -1;
      rows = [...rows].sort((a, b) => dir * this.compare(a[key] ?? '', b[key] ?? ''));
    }
    return rows;
  });

  protected readonly pageCount = computed(() => Math.max(1, Math.ceil(this.filteredRows().length / this.pageSize)));
  protected readonly pageRows = computed(() => {
    const p = Math.min(this.page(), this.pageCount());
    return this.filteredRows().slice((p - 1) * this.pageSize, p * this.pageSize);
  });

  ngOnInit(): void {
    this.api.list('lsps-reports').subscribe({
      next: (list) => {
        this.reports.set(
          list.map((r) => ({
            key: String(r['key']),
            title: String(r['title']),
            filters: Array.isArray(r['filters']) ? r['filters'] : [],
            requiredFilters: Array.isArray(r['requiredFilters']) ? r['requiredFilters'] : [],
          })),
        );
        this.menuLoading.set(false);
      },
      error: (err) => {
        this.menuError.set(errorMessage(err, 'The report list could not be loaded.'));
        this.menuLoading.set(false);
      },
    });
  }

  protected choose(key: string): void {
    if (this.selectedKey() === key) return;
    this.selectedKey.set(key);
    this.filters.set({});
    this.result.set(null);
    this.fetchedAt.set(null);
    this.error.set(null);
    this.query.set('');
    this.sortKey.set(null);
    this.page.set(1);
    const r = this.selected();
    // Reports that need no filter can be shown straight away.
    if (r && !r.requiredFilters.length) this.view();
  }

  protected setFilter(name: string, value: string): void {
    this.filters.update((f) => ({ ...f, [name]: value }));
  }

  private params(): Record<string, string> {
    const r = this.selected();
    const out: Record<string, string> = {};
    if (!r) return out;
    for (const name of r.filters) {
      const v = (this.filters()[name] ?? '').trim();
      if (v) out[name] = v;
    }
    return out;
  }

  // ---- view -------------------------------------------------------------------
  protected view(): void {
    const r = this.selected();
    if (!r) return;
    if (this.missingRequired()) {
      this.error.set(`${r.requiredFilters.map((n) => this.filterLabel(n)).join(', ')} is required.`);
      return;
    }
    this.loading.set(true);
    this.error.set(null);
    this.result.set(null);
    this.query.set('');
    this.sortKey.set(null);
    this.page.set(1);
    this.api.query(`lsps-reports/${r.key}`, this.params()).subscribe({
      next: (res) => {
        this.result.set({
          title: String(res?.title ?? r.title),
          count: Number(res?.count ?? 0),
          message: res?.message ?? null,
          columns: Array.isArray(res?.columns) ? res.columns : [],
          rows: Array.isArray(res?.rows) ? res.rows : [],
        });
        this.fetchedAt.set(new Date());
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(errorMessage(err, 'The report could not be retrieved. Try again.'));
        this.loading.set(false);
      },
    });
  }

  // ---- downloads --------------------------------------------------------------
  protected download(kind: 'excel' | 'pdf'): void {
    const r = this.selected();
    if (!r || this.busy()) return;
    if (this.missingRequired()) {
      this.error.set(`${r.requiredFilters.map((n) => this.filterLabel(n)).join(', ')} is required.`);
      return;
    }
    this.busy.set(kind);
    this.error.set(null);
    this.api.downloadQuery(`lsps-reports/${r.key}/${kind}`, this.params()).subscribe({
      next: (res) => {
        this.busy.set(null);
        if (!res.body) return;
        const fallback = `${r.key}.${kind === 'excel' ? 'xlsx' : 'pdf'}`;
        saveBlob(res.body, filenameFromHeader(res.headers.get('content-disposition'), fallback));
      },
      error: async (err) => {
        this.busy.set(null);
        this.toast.error(await this.blobError(err));
      },
    });
  }

  /** Download errors arrive as a Blob. Read the { status, message } text out of it. */
  private async blobError(err: any): Promise<string> {
    try {
      if (err?.error instanceof Blob) {
        const text = await err.error.text();
        const body = JSON.parse(text);
        if (body?.message) return String(body.message);
      }
    } catch {
      /* fall through to the generic message */
    }
    return errorMessage({ status: err?.status }, 'The file could not be generated. Try again.');
  }

  // ---- table helpers ----------------------------------------------------------
  protected sortBy(key: string): void {
    if (this.sortKey() === key) {
      this.sortDir.update((d) => (d === 'asc' ? 'desc' : 'asc'));
    } else {
      this.sortKey.set(key);
      this.sortDir.set('asc');
    }
    this.page.set(1);
  }

  protected onQuery(value: string): void {
    this.query.set(value);
    this.page.set(1);
  }

  protected goto(p: number): void {
    this.page.set(Math.min(Math.max(1, p), this.pageCount()));
  }

  protected ariaSort(key: string): 'ascending' | 'descending' | 'none' {
    if (this.sortKey() !== key) return 'none';
    return this.sortDir() === 'asc' ? 'ascending' : 'descending';
  }

  protected pageStart(): number {
    return this.filteredRows().length ? (Math.min(this.page(), this.pageCount()) - 1) * this.pageSize + 1 : 0;
  }

  protected pageEnd(): number {
    return Math.min(Math.min(this.page(), this.pageCount()) * this.pageSize, this.filteredRows().length);
  }

  private compare(a: string, b: string): number {
    if (a === '' && b !== '') return 1;
    if (b === '' && a !== '') return -1;
    const na = Number(a.replace(/,/g, ''));
    const nb = Number(b.replace(/,/g, ''));
    if (a !== '' && b !== '' && !isNaN(na) && !isNaN(nb)) return na - nb;
    return a.localeCompare(b, undefined, { numeric: true });
  }
}
