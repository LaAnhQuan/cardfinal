import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  BienNhanServer, DongNhatKy, KetQuaKiemNhatKy, MucGia, NguoiDung, ServerService, TEN_HANG, TEN_TRANG_THAI_KHOI_PHUC,
  TheDen, TheTomTat, ThongKe, TramQuanTri, YeuCauKhoiPhuc, dinhDangTien, YeuCauCapLai, TEN_TRANG_THAI_CAP_LAI,
} from '../server.service';

type Tab = 'nguoi-dung' | 'the' | 'bien-nhan' | 'khoi-phuc' | 'cap-lai' | 'tram' | 'danh-sach-den' | 'thong-ke' | 'nhat-ky';

export const LOAI_NHAT_KY = ['PHAT_HANH', 'TAO_LENH_NAP', 'HUY_LENH_NAP', 'NAP', 'SAC', 'NANG_HANG', 'KHOA_THE', 'MO_THE',
  'KHOI_PHUC', 'CAP_LAI', 'THU_HOI', 'HOAN_TIEN', 'TAI_KHOAN', 'TRAM', 'BANG_GIA', 'CANH_BAO'];

/** Trang admin (chi vai tro ADMIN): nguoi dung, the, bien nhan, tram + gia, danh sach den, thong ke, nhat ky. */
@Component({
  selector: 'app-admin',
  imports: [FormsModule],
  templateUrl: './admin.component.html',
  styleUrl: './admin.component.css',
})
export class AdminComponent implements OnInit {
  private server = inject(ServerService);
  readonly tien = dinhDangTien;
  readonly tenHang = TEN_HANG;

  tab = signal<Tab>('nguoi-dung');
  thongBao = signal<{ loai: 'ok' | 'loi'; noiDung: string } | null>(null);
  nguoiDung = signal<NguoiDung[]>([]);
  dsThe = signal<TheTomTat[]>([]);
  dsBienNhan = signal<BienNhanServer[]>([]);
  chiCanXem = true;
  // Quen PIN: yeu cau khoi phuc cho admin duyet (admin duyet phai khac nguoi tao)
  dsKhoiPhuc = signal<YeuCauKhoiPhuc[]>([]);
  chiChoDuyet = true;
  ghiChuDuyet = '';
  readonly tenKhoiPhuc = TEN_TRANG_THAI_KHOI_PHUC;

  moi = { tenDangNhap: '', hoTen: '', matKhau: '', vaiTro: 'NHAN_VIEN', maThe: '' };

  // 7b cap lai
  dsCapLai = signal<YeuCauCapLai[]>([]);
  chiCapLaiChoDuyet = true;
  readonly tenCapLai = TEN_TRANG_THAI_CAP_LAI;
  // 8b tram + bang gia
  dsTram = signal<TramQuanTri[]>([]);
  dsGia = signal<MucGia[]>([]);
  tramMoi = { maTram: 0, ten: '', loaiCong: 'CCS2', congSuatToiDaW: 22000, hoatDong: true };
  dangSuaTram = false;
  giaMoi = { loaiCong: 'CCS2', giaKwh: 3858, hieuLucTu: '' };
  // 8c danh sach den
  dsDen = signal<TheDen[]>([]);
  khoaMoi = { maThe: '', lyDo: '' };
  // 8e thong ke
  thongKe = signal<ThongKe | null>(null);
  tkTu = '';
  tkDen = '';
  // 9 nhat ky
  dsNhatKy = signal<DongNhatKy[]>([]);
  kiemNk = signal<KetQuaKiemNhatKy | null>(null);
  locNk = { maThe: '', loai: '' };
  readonly loaiNhatKy = LOAI_NHAT_KY;

  async ngOnInit() { await this.taiLai(); }

  async chonTab(t: Tab) {
    this.tab.set(t);
    await this.taiLai();
  }

