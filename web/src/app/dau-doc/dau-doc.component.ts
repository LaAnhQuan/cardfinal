import { Component, OnInit, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TheGiaLap, TheService } from '../the.service';
import { congBridge, datMay, maTramMay } from '../may';

/**
 * Khoi "Dau doc" dung chung cho /quay va /tram:
 * - Tab nay noi dau doc (card-bridge) cong nao, la tram so may; doi duoc ngay tren trang.
 * - Che do jCardSim: dau doc giu nhieu the; rut ra / cam the khac ma du lieu the van con.
 */
@Component({
  selector: 'app-dau-doc',
  imports: [FormsModule],
  templateUrl: './dau-doc.component.html',
  styleUrl: './dau-doc.component.css',
})
export class DauDocComponent implements OnInit {
  private the = inject(TheService);

  /** Co hien o chon ma tram khong (chi trang tram). */
  coTram = input(false);
  /** Bao trang cha: the trong dau doc vua doi (doc lai trang thai). */
  doiThe = output<void>();

  cong = congBridge();
  tram = maTramMay();
  dsThe = signal<TheGiaLap[] | null>(null);
  loi = signal<string | null>(null);
  dangChay = signal(false);

  async ngOnInit() { await this.taiLai(); }

  async taiLai() {
    try {
      this.dsThe.set((await this.the.theGia()).the);
      this.loi.set(null);
    } catch (e) {
      this.dsThe.set(null); // pcsc hoac bridge chua chay: an danh sach
      this.loi.set((e as Error).message);
    }
  }

  /** Doi cong bridge / ma tram cho tab nay: tai lai trang de bo moi trang thai cu. */
  doiMay() {
    datMay(Number(this.cong), this.coTram() ? Number(this.tram) : undefined);
    const q = new URLSearchParams({ bridge: String(congBridge()) });
    if (this.coTram()) q.set('tram', String(maTramMay()));
    window.location.search = q.toString();
  }

  cam(so: number) { return this.lam(() => this.the.camTheGia(so)); }
  rutRa() { return this.lam(() => this.the.rutTheRa()); }
  theMoi() { return this.lam(() => this.the.theMoi()); }

  private async lam(viec: () => Promise<void>) {
    this.dangChay.set(true);
    try {
      await viec();
      await this.taiLai();
      this.doiThe.emit();
    } catch (e) {
      this.loi.set((e as Error).message);
    } finally {
      this.dangChay.set(false);
    }
  }
}
