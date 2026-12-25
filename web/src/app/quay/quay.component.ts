import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { DauDocComponent } from '../dau-doc/dau-doc.component';
import {
  BienNhan, HoSoThe, KetQuaPhatHanh, LoiBridge, PIN_MAC_DINH, TheService, TrangThaiThe, ViThe,
} from '../the.service';
import {
  KetQuaDoiSoat, LoiServer, ServerService, TEN_HANG, dinhDangTien, hexSangBase64, xacThucTheQuaServer,
  TEN_TRANG_THAI_KHOI_PHUC, Tinh, YeuCauKhoiPhuc, dinhDangMaThe, YeuCauCapLai, TEN_TRANG_THAI_CAP_LAI,
} from '../server.service';

const TEN_TRANG_THAI: Record<string, string> = {
  CHUA_PHAT_HANH: 'Chưa phát hành (thẻ trắng)',
  CHO_DOI_PIN: 'Chờ khách đổi PIN mặc định',
  HOAT_DONG: 'Đang hoạt động',
  KHOA: 'Bị khóa',
};

/** Anh dai dien tren the: JPEG 96x120, toi da 8192 byte (bo nho the nho). */
export const ANH_RONG = 96;
export const ANH_CAO = 120;
export const ANH_TOI_DA = 8192;

/** Cat giua theo ti le 4:5, thu nho con 96x120, nen JPEG giam dan chat luong den khi <= 8 KB. Tra ve base64. */
export async function nenAnh(tep: Blob): Promise<string> {
  let bmp: ImageBitmap;
  try {
    bmp = await createImageBitmap(tep);
  } catch {
    throw new LoiBridge('Tệp này không phải ảnh');
  }
  const c = document.createElement('canvas');
  c.width = ANH_RONG;
  c.height = ANH_CAO;
  const g = c.getContext('2d')!;
  let w = bmp.width;
  let h = bmp.height;
  if (w / h > ANH_RONG / ANH_CAO) w = (h * ANH_RONG) / ANH_CAO;
  else h = (w * ANH_CAO) / ANH_RONG;
  g.fillStyle = '#fff';
  g.fillRect(0, 0, ANH_RONG, ANH_CAO);
  g.drawImage(bmp, (bmp.width - w) / 2, (bmp.height - h) / 2, w, h, 0, 0, ANH_RONG, ANH_CAO);
  bmp.close();
  for (let q = 0.9; q > 0.15; q -= 0.1) {
    const b = await new Promise<Blob | null>((r) => c.toBlob(r, 'image/jpeg', q));
    if (b && b.size <= ANH_TOI_DA) {
      const byte = new Uint8Array(await b.arrayBuffer());
      let s = '';
      for (const x of byte) s += String.fromCharCode(x);
      return btoa(s);
    }
  }
  throw new LoiBridge('Không nén được ảnh xuống dưới 8 KB');
}

const HO_SO_TRONG: HoSoThe = { hoTen: '', soDienThoai: '', bienSo: '', loaiXe: '', congSac: '' };

/** Trang quay: phat hanh the, PIN, ho so. */
@Component({
  selector: 'app-quay',
  imports: [FormsModule, RouterLink, DauDocComponent],
  templateUrl: './quay.component.html',
  styleUrl: './quay.component.css',
})
export class QuayComponent implements OnInit {
  private the = inject(TheService);
  private server = inject(ServerService);

  readonly truongHoSo: { ten: keyof HoSoThe; nhan: string; toiDa: number; goiY: string }[] = [
    { ten: 'hoTen', nhan: 'Họ tên', toiDa: 64, goiY: 'Nguyễn Văn A' },
    { ten: 'soDienThoai', nhan: 'Số điện thoại', toiDa: 16, goiY: '0912345678' },
    { ten: 'bienSo', nhan: 'Biển số xe', toiDa: 16, goiY: '30A-123.45' },
    { ten: 'loaiXe', nhan: 'Loại xe', toiDa: 16, goiY: 'VinFast VF8' },
    { ten: 'congSac', nhan: 'Cổng sạc', toiDa: 16, goiY: 'CCS2' },
  ];

