import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { catchError, forkJoin, of } from 'rxjs';
import { ApiService, errorMessage } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { ToastService } from '../core/toast.service';
import { filenameFromHeader, fmtBytes, fmtDateTime, labelize, linkedAssetId, saveBlob } from '../core/format';
import { Icon } from '../shared/icon';

const MAX_BYTES = 10 * 1024 * 1024;
const ALLOWED = ['pdf', 'jpg', 'jpeg', 'png'];

@Component({
  selector: 'app-documents',
  imports: [ReactiveFormsModule, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './documents.html',
  styleUrl: './documents.scss',
  host: { '(document:keydown.escape)': 'onEscape()' },
})
export class Documents {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  private fb = inject(FormBuilder);
  private route = inject(ActivatedRoute);
  protected readonly auth = inject(AuthService);

  protected readonly docs = signal<any[]>([]);
  protected readonly assets = signal<any[]>([]);
  protected readonly acquisitions = signal<any[]>([]);
  protected readonly encroachments = signal<any[]>([]);
  protected readonly wayleaves = signal<any[]>([]);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);

  protected readonly query = signal('');
  protected readonly typeFilter = signal('');
  protected readonly assetFilter = signal(this.route.snapshot.queryParamMap.get('asset') ?? '');
  protected readonly acquisitionFilter = signal('');
  protected readonly encroachmentFilter = signal('');
  protected readonly wayleaveFilter = signal('');

  protected readonly uploading = signal(false);
  protected readonly saving = signal(false);
  protected readonly formError = signal<string | null>(null);
  protected readonly file = signal<File | null>(null);
  protected readonly dragging = signal(false);
  protected readonly toDelete = signal<any | null>(null);
  protected readonly deleting = signal(false);
  protected readonly busyId = signal<number | null>(null);

  protected readonly fmtBytes = fmtBytes;
  protected readonly fmtDateTime = fmtDateTime;
  protected readonly labelize = labelize;
  protected readonly skeletonRows = [1, 2, 3, 4, 5];
  protected readonly typeSuggestions = ['OWNERSHIP_PROOF', 'SURVEY_MAP', 'NOTICE', 'COURT_ORDER', 'SANCTION_ORDER', 'PHOTOGRAPH'];

  protected readonly form = this.fb.nonNullable.group({
    documentName: ['', Validators.required],
    documentType: ['', Validators.required],
    landAssetId: [''],
    landAcquisitionId: [''],
    encroachmentId: [''],
    wayleaveId: [''],
  });

  protected readonly hasFilters = computed(
    () =>
      !!(this.query() || this.typeFilter() || this.assetFilter() || this.acquisitionFilter() || this.encroachmentFilter() || this.wayleaveFilter()),
  );

  protected readonly visible = computed(() => {
    const q = this.query().trim().toLowerCase();
    if (!q) return this.docs();
    return this.docs().filter((d) =>
      [d.documentName, d.originalFileName, d.documentType, this.links(d).join(' '), this.who(d)]
        .join(' ')
        .toLowerCase()
        .includes(q),
    );
  });

  constructor() {
    forkJoin({
      assets: this.api.list('land-assets').pipe(catchError(() => of([] as any[]))),
      acquisitions: this.api.list('land-acquisitions').pipe(catchError(() => of([] as any[]))),
      encroachments: this.api.list('encroachments').pipe(catchError(() => of([] as any[]))),
      wayleaves: this.api.list('wayleaves').pipe(catchError(() => of([] as any[]))),
    }).subscribe((r) => {
      this.wayleaves.set(r.wayleaves);
      this.assets.set(r.assets);
      this.acquisitions.set(r.acquisitions);
      this.encroachments.set(r.encroachments);
    });
    this.reload();
  }

  protected reload(): void {
    this.loading.set(true);
    this.loadError.set(null);
    this.api
      .list('documents', {
        documentType: this.typeFilter().trim(),
        landAssetId: this.assetFilter(),
        landAcquisitionId: this.acquisitionFilter(),
        encroachmentId: this.encroachmentFilter(),
        wayleaveId: this.wayleaveFilter(),
      })
      .subscribe({
        next: (rows) => {
          this.docs.set(rows);
          this.loading.set(false);
        },
        error: (err) => {
          this.loadError.set(errorMessage(err, 'The documents could not be loaded.'));
          this.loading.set(false);
        },
      });
  }

  protected setType(value: string): void {
    this.typeFilter.set(value);
    this.reload();
  }
  protected setAsset(value: string): void {
    this.assetFilter.set(value);
    this.reload();
  }
  protected setAcquisition(value: string): void {
    this.acquisitionFilter.set(value);
    this.reload();
  }
  protected setEncroachment(value: string): void {
    this.encroachmentFilter.set(value);
    this.reload();
  }
  protected setWayleave(value: string): void {
    this.wayleaveFilter.set(value);
    this.reload();
  }
  protected clearFilters(): void {
    this.query.set('');
    this.typeFilter.set('');
    this.assetFilter.set('');
    this.acquisitionFilter.set('');
    this.encroachmentFilter.set('');
    this.wayleaveFilter.set('');
    this.reload();
  }

  // ---- row helpers -------------------------------------------------------

  protected links(doc: any): string[] {
    const out: string[] = [];
    const assetId = linkedAssetId(doc);
    if (assetId !== null) {
      const a = this.assets().find((x) => Number(x.id) === assetId);
      out.push(`Asset ${a?.assetCode ?? '#' + assetId}`);
    }
    const acqId = doc.landAcquisitionId ?? doc.landAcquisition?.id;
    if (acqId !== null && acqId !== undefined) {
      const a = this.acquisitions().find((x) => Number(x.id) === Number(acqId));
      out.push(`Acquisition ${doc.landAcquisition?.caseNumber ?? a?.caseNumber ?? '#' + acqId}`);
    }
    const encId = doc.encroachmentId ?? doc.encroachment?.id;
    if (encId !== null && encId !== undefined) {
      const e = this.encroachments().find((x) => Number(x.id) === Number(encId));
      out.push(`Encroachment ${doc.encroachment?.caseNumber ?? e?.caseNumber ?? '#' + encId}`);
    }
    const wId = doc.wayleaveId ?? doc.wayleave?.id;
    if (wId !== null && wId !== undefined) {
      const w = this.wayleaves().find((x) => Number(x.id) === Number(wId));
      out.push(`Wayleave ${doc.wayleave?.wayleaveNumber ?? w?.wayleaveNumber ?? '#' + wId}`);
    }
    return out;
  }

  protected who(doc: any): string {
    const u = doc?.uploadedBy;
    if (!u) return '';
    return typeof u === 'string' ? u : (u.fullName ?? u.username ?? '');
  }

  protected canPreview(doc: any): boolean {
    const name = String(doc?.originalFileName ?? '').toLowerCase();
    return /\.(pdf|png|jpe?g)$/.test(name) || /(pdf|png|jpeg)/.test(String(doc?.contentType ?? ''));
  }

  protected assetOption(a: any): string {
    return a.station ? `${a.assetCode} (${a.station})` : String(a.assetCode ?? `Asset #${a.id}`);
  }

  // ---- download and preview ---------------------------------------------

  protected download(doc: any): void {
    this.busyId.set(doc.id);
    this.api.download(`documents/${doc.id}/download`).subscribe({
      next: (res) => {
        this.busyId.set(null);
        const name = doc.originalFileName || filenameFromHeader(res.headers.get('Content-Disposition'), `document-${doc.id}`);
        saveBlob(res.body as Blob, name);
      },
      error: (err) => {
        this.busyId.set(null);
        this.toast.error(errorMessage(err, 'The file could not be downloaded.'));
      },
    });
  }

  protected preview(doc: any): void {
    // The tab is opened first, inside the click, so the browser does not block it.
    const tab = window.open('', '_blank');
    this.busyId.set(doc.id);
    this.api.download(`documents/${doc.id}/download`).subscribe({
      next: (res) => {
        this.busyId.set(null);
        const raw = res.body as Blob;
        const blob = raw.type ? raw : new Blob([raw], { type: doc.contentType || 'application/octet-stream' });
        const url = URL.createObjectURL(blob);
        if (tab) {
          tab.location.href = url;
          setTimeout(() => URL.revokeObjectURL(url), 60000);
        } else {
          URL.revokeObjectURL(url);
          this.toast.info('Your browser blocked the new tab. Allow pop-ups for this site, or use Download.');
        }
      },
      error: (err) => {
        this.busyId.set(null);
        tab?.close();
        this.toast.error(errorMessage(err, 'The file could not be opened.'));
      },
    });
  }

  // ---- upload ------------------------------------------------------------

  protected openUpload(): void {
    this.form.reset({ documentName: '', documentType: '', landAssetId: '', landAcquisitionId: '', encroachmentId: '', wayleaveId: '' });
    this.file.set(null);
    this.formError.set(null);
    this.uploading.set(true);
  }

  protected closeUpload(): void {
    this.uploading.set(false);
  }

  protected onEscape(): void {
    if (this.toDelete()) this.toDelete.set(null);
    else if (this.uploading() && !this.saving()) this.closeUpload();
  }

  protected onPick(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.choose(input.files?.[0] ?? null);
    input.value = '';
  }

  protected onDrop(event: DragEvent): void {
    event.preventDefault();
    this.dragging.set(false);
    this.choose(event.dataTransfer?.files?.[0] ?? null);
  }

  private choose(file: File | null): void {
    if (!file) return;
    const ext = file.name.split('.').pop()?.toLowerCase() ?? '';
    if (!ALLOWED.includes(ext)) {
      this.file.set(null);
      this.formError.set('Only PDF, JPG and PNG files can be uploaded.');
      return;
    }
    if (file.size > MAX_BYTES) {
      this.file.set(null);
      this.formError.set(`That file is ${fmtBytes(file.size)}. The limit is 10 MB.`);
      return;
    }
    this.formError.set(null);
    this.file.set(file);
    if (!this.form.controls.documentName.value) {
      this.form.controls.documentName.setValue(file.name.replace(/\.[^.]+$/, ''));
    }
  }

  protected invalid(key: 'documentName' | 'documentType'): boolean {
    const c = this.form.controls[key];
    return c.touched && c.invalid;
  }

  protected submit(): void {
    const file = this.file();
    if (this.form.invalid || !file) {
      this.form.markAllAsTouched();
      this.formError.set(!file ? 'Choose a file to upload.' : 'Fill in the fields marked with *.');
      return;
    }
    const v = this.form.getRawValue();
    const body = new FormData();
    body.append('file', file);
    body.append('documentName', v.documentName.trim());
    body.append('documentType', v.documentType.trim());
    if (v.landAssetId) body.append('landAssetId', v.landAssetId);
    if (v.landAcquisitionId) body.append('landAcquisitionId', v.landAcquisitionId);
    if (v.encroachmentId) body.append('encroachmentId', v.encroachmentId);
    if (v.wayleaveId) body.append('wayleaveId', v.wayleaveId);

    this.saving.set(true);
    this.formError.set(null);
    this.api.upload('documents', body).subscribe({
      next: () => {
        this.saving.set(false);
        this.uploading.set(false);
        this.toast.ok('Document uploaded.');
        this.reload();
      },
      error: (err) => {
        this.saving.set(false);
        this.formError.set(errorMessage(err, 'The document could not be uploaded.'));
      },
    });
  }

  // ---- delete ------------------------------------------------------------

  protected doDelete(): void {
    const doc = this.toDelete();
    if (!doc) return;
    this.deleting.set(true);
    this.api.remove('documents', doc.id).subscribe({
      next: () => {
        this.deleting.set(false);
        this.toDelete.set(null);
        this.toast.ok('Document deleted.');
        this.reload();
      },
      error: (err) => {
        this.deleting.set(false);
        this.toDelete.set(null);
        this.toast.error(errorMessage(err, 'The document could not be deleted.'));
      },
    });
  }
}
