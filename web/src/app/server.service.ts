import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { HoSoThe } from './the.service';

/** Server nghiep vu (server\chay.ps1): Spring Boot + MySQL. */
export const SERVER = 'http://127.0.0.1:8080/api';

/** Moc canh bao so du con lai khi dang sac (web tu cau hinh). */
export const CANH_BAO_SO_DU = 20_000;

export interface TheServer {
  soDu: number;
  tongChi: number;
  hang: number;
  counterCuoi: number;
  phienDangMo: string | null;
  trangThai?: 'HOAT_DONG' | 'BAO_MAT' | 'KHOA' | 'DA_CAP_LAI' | 'THU_HOI';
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
  vaiTro: 'ADMIN' | 'NHAN_VIEN' | 'TRAM' | 'CHU_THE';
  hoatDong: boolean;
  chuTheId?: number | null;
}

// ---- Trang chu the (vai tro CHU_THE) ----
export interface HoSoCuaToi {
  hoTen: string;
  soDienThoai: string | null;
  bienSo: string | null;
  loaiXe: string | null;
  congSac: string | null;
}

export interface TheCuaToi {
  maThe: string;
  trangThai: 'HOAT_DONG' | 'BAO_MAT' | 'KHOA' | 'DA_CAP_LAI' | 'THU_HOI';
  soDu: number;
  tongChi: number;
  hang: number;
  phanTramGiam: number;
  taoLuc: string;
}

export interface PhienCuaToi {
  maPhien: string;
  maThe: string;
  maTram: number;
  tenTram: string | null;
  giaKwh: number;
  phanTramGiam: number;
  wh: number;
  soTien: number | null;
  trangThai: 'TAO' | 'DANG_SAC' | 'CHO_BIEN_NHAN' | 'KET_THUC' | 'HUY';
  taoLuc: string;
  ketThucLuc: string | null;
}

export interface NapCuaToi {
  maLenh: string;
  maThe: string;
  soTien: number;
  hinhThuc: 'TIEN_MAT' | 'QR';
  trangThai: 'TAO' | 'DA_NAP' | 'HUY';
  taoLuc: string;
}

export interface YeuCauCapLai {
  id: string;
  maTheCu: string;
  lyDo: string;
  trangThai: 'CHO_DUYET' | 'DA_DUYET' | 'TU_CHOI' | 'DA_XONG';
  nguoiTao: string;
  taoLuc: string;
  nguoiDuyet: string | null;
  ghiChuDuyet: string | null;
  soDuChuyen: number | null;
  maTheMoi: string | null;
  maLenhChuyen: string | null;
}

export const TEN_TRANG_THAI_CAP_LAI: Record<YeuCauCapLai['trangThai'], string> = {
  CHO_DUYET: 'Chờ admin duyệt', DA_DUYET: 'Đã duyệt, chờ cấp thẻ mới', TU_CHOI: 'Bị từ chối', DA_XONG: 'Đã cấp lại xong',
};

export interface Tinh {
  maTinh: string;
  ten: string;
}

export interface TramQuanTri {
  maTram: number;
  ten: string;
  loaiCong: string;
  congSuatToiDaW: number;
  hoatDong: boolean;
  giaKwh: number | null;
}

export interface MucGia {
  id: string;
  loaiCong: string;
  giaKwh: number;
  hieuLucTu: string;
  dangApDung: boolean;
}

export interface TheDen {
  maThe: string;
  hoTen: string;
  trangThai: 'BAO_MAT' | 'KHOA';
  lyDo: string;
  soDu: number;
}

export interface DongThongKe {
  soPhien: number;
  doanhThu: number;
  sanLuongWh: number;
}

export interface ThongKe extends DongThongKe {
  tu: string;
  den: string;
  soLanNap: number;
  tienNap: number;
  theMoi: number;
  theoNgay: (DongThongKe & { ngay: string })[];
  theoTram: (DongThongKe & { maTram: number; ten: string })[];
}

export interface DongNhatKy {
  id: string;
  luc: string;
  loai: string;
  maThe: string | null;
  nguoi: string;
  noiDung: string;
}

