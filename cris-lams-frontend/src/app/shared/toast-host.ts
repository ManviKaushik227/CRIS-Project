import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { ToastService } from '../core/toast.service';
import { Icon } from './icon';

@Component({
  selector: 'app-toast-host',
  imports: [Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="toasts" role="status" aria-live="polite">
      @for (t of toasts.items(); track t.id) {
        <div class="toast" [class]="'toast ' + t.kind">
          <span class="toast-text">{{ t.text }}</span>
          <button type="button" class="toast-close" (click)="toasts.dismiss(t.id)" aria-label="Dismiss message">
            <app-icon name="x" [size]="14" />
          </button>
        </div>
      }
    </div>
  `,
  styles: `
    .toasts {
      position: fixed;
      right: 20px;
      bottom: 20px;
      z-index: 100;
      display: flex;
      flex-direction: column;
      gap: 10px;
      width: min(380px, calc(100vw - 40px));
    }
    .toast {
      display: flex;
      align-items: flex-start;
      gap: 12px;
      padding: 12px 14px;
      border-radius: 6px;
      background: var(--loco);
      color: #fff;
      border-left: 5px solid var(--steel);
      box-shadow: 0 8px 24px rgba(15, 45, 74, 0.28);
      font-size: 14.5px;
      line-height: 1.4;
    }
    .toast.ok { border-left-color: #3FB87A; }
    .toast.error { border-left-color: #F0625A; }
    .toast.info { border-left-color: var(--amber); }
    .toast-text { flex: 1; }
    .toast-close {
      border: 0;
      background: transparent;
      color: inherit;
      opacity: 0.75;
      cursor: pointer;
      padding: 2px;
      border-radius: 3px;
    }
    .toast-close:hover { opacity: 1; }
    .toast-close:focus-visible { outline: 2px solid var(--amber); }
  `,
})
export class ToastHost {
  protected readonly toasts = inject(ToastService);
}
