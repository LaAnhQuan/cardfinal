import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { CanActivateFn, Router } from '@angular/router';
import { firstValueFrom, tap } from 'rxjs';
import { SERVER } from './server.service';

/** Vai tro (TK tong muc 10): ADMIN moi thu; NHAN_VIEN quay; TRAM chi phien sac; CHU_THE xem the cua minh. */
export type VaiTro = 'ADMIN' | 'NHAN_VIEN' | 'TRAM' | 'CHU_THE';

export interface NguoiDangNhap {
  token: string;
  tenDangNhap: string;
  hoTen: string;
  vaiTro: VaiTro;
}

const KHOA = 'thesac.dangNhap';

/**
 * Dang nhap server bang tai khoan (nhan vien, tram, admin, chu the) — JWT. Day la mat khau TAI KHOAN may tram/quay,
 * khong lien quan PIN/PUK cua the (PIN van chi di trinh duyet -> card-bridge -> the).
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);

  nguoi = signal<NguoiDangNhap | null>(AuthService.docLai());
  daDangNhap = computed(() => this.nguoi() !== null);

  private static docLai(): NguoiDangNhap | null {
    try {
      const s = sessionStorage.getItem(KHOA);
      return s ? (JSON.parse(s) as NguoiDangNhap) : null;
    } catch {
      return null;
    }
  }

  async dangNhap(tenDangNhap: string, matKhau: string): Promise<NguoiDangNhap> {
    try {
      const kq = await firstValueFrom(this.http.post<NguoiDangNhap>(SERVER + '/dang-nhap', { tenDangNhap, matKhau }));
      const n: NguoiDangNhap = { token: kq.token, tenDangNhap: kq.tenDangNhap, hoTen: kq.hoTen, vaiTro: kq.vaiTro };
      sessionStorage.setItem(KHOA, JSON.stringify(n));
      this.nguoi.set(n);
      return n;
    } catch (e) {
      if (e instanceof HttpErrorResponse) {
        if (e.status === 0) throw new Error('Không kết nối được server (cổng 8080). Hãy chạy server\chay.ps1');
        throw new Error((e.error as { loi?: string } | null)?.loi ?? 'Sai tên đăng nhập hoặc mật khẩu');
      }
      throw e;
    }
  }

  dangXuat() {
    sessionStorage.removeItem(KHOA);
    this.nguoi.set(null);
    void this.router.navigateByUrl('/dang-nhap');
  }

  co(...vaiTro: VaiTro[]): boolean {
    const v = this.nguoi()?.vaiTro;
    return !!v && vaiTro.includes(v);
  }

  /** Trang mac dinh theo vai tro. */
  trangChinh(): string {
    switch (this.nguoi()?.vaiTro) {
      case 'TRAM': return '/tram';
      case 'ADMIN': return '/admin';
      case 'NHAN_VIEN': return '/quay';
      case 'CHU_THE': return '/cua-toi';
      default: return '/dang-nhap';
    }
  }
}

/** Gan "Authorization: Bearer" cho moi request toi SERVER (khong gui token cho card-bridge). */
export const ganToken: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const n = auth.nguoi();
  if (!req.url.startsWith(SERVER) || req.url.endsWith('/dang-nhap') || !n) return next(req);
  return next(req.clone({ setHeaders: { Authorization: 'Bearer ' + n.token } })).pipe(
    tap({ error: (e) => { if (e instanceof HttpErrorResponse && e.status === 401) auth.dangXuat(); } }),
  );
};

/** Chan trang theo vai tro: chua dang nhap -> /dang-nhap; sai vai tro -> trang chinh cua minh. */
export function canVaiTro(...vaiTro: VaiTro[]): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.daDangNhap()) return router.parseUrl('/dang-nhap');
    return auth.co(...vaiTro) ? true : router.parseUrl(auth.trangChinh());
  };
}
