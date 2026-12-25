import { Component, OnInit, inject, signal } from '@angular/core';
import {
  HoSoCuaToi, NapCuaToi, PhienCuaToi, ServerService, TEN_HANG, TheCuaToi, dinhDangTien,
} from '../server.service';

const TEN_PHIEN: Record<PhienCuaToi['trangThai'], string> = {
  TAO: 'Mới tạo', DANG_SAC: 'Đang sạc', CHO_BIEN_NHAN: 'Chờ đối soát', KET_THUC: 'Hoàn tất', HUY: 'Đã hủy',
};
const TEN_NAP: Record<NapCuaToi['trangThai'], string> = { TAO: 'Chờ nạp', DA_NAP: 'Đã nạp', HUY: 'Đã hủy' };

/**
 * Trang chu the (vai tro CHU_THE): ho so, the, lich su sac va nap, bao mat the.
 * Chi doc tu server; khong dung dau doc, khong co PIN. Server chi tra du lieu cua chinh tai khoan dang nhap.
 */
@Component({
  selector: 'app-cua-toi',
  templateUrl: './cua-toi.component.html',
  styleUrl: './cua-toi.component.css',
})
export class CuaToiComponent implements OnInit {
  private server = inject(ServerService);
  readonly tien = dinhDangTien;
  readonly tenHang = TEN_HANG;
  readonly tenPhien = TEN_PHIEN;
  readonly tenNap = TEN_NAP;

  hoSo = signal<HoSoCuaToi | null>(null);
  dsThe = signal<TheCuaToi[]>([]);
  dsPhien = signal<PhienCuaToi[]>([]);
  dsNap = signal<NapCuaToi[]>([]);
  /** The dang cho xac nhan bao mat (bam lan 2 moi gui). */
  choXacNhan = signal<string | null>(null);
  thongBao = signal<{ loai: 'ok' | 'loi'; noiDung: string } | null>(null);
  dangTai = signal(false);

  async ngOnInit() { await this.taiLai(); }

  async taiLai() {
    this.dangTai.set(true);
    try {
      const [the, phien, nap] = await Promise.all([
        this.server.cuaToiThe(), this.server.cuaToiPhien(), this.server.cuaToiNap(),
      ]);
      this.hoSo.set(the.hoSo);
      this.dsThe.set(the.the);
      this.dsPhien.set(phien);
      this.dsNap.set(nap);
    } catch (e) {
      this.baoLoi(e);
    } finally {
      this.dangTai.set(false);
    }
  }

  async baoMat(maThe: string) {
    if (this.choXacNhan() !== maThe) {
      this.choXacNhan.set(maThe);
      return;
    }
    this.choXacNhan.set(null);
    try {
      await this.server.baoMatThe(maThe);
      this.thongBao.set({
        loai: 'ok',
        noiDung: `Đã báo mất thẻ ${maThe}: thẻ không nạp tiền, không sạc được nữa. Mang giấy tờ ra quầy để mở lại.`,
      });
      await this.taiLai();
    } catch (e) {
      this.baoLoi(e);
    }
  }

  /** "2026-12-24T10:05:33.123" -> "24/12/2026 10:05". */
  ngay(s: string | null | undefined): string {
    if (!s) return '';
    const m = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})/.exec(s);
    return m ? `${m[3]}/${m[2]}/${m[1]} ${m[4]}:${m[5]}` : s;
  }

  kwh(wh: number): string {
    return (wh / 1000).toLocaleString('vi-VN', { maximumFractionDigits: 2 });
  }

  private baoLoi(e: unknown) {
    this.thongBao.set({ loai: 'loi', noiDung: e instanceof Error ? e.message : String(e) });
  }
}
