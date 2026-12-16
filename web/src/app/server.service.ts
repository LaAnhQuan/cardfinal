import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { HoSoThe } from './the.service';

/** Server nghiep vu (server\chay.ps1): Spring Boot + MySQL. */
export const SERVER = 'http://127.0.0.1:8080/api';

/** Ma tram cua may nay (moc 3 buoc 1: mot tram). */
export const MA_TRAM = 1;
/** Moc canh bao so du con lai khi dang sac (web tu cau hinh). */
export const CANH_BAO_SO_DU = 20_000;

export interface TheServer {
  soDu: number;
  tongChi: number;
  hang: number;
  counterCuoi: number;
  phienDangMo: string | null;
}

export interface Tram {
  maTram: number;
  ten: string;
  loaiCong: string;
  congSuatToiDaW: number;
  giaKwh: number;
  soDuToiThieu: number;
}

export interface PhienMoi {
  maPhien: string;
  giaKwh: number;
  phanTramGiam: number;
  soDu: number;
}

export interface PhienServer {
  trangThai: 'TAO' | 'DANG_SAC' | 'CHO_BIEN_NHAN' | 'KET_THUC' | 'HUY';
  maThe: string;
  maTram: number;
  giaKwh: number;
  phanTramGiam: number;
  whCuoi: number;
  soTien: number | null;
}

export interface KetQuaDoiSoat {
  ketQua: 'HOP_LE' | 'DA_NHAN' | 'CAN_XEM';
  ghiChu: string | null;
  soDuServer: number;
}

export interface NguoiDung {
  id: number;
  tenDangNhap: string;
  hoTen: string;
  vaiTro: 'ADMIN' | 'NHAN_VIEN' | 'TRAM';
  hoatDong: boolean;
}

export interface TheTomTat {
  maThe: string;
  hoTen: string;
  soDu: number;
  tongChi: number;
  hang: number;
  counterCuoi: number;
  trangThai: string;
}

export interface BienNhanServer {
  id: number;
  maThe: string;
  counter: number;
  loai: number;
  maThamChieu: string;
  soTien: number;
  soDuSau: number;
  ketQua: string;
  ghiChu: string | null;
  nhanLuc: string;
}

/** Loi tra ve tu server: cau bao tieng Viet va ma HTTP. */
export class LoiServer extends Error {
  constructor(message: string, public http?: number) {
    super(message);
  }
}

/**
 * Goi server nghiep vu. Nguyen tac I: KHONG co ham nao nhan PIN/PUK —
 * PIN chi di trinh duyet -> card-bridge -> the (xem TheService).
 */
@Injectable({ providedIn: 'root' })
export class ServerService {
  private http = inject(HttpClient);

  dangKyThe(maThe: string, khoaCongKhai: string, hoSo: HoSoThe) {
    return this.goi<{ maThe: string }>('POST', '/the', { maThe, khoaCongKhai, hoSo });
  }
  the(maThe: string) { return this.goi<TheServer>('GET', `/the/${maThe}`); }
  tram(maTram: number) { return this.goi<Tram>('GET', `/tram/${maTram}`); }

  async taoLenhNap(maThe: string, soTien: number, hinhThuc: 'TIEN_MAT' | 'QR'): Promise<string> {
    return (await this.goi<{ maLenh: string }>('POST', '/lenh-nap', { maThe, soTien, hinhThuc })).maLenh;
  }
  huyLenhNap(maLenh: string) { return this.goi<void>('POST', `/lenh-nap/${maLenh}/huy`); }

  taoPhien(maThe: string, maTram: number) { return this.goi<PhienMoi>('POST', '/phien', { maThe, maTram }); }
  phien(maPhien: string) { return this.goi<PhienServer>('GET', `/phien/${maPhien}`); }
  batDauPhien(maPhien: string) { return this.goi<void>('POST', `/phien/${maPhien}/bat-dau`); }
  tienDo(maPhien: string, wh: number) {
    return this.goi<{ soTien: number }>('POST', `/phien/${maPhien}/tien-do`, { wh });
  }
  async ketThucPhien(maPhien: string, wh: number): Promise<number> {
    return (await this.goi<{ soTien: number }>('POST', `/phien/${maPhien}/ket-thuc`, { wh })).soTien;
  }
  huyPhien(maPhien: string) { return this.goi<void>('POST', `/phien/${maPhien}/huy`); }

  // ---- Admin (vai tro ADMIN) ----
  async danhSachNguoiDung(): Promise<NguoiDung[]> {
    return (await this.goi<{ nguoiDung: NguoiDung[] }>('GET', '/nguoi-dung')).nguoiDung;
  }
  /** Tao tai khoan nhan vien/tram. matKhau la mat khau TAI KHOAN dang nhap (khong lien quan the). */
  taoNguoiDung(tenDangNhap: string, hoTen: string, matKhau: string, vaiTro: string) {
    return this.goi<{ id: number }>('POST', '/nguoi-dung', { tenDangNhap, hoTen, matKhau, vaiTro });
  }
  datHoatDong(id: number, hoatDong: boolean) {
    return this.goi<void>('POST', `/nguoi-dung/${id}/${hoatDong ? 'mo' : 'khoa'}`);
  }
  async danhSachThe(): Promise<TheTomTat[]> {
    return (await this.goi<{ the: TheTomTat[] }>('GET', '/the')).the;
  }
  async danhSachBienNhan(ketQua?: string): Promise<BienNhanServer[]> {
    const q = ketQua ? `?ketQua=${ketQua}` : '';
    return (await this.goi<{ bienNhan: BienNhanServer[] }>('GET', '/bien-nhan' + q)).bienNhan;
  }

  guiBienNhan(hex: string) { return this.goi<KetQuaDoiSoat>('POST', '/bien-nhan', { hex }); }

  private async goi<T>(method: string, duong: string, body?: unknown): Promise<T> {
    try {
      return await firstValueFrom(this.http.request<T>(method, SERVER + duong, { body }));
    } catch (e) {
      if (e instanceof HttpErrorResponse) {
        if (e.status === 0) {
          throw new LoiServer('Không kết nối được server (cổng 8080). Hãy chạy server\\chay.ps1', 0);
        }
        const b = e.error as { loi?: string } | null;
        throw new LoiServer(b?.loi ?? `Lỗi server HTTP ${e.status}`, e.status);
      }
      throw e;
    }
  }
}

/** Cong thuc tinh tien giong server: floor(wh * gia * (100 - giam) / 100000). */
export function tinhTien(wh: number, giaKwh: number, phanTramGiam: number): number {
  return Math.floor((wh * giaKwh * (100 - phanTramGiam)) / 100000);
}

/** Wh lon nhat ma tien con <= soDu. */
export function whToiDa(soDu: number, giaKwh: number, phanTramGiam: number): number {
  const heSo = giaKwh * (100 - phanTramGiam);
  if (heSo <= 0) return Number.MAX_SAFE_INTEGER;
  let wh = Math.floor((soDu * 100000 + 99999) / heSo);
  while (wh > 0 && tinhTien(wh, giaKwh, phanTramGiam) > soDu) wh--;
  return wh;
}

/** Hex -> base64. */
export function hexSangBase64(hex: string): string {
  let s = '';
  for (let i = 0; i < hex.length; i += 2) s += String.fromCharCode(parseInt(hex.substring(i, i + 2), 16));
  return btoa(s);
}

export const TEN_HANG = ['Standard', 'Silver', 'Gold'];
export const GIAM_THEO_HANG = [0, 5, 10];

export function dinhDangTien(v: number | null | undefined): string {
  return (v ?? 0).toLocaleString('vi-VN') + ' đ';
}
