import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { errorMessage } from '../core/api.service';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './login.html',
  styleUrl: './login.scss',
})
export class Login {
  private fb = inject(FormBuilder);
  private auth = inject(AuthService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);

  protected readonly form = this.fb.nonNullable.group({
    username: ['', Validators.required],
    password: ['', Validators.required],
  });
  protected readonly busy = signal(false);
  protected readonly showPassword = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly expired = this.route.snapshot.queryParamMap.has('expired');

  /** Sleepers shrink towards the vanishing point to give the track its depth. */
  protected readonly sleepers = Array.from({ length: 15 }, (_, i) => {
    const t = Math.pow((i + 1) / 15, 2.15);
    return {
      y: 214 + t * 326,
      x1: 400 - (20 + t * 300) * 1.2,
      x2: 400 + (20 + t * 300) * 1.2,
      w: 1 + t * 6,
    };
  });

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    const { username, password } = this.form.getRawValue();
    this.auth.login(username.trim(), password).subscribe({
      next: () => {
        const target = this.route.snapshot.queryParamMap.get('returnUrl');
        this.router.navigateByUrl(target && target.startsWith('/') ? target : '/overview');
      },
      error: (err) => {
        this.busy.set(false);
        const status = err?.status;
        this.error.set(
          status === 400 || status === 401 || status === 403
            ? 'The username or password is not right. Check both and try again.'
            : errorMessage(err),
        );
      },
    });
  }
}