  async taiLai() {
    try {
      if (this.tab() === 'nguoi-dung') this.nguoiDung.set(await this.server.danhSachNguoiDung());
      if (this.tab() === 'the') this.dsThe.set(await this.server.danhSachThe());
      if (this.tab() === 'bien-nhan')
        this.dsBienNhan.set(await this.server.danhSachBienNhan(this.chiCanXem ? 'CAN_XEM' : undefined));
      if (this.tab() === 'khoi-phuc')
        this.dsKhoiPhuc.set(await this.server.dsKhoiPhuc(this.chiChoDuyet ? 'CHO_DUYET' : undefined));
      if (this.tab() === 'cap-lai')
        this.dsCapLai.set(await this.server.dsCapLai(this.chiCapLaiChoDuyet ? 'CHO_DUYET' : undefined));
      if (this.tab() === 'tram') {
        this.dsTram.set(await this.server.dsTram());
        this.dsGia.set(await this.server.dsGia());
      }
      if (this.tab() === 'danh-sach-den') this.dsDen.set(await this.server.danhSachDen());
      if (this.tab() === 'thong-ke') this.thongKe.set(await this.server.thongKe(this.tkTu, this.tkDen));
      if (this.tab() === 'nhat-ky') {
        this.dsNhatKy.set(await this.server.nhatKy(this.locNk.maThe.trim().toUpperCase(), this.locNk.loai));
        this.kiemNk.set(null);
      }
    } catch (e) {
      this.baoLoi(e);
    }
  }

  async taoNguoiDung() {
    try {
      const m = this.moi;
      if (m.matKhau.length < 8) throw new Error('Mật khẩu tài khoản tối thiểu 8 ký tự');
      const maThe = m.vaiTro === 'CHU_THE' ? m.maThe.trim().toUpperCase() : undefined;
      await this.server.taoNguoiDung(m.tenDangNhap.trim(), m.hoTen.trim(), m.matKhau, m.vaiTro, maThe);
      this.thongBao.set({ loai: 'ok', noiDung: `Đã tạo tài khoản ${m.tenDangNhap} (${m.vaiTro}).` });
      this.moi = { tenDangNhap: '', hoTen: '', matKhau: '', vaiTro: 'NHAN_VIEN', maThe: '' };
      await this.taiLai();
    } catch (e) {
      this.baoLoi(e);
    } finally {
      this.moi.matKhau = '';
    }
  }

  async doiHoatDong(n: NguoiDung) {
    try {
      await this.server.datHoatDong(n.id, !n.hoatDong);
      this.thongBao.set({ loai: 'ok', noiDung: `${n.hoatDong ? 'Đã khóa' : 'Đã mở'} tài khoản ${n.tenDangNhap}.` });
      await this.taiLai();
    } catch (e) {
      this.baoLoi(e);
    }
  }

  /** Mo lai the chu the da bao mat. */
  async moKhoaThe(maThe: string) {
    try {
      await this.server.moKhoaThe(maThe);
      this.thongBao.set({ loai: 'ok', noiDung: `Đã mở lại thẻ ${maThe}.` });
      await this.taiLai();
    } catch (e) {
      this.baoLoi(e);
    }
  }

  /** Duyet / tu choi yeu cau khoi phuc PIN. */
  async duyetKhoiPhuc(y: YeuCauKhoiPhuc, dongY: boolean) {
    try {
      if (dongY) await this.server.duyetKhoiPhuc(y.id, this.ghiChuDuyet.trim());
      else await this.server.tuChoiKhoiPhuc(y.id, this.ghiChuDuyet.trim());
      this.thongBao.set({ loai: 'ok', noiDung: `${dongY ? 'Đã duyệt' : 'Đã từ chối'} yêu cầu khôi phục thẻ ${y.maThe}.` });
      this.ghiChuDuyet = '';
      await this.taiLai();
    } catch (e) {
      this.baoLoi(e);
    }
  }

  /** Duyet / tu choi cap lai: dong y thi the cu ngung dung va chot so du chuyen. */
  async duyetCapLai(y: YeuCauCapLai, dongY: boolean) {
    try {
      if (dongY) await this.server.duyetCapLai(y.id, this.ghiChuDuyet.trim());
      else await this.server.tuChoiCapLai(y.id, this.ghiChuDuyet.trim());
      this.thongBao.set({ loai: 'ok', noiDung: `${dongY ? 'Đã duyệt' : 'Đã từ chối'} cấp lại thẻ ${y.maTheCu}.` });
      this.ghiChuDuyet = '';
      await this.taiLai();
    } catch (e) {
      this.baoLoi(e);
    }
  }

