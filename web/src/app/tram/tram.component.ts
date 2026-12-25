import { Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { DauDocComponent } from '../dau-doc/dau-doc.component';
import { maTramMay } from '../may';
import { BienNhan, LoiBridge, PIN_MAC_DINH, TheService, TrangThaiThe } from '../the.service';
import {
  CANH_BAO_SO_DU, GIAM_THEO_HANG, KetQuaDoiSoat, LoiServer, ServerService, TEN_HANG, Tram, xacThucTheQuaServer,
  dinhDangTien, tinhTien, whToiDa,
} from '../server.service';

/** doi-pin: the moi (CHO_DOI_PIN) bat buoc doi PIN mac dinh ngay tai tram truoc khi dung. */
type Buoc = 'cam' | 'doi-pin' | 'pin' | 'san-sang' | 'dang-sac' | 'xong';

/** Phien dang chay ma web dang giu (mat khi tai lai trang / "mo phong mat ket noi"). */
interface PhienWeb {
  maPhien: string;
  giaKwh: number;
  phanTramGiam: number;
  wh: number;
}

/**
 * Trang tram sac (TK buoc 1 muc 9.2-9.4): cam the -> PIN -> bat dau -> dang sac -> ket thuc.
 * PIN chi gui xuong card-bridge. Tien do sac mo phong theo cong suat tram va toc do chon.
 */
@Component({
  selector: 'app-tram',
  imports: [FormsModule, RouterLink, DauDocComponent],
  templateUrl: './tram.component.html',
  styleUrl: './tram.component.css',
})
export class TramComponent implements OnInit, OnDestroy {
  private the = inject(TheService);
  private server = inject(ServerService);

  readonly maTram = maTramMay();
  readonly tenHang = TEN_HANG;
  readonly tien = dinhDangTien;
  readonly canhBao = CANH_BAO_SO_DU;

  buoc = signal<Buoc>('cam');
  dangChay = signal(false);
  thongBao = signal<{ loai: 'ok' | 'loi' | 'vang'; noiDung: string } | null>(null);
  /** Ma the da qua challenge-response voi server (null = chua xac thuc). */
  theThat = signal<string | null>(null);
  tram = signal<Tram | null>(null);
  trangThai = signal<TrangThaiThe | null>(null);
  /** Phien do tren the (co phien = 1 khi cam the). */
  phienDo = signal<string | null>(null);
  soDu = signal(0);
  hang = signal(0);
  anh = signal('');
  phien = signal<PhienWeb | null>(null);
  wh = signal(0);
  bienNhan = signal<BienNhan | null>(null);
  doiSoat = signal<KetQuaDoiSoat | null>(null);
  loiGuiServer = signal<string | null>(null);

  pin = '';
  /** Doi PIN: bat buoc lan dau (buoc doi-pin) hoac khach tu doi khi da nhap PIN (buoc san-sang). */
  pinCu = '';
  pinMoi = '';
  pinMoi2 = '';
  moDoiPin = signal(false);
  tocDo = 10;

  giaKwh = computed(() => this.phien()?.giaKwh ?? this.tram()?.giaKwh ?? 0);
  phanTramGiam = computed(() => this.phien()?.phanTramGiam ?? GIAM_THEO_HANG[this.hang()] ?? 0);
  soTien = computed(() => tinhTien(this.wh(), this.giaKwh(), this.phanTramGiam()));
  conLai = computed(() => this.soDu() - this.soTien());
  duTien = computed(() => this.soDu() >= (this.tram()?.soDuToiThieu ?? 50000));
  anhUrl = computed(() => (this.anh() ? 'data:image/jpeg;base64,' + this.anh() : ''));

  private dongHo: ReturnType<typeof setInterval> | null = null;
  private lanBaoCuoi = 0;
  private static readonly NHIP_MS = 500;
  private static readonly BAO_TIEN_DO_MS = 5000;

  async ngOnInit() {
    try {
      this.tram.set(await this.server.tram(this.maTram));
    } catch (e) {
      this.baoLoi(e);
    }
  }

  ngOnDestroy() { this.dungDongHo(); }

  // ---------- Buoc 1: cam the ----------

  /** Doc the: trang thai, phien tren the, gui bien nhan gan nhat len server. */
  camThe() {
    return this.chay(async () => {
      const t = await this.the.trangThai();
      this.trangThai.set(t);
      if (t.trangThai === 0) throw new LoiBridge('Thẻ trắng, chưa phát hành');
      // Hop 16/12: xac thuc THE truoc moi buoc khac (truoc ca PIN) — challenge do server sinh va kiem
      await this.xacThucThe(t.maThe ?? '');
      if (t.trangThai === 1) { // the moi: bat buoc doi PIN mac dinh truoc khi lam bat cu viec gi
        this.phienDo.set(null);
        this.buoc.set('doi-pin');
        return `Thẻ ${t.maThe} đang dùng PIN mặc định ${PIN_MAC_DINH}. Bắt buộc đổi PIN trước khi sạc.`;
      }
      if (t.trangThai !== 2 && t.trangThai !== 3)
        throw new LoiBridge('Thẻ không dùng được để sạc (' + t.tenTrangThai + ')');
      await this.dongBoBienNhan();
      const p = await this.the.phien();
      this.phienDo.set(p.coPhien ? p.maPhien : null);
      if (t.trangThai === 3 && !p.coPhien) throw new LoiBridge('Thẻ đang bị khóa, không thể sạc');
      this.buoc.set('pin');
      return p.coPhien ? 'Thẻ có phiên sạc chưa kết thúc. Nhập PIN để kết thúc phiên đó.' : `Thẻ ${t.maThe}. Mời nhập PIN.`;
    });
  }

  /** Challenge-response voi server; sai thi chan, khong cho nhap PIN. */
  private async xacThucThe(maThe: string) {
    let kq;
    try {
      kq = await xacThucTheQuaServer(this.server, maThe, r => this.the.kyThachThuc(r));
    } catch (e) {
      if (e instanceof LoiServer && e.http === 404) throw new LoiServer(`Thẻ ${maThe} chưa đăng ký với hệ thống`, 404);
      throw e;
    }
    if (!kq.thatThe) throw new LoiBridge(`Không xác thực được thẻ ❌ — ${kq.lyDo ?? 'chữ ký sai'}`);
    if (kq.trangThai === 'BAO_MAT') throw new LoiBridge(`Thẻ ${maThe} đã được chủ thẻ báo mất, không thể sạc`);
    if (kq.trangThai === 'KHOA') throw new LoiBridge(`Thẻ ${maThe} nằm trong danh sách đen, không thể sạc`);
    if (kq.trangThai === 'DA_CAP_LAI') throw new LoiBridge(`Thẻ ${maThe} đã được cấp lại thẻ mới, thẻ này không dùng được`);
    if (kq.trangThai === 'THU_HOI') throw new LoiBridge(`Thẻ ${maThe} đã bị thu hồi`);
    this.theThat.set(maThe);
  }

  // ---------- Buoc 2: PIN ----------

  nhapPin() {
    return this.chay(async () => {
      await this.the.xacThucPin(this.pin);
      return this.sauXacThucPin('');
    }, () => (this.pin = ''));
  }

  /** Lan dau dung the: nhap PIN mac dinh + PIN moi, the chuyen sang HOAT_DONG va giu trang thai da nhap PIN. */
  doiPinLanDau() {
    return this.chay(async () => {
      this.kiemPinMoi();
      await this.the.xacThucPin(this.pinCu);
      await this.the.doiPin(this.pinCu, this.pinMoi);
      this.trangThai.set(await this.the.trangThai());
      return this.sauXacThucPin('Đã đổi PIN. ');
    }, () => this.xoaODoiPin());
  }

  /** Khach tu doi PIN (da nhap PIN o buoc 2). */
  doiPin() {
    return this.chay(async () => {
      this.kiemPinMoi();
      await this.the.doiPin(this.pinCu, this.pinMoi);
      this.moDoiPin.set(false);
      return 'Đã đổi PIN. Lần sau dùng PIN mới.';
    }, () => this.xoaODoiPin());
  }

  private kiemPinMoi() {
    if (!/^\d{6}$/.test(this.pinMoi)) throw new LoiBridge('PIN mới phải gồm đúng 6 chữ số');
    if (this.pinMoi !== this.pinMoi2) throw new LoiBridge('Hai lần nhập PIN mới không khớp');
    if (this.pinMoi === PIN_MAC_DINH) throw new LoiBridge('PIN mới không được là PIN mặc định 111111');
  }

  private xoaODoiPin() { this.pinCu = this.pinMoi = this.pinMoi2 = ''; }

  /** Sau khi the da nhan PIN: doc vi, anh, phien; sang buoc san-sang. */
  private async sauXacThucPin(dau: string): Promise<string> {
    const v = await this.the.vi();
    this.soDu.set(v.soDu);
    this.hang.set(v.hang);
    this.anh.set(await this.the.docAnh().catch(() => ''));
    if (this.phienDo()) {
      this.buoc.set('san-sang');
      return dau + 'Đúng PIN. Thẻ có phiên dở: bấm "Kết thúc phiên dở".';
    }
    await this.donPhienServerKhongCoTrenThe();
    this.buoc.set('san-sang');
    if (!this.duTien())
      return dau + `Số dư ${dinhDangTien(v.soDu)} dưới ${dinhDangTien(this.tram()?.soDuToiThieu)}: vui lòng nạp tiền tại quầy.`;
    return dau + 'Đúng PIN. Sẵn sàng sạc.';
  }

  // ---------- Buoc 3: bat dau ----------

  batDau() {
    return this.chay(async () => {
      const maThe = this.trangThai()?.maThe;
      if (!maThe) throw new LoiBridge('Chưa đọc thẻ');
      if (!this.duTien())
        throw new LoiBridge(`Số dư dưới ${dinhDangTien(this.tram()?.soDuToiThieu)}, vui lòng nạp tiền tại quầy`);
      const p = await this.server.taoPhien(maThe, this.maTram);
      try {
        await this.the.batDauPhien(p.maPhien, this.maTram);
      } catch (e) {
        // The tu choi ro rang -> huy phien server. Khong ro ket qua -> doc lai the.
        const tren = e instanceof LoiBridge && e.sw ? null : await this.the.phien().catch(() => null);
        if (!(tren?.coPhien && tren.maPhien === p.maPhien)) {
          await this.server.huyPhien(p.maPhien).catch(() => undefined);
          throw e;
        }
      }
      await this.server.batDauPhien(p.maPhien);
      this.phien.set({ maPhien: p.maPhien, giaKwh: p.giaKwh, phanTramGiam: p.phanTramGiam, wh: 0 });
      this.wh.set(0);
      this.buoc.set('dang-sac');
      this.chayDongHo();
      return 'Đang sạc…';
    });
  }

  // ---------- Buoc 4: dang sac (mo phong) ----------

  private chayDongHo() {
    this.dungDongHo();
    this.lanBaoCuoi = Date.now();
    this.dongHo = setInterval(() => this.nhip(), TramComponent.NHIP_MS);
  }

  private dungDongHo() {
    if (this.dongHo) clearInterval(this.dongHo);
    this.dongHo = null;
  }

  /** Moi nhip: tang Wh theo cong suat; khong bao gio vuot so du (TK buoc 1 muc 9.3). */
  nhip(): Promise<void> | void {
    const p = this.phien();
    if (!p || this.buoc() !== 'dang-sac') return;
    const congSuat = this.tram()?.congSuatToiDaW ?? 60000;
    const them = (congSuat * TramComponent.NHIP_MS * this.tocDo) / 3_600_000;
    let moi = Math.floor(this.wh() + Math.max(1, them));
    const toiDa = whToiDa(this.soDu(), p.giaKwh, p.phanTramGiam);
    if (moi >= toiDa) {
      this.wh.set(toiDa);
      this.thongBao.set({ loai: 'vang', noiDung: 'Đã dừng vì hết số dư' });
      return this.ketThuc('Đã dừng vì hết số dư.');
    }
    this.wh.set(moi);
    if (this.conLai() < this.canhBao)
      this.thongBao.set({ loai: 'vang', noiDung: `Số dư sắp hết: còn ${dinhDangTien(this.conLai())}` });
    if (Date.now() - this.lanBaoCuoi >= TramComponent.BAO_TIEN_DO_MS) {
      this.lanBaoCuoi = Date.now();
      this.server.tienDo(p.maPhien, moi).catch(() => undefined); // mat mot lan bao khong sao
    }
  }

  // ---------- Buoc 5: ket thuc ----------

  dungSac() { return this.ketThuc(); }

  private ketThuc(loiNhan?: string) {
    this.dungDongHo();
    return this.chay(async () => {
      const p = this.phien();
      if (!p) throw new LoiBridge('Không có phiên đang chạy');
      await this.ketThucTrenThe(p.maPhien, this.wh(), true);
      this.phien.set(null);
      return (loiNhan ? loiNhan + ' ' : '') + 'Đã kết thúc phiên sạc.';
    });
  }

  /** Phien do (TK buoc 1 muc 9.4): Wh web con giu / whCuoi server / 0 neu server khong biet. */
  ketThucPhienDo() {
    return this.chay(async () => {
      const ma = this.phienDo();
      if (!ma) throw new LoiBridge('Không có phiên dở');
      let wh = 0;
      let serverBiet = true;
      if (this.phien()?.maPhien === ma) wh = this.wh();
      else {
        try {
          wh = (await this.server.phien(ma)).whCuoi;
        } catch (e) {
          if (e instanceof LoiServer && e.http === 404) serverBiet = false;
          else throw e;
        }
      }
      await this.ketThucTrenThe(ma, wh, serverBiet);
      this.phienDo.set(null);
      this.phien.set(null);
      return 'Đã kết thúc phiên dở.' + (serverBiet ? '' : ' Server không biết phiên này: 0 Wh, 0 đ.');
    });
  }

  /** Server tinh tien -> the tru va xuat bien nhan -> gui bien nhan len server. */
  private async ketThucTrenThe(maPhien: string, wh: number, serverBiet: boolean) {
    let soTien = 0;
    if (serverBiet) {
      try {
        soTien = await this.server.ketThucPhien(maPhien, wh);
      } catch (e) {
        if (!(e instanceof LoiServer && e.http === 409)) throw e; // phien HUY/KET_THUC tren server: tru 0
        wh = 0;
      }
    } else wh = 0;

    let bn: BienNhan | null;
    try {
      bn = await this.the.ketThucPhien(maPhien, soTien, wh);
    } catch (e) {
      if (e instanceof LoiBridge && e.sw === '6A88') {
        this.thongBao.set({ loai: 'vang', noiDung: e.message });
        bn = null;
      } else if (e instanceof LoiBridge && e.sw) {
        throw e;
      } else {
        // Mat phan hoi END: doc bien nhan gan nhat tren the
        const cuoi = await this.the.bienNhanCuoi();
        if (!(cuoi && cuoi.loai === 2 && cuoi.maThamChieu === maPhien)) throw e;
        bn = cuoi;
      }
    }
    this.wh.set(wh);
    this.bienNhan.set(bn);
    this.doiSoat.set(null);
    this.loiGuiServer.set(null);
    if (bn) {
      this.soDu.set(bn.soDuSau);
      try {
        this.doiSoat.set(await this.server.guiBienNhan(bn.hex));
      } catch (e) {
        this.loiGuiServer.set((e as Error).message);
      }
    }
    const v = await this.the.vi().catch(() => null);
    if (v) { this.soDu.set(v.soDu); this.hang.set(v.hang); }
    this.buoc.set('xong');
  }

  // ---------- Tien ich ----------

  /** Gui bien nhan gan nhat tren the len server (lan truoc co the chua gui duoc). */
  private async dongBoBienNhan() {
    const bn = await this.the.bienNhanCuoi();
    if (!bn) return;
    try {
      await this.server.guiBienNhan(bn.hex);
    } catch {
      /* server loi: lan sau gui lai */
    }
  }

  /** Server con phien TAO cua the ma the khong co phien -> huy (web bi tat giua chung). */
  private async donPhienServerKhongCoTrenThe() {
    const maThe = this.trangThai()?.maThe;
    if (!maThe) return;
    const ts = await this.server.the(maThe).catch(() => null);
    if (!ts?.phienDangMo) return;
    const p = await this.server.phien(ts.phienDangMo).catch(() => null);
    if (p?.trangThai === 'TAO') await this.server.huyPhien(ts.phienDangMo).catch(() => undefined);
  }

  /** Bo moi trang thai web dang giu, nhu vua tai lai trang (thu kich ban phien do). */
  moPhongMatKetNoi() {
    this.dungDongHo();
    this.phien.set(null);
    this.wh.set(0);
    this.phienDo.set(null);
    this.bienNhan.set(null);
    this.doiSoat.set(null);
    this.trangThai.set(null);
    this.anh.set('');
    this.buoc.set('cam');
    this.thongBao.set({ loai: 'vang', noiDung: 'Đã bỏ mọi trạng thái web đang giữ. Cắm lại thẻ để tiếp tục.' });
  }

  /**
   * Dau doc vua doi the / rut the ra giua chung: dung dong ho, ve buoc cam the.
   * Van giu phien web dang chay (Wh) de neu cam lai dung the thi "Ket thuc phien do" dung so Wh nay.
   */
  daDoiThe() {
    this.dungDongHo();
    this.buoc.set('cam');
    this.trangThai.set(null);
    this.theThat.set(null);
    this.phienDo.set(null);
    this.moDoiPin.set(false);
    this.anh.set('');
    this.thongBao.set({ loai: 'vang', noiDung: 'Thẻ trong đầu đọc đã đổi. Bấm "Đọc thẻ".' });
  }

  rutThe() {
    return this.chay(async () => {
      this.dungDongHo();
      await this.the.rutThe();
      this.buoc.set('cam');
      this.trangThai.set(null);
      this.anh.set('');
      return 'Đã rút thẻ.';
    });
  }

  phienMoi() {
    this.bienNhan.set(null);
    this.doiSoat.set(null);
    this.wh.set(0);
    this.buoc.set('san-sang');
    this.thongBao.set(null);
  }

  kwh(wh: number) { return (wh / 1000).toLocaleString('vi-VN', { minimumFractionDigits: 3, maximumFractionDigits: 3 }); }

  private async chay(viec: () => Promise<string>, xoaO?: () => void) {
    this.dangChay.set(true);
    try {
      const kq = await viec();
      if (this.thongBao()?.loai !== 'vang' || this.buoc() !== 'dang-sac') this.thongBao.set({ loai: 'ok', noiDung: kq });
    } catch (e) {
      this.baoLoi(e);
    } finally {
      xoaO?.();
      this.dangChay.set(false);
    }
  }

  private baoLoi(e: unknown) {
    this.thongBao.set({ loai: 'loi', noiDung: e instanceof Error ? e.message : String(e) });
  }
}
