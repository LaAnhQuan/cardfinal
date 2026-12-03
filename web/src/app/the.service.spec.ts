import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { BRIDGE, LoiBridge, TheService } from './the.service';

describe('TheService', () => {
  let the: TheService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    the = TestBed.inject(TheService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('ghi va doc anh dai dien', async () => {
    const g = the.ghiAnh('/9j/AA==');
    const r1 = http.expectOne(BRIDGE + '/anh');
    expect(r1.request.method).toBe('PUT');
    expect(r1.request.body).toEqual({ anh: '/9j/AA==' });
    r1.flush({ ok: true });
    await g;
    const d = the.docAnh();
    http.expectOne(BRIDGE + '/anh').flush({ ok: true, anh: '/9j/BB==' });
    expect(await d).toBe('/9j/BB==');
  });

  it('doc trang thai', async () => {
    const p = the.trangThai();
    const req = http.expectOne(BRIDGE + '/trang-thai');
    expect(req.request.method).toBe('GET');
    req.flush({ ok: true, trangThai: 2, tenTrangThai: 'HOAT_DONG', lanPin: 5, lanPuk: 10, maThe: 'EV000001', cheDo: 'sim' });
    expect((await p).maThe).toBe('EV000001');
  });

  it('gui PIN dung duong va dung than', async () => {
    const p = the.doiPin('123456', '654321');
    const req = http.expectOne(BRIDGE + '/pin/doi');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ pinCu: '123456', pinMoi: '654321' });
    req.flush({ ok: true });
    await p;
  });

  it('loi tu the thanh LoiBridge co so lan con lai', async () => {
    const p = the.xacThucPin('000000');
    http.expectOne(BRIDGE + '/pin/xac-thuc').flush(
      { ok: false, loi: 'Sai PIN, còn 4 lần', sw: '63C4', conLai: 4 }, { status: 401, statusText: 'x' });
    const e = await p.then(() => null, (x) => x);
    expect(e instanceof LoiBridge).toBeTrue();
    expect(e.message).toBe('Sai PIN, còn 4 lần');
    expect(e.sw).toBe('63C4');
    expect(e.conLai).toBe(4);
  });

  it('khong ket noi duoc bridge', async () => {
    const p = the.trangThai();
    http.expectOne(BRIDGE + '/trang-thai').error(new ProgressEvent('error'), { status: 0 });
    const e = await p.then(() => null, (x) => x);
    expect(e.message).toContain('card-bridge');
  });

  it('doc ho so lay truong hoSo', async () => {
    const p = the.docHoSo();
    http.expectOne(BRIDGE + '/ho-so').flush({ ok: true, hoSo: { hoTen: 'Nguyễn Văn Á', soDienThoai: '', bienSo: '', loaiXe: '', congSac: '' } });
    expect((await p).hoTen).toBe('Nguyễn Văn Á');
  });
});