  // ---------- Tram + bang gia ----------

  chonSuaTram(t: TramQuanTri) {
    this.tramMoi = { maTram: t.maTram, ten: t.ten, loaiCong: t.loaiCong, congSuatToiDaW: t.congSuatToiDaW,
      hoatDong: t.hoatDong };
    this.dangSuaTram = true;
  }

  huySuaTram() {
    this.tramMoi = { maTram: 0, ten: '', loaiCong: 'CCS2', congSuatToiDaW: 22000, hoatDong: true };
    this.dangSuaTram = false;
  }

  async luuTram() {
    try {
      const t = { ...this.tramMoi, ten: this.tramMoi.ten.trim(), loaiCong: this.tramMoi.loaiCong.trim().toUpperCase() };
      if (this.dangSuaTram) await this.server.suaTram(t);
      else await this.server.themTram(t);
      this.thongBao.set({ loai: 'ok', noiDung: `Đã ${this.dangSuaTram ? 'sửa' : 'thêm'} trạm ${t.maTram}.` });
      this.huySuaTram();
      await this.taiLai();
    } catch (e) {
      this.baoLoi(e);
    }
  }

  async doiHoatDongTram(t: TramQuanTri) {
    try {
      await this.server.suaTram({ maTram: t.maTram, ten: t.ten, loaiCong: t.loaiCong, congSuatToiDaW: t.congSuatToiDaW,
        hoatDong: !t.hoatDong });
      this.thongBao.set({ loai: 'ok', noiDung: `Trạm ${t.maTram} ${t.hoatDong ? 'tạm ngừng' : 'hoạt động lại'}.` });
      await this.taiLai();
    } catch (e) {
      this.baoLoi(e);
    }
  }

  async themGia() {
    try {
      const g = this.giaMoi;
      await this.server.themGia(g.loaiCong.trim().toUpperCase(), Number(g.giaKwh), g.hieuLucTu);
      this.thongBao.set({ loai: 'ok', noiDung: `Đã thêm giá ${g.loaiCong.toUpperCase()} ${this.tien(g.giaKwh)}/kWh `
        + (g.hieuLucTu ? `từ ${g.hieuLucTu.replace('T', ' ')}` : 'áp dụng ngay') + '. Phiên đang sạc giữ giá cũ.' });
      this.giaMoi.hieuLucTu = '';
      await this.taiLai();
    } catch (e) {
      this.baoLoi(e);
    }
  }

  // ---------- Danh sach den ----------

  async khoaThe() {
    try {
      const maThe = this.khoaMoi.maThe.trim().toUpperCase();
      if (!this.khoaMoi.lyDo.trim()) throw new Error('Phải ghi lý do khóa thẻ');
      await this.server.khoaThe(maThe, this.khoaMoi.lyDo.trim());
      this.thongBao.set({ loai: 'ok', noiDung: `Đã đưa thẻ ${maThe} vào danh sách đen.` });
      this.khoaMoi = { maThe: '', lyDo: '' };
      await this.taiLai();
    } catch (e) {
      this.baoLoi(e);
    }
  }

  // ---------- Nhat ky ----------

  async kiemNhatKy() {
    try {
      this.kiemNk.set(await this.server.kiemNhatKy());
    } catch (e) {
      this.baoLoi(e);
    }
  }

  kWh(wh: number): string {
    return (wh / 1000).toLocaleString('vi-VN', { maximumFractionDigits: 3 }) + ' kWh';
  }

  /** Do rong cot bieu do theo doanh thu lon nhat (0..100%). */
  doRong(v: number, ds: { doanhThu: number }[]): number {
    const max = Math.max(1, ...ds.map(x => x.doanhThu));
    return Math.round((v / max) * 100);
  }

  private baoLoi(e: unknown) {
    this.thongBao.set({ loai: 'loi', noiDung: e instanceof Error ? e.message : String(e) });
  }
}
