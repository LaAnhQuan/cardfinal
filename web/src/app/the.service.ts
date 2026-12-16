import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';

/** card-bridge chay tren chinh may nay (card-bridge\chay.ps1). */
export const BRIDGE = 'http://127.0.0.1:8090/api';

export interface TrangThaiThe {
  trangThai: number;
  tenTrangThai: string;
  lanPin: number;
  lanPuk: number;
  maThe: string | null;
  cheDo: string;
  // Moc 3 buoc 1
  hang?: number;
  coPhien?: boolean;
  counter?: number;
  maLenhCuoi?: string;
}

/** Bien nhan the xuat (174 byte = 46 bien nhan + 128 chu ky). Ma 8 byte la chuoi so. */
export interface BienNhan {
  hex: string;
  loai: number; // 1 nap, 2 sac
  maThe: string;
  counter: number;
  maThamChieu: string;
  maTram: number;
  soTien: number;
  wh: number;
  soDuSau: number;
  tongChiSau: number;
  thoiDiem: number;
}

export interface ViThe {
  soDu: number;
  tongChi: number;
  hang: number;
}

export interface PhienThe {
  coPhien: boolean;
  maPhien: string | null;
  maTram: number | null;
  thoiDiem: number | null;
}

export interface KetQuaPhatHanh {
  maThe: string;
  pinTam: string;
  puk: string;
}

export interface HoSoThe {
  hoTen: string;
  soDienThoai: string;
  bienSo: string;
  loaiXe: string;
  congSac: string;
}

export interface KetQuaXacThucThe {
  thatThe: boolean;
  maThe: string;
  lyDo?: string;
}

/** Loi tra ve tu card-bridge: cau bao tieng Viet, SW cua the, so lan thu con lai. */
export class LoiBridge extends Error {
  constructor(message: string, public sw?: string, public conLai?: number, public http?: number) {
    super(message);
  }
}

/** Goi card-bridge. PIN/PUK chi di: trinh duyet -> card-bridge -> the. */
@Injectable({ providedIn: 'root' })
export class TheService {
  private http = inject(HttpClient);

  trangThai() { return this.goi<TrangThaiThe>('GET', '/trang-thai'); }
  phatHanh(maThe: string) { return this.goi<KetQuaPhatHanh>('POST', '/phat-hanh', { maThe }); }
  xacThucPin(pin: string) { return this.goi<void>('POST', '/pin/xac-thuc', { pin }); }
  doiPin(pinCu: string, pinMoi: string) { return this.goi<void>('POST', '/pin/doi', { pinCu, pinMoi }); }
  moKhoaPin(puk: string, pinMoi: string) { return this.goi<void>('POST', '/pin/mo-khoa', { puk, pinMoi }); }
  async docHoSo(): Promise<HoSoThe> { return (await this.goi<{ hoSo: HoSoThe }>('GET', '/ho-so')).hoSo; }
  ghiHoSo(hoSo: HoSoThe) { return this.goi<void>('PUT', '/ho-so', hoSo); }
  /** Anh dai dien JPEG dang base64 ("" = chua co anh). */
  async docAnh(): Promise<string> { return (await this.goi<{ anh: string }>('GET', '/anh')).anh; }
  ghiAnh(anh: string) { return this.goi<void>('PUT', '/anh', { anh }); }
  /** Moc 2: the ky so ngau nhien bang RSA, bridge kiem bang khoa cong khai da luu. Khong can PIN. */
  xacThucThe() { return this.goi<KetQuaXacThucThe>('POST', '/xac-thuc-the'); }
  async khoaCongKhai(): Promise<string> {
    return (await this.goi<{ modulus: string }>('GET', '/khoa-cong-khai')).modulus;
  }
  // Moc 3 buoc 1: vi va phien sac
  vi() { return this.goi<ViThe>('GET', '/vi'); }
  async nap(soTien: number, maLenh: string): Promise<BienNhan> {
    return (await this.goi<{ bienNhan: BienNhan }>('POST', '/nap', { soTien, maLenh })).bienNhan;
  }
  batDauPhien(maPhien: string, maTram: number) {
    return this.goi<void>('POST', '/phien/bat-dau', { maPhien, maTram });
  }
  async ketThucPhien(maPhien: string, soTien: number, wh: number): Promise<BienNhan> {
    return (await this.goi<{ bienNhan: BienNhan }>('POST', '/phien/ket-thuc', { maPhien, soTien, wh })).bienNhan;
  }
  phien() { return this.goi<PhienThe>('GET', '/phien'); }
  async bienNhanCuoi(): Promise<BienNhan | null> {
    return (await this.goi<{ bienNhan: BienNhan | null }>('GET', '/bien-nhan')).bienNhan;
  }
  rutThe() { return this.goi<void>('POST', '/rut-the'); }
  theMoi() { return this.goi<void>('POST', '/the-moi'); }

  private async goi<T>(method: string, duong: string, body?: unknown): Promise<T> {
    try {
      return await firstValueFrom(this.http.request<T>(method, BRIDGE + duong, { body }));
    } catch (e) {
      if (e instanceof HttpErrorResponse) {
        if (e.status === 0) {
          throw new LoiBridge('Không kết nối được card-bridge (cổng 8090). Hãy chạy card-bridge\\chay.ps1');
        }
        const b = e.error as { loi?: string; sw?: string; conLai?: number } | null;
        throw new LoiBridge(b?.loi ?? `Lỗi HTTP ${e.status}`, b?.sw, b?.conLai, e.status);
      }
      throw e;
    }
  }
}