  trangThai = signal<TrangThaiThe | null>(null);
  thongBao = signal<{ loai: 'ok' | 'loi'; noiDung: string } | null>(null);
  dangChay = signal(false);
  daXacThuc = signal(false);
  phatHanhXong = signal<KetQuaPhatHanh | null>(null);

  tt = computed(() => this.trangThai()?.trangThai ?? -1);
  tenTrangThai = computed(() => {
    const t = this.trangThai();
    return t ? (TEN_TRANG_THAI[t.tenTrangThai] ?? t.tenTrangThai) : 'Không đọc được thẻ';
  });

  /** Tinh cua the moi: server cap ma 12 so (tinh | nam | so thu tu | Luhn) luc phat hanh. */
  maTinh = '001';
  dsTinh = signal<Tinh[]>([]);
  readonly maTheDep = dinhDangMaThe;
  pin = '';
  pinCu = '';
  pinMoi = '';
  pinMoi2 = '';
  hoSo: HoSoThe = { ...HO_SO_TRONG };
  /** Anh dai dien base64 ("" = khong co anh). */
  anh = signal('');
  anhUrl = computed(() => (this.anh() ? 'data:image/jpeg;base64,' + this.anh() : ''));
  soByteAnh = computed(() => {
    const a = this.anh();
    return a ? Math.floor((a.length * 3) / 4) - (a.endsWith('==') ? 2 : a.endsWith('=') ? 1 : 0) : 0;
  });
  readonly anhToiDa = ANH_TOI_DA;

  // ---- Moc 3 buoc 1: server va nap tien ----
  /** Ma the vua phat hanh ma chua dang ky len server (hien nut "Gui lai len server"). */
  choDangKy = signal<string | null>(null);
  vi = signal<ViThe | null>(null);
  soTienNap = 500000;
  hinhThuc: 'TIEN_MAT' | 'QR' = 'TIEN_MAT';
  daNhanTienQr = false;
  pinNap = '';
  ketQuaNap = signal<{ bienNhan: BienNhan; doiSoat: KetQuaDoiSoat | null; loiServer?: string } | null>(null);
  readonly tenHang = TEN_HANG;
  readonly tien = dinhDangTien;

  // ---- Tai khoan dang nhap cho chu the (vai tro CHU_THE) ----
  tkTen = '';
  /** Mat khau tai khoan do chu the tu go (khong phai PIN the). */
  tkMatKhau = '';

  // ---- 7b: cap lai the (mat/hong) kem chuyen so du; thu hoi the ----
  capLaiMaCu = '';
  capLaiLyDo = '';
  dsCapLai = signal<YeuCauCapLai[] | null>(null);
  /** Yeu cau dang lam: the trang tren dau doc dang duoc phat hanh thay the cho the cu. */
  capLai = signal<YeuCauCapLai | null>(null);
  hoanTienKhiThuHoi = false;
  readonly tenCapLai = TEN_TRANG_THAI_CAP_LAI;

  /** Nhan vien (da kiem giay to) tao yeu cau cap lai; admin khac duyet. */
  taoCapLai() {
    return this.chay(async () => {
      const ma = (this.capLaiMaCu || this.trangThai()?.maThe || '').trim();
      if (!ma) throw new LoiBridge('Nhập mã thẻ cũ cần cấp lại');
      if (!this.capLaiLyDo.trim()) throw new LoiBridge('Nhập lý do (mất thẻ, thẻ hỏng...)');
      await this.server.taoCapLai(ma, this.capLaiLyDo.trim());
      this.capLaiLyDo = '';
      this.dsCapLai.set(await this.server.dsCapLai());
      return `Đã tạo yêu cầu cấp lại thẻ ${ma}. Chờ admin duyệt.`;
    });
  }

  taiCapLai() {
    return this.chay(async () => {
      const ds = await this.server.dsCapLai();
      this.dsCapLai.set(ds);
      return `Có ${ds.length} yêu cầu cấp lại.`;
    });
  }