export interface KetQuaKiemNhatKy {
  hopLe: boolean;
  soDong: number;
  dongSai?: string;
  lyDo?: string;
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
/** Hop 16/12: challenge do server sinh (R 16 byte hex, dung mot lan, het han sau hanGiay). */
export interface ThachThuc {
  maThachThuc: string;
  thachThuc: string;
  hanGiay: number;
}

export interface KetQuaKiemThe {
  thatThe: boolean;
  maThe: string;
  trangThai?: string;
  lyDo?: string;
}

/**
 * Xac thuc THE bang challenge-response (hop 16/12):
 * 1. server sinh R  2. bridge chuyen R xuong the, the ky bang khoa rieng  3. server kiem bang khoa cong khai trong MySQL.
 * kyThachThuc = TheService.kyThachThuc (truyen vao de server.service khong phu thuoc bridge).
 */
export async function xacThucTheQuaServer(server: ServerService, maThe: string,
    kyThachThuc: (r: string) => Promise<{ maThe: string; chuKy: string }>): Promise<KetQuaKiemThe> {
  const tt = await server.taoThachThuc(maThe);
  const ky = await kyThachThuc(tt.thachThuc);
  if (ky.maThe !== maThe) return { thatThe: false, maThe, lyDo: 'Thẻ trên đầu đọc đã đổi' };
  return server.kiemChuKyThe(tt.maThachThuc, ky.chuKy);
}

/** Quen PIN: yeu cau khoi phuc (nhan vien tao, admin khac duyet, nhan vien thuc hien voi the). */
export interface YeuCauKhoiPhuc {
  id: string;
  maThe: string;
  lyDo: string;
  trangThai: 'CHO_DUYET' | 'DA_DUYET' | 'TU_CHOI' | 'DA_XONG';
  nguoiTao: string;
  taoLuc: string;
  nguoiDuyet: string | null;
  duyetLuc: string | null;
  ghiChuDuyet: string | null;
  nguoiThucHien: string | null;
  soLanThucHien: number;
  xongLuc: string | null;
}

export const TEN_TRANG_THAI_KHOI_PHUC: Record<string, string> = {
  CHO_DUYET: 'Chờ admin duyệt', DA_DUYET: 'Đã duyệt', TU_CHOI: 'Bị từ chối', DA_XONG: 'Đã khôi phục',
};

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
  taoThachThuc(maThe: string) { return this.goi<ThachThuc>('POST', '/xac-thuc-the/thach-thuc', { maThe }); }
  kiemChuKyThe(maThachThuc: string, chuKy: string) {
    return this.goi<KetQuaKiemThe>('POST', '/xac-thuc-the/kiem', { maThachThuc, chuKy });
  }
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
  /**
   * Tao tai khoan. matKhau la mat khau TAI KHOAN dang nhap (khong lien quan the).
   * Vai tro CHU_THE phai kem maThe (tai khoan gan voi chu the cua the do).
   */
  taoNguoiDung(tenDangNhap: string, hoTen: string, matKhau: string, vaiTro: string, maThe?: string) {
    return this.goi<{ id: number }>('POST', '/nguoi-dung', { tenDangNhap, hoTen, matKhau, vaiTro, maThe });
  }
  datHoatDong(id: number, hoatDong: boolean) {
    return this.goi<void>('POST', `/nguoi-dung/${id}/${hoatDong ? 'mo' : 'khoa'}`);
  }
  // ---- Ma the 12 chu so theo tinh (server cap) ----
  async dsTinh(): Promise<Tinh[]> { return (await this.goi<{ tinh: Tinh[] }>('GET', '/the/tinh')).tinh; }
  async capMaThe(maTinh: string): Promise<string> {
    return (await this.goi<{ maThe: string }>('POST', '/the/cap-ma', { maTinh })).maThe;
  }

