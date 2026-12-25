import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { TramComponent } from './tram.component';
import { BienNhan, LoiBridge, TheService, TrangThaiThe } from '../the.service';
import { LoiServer, ServerService, tinhTien } from '../server.service';

const TT: TrangThaiThe = {
  trangThai: 2, tenTrangThai: 'HOAT_DONG', lanPin: 5, maThe: '001260000011', cheDo: 'jCardSim',
  hang: 0, coPhien: false, counter: 1, maLenhCuoi: '1',
};

function bnSac(maPhien: string, soTien: number, wh: number, soDuSau: number): BienNhan {
  return { hex: 'CD', loai: 2, maThe: '001260000011', counter: 2, maThamChieu: maPhien, maTram: 1,
    soTien, wh, soDuSau, tongChiSau: soTien, thoiDiem: 1 };
}

function theGia(soDu = 500000, coPhien = false) {
  return jasmine.createSpyObj<TheService>('TheService', {
    trangThai: Promise.resolve({ ...TT, coPhien }),
    xacThucPin: Promise.resolve(),
    doiPin: Promise.resolve(),
    vi: Promise.resolve({ soDu, tongChi: 0, hang: 0 }),
    docAnh: Promise.resolve(''),
    phien: Promise.resolve(coPhien ? { coPhien: true, maPhien: '99', maTram: 1, thoiDiem: 1 }
      : { coPhien: false, maPhien: null, maTram: null, thoiDiem: null }),
    bienNhanCuoi: Promise.resolve(null),
    batDauPhien: Promise.resolve(),
    ketThucPhien: Promise.resolve(bnSac('55', 12500, 3500, 487500)),
    rutThe: Promise.resolve(),
    theGia: Promise.resolve({ the: [{ so: 1, maThe: '001260000011', dangCam: true }], cheDo: 'jCardSim' }),
    camTheGia: Promise.resolve(),
    rutTheRa: Promise.resolve(),
    kyThachThuc: Promise.resolve({ maThe: '001260000011', chuKy: 'AB'.repeat(128) }),
  });
}

function serverGia() {
  return jasmine.createSpyObj<ServerService>('ServerService', {
    tram: Promise.resolve({ maTram: 1, ten: 'Trạm mẫu', loaiCong: 'CCS2', congSuatToiDaW: 60000, giaKwh: 3858,
      soDuToiThieu: 50000 }),
    the: Promise.resolve({ soDu: 500000, tongChi: 0, hang: 0, counterCuoi: 1, phienDangMo: null }),
    taoPhien: Promise.resolve({ maPhien: '55', giaKwh: 3858, phanTramGiam: 0, soDu: 500000 }),
    batDauPhien: Promise.resolve(),
    tienDo: Promise.resolve({ soTien: 0 }),
    ketThucPhien: Promise.resolve(12500),
    huyPhien: Promise.resolve(),
    phien: Promise.resolve({ trangThai: 'DANG_SAC' as const, maThe: '001260000011', maTram: 1, giaKwh: 3858,
      phanTramGiam: 0, whCuoi: 2000, soTien: null }),
    guiBienNhan: Promise.resolve({ ketQua: 'HOP_LE' as const, ghiChu: null, soDuServer: 487500 }),
    taoThachThuc: Promise.resolve({ maThachThuc: '3', thachThuc: '00112233445566778899AABBCCDDEEFF', hanGiay: 60 }),
    kiemChuKyThe: Promise.resolve({ thatThe: true, maThe: '001260000011', trangThai: 'HOAT_DONG' }),
  });
}

async function tao(the: jasmine.SpyObj<TheService>, server: jasmine.SpyObj<ServerService>) {
  await TestBed.configureTestingModule({
    imports: [TramComponent],
    providers: [{ provide: TheService, useValue: the }, { provide: ServerService, useValue: server },
      provideRouter([])],
  }).compileComponents();
  const f: ComponentFixture<TramComponent> = TestBed.createComponent(TramComponent);
  f.detectChanges();
  await f.whenStable();
  return f;
}

async function denSanSang(f: ComponentFixture<TramComponent>) {
  await f.componentInstance.camThe();
  f.componentInstance.pin = '654321';
  await f.componentInstance.nhapPin();
}