  /**
   * The trang tren dau doc: phat hanh lam the thay the cho yeu cau da duyet. Ma moi cung tinh voi the cu;
   * ho so lay tu server (anh chup lai). Sau do khach doi PIN, nhan vien bam "Ghi ho so" -> hoanTatCapLai.
   */
  phatHanhThayThe(y: YeuCauCapLai) {
    return this.chay(async () => {
      if (this.tt() !== 0) throw new LoiBridge('Cắm thẻ trắng để cấp thẻ thay thế');
      const khoaServer = await this.server.khoaServer();
      const maThe = await this.server.capMaThe(y.maTheCu.substring(0, 3));
      const kq = await this.the.phatHanh(maThe, khoaServer);
      this.hoSo = await this.server.hoSoCapLai(y.id);
      this.anh.set('');
      this.capLai.set(y);
      this.phatHanhXong.set(kq);
      this.daXacThuc.set(false);
      this.choDangKy.set(kq.maThe);
      return `Đã phát hành thẻ thay thế ${kq.maThe} cho thẻ cũ ${y.maTheCu} (PIN mặc định ${kq.pinMacDinh}). `
        + 'Khách đổi PIN, chụp ảnh mới, rồi bấm "Ghi hồ sơ" để chuyển số dư.';
    });
  }

  /**
   * Sau khi ghi ho so len the moi: dang ky the moi voi server theo yeu cau cap lai, nap so du chuyen bang lenh
   * CHUYEN_THE (the ky bien nhan, server doi soat), roi hoan tat. Lam lai duoc neu dut giua chung.
   */
  private async hoanTatCapLai(y: YeuCauCapLai, maThe: string): Promise<string> {
    const hienTai = (await this.server.dsCapLai('DA_DUYET')).find(x => x.id === y.id);
    if (!hienTai) throw new LoiServer(`Yêu cầu cấp lại #${y.id} không còn ở trạng thái đã duyệt`);
    let maLenh = hienTai.maLenhChuyen;
    let soTien = hienTai.soDuChuyen ?? 0;
    if (!hienTai.maTheMoi) {
      const kq = await this.server.capLaiTheMoi(y.id, maThe, hexSangBase64(await this.the.khoaCongKhai()));
      maLenh = kq.maLenh;
      soTien = kq.soTien;
    } else if (hienTai.maTheMoi !== maThe) {
      throw new LoiBridge(`Yêu cầu đã gắn với thẻ ${hienTai.maTheMoi}, không phải thẻ trên đầu đọc`);
    }
    if (maLenh) {
      const t = await this.the.trangThai();
      const bn = t.maLenhCuoi === maLenh ? await this.the.bienNhanCuoi() : await this.the.nap(soTien, maLenh);
      if (!bn) throw new LoiBridge('Không đọc được biên nhận chuyển số dư');
      await this.server.guiBienNhan(bn.hex);
    }
    await this.server.hoanTatCapLai(y.id);
    this.capLai.set(null);
    this.choDangKy.set(null);
    return `Cấp lại xong: thẻ ${maThe} nhận ${dinhDangTien(soTien)} từ thẻ ${y.maTheCu} (thẻ cũ ngừng dùng).`;
  }

  /**
   * Thu hoi (admin): dong bo bien nhan cuoi, the cap nonce, server kiem so du = 0 (hoac hoan tien) va ky
   * "EVX1" | ma the | nonce, the kiem roi tu xoa sach thanh the trang dung lai duoc.
   */
  thuHoiThe() {
    return this.chay(async () => {
      try {
        const cu = await this.the.bienNhanCuoi();
        if (cu) await this.server.guiBienNhan(cu.hex);
      } catch { /* the bi khoa / chua co bien nhan: server van kiem so du cua minh */ }
      const n = await this.the.layNonceThuHoi();
      const ky = await this.server.thuHoiThe(n.maThe, n.nonce, this.hoanTienKhiThuHoi);
      await this.the.thuHoi(ky.chuKy);
      this.hoanTienKhiThuHoi = false;
      this.daXacThuc.set(false);
      this.vi.set(null);
      await this.lamMoi();
      return `Đã thu hồi thẻ ${n.maThe}: thẻ đã xóa sạch, phát hành lại được với mã mới.`;
    });
  }

  // ---- Quen PIN: admin khoi phuc master key (giu nguyen du lieu tren the) ----
  lyDoKhoiPhuc = '';
  dsKhoiPhuc = signal<YeuCauKhoiPhuc[] | null>(null);
  readonly tenKhoiPhuc = TEN_TRANG_THAI_KHOI_PHUC;

