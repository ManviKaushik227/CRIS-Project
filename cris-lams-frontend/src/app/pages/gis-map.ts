import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  OnDestroy,
  OnInit,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import * as L from 'leaflet';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { ApiService, errorMessage } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { ToastService } from '../core/toast.service';
import { fmtDate, fmtDateTime, fmtNumber } from '../core/format';
import { Icon } from '../shared/icon';

type PanelTab = 'parcels' | 'overlaps' | 'unmapped' | 'import';
type BaseMap = 'street' | 'satellite';

interface Parcel {
  boundaryId: number;
  landAssetId: number;
  assetCode: string;
  station: string;
  status: string;
  areaHectares: number | null;
}

interface AssetChoice {
  landAssetId: number;
  assetCode: string;
  hasBoundary: boolean;
}

const STYLE_PARCEL: L.PathOptions = { color: '#245f96', weight: 2, fillColor: '#245f96', fillOpacity: 0.22 };
const STYLE_VACANT: L.PathOptions = { color: '#b07d00', weight: 2, fillColor: '#f2a900', fillOpacity: 0.45 };
const STYLE_ENCROACH: L.PathOptions = { color: '#b3302a', weight: 2, fillColor: '#b3302a', fillOpacity: 0.4 };
const STYLE_OVERLAP: L.PathOptions = { color: '#b3302a', weight: 3, dashArray: '6 5', fillColor: '#b3302a', fillOpacity: 0.3 };
const STYLE_SELECTED: L.PathOptions = { color: '#0f2d4a', weight: 4, fillColor: '#f2a900', fillOpacity: 0.35 };

const TILES: Record<BaseMap, { url: string; attribution: string; maxZoom: number }> = {
  street: {
    url: 'https://tile.openstreetmap.org/{z}/{x}/{y}.png',
    attribution: '&copy; OpenStreetMap contributors',
    maxZoom: 19,
  },
  satellite: {
    url: 'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}',
    attribution: 'Imagery &copy; Esri, Maxar, Earthstar Geographics',
    maxZoom: 19,
  },
};

