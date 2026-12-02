import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { catchError, forkJoin, of } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import {
  Tone,
  fmtBytes,
  fmtDate,
  fmtInrShort,
  fmtNumber,
  labelize,
  toHectares,
  toNumber,
  toneFor,
} from '../core/format';
import { Icon } from '../shared/icon';

interface Data {
  assets: any[] | null;
  encroachments: any[] | null;
  vacant: any[] | null;
  acquisitions: any[] | null;
  documents: any[] | null;
}

const EMPTY: Data = { assets: null, encroachments: null, vacant: null, acquisitions: null, documents: null };

interface Bar {
  label: string;
  value: number;
  width: number;
}

@Component({
  selector: 'app-dashboard',
  imports: [RouterLink, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss',
})
export class Dashboard {
  private api = inject(ApiService);
  protected readonly auth = inject(AuthService);

  protected readonly loading = signal(true);
  protected readonly updated = signal<Date | null>(null);
  protected readonly data = signal<Data>(EMPTY);

  protected readonly fmtNumber = fmtNumber;
  protected readonly fmtDate = fmtDate;
  protected readonly fmtInrShort = fmtInrShort;
  protected readonly labelize = labelize;
  protected readonly toneFor = toneFor;

  constructor() {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    const safe = (path: string) => this.api.list(path).pipe(catchError(() => of(null)));
    forkJoin({
      assets: safe('land-assets'),
      encroachments: safe('encroachments'),
      vacant: safe('vacant-lands'),
      acquisitions: safe('land-acquisitions'),
      documents: safe('documents'),
    }).subscribe((d) => {
      this.data.set(d);
      this.updated.set(new Date());
      this.loading.set(false);
    });
  }

  // ---- headline plates ---------------------------------------------------

  protected readonly assetStat = computed(() => {
    const rows = this.data().assets;
    if (!rows) return null;
    let ha = 0;
    let unknown = 0;
    for (const r of rows) {
      const v = toHectares(r.area, r.areaUnit);
      if (v === null) unknown++;
      else ha += v;
    }
    return { count: rows.length, ha, unknown };
  });

  protected readonly encroachmentStat = computed(() => {
    const rows = this.data().encroachments;
    if (!rows) return null;
    const open = rows.filter((r) => {
      const t = toneFor(r.status);
      return t === 'bad' || t === 'warn' || t === 'info';
    }).length;
    return { open, total: rows.length };
  });

  protected readonly vacantStat = computed(() => {
    const rows = this.data().vacant;
    if (!rows) return null;
    let ha = 0;
    for (const r of rows) ha += toHectares(r.availableArea, r.areaUnit) ?? 0;
    return { parcels: rows.length, ha };
  });

  protected readonly acquisitionStat = computed(() => {
    const rows = this.data().acquisitions;
    if (!rows) return null;
    const inProgress = rows.filter((r) => !r.possessionDate).length;
    const approved = rows.reduce((sum, r) => sum + toNumber(r.approvedCost), 0);
    return { inProgress, total: rows.length, approved };
  });

  protected readonly documentStat = computed(() => {
    const rows = this.data().documents;
    if (!rows) return null;
    const bytes = rows.reduce((sum, r) => sum + toNumber(r.fileSize), 0);
    return { count: rows.length, bytes };
  });

  // ---- charts ------------------------------------------------------------

  protected readonly byDivision = computed<Bar[]>(() => {
    const rows = this.data().assets ?? [];
    const counts = new Map<string, number>();
    for (const r of rows) {
      const key = String(r.division || 'Not set');
      counts.set(key, (counts.get(key) ?? 0) + 1);
    }
    const sorted = [...counts.entries()].sort((a, b) => b[1] - a[1]).slice(0, 7);
    const max = Math.max(1, ...sorted.map((e) => e[1]));
    return sorted.map(([label, value]) => ({ label, value, width: Math.max(3, (value / max) * 100) }));
  });

  protected readonly caseStatus = computed(() => {
    const rows = this.data().encroachments ?? [];
    const counts = new Map<string, number>();
    for (const r of rows) {
      const key = String(r.status || 'Not set');
      counts.set(key, (counts.get(key) ?? 0) + 1);
    }
    const total = rows.length || 1;
    return [...counts.entries()]
      .sort((a, b) => b[1] - a[1])
      .map(([status, count]) => ({
        label: labelize(status),
        count,
        tone: (status === 'Not set' ? 'muted' : toneFor(status)) as Tone,
        width: (count / total) * 100,
      }));
  });

  protected readonly costs = computed(() => {
    const rows = (this.data().acquisitions ?? [])
      .map((r) => ({
        label: String(r.projectName || r.caseNumber || 'Untitled'),
        estimated: toNumber(r.estimatedCost),
        approved: toNumber(r.approvedCost),
      }))
      .filter((r) => r.estimated > 0 || r.approved > 0)
      .sort((a, b) => Math.max(b.estimated, b.approved) - Math.max(a.estimated, a.approved))
      .slice(0, 5);
    const max = Math.max(1, ...rows.flatMap((r) => [r.estimated, r.approved]));
    return rows.map((r) => ({
      ...r,
      estimatedWidth: r.estimated ? Math.max(2, (r.estimated / max) * 100) : 0,
      approvedWidth: r.approved ? Math.max(2, (r.approved / max) * 100) : 0,
    }));
  });

  // ---- recent activity ---------------------------------------------------

  protected readonly latestCases = computed(() =>
    [...(this.data().encroachments ?? [])]
      .sort((a, b) => this.stamp(b.createdAt ?? b.detectionDate) - this.stamp(a.createdAt ?? a.detectionDate) || toNumber(b.id) - toNumber(a.id))
      .slice(0, 5),
  );

  protected readonly latestDocuments = computed(() =>
    [...(this.data().documents ?? [])]
      .sort((a, b) => this.stamp(b.uploadedAt) - this.stamp(a.uploadedAt) || toNumber(b.id) - toNumber(a.id))
      .slice(0, 5),
  );

  protected hectares(value: number): string {
    if (value >= 100) return fmtNumber(Math.round(value));
    return fmtNumber(Number(value.toFixed(1)));
  }

  protected size(bytes: number): string {
    return fmtBytes(bytes);
  }

  private stamp(value: unknown): number {
    const t = new Date(String(value ?? '')).getTime();
    return isNaN(t) ? 0 : t;
  }
}
