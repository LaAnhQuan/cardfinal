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
  /** Anh dai dien base64 ("" = khong co anh). */
  anh = signal('');
  anhUrl = computed(() => (this.anh() ? 'data:image/jpeg;base64,' + this.anh() : ''));
  soByteAnh = computed(() => {
    const a = this.anh();
    return a ? Math.floor((a.length * 3) / 4) - (a.endsWith('==') ? 2 : a.endsWith('=') ? 1 : 0) : 0;
  });
  readonly anhToiDa = ANH_TOI_DA;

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
      await this.the.ghiAnh(this.anh());
      return this.anh() ? 'Đã ghi hồ sơ và ảnh lên thẻ.' : 'Đã ghi hồ sơ lên thẻ (không có ảnh).';
    });
  }

  docHoSo() {
    return this.chay(async () => {
      this.hoSo = await this.the.docHoSo();
      this.anh.set(await this.the.docAnh());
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
