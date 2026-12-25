import { TestBed } from '@angular/core/testing';
import { AdminComponent } from './admin.component';
import { ServerService, YeuCauKhoiPhuc } from '../server.service';

const YC: YeuCauKhoiPhuc = {
  id: '9', maThe: '001260000011', lyDo: 'Quên PIN', trangThai: 'CHO_DUYET', nguoiTao: 'nv1', taoLuc: '2026-12-25T10:00:00',
  nguoiDuyet: null, duyetLuc: null, ghiChuDuyet: null, nguoiThucHien: null, soLanThucHien: 0, xongLuc: null,
};

function serverGia() {
  return jasmine.createSpyObj<ServerService>('ServerService', {
    danhSachNguoiDung: Promise.resolve([]),
    dsKhoiPhuc: Promise.resolve([YC]),
    duyetKhoiPhuc: Promise.resolve({ ...YC, trangThai: 'DA_DUYET' }),
    tuChoiKhoiPhuc: Promise.resolve({ ...YC, trangThai: 'TU_CHOI' }),
  });
}

describe('AdminComponent: khoi phuc PIN', () => {
  async function tao(server: jasmine.SpyObj<ServerService>) {
    await TestBed.configureTestingModule({
      imports: [AdminComponent], providers: [{ provide: ServerService, useValue: server }],
    }).compileComponents();
    const f = TestBed.createComponent(AdminComponent);
    f.detectChanges();
    await f.whenStable();
    await f.componentInstance.chonTab('khoi-phuc');
    f.detectChanges();
    return f;
  }

  it('hien yeu cau cho duyet va duyet duoc', async () => {
    const server = serverGia();
    const f = await tao(server);
    expect(server.dsKhoiPhuc).toHaveBeenCalledWith('CHO_DUYET');
    expect((f.nativeElement as HTMLElement).textContent).toContain('001260000011');
    f.componentInstance.ghiChuDuyet = 'Đã gọi xác nhận';
    await f.componentInstance.duyetKhoiPhuc(YC, true);
    expect(server.duyetKhoiPhuc).toHaveBeenCalledWith('9', 'Đã gọi xác nhận');
    expect(f.componentInstance.thongBao()?.noiDung).toContain('Đã duyệt');
  });

  it('tu choi', async () => {
    const server = serverGia();
    const f = await tao(server);
    await f.componentInstance.duyetKhoiPhuc(YC, false);
    expect(server.tuChoiKhoiPhuc).toHaveBeenCalledWith('9', '');
  });
});

