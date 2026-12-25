import { TestBed } from '@angular/core/testing';
import { CuaToiComponent } from './cua-toi.component';
import { LoiServer, ServerService } from '../server.service';

function server() {
  return jasmine.createSpyObj<ServerService>('ServerService', {
    cuaToiThe: Promise.resolve({
      hoSo: { hoTen: 'Nguyễn Văn An', soDienThoai: '0912345678', bienSo: '30A-12345', loaiXe: 'VF8', congSac: 'CCS2' },
      the: [{ maThe: '001260001233', trangThai: 'HOAT_DONG' as const, soDu: 486497, tongChi: 13503, hang: 0,
        phanTramGiam: 0, taoLuc: '2026-12-20T09:15:00.000' }],
    }),
    cuaToiPhien: Promise.resolve([{ maPhien: '77', maThe: '001260001233', maTram: 1, tenTram: 'Trạm sạc mẫu số 1',
      giaKwh: 3858, phanTramGiam: 0, wh: 3500, soTien: 13503, trangThai: 'KET_THUC' as const,
      taoLuc: '2026-12-21T10:05:00.000', ketThucLuc: '2026-12-21T10:40:00.000' }]),
    cuaToiNap: Promise.resolve([{ maLenh: '5', maThe: '001260001233', soTien: 500000, hinhThuc: 'TIEN_MAT' as const,
      trangThai: 'DA_NAP' as const, taoLuc: '2026-12-20T09:20:00.000' }]),
    baoMatThe: Promise.resolve(),
  });
}

async function tao(s: jasmine.SpyObj<ServerService>) {
  await TestBed.configureTestingModule({
    imports: [CuaToiComponent], providers: [{ provide: ServerService, useValue: s }],
  }).compileComponents();
  const f = TestBed.createComponent(CuaToiComponent);
  f.detectChanges();
  await f.whenStable();
  f.detectChanges();
  return f;
}

describe('CuaToiComponent', () => {
  it('hien ho so, the, lich su sac va nap cua chu the', async () => {
    const f = await tao(server());
    const chu = f.nativeElement.textContent as string;
    expect(chu).toContain('Xin chào, Nguyễn Văn An');
    expect(chu).toContain('001260001233');
    expect(chu).toContain('486.497');
    expect(chu).toContain('Trạm sạc mẫu số 1');
    expect(chu).toContain('3,5 kWh');
    expect(chu).toContain('Hoàn tất');
    expect(chu).toContain('Đã nạp');
    expect(chu).toContain('21/12/2026 10:05');
  });

  it('bao mat phai bam hai lan moi gui len server', async () => {
    const s = server();
    const f = await tao(s);
    await f.componentInstance.baoMat('001260001233');
    expect(s.baoMatThe).not.toHaveBeenCalled();
    f.detectChanges();
    expect(f.nativeElement.textContent).toContain('Bấm lần nữa để xác nhận');
    await f.componentInstance.baoMat('001260001233');
    expect(s.baoMatThe).toHaveBeenCalledWith('001260001233');
    expect(f.componentInstance.thongBao()?.noiDung).toContain('Đã báo mất thẻ 001260001233');
  });

  it('loi server thi hien thong bao', async () => {
    const s = server();
    s.cuaToiThe.and.returnValue(Promise.reject(new LoiServer('Tài khoản chưa gắn với chủ thẻ nào', 403)));
    const f = await tao(s);
    expect(f.componentInstance.thongBao()?.loai).toBe('loi');
    expect(f.nativeElement.textContent).toContain('chưa gắn với chủ thẻ');
  });
});
