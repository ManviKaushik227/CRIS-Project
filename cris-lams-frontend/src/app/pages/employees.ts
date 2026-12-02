import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { catchError, forkJoin, of } from 'rxjs';
import { ApiService, errorMessage } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { ToastService } from '../core/toast.service';
import { fmtDate, labelize, toneFor } from '../core/format';
import { Icon } from '../shared/icon';

const ROLES = ['ADMIN', 'OFFICER', 'VIEWER'] as const;

const ROLE_HELP: Record<string, string> = {
  ADMIN: 'Full access, including employee accounts.',
  OFFICER: 'Can view, add, edit and delete records.',
  VIEWER: 'Can view records only.',
};

@Component({
  selector: 'app-employees',
  imports: [ReactiveFormsModule, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './employees.html',
  styleUrl: './employees.scss',
  host: { '(document:keydown.escape)': 'onEscape()' },
})
export class Employees {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  private fb = inject(FormBuilder);
  protected readonly auth = inject(AuthService);

  protected readonly users = signal<any[]>([]);
  protected readonly designations = signal<any[]>([]);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);
  protected readonly query = signal('');

  protected readonly panel = signal<'create' | 'edit' | null>(null);
  protected readonly active = signal<any | null>(null);
  protected readonly saving = signal(false);
  protected readonly formError = signal<string | null>(null);
  protected readonly toDeactivate = signal<any | null>(null);
  protected readonly changingId = signal<number | null>(null);

  protected readonly roles = ROLES;
  protected readonly fmtDate = fmtDate;
  protected readonly labelize = labelize;
  protected readonly toneFor = toneFor;
  protected readonly skeletonRows = [1, 2, 3, 4];

  protected readonly form = this.fb.nonNullable.group({
    username: ['', [Validators.required, Validators.minLength(3)]],
    fullName: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8)]],
    designationId: ['', Validators.required],
    role: ['', Validators.required],
  });

  protected readonly visible = computed(() => {
    const q = this.query().trim().toLowerCase();
    if (!q) return this.users();
    return this.users().filter((u) =>
      [u.fullName, u.username, u.email, this.designationName(u), this.roleNames(u).join(' ')]
        .join(' ')
        .toLowerCase()
        .includes(q),
    );
  });

  protected readonly roleHelp = computed(() => ROLE_HELP[this.form.controls.role.value] ?? '');

  constructor() {
    this.reload();
  }

  protected reload(): void {
    this.loading.set(true);
    this.loadError.set(null);
    forkJoin({
      users: this.api.list('users'),
      designations: this.api.list('designations').pipe(catchError(() => of([] as any[]))),
    }).subscribe({
      next: ({ users, designations }) => {
        this.users.set(users);
        this.designations.set(designations);
        this.loading.set(false);
      },
      error: (err) => {
        this.loadError.set(errorMessage(err, 'The employee list could not be loaded.'));
        this.loading.set(false);
      },
    });
  }

  // ---- display helpers ---------------------------------------------------

  protected designationName(u: any): string {
    const d = u?.designation;
    if (!d) return u?.designationName ?? '-';
    return typeof d === 'string' ? d : (d.name ?? d.title ?? d.designationName ?? '-');
  }

  protected designationLabel(d: any): string {
    return String(d?.name ?? d?.title ?? d?.designationName ?? `Designation #${d?.id}`);
  }

  protected roleNames(u: any): string[] {
    const raw = u?.roles ?? (u?.role ? [u.role] : []);
    return (Array.isArray(raw) ? raw : [raw])
      .map((r: any) => String(typeof r === 'object' && r ? (r.name ?? r.authority ?? '') : r).replace(/^ROLE_/, ''))
      .filter(Boolean);
  }

  protected isSelf(u: any): boolean {
    return u?.username === this.auth.session()?.username;
  }

  protected isActive(u: any): boolean {
    return toneFor(u?.status) !== 'muted';
  }

  // ---- create and edit ---------------------------------------------------

  protected openCreate(): void {
    this.form.reset({ username: '', fullName: '', email: '', password: '', designationId: '', role: '' });
    this.enable('username', 'password');
    this.active.set(null);
    this.formError.set(null);
    this.panel.set('create');
  }

  protected openEdit(u: any): void {
    const d = u?.designation;
    this.form.reset({
      username: u.username ?? '',
      fullName: u.fullName ?? '',
      email: u.email ?? '',
      password: '',
      designationId: String(d?.id ?? u?.designationId ?? ''),
      role: this.roleNames(u)[0] ?? '',
    });
    // The username and password are not changed here; the backend ignores them on update.
    this.form.controls.username.disable();
    this.form.controls.password.disable();
    this.active.set(u);
    this.formError.set(null);
    this.panel.set('edit');
  }

  private enable(...keys: ('username' | 'password')[]): void {
    for (const k of keys) this.form.controls[k].enable();
  }

  protected closePanel(): void {
    this.panel.set(null);
    this.active.set(null);
  }

  protected onEscape(): void {
    if (this.toDeactivate()) this.toDeactivate.set(null);
    else if (this.panel() && !this.saving()) this.closePanel();
  }

  protected invalid(key: keyof typeof this.form.controls): boolean {
    const c = this.form.controls[key];
    return c.touched && c.invalid;
  }

  protected save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.formError.set('Fill in the fields marked with * and fix any errors shown.');
      return;
    }
    const v = this.form.getRawValue();
    const editing = this.panel() === 'edit';

    // The backend decides which of these it reads. The role is sent under a few
    // common names so it works with a single value or a list of role names.
    const shared = {
      fullName: v.fullName.trim(),
      email: v.email.trim(),
      designationId: Number(v.designationId),
      role: v.role,
      roleName: v.role,
      roles: [v.role],
    };
    const body = editing ? shared : { ...shared, username: v.username.trim(), password: v.password };

    this.saving.set(true);
    this.formError.set(null);
    const request = editing ? this.api.update('users', this.active()!.id, body) : this.api.create('users', body);
    request.subscribe({
      next: () => {
        this.saving.set(false);
        this.closePanel();
        this.toast.ok(editing ? 'Employee saved.' : 'Employee added.');
        this.reload();
      },
      error: (err) => {
        this.saving.set(false);
        this.formError.set(errorMessage(err));
      },
    });
  }

  // ---- status ------------------------------------------------------------

  protected requestStatusChange(u: any): void {
    if (this.isActive(u)) this.toDeactivate.set(u);
    else this.changeStatus(u, 'ACTIVE');
  }

  protected confirmDeactivate(): void {
    const u = this.toDeactivate();
    if (!u) return;
    this.toDeactivate.set(null);
    this.changeStatus(u, 'INACTIVE');
  }

  private changeStatus(u: any, status: 'ACTIVE' | 'INACTIVE'): void {
    this.changingId.set(u.id);
    this.api.patch(`users/${u.id}/status`, { status }).subscribe({
      next: () => {
        this.changingId.set(null);
        this.toast.ok(status === 'ACTIVE' ? 'Employee reactivated.' : 'Employee deactivated.');
        this.reload();
      },
      error: (err) => {
        this.changingId.set(null);
        this.toast.error(errorMessage(err, 'The status could not be changed.'));
      },
    });
  }
}