describe('AdminComponent: tram, danh sach den, thong ke, nhat ky', () => {
  function server() {
    return jasmine.createSpyObj<ServerService>('ServerService', {
      danhSachNguoiDung: Promise.resolve([]),
      dsTram: Promise.resolve([{ maTram: 1, ten: 'Trạm 1', loaiCong: 'CCS2', congSuatToiDaW: 60000, hoatDong: true, giaKwh: 3858 }]),
      dsGia: Promise.resolve([{ id: '1', loaiCong: 'CCS2', giaKwh: 3858, hieuLucTu: '2026-01-01T00:00', dangApDung: true }]),
      themTram: Promise.resolve({ maTram: 7 }),
      suaTram: Promise.resolve({ maTram: 1 }),
      themGia: Promise.resolve({ id: '2' }),
      danhSachDen: Promise.resolve([{ maThe: '001260000094', hoTen: 'A', trangThai: 'KHOA', lyDo: 'Gian lận', soDu: 0 }]),
      khoaThe: Promise.resolve(),
      moKhoaThe: Promise.resolve(),
      thongKe: Promise.resolve({
        tu: '2026-12-01', den: '2026-12-25', soPhien: 3, doanhThu: 40_000, sanLuongWh: 10_500, soLanNap: 2,
        tienNap: 600_000, theMoi: 1, theoNgay: [{ ngay: '2026-12-25', soPhien: 3, doanhThu: 40_000, sanLuongWh: 10_500 }],
        theoTram: [{ maTram: 1, ten: 'Trạm 1', soPhien: 3, doanhThu: 40_000, sanLuongWh: 10_500 }],
      }),
      nhatKy: Promise.resolve([{ id: '5', luc: '2026-12-25 10:00:00.000', loai: 'NANG_HANG', maThe: '001260000011', nguoi: 'admin',
        noiDung: 'Nâng hạng Standard → Silver' }]),
      kiemNhatKy: Promise.resolve({ hopLe: false, soDong: 9, dongSai: '5', lyDo: 'Nội dung dòng 5 đã bị sửa' }),
    });
  }

  async function tao(s: jasmine.SpyObj<ServerService>) {
    await TestBed.configureTestingModule({
      imports: [AdminComponent], providers: [{ provide: ServerService, useValue: s }],
    }).compileComponents();
    const f = TestBed.createComponent(AdminComponent);
    f.detectChanges();
    await f.whenStable();
    return f;
  }

  it('tram: hien danh sach, them tram, tam ngung, them gia', async () => {
    const s = server();
    const f = await tao(s);
    const c = f.componentInstance;
    await c.chonTab('tram');
    f.detectChanges();
    expect((f.nativeElement as HTMLElement).querySelector('[data-test="ds-tram"]')!.textContent).toContain('Trạm 1');
    c.tramMoi = { maTram: 7, ten: ' Trạm 7 ', loaiCong: 'type2', congSuatToiDaW: 11000, hoatDong: true };
    await c.luuTram();
    expect(s.themTram).toHaveBeenCalledWith({ maTram: 7, ten: 'Trạm 7', loaiCong: 'TYPE2', congSuatToiDaW: 11000, hoatDong: true });
    await c.doiHoatDongTram(c.dsTram()[0]);
    expect(s.suaTram).toHaveBeenCalledWith(jasmine.objectContaining({ maTram: 1, hoatDong: false }));
    c.giaMoi = { loaiCong: 'ccs2', giaKwh: 4000, hieuLucTu: '2027-01-01T00:00' };
    await c.themGia();
    expect(s.themGia).toHaveBeenCalledWith('CCS2', 4000, '2027-01-01T00:00');
  });

  it('danh sach den: khoa can ly do, hien the bi khoa', async () => {
    const s = server();
    const f = await tao(s);
    const c = f.componentInstance;
    await c.chonTab('danh-sach-den');
    f.detectChanges();
    expect((f.nativeElement as HTMLElement).querySelector('[data-test="ds-den"]')!.textContent).toContain('Gian lận');
    c.khoaMoi = { maThe: '001260000029', lyDo: ' ' };
    await c.khoaThe();
    expect(s.khoaThe).not.toHaveBeenCalled();
    expect(c.thongBao()?.loai).toBe('loi');
    c.khoaMoi = { maThe: '001260000029', lyDo: 'Thẻ bị đánh cắp' };
    await c.khoaThe();
    expect(s.khoaThe).toHaveBeenCalledWith('001260000029', 'Thẻ bị đánh cắp');
  });

  it('thong ke: hien tong doanh thu va san luong', async () => {
    const s = server();
    const f = await tao(s);
    f.componentInstance.tkTu = '2026-12-01';
    await f.componentInstance.chonTab('thong-ke');
    f.detectChanges();
    expect(s.thongKe).toHaveBeenCalledWith('2026-12-01', '');
    const t = (f.nativeElement as HTMLElement).querySelector('[data-test="tong-thong-ke"]')!.textContent!;
    expect(t).toContain('40.000');
    expect(t).toContain('10,5 kWh');
  });

  it('nhat ky: loc va bao chuoi bam bi sua', async () => {
    const s = server();
    const f = await tao(s);
    const c = f.componentInstance;
    c.locNk = { maThe: '001260000011', loai: 'NANG_HANG' };
    await c.chonTab('nhat-ky');
    expect(s.nhatKy).toHaveBeenCalledWith('001260000011', 'NANG_HANG');
    await c.kiemNhatKy();
    f.detectChanges();
    const el = f.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Standard → Silver');
    expect(el.querySelector('[data-test="kq-kiem-nhat-ky"]')!.textContent).toContain('dòng 5 đã bị sửa');
  });
});

describe('AdminComponent: cap lai the', () => {
  it('duyet yeu cau cap lai', async () => {
    const CL = { id: '4', maTheCu: '001260000011', lyDo: 'Mất thẻ', trangThai: 'CHO_DUYET' as const, nguoiTao: 'nv1',
      taoLuc: '2026-12-25T10:00', nguoiDuyet: null, ghiChuDuyet: null, soDuChuyen: null, maTheMoi: null, maLenhChuyen: null };
    const s = jasmine.createSpyObj<ServerService>('ServerService', {
      danhSachNguoiDung: Promise.resolve([]),
      dsCapLai: Promise.resolve([CL]),
      duyetCapLai: Promise.resolve({ ...CL, trangThai: 'DA_DUYET' as const }),
      tuChoiCapLai: Promise.resolve({ ...CL, trangThai: 'TU_CHOI' as const }),
    });
    await TestBed.configureTestingModule({
      imports: [AdminComponent], providers: [{ provide: ServerService, useValue: s }],
    }).compileComponents();
    const f = TestBed.createComponent(AdminComponent);
    f.detectChanges();
    await f.whenStable();
    await f.componentInstance.chonTab('cap-lai');
    f.detectChanges();
    expect(s.dsCapLai).toHaveBeenCalledWith('CHO_DUYET');
    expect((f.nativeElement as HTMLElement).querySelector('[data-test="ds-cap-lai"]')!.textContent).toContain('Mất thẻ');
    await f.componentInstance.duyetCapLai(CL, true);
    expect(s.duyetCapLai).toHaveBeenCalledWith('4', '');
    expect(f.componentInstance.thongBao()?.noiDung).toContain('Đã duyệt');
  });
});