  /** Tai cac yeu cau khoi phuc cua the dang cam. */
  taiKhoiPhuc() {
    return this.chay(async () => {
      const ds = await this.dsKhoiPhucCuaThe();
      return ds.length ? `Thẻ có ${ds.length} yêu cầu khôi phục.` : 'Thẻ chưa có yêu cầu khôi phục nào.';
    });
  }

  private async dsKhoiPhucCuaThe() {
    const maThe = this.trangThai()?.maThe;
    if (!maThe) throw new LoiBridge('Chưa đọc được mã thẻ');
    const ds = (await this.server.dsKhoiPhuc()).filter(y => y.maThe === maThe);
    this.dsKhoiPhuc.set(ds);
    return ds;
  }

  /** Buoc 1: nhan vien (da kiem giay to) tao yeu cau; cho admin KHAC duyet. */
  taoKhoiPhuc() {
    return this.chay(async () => {
      const maThe = this.trangThai()?.maThe;
      if (!maThe) throw new LoiBridge('Chưa đọc được mã thẻ');
      if (!this.lyDoKhoiPhuc.trim()) throw new LoiBridge('Nhập lý do (ví dụ: quên PIN, đã kiểm CCCD)');
      await this.server.taoKhoiPhuc(maThe, this.lyDoKhoiPhuc.trim());
      this.lyDoKhoiPhuc = '';
      await this.dsKhoiPhucCuaThe();
      return `Đã tạo yêu cầu khôi phục thẻ ${maThe}. Chờ admin duyệt.`;
    });
  }

  /**
   * Buoc 3 (sau khi admin duyet): the dua nonce | ban du phong -> server mo lay K, ma lai cho the, ky
   * -> the kiem chu ky, boc lai K bang PIN 111111. Server khong nhan PIN.
   */
  khoiPhucThe(y: YeuCauKhoiPhuc) {
    return this.chay(async () => {
      const d = await this.the.layDuLieuKhoiPhuc();
      if (d.maThe !== y.maThe) throw new LoiBridge(`Thẻ trên đầu đọc là ${d.maThe}, không phải ${y.maThe}`);
      const sv = await this.server.thucHienKhoiPhuc(y.id, d.duLieuThe);
      await this.the.napKhoaKhoiPhuc(sv.khoaMoi, sv.chuKy);
      await this.server.hoanTatKhoiPhuc(y.id);
      this.daXacThuc.set(false);
      await this.dsKhoiPhucCuaThe();
      return `Đã khôi phục thẻ ${y.maThe}: dữ liệu và số dư giữ nguyên, PIN về ${PIN_MAC_DINH}. Khách phải đổi PIN ngay.`;
    });
  }

  /** Ket qua challenge-response gan nhat cua the tren dau doc (null = chua kiem). */
  kqXacThucThe = signal<{ that: boolean; noiDung: string } | null>(null);

  async ngOnInit() {
    try {
      this.dsTinh.set(await this.server.dsTinh());
    } catch {
      this.dsTinh.set([]); // chua dang nhap / server tat: van doc the duoc
    }
    await this.lamMoi();
  }

  async lamMoi() {
    this.kqXacThucThe.set(null);
    try {
      const t = await this.the.trangThai();
      this.trangThai.set(t);
      // Hop 16/12: cam the da phat hanh (va da dang ky server) -> tu xac thuc the bang challenge-response
      if (t.trangThai > 0 && t.maThe && this.choDangKy() !== t.maThe) await this.kiemTheVoiServer(t.maThe);
    } catch (e) {
      this.trangThai.set(null);
      this.baoLoi(e);
    }
  }

