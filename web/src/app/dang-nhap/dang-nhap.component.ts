import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../auth.service';

/** Dang nhap tai khoan nhan vien/tram/admin (khong phai PIN the). */
@Component({
  selector: 'app-dang-nhap',
  imports: [FormsModule],
  template: `
    <section>
      <h2>Đăng nhập</h2>
      <form (ngSubmit)="dangNhap()">
        <label>Tên đăng nhập
          <input name="ten" [(ngModel)]="ten" autocomplete="username" data-test="ten">
        </label>
        <label>Mật khẩu
          <input name="matKhau" type="password" [(ngModel)]="matKhau" autocomplete="current-password" data-test="mat-khau">
        </label>
        <button type="submit" data-test="dang-nhap" [disabled]="dangChay()">Đăng nhập</button>
      </form>
      @if (loi(); as l) { <div class="thong-bao loi" role="status">{{ l }}</div> }
      <p class="goi-y">Tài khoản do admin cấp: <b>NHAN_VIEN</b> dùng trang Quầy, <b>TRAM</b> dùng trang Trạm sạc,
        <b>ADMIN</b> dùng mọi trang. Đây không phải PIN của thẻ.</p>
    </section>
  `,
  styles: [`
    :host { display: block; max-width: 420px; margin: 40px auto; padding: 16px; }
    section { background: var(--nen-the); border: 1px solid var(--vien); border-radius: 10px; padding: 20px; }
    h2 { margin: 0 0 16px; font-size: 1.1rem; }
    label { display: block; margin-bottom: 12px; font-size: .9rem; }
    input { display: block; width: 100%; margin-top: 4px; }
    .thong-bao.loi { margin-top: 12px; padding: 10px 14px; border-radius: 8px; background: #fee2e2; color: #991b1b; }
    .goi-y { font-size: .85rem; color: var(--chu-phu); margin-top: 16px; }
  `],
})
export class DangNhapComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  ten = '';
  matKhau = '';
  loi = signal<string | null>(null);
  dangChay = signal(false);

  async dangNhap() {
    this.dangChay.set(true);
    this.loi.set(null);
    try {
      await this.auth.dangNhap(this.ten.trim(), this.matKhau);
      await this.router.navigateByUrl(this.auth.trangChinh());
    } catch (e) {
      this.loi.set((e as Error).message);
    } finally {
      this.matKhau = '';
      this.dangChay.set(false);
    }
  }
}
