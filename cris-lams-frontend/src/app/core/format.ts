export type Tone = 'ok' | 'warn' | 'bad' | 'info' | 'muted';

const DATE = new Intl.DateTimeFormat('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
const DATE_TIME = new Intl.DateTimeFormat('en-IN', {
  day: '2-digit',
  month: 'short',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
});
const NUMBER = new Intl.NumberFormat('en-IN', { maximumFractionDigits: 2 });
const MONEY = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 });

export function fmtDate(value: unknown): string {
  if (!value) return '-';
  const d = new Date(String(value));
  return isNaN(d.getTime()) ? String(value) : DATE.format(d);
}

export function fmtDateTime(value: unknown): string {
  if (!value) return '-';
  const d = new Date(String(value));
  return isNaN(d.getTime()) ? String(value) : DATE_TIME.format(d);
}

export function fmtNumber(value: unknown): string {
  if (value === null || value === undefined || value === '') return '-';
  const n = Number(value);
  return isNaN(n) ? String(value) : NUMBER.format(n);
}

export function fmtMoney(value: unknown): string {
  if (value === null || value === undefined || value === '') return '-';
  const n = Number(value);
  return isNaN(n) ? String(value) : MONEY.format(n);
}

/** Indian shorthand: 2.4 Cr, 85 L. Used where space is tight. */
export function fmtInrShort(value: number): string {
  if (!value) return '₹0';
  if (value >= 1e7) return `₹${(value / 1e7).toFixed(2)} Cr`;
  if (value >= 1e5) return `₹${(value / 1e5).toFixed(1)} L`;
  return MONEY.format(value);
}

export function fmtBytes(value: unknown): string {
  const n = Number(value);
  if (!n || isNaN(n)) return '-';
  if (n < 1024) return `${n} B`;
  if (n < 1024 * 1024) return `${(n / 1024).toFixed(0)} KB`;
  return `${(n / 1024 / 1024).toFixed(1)} MB`;
}

export function toNumber(value: unknown): number {
  const n = Number(value);
  return isNaN(n) ? 0 : n;
}

/** Converts an area to hectares when the unit is recognised, otherwise returns null. */
export function toHectares(area: unknown, unit: unknown): number | null {
  const value = Number(area);
  if (isNaN(value)) return null;
  const u = String(unit ?? '')
    .toLowerCase()
    .replace(/[^a-z0-9]/g, '');
  const factors: Record<string, number> = {
    hectare: 1,
    hectares: 1,
    ha: 1,
    acre: 0.404686,
    acres: 0.404686,
    sqm: 0.0001,
    sqmeter: 0.0001,
    sqmeters: 0.0001,
    sqmetre: 0.0001,
    sqmetres: 0.0001,
    squaremeter: 0.0001,
    squaremeters: 0.0001,
    squaremetre: 0.0001,
    squaremetres: 0.0001,
    m2: 0.0001,
    sqft: 9.2903e-6,
    sqfeet: 9.2903e-6,
    squarefeet: 9.2903e-6,
    squarefoot: 9.2903e-6,
    sqkm: 100,
  };
  const factor = factors[u];
  return factor === undefined ? null : value * factor;
}

/** Colour family for a free-text status such as ACTIVE, PENDING or ENCROACHED. */
export function toneFor(status: unknown): Tone {
  const s = String(status ?? '').toLowerCase();
  if (!s) return 'muted';
  if (/(inactive|disabled|suspend|closed|archiv)/.test(s)) return 'muted';
  if (/(reject|encroach|illegal|dispute|litigat|cancel|block|unauthori|lapse|overdue|expir|terminat)/.test(s)) return 'bad';
  if (/(clear|approv|complet|active|resolv|possess|available|done|regular|remov|vacat|evicted)/.test(s)) return 'ok';
  if (/(pend|process|progress|under|review|notice|propos|draft|inspect|survey|initiat|open)/.test(s)) return 'warn';
  if (/(inactive|closed|archiv)/.test(s)) return 'muted';
  return 'info';
}

export function labelize(value: unknown): string {
  const s = String(value ?? '').trim();
  if (!s) return '-';
  const spaced = s.replace(/_/g, ' ').replace(/\s+/g, ' ').toLowerCase();
  return spaced.charAt(0).toUpperCase() + spaced.slice(1);
}

export function saveBlob(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 2000);
}

export function filenameFromHeader(disposition: string | null, fallback: string): string {
  if (!disposition) return fallback;
  const star = /filename\*=UTF-8''([^;]+)/i.exec(disposition);
  if (star) {
    try {
      return decodeURIComponent(star[1]);
    } catch {
      /* fall through */
    }
  }
  const plain = /filename="?([^";]+)"?/i.exec(disposition);
  return plain ? plain[1] : fallback;
}

export function linkedAssetId(row: any): number | null {
  const id = row?.landAssetId ?? row?.landAsset?.id ?? null;
  return id === null || id === undefined ? null : Number(id);
}