  /**
   * Challenge-response: server sinh R, the ky, server kiem bang khoa cong khai trong MySQL.
   * Khong nem loi (quay van lam viec khac duoc), ket qua hien o khung the.
   */
  private async kiemTheVoiServer(maThe: string) {
    try {
      const kq = await xacThucTheQuaServer(this.server, maThe, r => this.the.kyThachThuc(r));
      this.kqXacThucThe.set(kq.thatThe
        ? { that: true, noiDung: `Thẻ thật ✅ (đã xác thực với server)${kq.trangThai === 'BAO_MAT' ? ' — thẻ đang báo mất' : kq.trangThai === 'KHOA' ? ' — thẻ trong DANH SÁCH ĐEN' : ''}` }
        : { that: false, noiDung: `Không xác thực được thẻ ❌ — ${kq.lyDo ?? 'chữ ký sai'}` });
    } catch (e) {
      const noiDung = e instanceof LoiServer && e.http === 404 ? `Thẻ ${maThe} chưa đăng ký với server`
        : `Chưa xác thực được thẻ: ${e instanceof Error ? e.message : e}`;
      this.kqXacThucThe.set({ that: false, noiDung });
    }
  }

  phatHanh() {
    return this.chay(async () => {
      // Khoa cong khai THAT cua server: the ma ban du phong master key bang khoa nay (de admin khoi phuc khi quen PIN)
      const khoaServer = await this.server.khoaServer();
      const maThe = await this.server.capMaThe(this.maTinh);   // server cap ma, khong trung
      const kq = await this.the.phatHanh(maThe, khoaServer);
      this.phatHanhXong.set(kq);
      this.daXacThuc.set(false);
      this.choDangKy.set(kq.maThe);
      return `Đã phát hành thẻ ${kq.maThe} với PIN mặc định ${kq.pinMacDinh}. Khách đổi PIN, rồi ghi hồ sơ (thẻ sẽ được gửi lên server).`;
    });
  }

  xacThuc() {
    return this.chay(async () => {
      await this.the.xacThucPin(this.pin);
      this.daXacThuc.set(true);
      return 'PIN đúng.';
    }, () => (this.pin = ''));
  }

  doiPin() {
    return this.chay(async () => {
      if (this.pinMoi !== this.pinMoi2) throw new LoiBridge('Hai lần nhập PIN mới không khớp');
      if (this.pinMoi === PIN_MAC_DINH) throw new LoiBridge('PIN mới không được là PIN mặc định 111111');
      const lanDau = this.tt() === 1;
      await this.the.doiPin(this.pinCu, this.pinMoi);
      this.daXacThuc.set(true);
      return lanDau ? 'Đã đổi PIN. Thẻ chuyển sang Đang hoạt động.' : 'Đã đổi PIN.';
    }, () => (this.pinCu = this.pinMoi = this.pinMoi2 = ''));
  }

  ghiHoSo() {
    return this.chay(async () => {
      await this.the.ghiHoSo(this.hoSo);
      await this.the.ghiAnh(this.anh());
      let kq = this.anh() ? 'Đã ghi hồ sơ và ảnh lên thẻ.' : 'Đã ghi hồ sơ lên thẻ (không có ảnh).';
      const y = this.capLai();
      const ma = this.choDangKy();
      if (y && ma) kq += ' ' + (await this.hoanTatCapLai(y, ma));
      else if (ma) kq += ' ' + (await this.dangKyLenServer());
      return kq;
    });
  }

  docHoSo() {
    return this.chay(async () => {
      this.hoSo = await this.the.docHoSo();
      this.anh.set(await this.the.docAnh());
      return 'Đã đọc hồ sơ từ thẻ.';
    });
  }

  /** Gui the vua phat hanh len server: ma the, khoa cong khai, ho so. Loi thi giu nut "Gui lai". */
  private async dangKyLenServer(): Promise<string> {
    const maThe = this.choDangKy() ?? this.trangThai()?.maThe;
    if (!maThe) throw new LoiBridge('Chưa có mã thẻ');
    const modulus = await this.the.khoaCongKhai();
    try {
      await this.server.dangKyThe(maThe, hexSangBase64(modulus), this.hoSo);
    } catch (e) {
      if (e instanceof LoiServer && e.http === 409) {
        this.choDangKy.set(null);
        return 'Server đã có thẻ này.';
      }
      throw new LoiServer(`Thẻ đã ghi xong nhưng chưa gửi được lên server: ${(e as Error).message}. Bấm "Gửi lại lên server".`);
    }
    this.choDangKy.set(null);
    return 'Server đã ghi nhận thẻ.';
  }

