import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HoSoThe, KetQuaPhatHanh, LoiBridge, TheService, TrangThaiThe } from '../the.service';

const TEN_TRANG_THAI: Record<string, string> = {
  CHUA_PHAT_HANH: 'Chưa phát hành (thẻ trắng)',
  CHO_DOI_PIN: 'Chờ khách đổi PIN tạm',
  HOAT_DONG: 'Đang hoạt động',
  KHOA: 'Bị khóa',
  KHOA_HAN: 'Khóa vĩnh viễn (sai PUK 10 lần)',
};

const HO_SO_TRONG: HoSoThe = { hoTen: '', soDienThoai: '', bienSo: '', loaiXe: '', congSac: '' };

/** Trang quay: phat hanh the, PIN, ho so. */
@Component({
  selector: 'app-quay',
  imports: [FormsModule],
  templateUrl: './quay.component.html',
  styleUrl: './quay.component.css',
})
export class QuayComponent implements OnInit {
  private the = inject(TheService);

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

  maThe = 'EV000001';
  pin = '';
  pinCu = '';
  pinMoi = '';
  pinMoi2 = '';
  puk = '';
  pinMoiPuk = '';
  hoSo: HoSoThe = { ...HO_SO_TRONG };

  async ngOnInit() {
    await this.lamMoi();
  }

  async lamMoi() {
    try {
      this.trangThai.set(await this.the.trangThai());
    } catch (e) {
      this.trangThai.set(null);
      this.baoLoi(e);
    }
  }

  phatHanh() {
    return this.chay(async () => {
      const kq = await this.the.phatHanh(this.maThe.trim().toUpperCase());
      this.phatHanhXong.set(kq);
      this.daXacThuc.set(false);
      return `Đã phát hành thẻ ${kq.maThe}. In PIN tạm và PUK cho khách.`;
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
      const lanDau = this.tt() === 1;
      await this.the.doiPin(this.pinCu, this.pinMoi);
      this.daXacThuc.set(true);
      return lanDau ? 'Đã đổi PIN. Thẻ chuyển sang Đang hoạt động.' : 'Đã đổi PIN.';
    }, () => (this.pinCu = this.pinMoi = this.pinMoi2 = ''));
  }

  moKhoa() {
    return this.chay(async () => {
      const choDoi = this.tt() === 1;
      await this.the.moKhoaPin(this.puk, this.pinMoiPuk);
      this.daXacThuc.set(true);
      return choDoi ? 'Đã đặt PIN mới. Khách vẫn phải đổi PIN tạm.' : 'Đã mở khóa và đặt PIN mới.';
    }, () => (this.puk = this.pinMoiPuk = ''));
  }

  ghiHoSo() {
    return this.chay(async () => {
      await this.the.ghiHoSo(this.hoSo);
      return 'Đã ghi hồ sơ lên thẻ.';
    });
  }

  docHoSo() {
    return this.chay(async () => {
      this.hoSo = await this.the.docHoSo();
      return 'Đã đọc hồ sơ từ thẻ.';
    });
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
      this.hoSo = { ...HO_SO_TRONG };
      return 'Đã đổi sang thẻ trắng mới.';
    });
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