  // ---- 7b: cap lai the (chuyen so du) va thu hoi ----
  taoCapLai(maTheCu: string, lyDo: string) { return this.goi<YeuCauCapLai>('POST', '/cap-lai', { maTheCu, lyDo }); }
  async dsCapLai(trangThai?: string): Promise<YeuCauCapLai[]> {
    const q = trangThai ? `?trangThai=${encodeURIComponent(trangThai)}` : '';
    return (await this.goi<{ yeuCau: YeuCauCapLai[] }>('GET', '/cap-lai' + q)).yeuCau;
  }
  /** Ho so chu the cua the cu (server luu), de ghi lai len the moi. */
  async hoSoCapLai(id: string): Promise<HoSoThe> {
    const h = await this.goi<Partial<Record<keyof HoSoThe, string | null>>>('GET', `/cap-lai/${id}/ho-so`);
    return { hoTen: h.hoTen ?? '', soDienThoai: h.soDienThoai ?? '', bienSo: h.bienSo ?? '', loaiXe: h.loaiXe ?? '',
      congSac: h.congSac ?? '' };
  }
  duyetCapLai(id: string, ghiChu: string) { return this.goi<YeuCauCapLai>('POST', `/cap-lai/${id}/duyet`, { ghiChu }); }
  tuChoiCapLai(id: string, ghiChu: string) { return this.goi<YeuCauCapLai>('POST', `/cap-lai/${id}/tu-choi`, { ghiChu }); }
  capLaiTheMoi(id: string, maThe: string, khoaCongKhai: string) {
    return this.goi<{ maThe: string; maLenh: string | null; soTien: number }>('POST', `/cap-lai/${id}/the-moi`,
      { maThe, khoaCongKhai });
  }
  hoanTatCapLai(id: string) { return this.goi<YeuCauCapLai>('POST', `/cap-lai/${id}/hoan-tat`); }
  /** Admin: server ky lenh xoa the "EVX1" | ma the | nonce. hoanTien: tra so du con lai bang tien mat. */
  thuHoiThe(maThe: string, nonce: string, hoanTien: boolean) {
    return this.goi<{ maThe: string; chuKy: string }>('POST', `/the/${maThe}/thu-hoi`, { nonce, hoanTien });
  }

  // ---- Khoi phuc the (quen ma): khoa server va yeu cau khoi phuc ----
  /** Modulus khoa cong khai server (hex 128 byte) de phat hanh the. */
  async khoaServer(): Promise<string> {
    return (await this.goi<{ modulus: string }>('GET', '/khoa-server')).modulus;
  }
  taoKhoiPhuc(maThe: string, lyDo: string) { return this.goi<YeuCauKhoiPhuc>('POST', '/khoi-phuc', { maThe, lyDo }); }
  async dsKhoiPhuc(trangThai?: string): Promise<YeuCauKhoiPhuc[]> {
    const q = trangThai ? `?trangThai=${trangThai}` : '';
    return (await this.goi<{ yeuCau: YeuCauKhoiPhuc[] }>('GET', '/khoi-phuc' + q)).yeuCau;
  }
  duyetKhoiPhuc(id: string, ghiChu: string) { return this.goi<YeuCauKhoiPhuc>('POST', `/khoi-phuc/${id}/duyet`, { ghiChu }); }
  tuChoiKhoiPhuc(id: string, ghiChu: string) {
    return this.goi<YeuCauKhoiPhuc>('POST', `/khoi-phuc/${id}/tu-choi`, { ghiChu });
  }
  thucHienKhoiPhuc(id: string, duLieuThe: string) {
    return this.goi<{ maThe: string; khoaMoi: string; chuKy: string }>('POST', `/khoi-phuc/${id}/thuc-hien`, { duLieuThe });
  }
  hoanTatKhoiPhuc(id: string) { return this.goi<YeuCauKhoiPhuc>('POST', `/khoi-phuc/${id}/hoan-tat`); }

  async danhSachThe(): Promise<TheTomTat[]> {
    return (await this.goi<{ the: TheTomTat[] }>('GET', '/the')).the;
  }
  async danhSachBienNhan(ketQua?: string): Promise<BienNhanServer[]> {
    const q = ketQua ? `?ketQua=${ketQua}` : '';
    return (await this.goi<{ bienNhan: BienNhanServer[] }>('GET', '/bien-nhan' + q)).bienNhan;
  }