  /** Nut "Gui lai len server": khong ISSUE lai the. */
  guiLaiServer() {
    return this.chay(() => {
      const y = this.capLai();
      const ma = this.choDangKy();
      return y && ma ? this.hoanTatCapLai(y, ma) : this.dangKyLenServer();
    });
  }

  /** Doc so du tren the (can PIN). */
  docVi() {
    return this.chay(async () => {
      this.vi.set(await this.the.vi());
      return 'Đã đọc số dư trên thẻ.';
    });
  }

  /**
   * Nap tien (TK buoc 1 muc 9.1): gui bien nhan gan nhat len server -> tao lenh nap ->
   * VERIFY PIN -> TOPUP tren the -> gui bien nhan moi len server.
   */
  napTien() {
    return this.chay(async () => {
      const t = this.trangThai();
      if (!t?.maThe || t.trangThai !== 2) throw new LoiBridge('Thẻ phải ở trạng thái Đang hoạt động');
      if (!Number.isInteger(this.soTienNap) || this.soTienNap <= 0)
        throw new LoiBridge('Số tiền nạp phải là số nguyên dương');
      if (this.hinhThuc === 'QR' && !this.daNhanTienQr)
        throw new LoiBridge('Nhân viên cần xác nhận đã nhận tiền qua QR');
      this.ketQuaNap.set(null);

      // FR-021: dong bo bien nhan gan nhat truoc
      const cu = await this.the.bienNhanCuoi();
      if (cu) await this.server.guiBienNhan(cu.hex);

      const maLenh = await this.server.taoLenhNap(t.maThe, this.soTienNap, this.hinhThuc);
      let bn: BienNhan;
      try {
        await this.the.xacThucPin(this.pinNap);
        this.daXacThuc.set(true);
        bn = await this.the.nap(this.soTienNap, maLenh);
      } catch (e) {
        bn = await this.xuLyLoiNap(e, maLenh);
      }
      let doiSoat: KetQuaDoiSoat | null = null;
      let loiServer: string | undefined;
      try {
        doiSoat = await this.server.guiBienNhan(bn.hex);
      } catch (e) {
        loiServer = (e as Error).message;
      }
      this.ketQuaNap.set({ bienNhan: bn, doiSoat, loiServer });
      this.vi.set({ soDu: bn.soDuSau, tongChi: bn.tongChiSau, hang: this.vi()?.hang ?? 0 });
      this.daNhanTienQr = false;
      return `Đã nạp ${dinhDangTien(bn.soTien)}. Số dư mới: ${dinhDangTien(bn.soDuSau)}.`
        + (loiServer ? ' Chưa gửi được biên nhận lên server, lần sau cắm thẻ sẽ gửi lại.' : '');
    }, () => (this.pinNap = ''));
  }

  /**
   * TOPUP loi: the tu choi ro rang (co SW) -> huy lenh nap tren server.
   * Khong ro ket qua (mat ket noi) -> doc lai the: neu ma lenh gan nhat = lenh nay thi da cong, lay bien nhan.
   */
  private async xuLyLoiNap(e: unknown, maLenh: string): Promise<BienNhan> {
    if (e instanceof LoiBridge && e.sw && e.sw !== '6A88') {
      await this.server.huyLenhNap(maLenh).catch(() => undefined);
      throw e;
    }
    const st = await this.the.trangThai().catch(() => null);
    if (st?.maLenhCuoi === maLenh) {
      const bn = await this.the.bienNhanCuoi();
      if (bn && bn.loai === 1 && bn.maThamChieu === maLenh) return bn;
    }
    if (st) await this.server.huyLenhNap(maLenh).catch(() => undefined);
    throw e;
  }

  /** Tao tai khoan dang nhap web cho chu the cua the dang cam (ten mac dinh = SDT trong ho so). */
  taoTaiKhoanChuThe() {
    return this.chay(async () => {
      const maThe = this.trangThai()?.maThe;
      if (!maThe) throw new Error('Chưa đọc được mã thẻ');
      const ten = (this.tkTen || this.hoSo.soDienThoai || '').trim();
      if (!ten) throw new Error('Nhập tên đăng nhập (mặc định là số điện thoại trong hồ sơ)');
      if (this.tkMatKhau.length < 8) throw new Error('Mật khẩu tài khoản tối thiểu 8 ký tự');
      await this.server.taoTaiKhoanChuThe(maThe, ten, this.tkMatKhau);
      this.tkTen = '';
      return `Đã tạo tài khoản "${ten}" cho chủ thẻ ${maThe}. Chủ thẻ đăng nhập web để xem số dư, lịch sử.`;
    }, () => (this.tkMatKhau = ''));
  }

