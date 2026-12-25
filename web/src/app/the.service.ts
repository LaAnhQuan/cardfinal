import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';

import { bridgeUrl, congBridge } from './may';

/** card-bridge mac dinh (cong 8090). Tab co the chon cong khac: xem may.ts. */
export const BRIDGE = 'http://127.0.0.1:8090/api';

/** The trong dau doc gia lap (jCardSim giu nhieu the). */
export interface TheGiaLap {
  so: number;
  maThe: string | null;
  dangCam: boolean;
  /** Cong dau doc dang giu the (null = dang rut ra, nam ngoai). */
  oDauDoc?: number | null;
}

export interface TrangThaiThe {
  trangThai: number;
  tenTrangThai: string;
  lanPin: number;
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

/** PIN mac dinh the tu dat khi phat hanh (hop 16/12). */
export const PIN_MAC_DINH = '111111';

export interface KetQuaPhatHanh {
  maThe: string;
  /** PIN mac dinh "111111" (the tu dat; khong co PUK). Khach bat buoc doi o lan dung dau. */
  pinMacDinh: string;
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

/** Goi card-bridge. PIN chi di: trinh duyet -> card-bridge -> the. */
@Injectable({ providedIn: 'root' })
export class TheService {
  private http = inject(HttpClient);

  trangThai() { return this.goi<TrangThaiThe>('GET', '/trang-thai'); }
  /** khoaServer: modulus khoa cong khai server (hex) — the ma ban du phong master key bang khoa nay. */
  phatHanh(maThe: string, khoaServer: string) {
    return this.goi<KetQuaPhatHanh>('POST', '/phat-hanh', { maThe, khoaServer });
  }
  /** Quen PIN: the tra nonce | ban du phong (hex 144 byte), khong can PIN. */
  layDuLieuKhoiPhuc() { return this.goi<{ maThe: string; duLieuThe: string }>('POST', '/khoi-phuc/du-lieu'); }
  /** Quen PIN: nap K do server ma lai + chu ky server. The dat PIN 111111, bat doi PIN. */
  napKhoaKhoiPhuc(khoaMoi: string, chuKy: string) { return this.goi<void>('POST', '/khoi-phuc/nap', { khoaMoi, chuKy }); }
  /** 7b thu hoi: the cap nonce dung mot lan. */
  layNonceThuHoi() { return this.goi<{ maThe: string; nonce: string }>('POST', '/thu-hoi/nonce'); }
  /** 7b thu hoi: gui chu ky server, the tu xoa sach ve the trang. */
  thuHoi(chuKy: string) { return this.goi<void>('POST', '/thu-hoi', { chuKy }); }
  xacThucPin(pin: string) { return this.goi<void>('POST', '/pin/xac-thuc', { pin }); }
  doiPin(pinCu: string, pinMoi: string) { return this.goi<void>('POST', '/pin/doi', { pinCu, pinMoi }); }
  async docHoSo(): Promise<HoSoThe> { return (await this.goi<{ hoSo: HoSoThe }>('GET', '/ho-so')).hoSo; }
  ghiHoSo(hoSo: HoSoThe) { return this.goi<void>('PUT', '/ho-so', hoSo); }
  /** Anh dai dien JPEG dang base64 ("" = chua co anh). */
  async docAnh(): Promise<string> { return (await this.goi<{ anh: string }>('GET', '/anh')).anh; }
  ghiAnh(anh: string) { return this.goi<void>('PUT', '/anh', { anh }); }
  /** Moc 2 (cu): bridge tu sinh R va tu kiem. Luong chinh nay la kyThachThuc (server sinh va kiem). */
  xacThucThe() { return this.goi<KetQuaXacThucThe>('POST', '/xac-thuc-the'); }
  /** Hop 16/12: the ky challenge R do server sinh. Khong can PIN. */
  kyThachThuc(thachThuc: string) { return this.goi<{ maThe: string; chuKy: string }>('POST', '/ky-thach-thuc', { thachThuc }); }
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
  // Dau doc gia lap giu nhieu the (chi jCardSim)
  theGia() { return this.goi<{ the: TheGiaLap[]; cheDo: string }>('GET', '/the-gia'); }
  camTheGia(so: number) { return this.goi<void>('POST', '/the-gia/cam', { so }); }
  rutTheRa() { return this.goi<void>('POST', '/the-gia/rut-ra'); }
  theMoi() { return this.goi<void>('POST', '/the-moi'); }

  private async goi<T>(method: string, duong: string, body?: unknown): Promise<T> {
    try {
      return await firstValueFrom(this.http.request<T>(method, bridgeUrl() + duong, { body }));
    } catch (e) {
      if (e instanceof HttpErrorResponse) {
        if (e.status === 0) {
          throw new LoiBridge(`Không kết nối được card-bridge (cổng ${congBridge()}). Hãy chạy backend\\chay.ps1 -Cong ${congBridge()}`);
        }
        const b = e.error as { loi?: string; sw?: string; conLai?: number } | null;
        throw new LoiBridge(b?.loi ?? `Lỗi HTTP ${e.status}`, b?.sw, b?.conLai, e.status);
      }
      throw e;
    }
  }
}