@Component({
  selector: 'app-gis-map',
  imports: [FormsModule, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './gis-map.html',
  styleUrl: './gis-map.scss',
})
export class GisMap implements OnInit, OnDestroy {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  protected auth = inject(AuthService);

  protected readonly fmtNumber = fmtNumber;
  protected readonly fmtDate = fmtDate;
  protected readonly fmtDateTime = fmtDateTime;

  private mapEl = viewChild.required<ElementRef<HTMLDivElement>>('mapEl');

  // ---- state ------------------------------------------------------------------
  protected readonly gisReady = signal(true);
  protected readonly gisProblem = signal('');
  protected readonly loading = signal(true);
  protected readonly summary = signal<any | null>(null);
  protected readonly parcels = signal<Parcel[]>([]);
  protected readonly unmapped = signal<any[]>([]);
  protected readonly overlaps = signal<any[]>([]);
  protected readonly tab = signal<PanelTab>('parcels');
  protected readonly filter = signal('');
  protected readonly baseMap = signal<BaseMap>('street');

  protected readonly showParcels = signal(true);
  protected readonly showVacant = signal(false);
  protected readonly showEncroach = signal(false);
  protected readonly showOverlaps = signal(true);

  protected readonly selected = signal<any | null>(null);
  protected readonly selectedOverlaps = signal<any[]>([]);
  protected readonly versions = signal<any[]>([]);
  protected readonly detailBusy = signal(false);

  // drawing
  protected readonly drawing = signal(false);
  protected readonly points = signal<L.LatLng[]>([]);
  protected readonly saving = signal(false);
  protected draftAssetId: number | null = null;
  protected draftSurveyDate = '';
  protected draftSource = 'MAP_DRAWN';
  protected draftRemarks = '';
  protected draftReject = false;
  protected readonly drawError = signal('');

  // import
  protected readonly importing = signal(false);
  protected importReject = false;
  protected readonly importResult = signal<any | null>(null);

  protected readonly canWrite = computed(() => this.auth.canWrite());

  protected readonly filteredParcels = computed(() => {
    const q = this.filter().trim().toLowerCase();
    const list = this.parcels();
    if (!q) return list;
    return list.filter((p) => `${p.assetCode} ${p.station} ${p.status}`.toLowerCase().includes(q));
  });

  protected readonly assetChoices = computed<AssetChoice[]>(() => {
    const out: AssetChoice[] = this.unmapped().map((u) => ({
      landAssetId: Number(u.landAssetId),
      assetCode: String(u.assetCode ?? u.landAssetId),
      hasBoundary: false,
    }));
    for (const p of this.parcels()) {
      out.push({ landAssetId: p.landAssetId, assetCode: p.assetCode || String(p.landAssetId), hasBoundary: true });
    }
    return out.sort((a, b) => a.assetCode.localeCompare(b.assetCode));
  });

  protected readonly overlapIds = computed(() => {
    const ids = new Set<number>();
    for (const o of this.overlaps()) {
      ids.add(Number(o.firstBoundaryId));
      ids.add(Number(o.secondBoundaryId));
    }
    return ids;
  });

  // ---- leaflet objects (not signals) -----------------------------------------
  private map?: L.Map;
  private tileLayer?: L.TileLayer;
  private parcelLayer?: L.GeoJSON;
  private vacantLayer?: L.GeoJSON;
  private encroachLayer?: L.GeoJSON;
  private byBoundary = new Map<number, L.Path[]>();
  private draftLayer = L.layerGroup();
  private vacantLoaded = false;
  private encroachLoaded = false;
  private selectedId: number | null = null;

  // ---- lifecycle --------------------------------------------------------------
  ngOnInit(): void {
    queueMicrotask(() => this.initMap());
  }

  ngOnDestroy(): void {
    this.map?.remove();
  }

  private initMap(): void {
    const map = L.map(this.mapEl().nativeElement, { zoomControl: true, preferCanvas: false }).setView([22.5, 79], 5);
    this.map = map;
    this.setTiles('street');
    this.draftLayer.addTo(map);
    map.on('click', (e: L.LeafletMouseEvent) => {
      if (this.drawing()) {
        this.points.update((p) => [...p, e.latlng]);
        this.redrawDraft();
      }
    });
    this.reload();
  }

  // ---- loading ----------------------------------------------------------------
  protected reload(): void {
    this.loading.set(true);
    this.api
      .get('gis', 'status')
      .pipe(catchError((err) => of({ ready: false, problem: errorMessage(err, 'GIS status could not be read.') })))
      .subscribe((st) => {
        if (!st?.ready) {
          this.gisReady.set(false);
          this.gisProblem.set(st?.problem ?? 'PostGIS is not set up on the database.');
          this.loading.set(false);
          return;
        }
        this.gisReady.set(true);
        forkJoin({
          layer: this.api.get('gis/layers', 'land-assets'),
          summary: this.api.get('gis', 'summary').pipe(catchError(() => of(null))),
          unmapped: this.api.get('gis', 'unmapped-assets').pipe(catchError(() => of([]))),
          overlaps: this.api.get('gis', 'overlaps').pipe(catchError(() => of([]))),
        }).subscribe({
          next: (r) => {
            this.summary.set(r.summary);
            this.unmapped.set(Array.isArray(r.unmapped) ? r.unmapped : []);
            this.overlaps.set(Array.isArray(r.overlaps) ? r.overlaps : []);
            this.drawParcels(r.layer);
            this.vacantLoaded = false;
            this.encroachLoaded = false;
            this.syncOptionalLayers();
            this.loading.set(false);
          },
          error: (err) => {
            this.toast.error(errorMessage(err, 'The map data could not be loaded.'));
            this.loading.set(false);
          },
        });
      });
  }

  private drawParcels(collection: any): void {
    const map = this.map;
    if (!map) return;
    if (this.parcelLayer) {
      map.removeLayer(this.parcelLayer);
    }
    this.byBoundary.clear();
    const features: any[] = collection?.features ?? [];
    this.parcels.set(
      features
        .map((f) => f.properties ?? {})
        .map((p) => ({
          boundaryId: Number(p.boundaryId),
          landAssetId: Number(p.landAssetId),
          assetCode: String(p.assetCode ?? ''),
          station: String(p.station ?? ''),
          status: String(p.status ?? ''),
          areaHectares: p.areaHectares == null ? null : Number(p.areaHectares),
        }))
        .sort((a, b) => a.assetCode.localeCompare(b.assetCode)),
    );

    const layer = L.geoJSON(collection, {
      style: (f) => this.styleFor(Number(f?.properties?.boundaryId), STYLE_PARCEL),
      onEachFeature: (f, l) => this.wire(f, l as L.Path, true),
    });
    this.parcelLayer = layer;
    if (this.showParcels()) layer.addTo(map);
    const bounds = layer.getBounds();
    if (bounds.isValid()) {
      map.fitBounds(bounds, { padding: [30, 30], maxZoom: 17 });
    }
    if (this.selectedId != null) {
      this.restyleSelection();
    }
  }

  private wire(f: any, l: L.Path, track: boolean): void {
    const p = f.properties ?? {};
    const id = Number(p.boundaryId);
    if (track) {
      const list = this.byBoundary.get(id) ?? [];
      list.push(l);
      this.byBoundary.set(id, list);
    }
    const label = [p.assetCode, p.caseCount ? `${p.caseCount} case(s)` : null].filter(Boolean).join(' - ');
    if (label) l.bindTooltip(label, { sticky: true });
    l.on('click', (e: L.LeafletMouseEvent) => {
      if (this.drawing()) return;
      L.DomEvent.stopPropagation(e);
      this.select(id);
    });
  }

  private styleFor(boundaryId: number, base: L.PathOptions): L.PathOptions {
    if (boundaryId === this.selectedId) return STYLE_SELECTED;
    if (this.showOverlaps() && this.overlapIds().has(boundaryId)) return STYLE_OVERLAP;
    return base;
  }

  private restyleSelection(): void {
    this.parcelLayer?.setStyle((f) => this.styleFor(Number((f as any)?.properties?.boundaryId), STYLE_PARCEL));
    this.vacantLayer?.setStyle((f) => this.styleFor(Number((f as any)?.properties?.boundaryId), STYLE_VACANT));
    this.encroachLayer?.setStyle((f) => this.styleFor(Number((f as any)?.properties?.boundaryId), STYLE_ENCROACH));
    for (const l of this.byBoundary.get(this.selectedId ?? -1) ?? []) {
      l.bringToFront();
    }
  }

  // ---- layer toggles ----------------------------------------------------------
  protected setTiles(kind: BaseMap): void {
    const map = this.map;
    if (!map) return;
    this.baseMap.set(kind);
    if (this.tileLayer) map.removeLayer(this.tileLayer);
    const t = TILES[kind];
    this.tileLayer = L.tileLayer(t.url, { attribution: t.attribution, maxZoom: t.maxZoom }).addTo(map);
    this.tileLayer.bringToBack();
  }

  protected toggle(which: 'parcels' | 'vacant' | 'encroach' | 'overlaps'): void {
    if (which === 'parcels') this.showParcels.update((v) => !v);
    if (which === 'vacant') this.showVacant.update((v) => !v);
    if (which === 'encroach') this.showEncroach.update((v) => !v);
    if (which === 'overlaps') this.showOverlaps.update((v) => !v);
    this.syncOptionalLayers();
  }

  private syncOptionalLayers(): void {
    const map = this.map;
    if (!map) return;
    if (this.parcelLayer) {
      if (this.showParcels() && !map.hasLayer(this.parcelLayer)) this.parcelLayer.addTo(map);
      if (!this.showParcels() && map.hasLayer(this.parcelLayer)) map.removeLayer(this.parcelLayer);
    }
    this.optional('vacant');
    this.optional('encroach');
    this.restyleSelection();
  }

  private optional(kind: 'vacant' | 'encroach'): void {
    const map = this.map;
    if (!map) return;
    const on = kind === 'vacant' ? this.showVacant() : this.showEncroach();
    const loaded = kind === 'vacant' ? this.vacantLoaded : this.encroachLoaded;
    const layer = kind === 'vacant' ? this.vacantLayer : this.encroachLayer;
    if (!on) {
      if (layer && map.hasLayer(layer)) map.removeLayer(layer);
      return;
    }
    if (loaded && layer) {
      if (!map.hasLayer(layer)) layer.addTo(map);
      return;
    }
    const path = kind === 'vacant' ? 'vacant-lands' : 'encroachments';
    const base = kind === 'vacant' ? STYLE_VACANT : STYLE_ENCROACH;
    this.api.get('gis/layers', path).subscribe({
      next: (fc) => {
        if (layer) map.removeLayer(layer);
        const g = L.geoJSON(fc, {
          style: (f) => this.styleFor(Number(f?.properties?.boundaryId), base),
          onEachFeature: (f, l) => this.wire(f, l as L.Path, false),
        });
        if (kind === 'vacant') {
          this.vacantLayer = g;
          this.vacantLoaded = true;
        } else {
          this.encroachLayer = g;
          this.encroachLoaded = true;
        }
        if ((kind === 'vacant' ? this.showVacant() : this.showEncroach())) g.addTo(map);
      },
      error: (err) => this.toast.error(errorMessage(err, 'This layer could not be loaded.')),
    });
  }

  // ---- selection and details --------------------------------------------------
  protected select(boundaryId: number, zoom = false): void {
    this.selectedId = boundaryId;
    this.restyleSelection();
    if (zoom) this.zoomTo([boundaryId]);
    this.detailBusy.set(true);
    this.selectedOverlaps.set([]);
    this.versions.set([]);
    this.api.get('boundaries', boundaryId).subscribe({
      next: (feature) => {
        const props = feature?.properties ?? {};
        this.selected.set(props);
        this.detailBusy.set(false);
        forkJoin({
          overlaps: this.api.get('boundaries', `${boundaryId}/overlaps`).pipe(catchError(() => of([]))),
          versions: this.api.list('boundaries', { landAssetId: props.landAssetId }).pipe(catchError(() => of([]))),
        }).subscribe((r) => {
          this.selectedOverlaps.set(Array.isArray(r.overlaps) ? r.overlaps : []);
          this.versions.set([...r.versions].sort((a: any, b: any) => b.versionNo - a.versionNo));
        });
      },
      error: (err) => {
        this.detailBusy.set(false);
        this.toast.error(errorMessage(err, 'The boundary could not be opened.'));
      },
    });
  }

  protected closeDetails(): void {
    this.selected.set(null);
    this.selectedId = null;
    this.restyleSelection();
  }

  private zoomTo(boundaryIds: number[]): void {
    const map = this.map;
    if (!map) return;
    let bounds: L.LatLngBounds | null = null;
    for (const id of boundaryIds) {
      for (const l of this.byBoundary.get(id) ?? []) {
        const b = (l as L.Polygon).getBounds?.();
        if (b?.isValid()) bounds = bounds ? bounds.extend(b) : L.latLngBounds(b.getSouthWest(), b.getNorthEast());
      }
    }
    if (bounds) map.fitBounds(bounds, { padding: [60, 60], maxZoom: 18 });
  }

  protected zoomPair(o: any): void {
    this.zoomTo([Number(o.firstBoundaryId), Number(o.secondBoundaryId)]);
    this.select(Number(o.firstBoundaryId));
  }

  protected percentText(v: unknown): string {
    if (v === null || v === undefined || v === '') return '-';
    const n = Number(v);
    return isNaN(n) ? '-' : `${n > 0 ? '+' : ''}${n.toFixed(1)}%`;
  }

  protected diffTone(v: unknown): string {
    const n = Math.abs(Number(v));
    if (v === null || v === undefined || isNaN(n)) return 'plain';
    if (n <= 5) return 'ok';
    if (n <= 15) return 'warn';
    return 'bad';
  }

  // ---- version actions --------------------------------------------------------
  protected makeCurrent(v: any): void {
    if (!window.confirm(`Make version ${v.versionNo} the current boundary of this asset?`)) return;
    this.api.create(`boundaries/${v.boundaryId}/make-current`, {}).subscribe({
      next: () => {
        this.toast.ok(`Version ${v.versionNo} is now the current boundary.`);
        this.afterChange(v.boundaryId);
      },
      error: (err) => this.toast.error(errorMessage(err)),
    });
  }

  protected deleteVersion(v: any): void {
    const msg = v.current
      ? `Delete the current boundary (version ${v.versionNo})? The newest older version, if any, becomes current.`
      : `Delete version ${v.versionNo}? This cannot be undone.`;
    if (!window.confirm(msg)) return;
    this.api.remove('boundaries', v.boundaryId).subscribe({
      next: () => {
        this.toast.ok('Boundary deleted.');
        if (this.selectedId === v.boundaryId) this.closeDetails();
        this.afterChange(null);
      },
      error: (err) => this.toast.error(errorMessage(err)),
    });
  }

  private afterChange(reselect: number | null): void {
    const keep = reselect;
    this.reload();
    if (keep != null) {
      setTimeout(() => this.select(keep), 600);
    }
  }

  // ---- drawing ----------------------------------------------------------------
  protected startDraw(assetId: number | null = null): void {
    if (!this.map) return;
    this.draftAssetId = assetId;
    this.draftSurveyDate = '';
    this.draftSource = 'MAP_DRAWN';
    this.draftRemarks = '';
    this.draftReject = false;
    this.drawError.set('');
    this.points.set([]);
    this.redrawDraft();
    this.closeDetails();
    this.drawing.set(true);
    this.map.doubleClickZoom.disable();
    this.map.getContainer().classList.add('is-drawing');
  }

  protected cancelDraw(): void {
    this.drawing.set(false);
    this.points.set([]);
    this.redrawDraft();
    this.map?.doubleClickZoom.enable();
    this.map?.getContainer().classList.remove('is-drawing');
  }

  protected undoPoint(): void {
    this.points.update((p) => p.slice(0, -1));
    this.redrawDraft();
  }

  protected clearPoints(): void {
    this.points.set([]);
    this.redrawDraft();
  }

  private redrawDraft(): void {
    this.draftLayer.clearLayers();
    const pts = this.points();
    if (pts.length >= 3) {
      L.polygon(pts, { color: '#0f2d4a', weight: 2, dashArray: '6 4', fillColor: '#f2a900', fillOpacity: 0.3, interactive: false }).addTo(this.draftLayer);
    } else if (pts.length === 2) {
      L.polyline(pts, { color: '#0f2d4a', weight: 2, dashArray: '6 4', interactive: false }).addTo(this.draftLayer);
    }
    for (const p of pts) {
      L.circleMarker(p, { radius: 5, color: '#0f2d4a', weight: 2, fillColor: '#fff', fillOpacity: 1, interactive: false }).addTo(this.draftLayer);
    }
  }

  protected saveDraw(): void {
    this.drawError.set('');
    const pts = this.points();
    if (this.draftAssetId == null) {
      this.drawError.set('Choose the land asset this boundary belongs to.');
      return;
    }
    if (pts.length < 3) {
      this.drawError.set('Click at least 3 points on the map to outline the land.');
      return;
    }
    const round = (n: number) => Math.round(n * 1e7) / 1e7;
    const ring = pts.map((p) => [round(p.lng), round(p.lat)]);
    ring.push([...ring[0]]);
    const properties: Record<string, unknown> = { landAssetId: this.draftAssetId, source: this.draftSource || 'MAP_DRAWN' };
    if (this.draftSurveyDate) properties['surveyDate'] = this.draftSurveyDate;
    if (this.draftRemarks.trim()) properties['remarks'] = this.draftRemarks.trim();
    const feature = { type: 'Feature', properties, geometry: { type: 'Polygon', coordinates: [ring] } };

    this.saving.set(true);
    const path = this.draftReject ? 'boundaries?rejectOverlap=true' : 'boundaries';
    this.api.create(path, feature).subscribe({
      next: (res) => {
        this.saving.set(false);
        const p = res?.properties ?? {};
        const overlapCount = Number(p.overlapCount ?? 0);
        this.toast.ok(
          overlapCount > 0
            ? `Boundary saved as version ${p.versionNo}. It overlaps ${overlapCount} other parcel(s).`
            : `Boundary saved as version ${p.versionNo}.`,
        );
        this.cancelDraw();
        this.reload();
        if (p.boundaryId) setTimeout(() => this.select(Number(p.boundaryId), true), 700);
      },
      error: (err) => {
        this.saving.set(false);
        this.drawError.set(errorMessage(err, 'The boundary could not be saved.'));
      },
    });
  }

  // ---- import and export ------------------------------------------------------
  protected onFile(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    const form = new FormData();
    form.append('file', file);
    this.importing.set(true);
    this.importResult.set(null);
    const path = this.importReject ? 'gis/import?rejectOverlap=true' : 'gis/import';
    this.api.upload(path, form).subscribe({
      next: (res) => {
        this.importing.set(false);
        this.importResult.set(res);
        input.value = '';
        this.toast.ok(`Import finished: ${res?.imported ?? 0} added, ${res?.failed ?? 0} failed.`);
        this.reload();
      },
      error: (err) => {
        this.importing.set(false);
        input.value = '';
        this.toast.error(errorMessage(err, 'The file could not be imported.'));
      },
    });
  }

  protected exportFile(): void {
    this.api.download('gis/export').subscribe({
      next: (res) => {
        const blob = res.body;
        if (!blob) return;
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = 'land-boundaries.geojson';
        a.click();
        setTimeout(() => URL.revokeObjectURL(url), 2000);
      },
      error: (err) => this.toast.error(errorMessage(err, 'The export failed.')),
    });
  }
}