  /** Mo lai the chu the da bao mat (nhan vien da kiem giay to). */
  moKhoaThe() {
    return this.chay(async () => {
      const maThe = this.trangThai()?.maThe;
      if (!maThe) throw new Error('Chưa đọc được mã thẻ');
      await this.server.moKhoaThe(maThe);
      return `Đã mở lại thẻ ${maThe} trên server: nạp tiền và sạc bình thường.`;
    });
  }

  /** Hop 16/12: xac thuc lai the bang challenge-response voi server (nut "Xac thuc the"). */
  xacThucThe() {
    return this.chay(async () => {
      const maThe = this.trangThai()?.maThe;
      if (!maThe) throw new LoiBridge('Chưa đọc được mã thẻ');
      await this.kiemTheVoiServer(maThe);
      const kq = this.kqXacThucThe()!;
      if (!kq.that) throw new LoiBridge(kq.noiDung);
      return `${kq.noiDung} — mã thẻ ${maThe}`;
    });
  }

  /** Dau doc vua doi the (cam the khac / rut ra): quen PIN, bo du lieu cua the cu tren man hinh. */
  async daDoiThe() {
    this.daXacThuc.set(false);
    this.phatHanhXong.set(null);
    this.vi.set(null);
    this.ketQuaNap.set(null);
    this.dsKhoiPhuc.set(null);
    this.hoSo = { ...HO_SO_TRONG };
    this.anh.set('');
    this.thongBao.set(null);
    await this.lamMoi();
  }

  rutThe() {
    return this.chay(async () => {
      await this.the.rutThe();
      this.daXacThuc.set(false);
      return 'Đã rút thẻ ra và cắm lại: phải nhập lại PIN.';
    });
  }

  theMoi() {
    return this.chay(async () => {
      await this.the.theMoi();
      this.daXacThuc.set(false);
      this.phatHanhXong.set(null);
      this.choDangKy.set(null);
      this.capLai.set(null);
      this.vi.set(null);
      this.ketQuaNap.set(null);
      this.hoSo = { ...HO_SO_TRONG };
      this.anh.set('');
      return 'Đã đổi sang thẻ trắng mới.';
    });
  }

  /** Chon anh tu may: nen ngay, chua ghi xuong the (bam "Ghi len the"). */
  async chonAnh(e: Event) {
    const o = e.target as HTMLInputElement;
    const tep = o.files?.[0];
    o.value = '';
    if (!tep) return;
    try {
      this.anh.set(await nenAnh(tep));
      this.thongBao.set({ loai: 'ok', noiDung: `Đã nén ảnh còn ${this.soByteAnh()} byte. Bấm "Ghi lên thẻ" để lưu.` });
    } catch (x) {
      this.baoLoi(x);
    }
  }

  soByte(s: string | null | undefined): number {
    return new TextEncoder().encode(s ?? '').length;
  }

  /** Chay mot thao tac: bao ket qua, luon xoa o PIN (neu co) va doc lai trang thai the. */
  private async chay(viec: () => Promise<string>, xoaO?: () => void) {
    this.dangChay.set(true);
    this.thongBao.set(null);
    try {
      this.thongBao.set({ loai: 'ok', noiDung: await viec() });
    } catch (e) {
      this.baoLoi(e);
    } finally {
      xoaO?.();
      const tb = this.thongBao();
      await this.lamMoi();
      if (tb && this.trangThai()) this.thongBao.set(tb);
      this.dangChay.set(false);
    }
  }

  private baoLoi(e: unknown) {
    if (e instanceof LoiBridge && (e.sw === '6982' || e.sw?.startsWith('63'))) this.daXacThuc.set(false);
    this.thongBao.set({ loai: 'loi', noiDung: e instanceof Error ? e.message : String(e) });
  }
}