describe('TramComponent', () => {
  afterEach(() => TestBed.inject(TramComponent, null)?.ngOnDestroy());

  it('the moi (CHO_DOI_PIN): bat buoc doi PIN mac dinh roi moi sang san sang', async () => {
    const the = theGia();
    the.trangThai.and.returnValues(
      Promise.resolve({ ...TT, trangThai: 1, tenTrangThai: 'CHO_DOI_PIN', counter: 0 }),
      Promise.resolve({ ...TT, counter: 0 }));
    const f = await tao(the, serverGia());
    const c = f.componentInstance;
    await c.camThe();
    expect(c.buoc()).toBe('doi-pin');
    expect(c.thongBao()?.noiDung).toContain('111111');

    Object.assign(c, { pinCu: '111111', pinMoi: '111111', pinMoi2: '111111' });
    await c.doiPinLanDau();
    expect(the.doiPin).not.toHaveBeenCalled();
    expect(c.buoc()).toBe('doi-pin');

    Object.assign(c, { pinCu: '111111', pinMoi: '246810', pinMoi2: '246810' });
    await c.doiPinLanDau();
    expect(the.xacThucPin).toHaveBeenCalledWith('111111');
    expect(the.doiPin).toHaveBeenCalledWith('111111', '246810');
    expect(c.buoc()).toBe('san-sang');
    expect(c.pinMoi).toBe('');
  });

  it('khach tu doi PIN o buoc san sang', async () => {
    const the = theGia();
    const f = await tao(the, serverGia());
    const c = f.componentInstance;
    await c.camThe();
    c.pin = '654321';
    await c.nhapPin();
    c.moDoiPin.set(true);
    Object.assign(c, { pinCu: '654321', pinMoi: '135790', pinMoi2: '135790' });
    await c.doiPin();
    expect(the.doiPin).toHaveBeenCalledWith('654321', '135790');
    expect(c.moDoiPin()).toBeFalse();
    expect(c.thongBao()?.noiDung).toContain('Đã đổi PIN');
  });

  it('cam the: xac thuc the voi server TRUOC khi nhap PIN', async () => {
    const the = theGia();
    const server = serverGia();
    const f = await tao(the, server);
    await f.componentInstance.camThe();
    f.detectChanges();
    expect(server.taoThachThuc).toHaveBeenCalledWith('001260000011');
    expect(the.kyThachThuc).toHaveBeenCalledWith('00112233445566778899AABBCCDDEEFF');
    expect(server.kiemChuKyThe).toHaveBeenCalledWith('3', 'AB'.repeat(128));
    expect(f.componentInstance.buoc()).toBe('pin');
    expect(f.nativeElement.querySelector('[data-test="the-that"]')).toBeTruthy();
  });

  it('the gia: chan ngay, khong cho nhap PIN', async () => {
    const the = theGia();
    const server = serverGia();
    server.kiemChuKyThe.and.returnValue(Promise.resolve({ thatThe: false, maThe: '001260000011',
      lyDo: 'Chữ ký sai: thẻ giả hoặc không phải thẻ 001260000011' }));
    const f = await tao(the, server);
    await f.componentInstance.camThe();
    expect(f.componentInstance.buoc()).toBe('cam');
    expect(f.componentInstance.thongBao()?.noiDung).toContain('thẻ giả');
    expect(the.phien).not.toHaveBeenCalled();
  });

  it('the bao mat hoac chua dang ky: chan', async () => {
    const the = theGia();
    const server = serverGia();
    server.kiemChuKyThe.and.returnValue(Promise.resolve({ thatThe: true, maThe: '001260000011', trangThai: 'BAO_MAT' }));
    const f = await tao(the, server);
    await f.componentInstance.camThe();
    expect(f.componentInstance.buoc()).toBe('cam');
    expect(f.componentInstance.thongBao()?.noiDung).toContain('báo mất');

    server.taoThachThuc.and.returnValue(Promise.reject(new LoiServer('Không có thẻ', 404)));
    await f.componentInstance.camThe();
    expect(f.componentInstance.thongBao()?.noiDung).toContain('chưa đăng ký');
  });

  it('du luong: cam the -> PIN -> bat dau -> dung -> bien nhan', async () => {
    const the = theGia();
    const server = serverGia();
    const f = await tao(the, server);
    const c = f.componentInstance;
    await denSanSang(f);
    expect(c.buoc()).toBe('san-sang');
    expect(the.xacThucPin).toHaveBeenCalledWith('654321');
    expect(c.pin).toBe('');

    await c.batDau();
    expect(server.taoPhien).toHaveBeenCalledWith('001260000011', 1);
    expect(the.batDauPhien).toHaveBeenCalledWith('55', 1);
    expect(server.batDauPhien).toHaveBeenCalledWith('55');
    expect(c.buoc()).toBe('dang-sac');

    c.wh.set(3500);
    await c.dungSac();
    expect(server.ketThucPhien).toHaveBeenCalledWith('55', 3500);
    expect(the.ketThucPhien).toHaveBeenCalledWith('55', 12500, 3500);
    expect(server.guiBienNhan).toHaveBeenCalledWith('CD');
    expect(c.buoc()).toBe('xong');
    f.detectChanges();
    expect(f.nativeElement.textContent).toContain('HOP_LE');
  });

  it('so du duoi 50.000 khong cho bat dau', async () => {
    const the = theGia(40000);
    const server = serverGia();
    const f = await tao(the, server);
    await denSanSang(f);
    expect(f.componentInstance.duTien()).toBeFalse();
    await f.componentInstance.batDau();
    expect(server.taoPhien).not.toHaveBeenCalled();
    f.detectChanges();
    expect(f.nativeElement.textContent).toContain('vui lòng nạp tiền tại');
  });

  it('tu dung truoc khi vuot so du', async () => {
    const the = theGia(60000);
    const server = serverGia();
    server.taoPhien.and.returnValue(Promise.resolve({ maPhien: '55', giaKwh: 3858, phanTramGiam: 0, soDu: 60000 }));
    server.ketThucPhien.and.callFake(async (_m: string, wh: number) => tinhTien(wh, 3858, 0));
    the.ketThucPhien.and.callFake(async (m: string, soTien: number, wh: number) => bnSac(m, soTien, wh, 60000 - soTien));
    const f = await tao(the, server);
    const c = f.componentInstance;
    await denSanSang(f);
    await c.batDau();
    c.tocDo = 100;
    c.wh.set(15500);
    await c.nhip();
    const [, soTien, wh] = the.ketThucPhien.calls.mostRecent().args;
    expect(soTien).toBeLessThanOrEqual(60000);
    expect(tinhTien(wh + 1, 3858, 0)).toBeGreaterThan(60000);
    expect(c.buoc()).toBe('xong');
  });

  it('the bao loi khi bat dau thi huy phien tren server', async () => {
    const the = theGia();
    the.batDauPhien.and.returnValue(Promise.reject(new LoiBridge('Số dư bằng 0', '6A84', undefined, 400)));
    const server = serverGia();
    const f = await tao(the, server);
    await denSanSang(f);
    await f.componentInstance.batDau();
    expect(server.huyPhien).toHaveBeenCalledWith('55');
    expect(server.batDauPhien).not.toHaveBeenCalled();
  });

  it('phien do: ket thuc voi whCuoi tu server', async () => {
    const the = theGia(500000, true);
    const server = serverGia();
    const f = await tao(the, server);
    const c = f.componentInstance;
    await denSanSang(f);
    expect(c.phienDo()).toBe('99');
    await c.ketThucPhienDo();
    expect(server.ketThucPhien).toHaveBeenCalledWith('99', 2000);
    expect(the.ketThucPhien).toHaveBeenCalledWith('99', 12500, 2000);
    expect(c.phienDo()).toBeNull();
  });

  it('phien do server khong biet: 0 Wh, 0 d', async () => {
    const the = theGia(500000, true);
    const server = serverGia();
    server.phien.and.returnValue(Promise.reject(new LoiServer('Không có phiên', 404)));
    const f = await tao(the, server);
    await denSanSang(f);
    await f.componentInstance.ketThucPhienDo();
    expect(server.ketThucPhien).not.toHaveBeenCalled();
    expect(the.ketThucPhien).toHaveBeenCalledWith('99', 0, 0);
  });

  it('mat phan hoi END: doc bien nhan gan nhat tren the', async () => {
    const the = theGia();
    the.ketThucPhien.and.returnValue(Promise.reject(new LoiBridge('Không kết nối được card-bridge')));
    the.bienNhanCuoi.and.returnValues(Promise.resolve(null), Promise.resolve(bnSac('55', 12500, 3500, 487500)));
    const server = serverGia();
    const f = await tao(the, server);
    const c = f.componentInstance;
    await denSanSang(f);
    await c.batDau();
    c.wh.set(3500);
    await c.dungSac();
    expect(server.guiBienNhan).toHaveBeenCalledWith('CD');
    expect(c.buoc()).toBe('xong');
  });

  it('mo phong mat ket noi bo trang thai web', async () => {
    const f = await tao(theGia(), serverGia());
    const c = f.componentInstance;
    await denSanSang(f);
    await c.batDau();
    c.moPhongMatKetNoi();
    expect(c.buoc()).toBe('cam');
    expect(c.phien()).toBeNull();
    expect(c.wh()).toBe(0);
  });
});
