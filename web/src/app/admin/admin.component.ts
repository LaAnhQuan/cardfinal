import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  BienNhanServer, NguoiDung, ServerService, TEN_HANG, TheTomTat, dinhDangTien,
} from '../server.service';

type Tab = 'nguoi-dung' | 'the' | 'bien-nhan';

/** Trang admin (chi vai tro ADMIN): nguoi dung, the, bien nhan can xem. */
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

  moi = { tenDangNhap: '', hoTen: '', matKhau: '', vaiTro: 'NHAN_VIEN' };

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
    } catch (e) {
      this.baoLoi(e);
    }
  }

  async taoNguoiDung() {
    try {
      const m = this.moi;
      if (m.matKhau.length < 8) throw new Error('Mật khẩu tài khoản tối thiểu 8 ký tự');
      await this.server.taoNguoiDung(m.tenDangNhap.trim(), m.hoTen.trim(), m.matKhau, m.vaiTro);
      this.thongBao.set({ loai: 'ok', noiDung: `Đã tạo tài khoản ${m.tenDangNhap} (${m.vaiTro}).` });
      this.moi = { tenDangNhap: '', hoTen: '', matKhau: '', vaiTro: 'NHAN_VIEN' };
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

  private baoLoi(e: unknown) {
    this.thongBao.set({ loai: 'loi', noiDung: e instanceof Error ? e.message : String(e) });
  }
}