  // ---- Quay: tai khoan chu the, mo lai the bao mat ----
  /** Tao tai khoan CHU_THE cho chu the cua the nay; mat khau do chu the tu go tai quay. */
  taoTaiKhoanChuThe(maThe: string, tenDangNhap: string, matKhau: string) {
    return this.goi<{ id: number }>('POST', `/the/${maThe}/tai-khoan`, { tenDangNhap, matKhau });
  }
  moKhoaThe(maThe: string) { return this.goi<void>('POST', `/the/${maThe}/mo-khoa`); }

  // ---- Admin: tram, bang gia, danh sach den, thong ke, nhat ky ----
  async dsTram(): Promise<TramQuanTri[]> { return (await this.goi<{ tram: TramQuanTri[] }>('GET', '/tram')).tram; }
  themTram(t: Omit<TramQuanTri, 'giaKwh'>) { return this.goi<{ maTram: number }>('POST', '/tram', t); }
  suaTram(t: Omit<TramQuanTri, 'giaKwh'>) { return this.goi<{ maTram: number }>('POST', `/tram/${t.maTram}`, t); }
  async dsGia(): Promise<MucGia[]> { return (await this.goi<{ gia: MucGia[] }>('GET', '/bang-gia')).gia; }
  themGia(loaiCong: string, giaKwh: number, hieuLucTu: string) {
    return this.goi<{ id: string }>('POST', '/bang-gia', { loaiCong, giaKwh, hieuLucTu });
  }
  async danhSachDen(): Promise<TheDen[]> { return (await this.goi<{ the: TheDen[] }>('GET', '/danh-sach-den')).the; }
  khoaThe(maThe: string, lyDo: string) { return this.goi<void>('POST', `/the/${maThe}/khoa`, { lyDo }); }
  thongKe(tu: string, den: string) {
    const q = new URLSearchParams();
    if (tu) q.set('tu', tu);
    if (den) q.set('den', den);
    return this.goi<ThongKe>('GET', '/thong-ke' + (q.toString() ? '?' + q : ''));
  }
  async nhatKy(maThe: string, loai: string): Promise<DongNhatKy[]> {
    const q = new URLSearchParams();
    if (maThe) q.set('maThe', maThe);
    if (loai) q.set('loai', loai);
    return (await this.goi<{ nhatKy: DongNhatKy[] }>('GET', '/nhat-ky' + (q.toString() ? '?' + q : ''))).nhatKy;
  }
  kiemNhatKy() { return this.goi<KetQuaKiemNhatKy>('GET', '/nhat-ky/kiem'); }

  // ---- Chu the (vai tro CHU_THE): server lay chu the tu token, khong gui ma chu the ----
  cuaToiThe() { return this.goi<{ hoSo: HoSoCuaToi; the: TheCuaToi[] }>('GET', '/cua-toi/the'); }
  async cuaToiPhien(): Promise<PhienCuaToi[]> {
    return (await this.goi<{ phien: PhienCuaToi[] }>('GET', '/cua-toi/phien')).phien;
  }
  async cuaToiNap(): Promise<NapCuaToi[]> {
    return (await this.goi<{ nap: NapCuaToi[] }>('GET', '/cua-toi/nap')).nap;
  }
  baoMatThe(maThe: string) { return this.goi<void>('POST', `/cua-toi/the/${maThe}/bao-mat`); }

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

/** Ma the 12 so de doc: "001 26 000001 1" (tinh | nam | so thu tu | so kiem tra). */
export function dinhDangMaThe(ma: string | null | undefined): string {
  if (!ma || ma.length !== 12) return ma ?? '';
  return `${ma.substring(0, 3)} ${ma.substring(3, 5)} ${ma.substring(5, 11)} ${ma.substring(11)}`;
}
export const GIAM_THEO_HANG = [0, 5, 10];

export function dinhDangTien(v: number | null | undefined): string {
  return (v ?? 0).toLocaleString('vi-VN') + ' đ';
}
