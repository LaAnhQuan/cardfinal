import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ANH_CAO, ANH_RONG, ANH_TOI_DA, QuayComponent, nenAnh } from './quay.component';
import { BienNhan, LoiBridge, TheService, TrangThaiThe } from '../the.service';
import { LoiServer, ServerService, dinhDangMaThe } from '../server.service';
import { provideRouter } from '@angular/router';

export const BN_NAP: BienNhan = {
  hex: 'AB', loai: 1, maThe: '001260000011', counter: 1, maThamChieu: '7', maTram: 0,
  soTien: 500000, wh: 0, soDuSau: 500000, tongChiSau: 0, thoiDiem: 1,
};

/** Server gia: khong goi HTTP. */
export function serverGia() {
  return jasmine.createSpyObj<ServerService>('ServerService', {
    dangKyThe: Promise.resolve({ maThe: '001260000011' }),
    taoLenhNap: Promise.resolve('7'),
    huyLenhNap: Promise.resolve(),
    guiBienNhan: Promise.resolve({ ketQua: 'HOP_LE' as const, ghiChu: null, soDuServer: 500000 }),
    taoThachThuc: Promise.resolve({ maThachThuc: '3', thachThuc: '00112233445566778899AABBCCDDEEFF', hanGiay: 60 }),
    kiemChuKyThe: Promise.resolve({ thatThe: true, maThe: '001260000011', trangThai: 'HOAT_DONG' }),
    khoaServer: Promise.resolve('C1'.repeat(128)),
    dsTinh: Promise.resolve([{ maTinh: '001', ten: 'Hà Nội' }, { maTinh: '079', ten: 'TP. Hồ Chí Minh' }]),
    capMaThe: Promise.resolve('001260000011'),
    taoKhoiPhuc: Promise.resolve(YC),
    dsKhoiPhuc: Promise.resolve([{ ...YC, trangThai: 'DA_DUYET' as const, nguoiDuyet: 'admin2' }]),
    thucHienKhoiPhuc: Promise.resolve({ maThe: '001260000011', khoaMoi: 'AA'.repeat(128), chuKy: 'BB'.repeat(128) }),
    hoanTatKhoiPhuc: Promise.resolve({ ...YC, trangThai: 'DA_XONG' as const }),
    taoCapLai: Promise.resolve(CL),
    dsCapLai: Promise.resolve([{ ...CL, trangThai: 'DA_DUYET' as const, nguoiDuyet: 'admin2', soDuChuyen: 300000 }]),
    hoSoCapLai: Promise.resolve({ hoTen: 'Nguyễn Văn An', soDienThoai: '0912345678', bienSo: '', loaiXe: '', congSac: '' }),
    capLaiTheMoi: Promise.resolve({ maThe: '001260000029', maLenh: '15', soTien: 300000 }),
    hoanTatCapLai: Promise.resolve({ ...CL, trangThai: 'DA_XONG' as const }),
    thuHoiThe: Promise.resolve({ maThe: '001260000011', chuKy: 'EE'.repeat(128) }),
  });
}

const CL = {
  id: '4', maTheCu: '001260000011', lyDo: 'Mất thẻ', trangThai: 'CHO_DUYET' as const, nguoiTao: 'nv1',
  taoLuc: '2026-12-25T10:00', nguoiDuyet: null, ghiChuDuyet: null, soDuChuyen: null, maTheMoi: null, maLenhChuyen: null,
};

const YC = {
  id: '9', maThe: '001260000011', lyDo: 'Quên PIN', trangThai: 'CHO_DUYET' as const, nguoiTao: 'nv1', taoLuc: '2026-12-25T10:00',
  nguoiDuyet: null, duyetLuc: null, ghiChuDuyet: null, nguoiThucHien: null, soLanThucHien: 0, xongLuc: null,
};

/** The gia: TheService gia lap, khong goi HTTP. */
function theGia(tt: Partial<TrangThaiThe> = {}) {
  const trangThai: TrangThaiThe = {
    trangThai: 0, tenTrangThai: 'CHUA_PHAT_HANH', lanPin: 0, maThe: null, cheDo: 'jCardSim', ...tt,
  };
  return jasmine.createSpyObj<TheService>('TheService', {
    trangThai: Promise.resolve(trangThai),
    phatHanh: Promise.resolve({ maThe: '001260000011', pinMacDinh: '111111' }),
    xacThucPin: Promise.resolve(),
    doiPin: Promise.resolve(),
    docHoSo: Promise.resolve({ hoTen: 'Nguyễn Văn Á', soDienThoai: '', bienSo: '', loaiXe: '', congSac: '' }),
    ghiHoSo: Promise.resolve(),
    rutThe: Promise.resolve(),
    theGia: Promise.resolve({ the: [{ so: 1, maThe: '001260000011', dangCam: true }], cheDo: 'jCardSim' }),
    camTheGia: Promise.resolve(),
    rutTheRa: Promise.resolve(),
    theMoi: Promise.resolve(),
    docAnh: Promise.resolve('/9j/BB=='),
    ghiAnh: Promise.resolve(),
    xacThucThe: Promise.resolve({ thatThe: true, maThe: '001260000011' }),
    kyThachThuc: Promise.resolve({ maThe: '001260000011', chuKy: 'AB'.repeat(128) }),
    layDuLieuKhoiPhuc: Promise.resolve({ maThe: '001260000011', duLieuThe: 'CD'.repeat(144) }),
    napKhoaKhoiPhuc: Promise.resolve(),
    khoaCongKhai: Promise.resolve('C1C1'),
    vi: Promise.resolve({ soDu: 0, tongChi: 0, hang: 0 }),
    nap: Promise.resolve(BN_NAP),
    bienNhanCuoi: Promise.resolve(null),
    layNonceThuHoi: Promise.resolve({ maThe: '001260000011', nonce: '11'.repeat(16) }),
    thuHoi: Promise.resolve(),
  });
}

async function tao(the: jasmine.SpyObj<TheService>,
  server = serverGia()): Promise<ComponentFixture<QuayComponent>> {
  await TestBed.configureTestingModule({
    imports: [QuayComponent],
    providers: [{ provide: TheService, useValue: the }, { provide: ServerService, useValue: server },
      provideRouter([])],
  }).compileComponents();
  const f = TestBed.createComponent(QuayComponent);
  f.detectChanges();
  await f.whenStable();
  f.detectChanges();
  return f;
}

const chu = (f: ComponentFixture<QuayComponent>) => (f.nativeElement as HTMLElement).textContent ?? '';

describe('QuayComponent', () => {
  it('the trang: hien nut phat hanh, chua hien PIN/ho so', async () => {
    const f = await tao(theGia());
    expect(chu(f)).toContain('Chưa phát hành');
    expect(f.nativeElement.querySelector('[data-test=phat-hanh]')).toBeTruthy();
    expect(f.nativeElement.querySelector('[data-test=xac-thuc]')).toBeNull();
  });

  it('phat hanh xong hien PIN mac dinh 111111, khong co PUK', async () => {
    const the = theGia();
    const server = serverGia();
    const f = await tao(the, server);
    await f.componentInstance.phatHanh();
    f.detectChanges();
    expect(server.khoaServer).toHaveBeenCalled();
    expect(server.capMaThe).toHaveBeenCalledWith('001');                        // server cap ma 12 so theo tinh
    expect(the.phatHanh).toHaveBeenCalledWith('001260000011', 'C1'.repeat(128)); // khoa server that cho ban du phong
    expect(chu(f)).toContain('111111');
    expect(chu(f)).toContain('bắt buộc đổi PIN');
    expect(chu(f)).not.toContain('PUK (');
  });

  it('doi PIN: khong cho dat lai PIN mac dinh', async () => {
    const the = theGia({ trangThai: 1, tenTrangThai: 'CHO_DOI_PIN', lanPin: 5, maThe: '001260000011' });
    const f = await tao(the);
    Object.assign(f.componentInstance, { pinCu: '111111', pinMoi: '111111', pinMoi2: '111111' });
    await f.componentInstance.doiPin();
    expect(the.doiPin).not.toHaveBeenCalled();
    expect(f.componentInstance.thongBao()?.noiDung).toContain('PIN mặc định');
  });

  it('sai PIN hien so lan con lai', async () => {
    const the = theGia({ trangThai: 1, tenTrangThai: 'CHO_DOI_PIN', lanPin: 5, maThe: '001260000011' });
    the.xacThucPin.and.returnValue(Promise.reject(new LoiBridge('Sai PIN, còn 4 lần', '63C4', 4, 401)));
    const f = await tao(the);
    f.componentInstance.pin = '000000';
    await f.componentInstance.xacThuc();
    f.detectChanges();
    expect(chu(f)).toContain('Sai PIN, còn 4 lần');
    expect(f.componentInstance.daXacThuc()).toBeFalse();
  });

  it('doi PIN: hai lan nhap khong khop thi khong gui xuong the', async () => {
    const the = theGia({ trangThai: 1, tenTrangThai: 'CHO_DOI_PIN', lanPin: 5, maThe: '001260000011' });
    const f = await tao(the);
    Object.assign(f.componentInstance, { pinCu: '123456', pinMoi: '654321', pinMoi2: '111111' });
    await f.componentInstance.doiPin();
    f.detectChanges();
    expect(the.doiPin).not.toHaveBeenCalled();
    expect(chu(f)).toContain('không khớp');
  });

  it('dem byte UTF-8 cua ho ten', async () => {
    const f = await tao(theGia());
    expect(f.componentInstance.soByte('Á')).toBe(2);
    expect(f.componentInstance.soByte('Nguyễn')).toBe(8);
  });

  it('ghi ho so ghi ca anh', async () => {
    const the = theGia({ trangThai: 2, tenTrangThai: 'HOAT_DONG', lanPin: 5, maThe: '001260000011' });
    const f = await tao(the);
    f.componentInstance.anh.set('/9j/AA==');
    await f.componentInstance.ghiHoSo();
    expect(the.ghiHoSo).toHaveBeenCalled();
    expect(the.ghiAnh).toHaveBeenCalledWith('/9j/AA==');
  });

  it('doc ho so hien anh tu the', async () => {
    const the = theGia({ trangThai: 2, tenTrangThai: 'HOAT_DONG', lanPin: 5, maThe: '001260000011' });
    const f = await tao(the);
    await f.componentInstance.docHoSo();
    f.detectChanges();
    const img = f.nativeElement.querySelector('img[data-test=anh]') as HTMLImageElement;
    expect(img.src).toBe('data:image/jpeg;base64,/9j/BB==');
  });

  it('nen anh lon thanh JPEG 96x120 duoi 8 KB', async () => {
    const c = document.createElement('canvas');
    c.width = 1200; c.height = 900;
    const g = c.getContext('2d')!;
    for (let i = 0; i < 4000; i++) {  // anh nhieu chi tiet, kho nen
      g.fillStyle = `hsl(${i % 360},80%,${(i * 7) % 100}%)`;
      g.fillRect((i * 37) % 1200, (i * 53) % 900, 30, 30);
    }
    const tep = await new Promise<Blob>((r) => c.toBlob((b) => r(b!), 'image/png'));
    const b64 = await nenAnh(tep);
    const byte = atob(b64);
    expect(byte.length).toBeLessThanOrEqual(ANH_TOI_DA);
    expect(byte.charCodeAt(0)).toBe(0xff);
    expect(byte.charCodeAt(1)).toBe(0xd8);
    const anh = await createImageBitmap(new Blob([Uint8Array.from(byte, (x) => x.charCodeAt(0))]));
    expect([anh.width, anh.height]).toEqual([ANH_RONG, ANH_CAO]);
  });

  it('tep khong phai anh bao loi', async () => {
    await expectAsync(nenAnh(new Blob(['abc'], { type: 'text/plain' }))).toBeRejectedWithError(/không phải ảnh/);
  });

  it('rut the thi mat xac thuc', async () => {
    const the = theGia({ trangThai: 2, tenTrangThai: 'HOAT_DONG', lanPin: 5, maThe: '001260000011' });
    const f = await tao(the);
    f.componentInstance.pin = '654321';
    await f.componentInstance.xacThuc();
    expect(f.componentInstance.daXacThuc()).toBeTrue();
    await f.componentInstance.rutThe();
    expect(f.componentInstance.daXacThuc()).toBeFalse();
  });

  it('cam the da phat hanh: tu xac thuc the voi server (challenge-response), hien Thẻ thật', async () => {
    const the = theGia({ trangThai: 2, tenTrangThai: 'HOAT_DONG', lanPin: 5, maThe: '001260000011' });
    const server = serverGia();
    const f = await tao(the, server);
    f.detectChanges();
    expect(server.taoThachThuc).toHaveBeenCalledWith('001260000011');
    expect(the.kyThachThuc).toHaveBeenCalledWith('00112233445566778899AABBCCDDEEFF');
    expect(server.kiemChuKyThe).toHaveBeenCalledWith('3', 'AB'.repeat(128));
    expect(the.xacThucThe).not.toHaveBeenCalled(); // khong dung luong cu (bridge tu kiem)
    expect(chu(f)).toContain('Thẻ thật');
  });

  it('the trang: khong xac thuc the', async () => {
    const server = serverGia();
    await tao(theGia(), server);
    expect(server.taoThachThuc).not.toHaveBeenCalled();
  });

  it('xac thuc the gia: hien ly do tu server', async () => {
    const the = theGia({ trangThai: 2, tenTrangThai: 'HOAT_DONG', lanPin: 5, maThe: '001260000011' });
    const server = serverGia();
    server.kiemChuKyThe.and.returnValue(Promise.resolve({ thatThe: false, maThe: '001260000011',
      lyDo: 'Chữ ký sai: thẻ giả hoặc không phải thẻ 001260000011' }));
    const f = await tao(the, server);
    await f.componentInstance.xacThucThe();
    f.detectChanges();
    expect(chu(f)).toContain('Không xác thực được');
    expect(chu(f)).toContain('thẻ giả');
  });

  it('the chua dang ky server: bao chua dang ky', async () => {
    const the = theGia({ trangThai: 2, tenTrangThai: 'HOAT_DONG', lanPin: 5, maThe: '001260000011' });
    const server = serverGia();
    server.taoThachThuc.and.returnValue(Promise.reject(new LoiServer('Không có thẻ', 404)));
    const f = await tao(the, server);
    f.detectChanges();
    expect(chu(f)).toContain('chưa đăng ký với server');
  });

  // ---------- Quen PIN: admin khoi phuc ----------

  it('khong lay duoc khoa server thi khong phat hanh', async () => {
    const the = theGia();
    const server = serverGia();
    server.khoaServer.and.returnValue(Promise.reject(new LoiServer('Server chưa có khóa', 503)));
    const f = await tao(the, server);
    await f.componentInstance.phatHanh();
    expect(the.phatHanh).not.toHaveBeenCalled();
    expect(f.componentInstance.thongBao()?.noiDung).toContain('chưa có khóa');
  });

  it('tao yeu cau khoi phuc cho the dang cam', async () => {
    const the = theGia({ trangThai: 2, tenTrangThai: 'HOAT_DONG', lanPin: 0, maThe: '001260000011' });
    const server = serverGia();
    const f = await tao(the, server);
    f.componentInstance.lyDoKhoiPhuc = 'Quên PIN, đã kiểm CCCD';
    await f.componentInstance.taoKhoiPhuc();
    expect(server.taoKhoiPhuc).toHaveBeenCalledWith('001260000011', 'Quên PIN, đã kiểm CCCD');
    expect(f.componentInstance.thongBao()?.noiDung).toContain('Chờ admin duyệt');
  });

  it('da duyet: the -> server -> the -> hoan tat, PIN ve 111111', async () => {
    const the = theGia({ trangThai: 2, tenTrangThai: 'HOAT_DONG', lanPin: 0, maThe: '001260000011' });
    const server = serverGia();
    const f = await tao(the, server);
    await f.componentInstance.taiKhoiPhuc();
    f.detectChanges();
    const nut = f.nativeElement.querySelector('[data-test="khoi-phuc-the"]') as HTMLButtonElement;
    expect(nut).toBeTruthy();
    await f.componentInstance.khoiPhucThe(f.componentInstance.dsKhoiPhuc()![0]);
    expect(server.thucHienKhoiPhuc).toHaveBeenCalledWith('9', 'CD'.repeat(144));
    expect(the.napKhoaKhoiPhuc).toHaveBeenCalledWith('AA'.repeat(128), 'BB'.repeat(128));
    expect(server.hoanTatKhoiPhuc).toHaveBeenCalledWith('9');
    expect(f.componentInstance.thongBao()?.noiDung).toContain('PIN về 111111');
  });

  it('khoi phuc nham the khac thi dung, khong goi server', async () => {
    const the = theGia({ trangThai: 2, tenTrangThai: 'HOAT_DONG', lanPin: 0, maThe: '001260000011' });
    the.layDuLieuKhoiPhuc.and.returnValue(Promise.resolve({ maThe: '001260000029', duLieuThe: 'CD'.repeat(144) }));
    const server = serverGia();
    const f = await tao(the, server);
    await f.componentInstance.khoiPhucThe({ ...YC, trangThai: 'DA_DUYET' });
    expect(server.thucHienKhoiPhuc).not.toHaveBeenCalled();
    expect(f.componentInstance.thongBao()?.noiDung).toContain('không phải 001260000011');
  });

  // ---------- Moc 3 buoc 1 ----------

  it('ghi ho so sau phat hanh thi gui the len server', async () => {
    const the = theGia();
    const server = serverGia();
    const f = await tao(the, server);
    await f.componentInstance.phatHanh();
    f.componentInstance.hoSo.hoTen = 'Nguyễn Văn Á';
    await f.componentInstance.ghiHoSo();
    expect(server.dangKyThe).toHaveBeenCalledWith('001260000011', jasmine.any(String),
      jasmine.objectContaining({ hoTen: 'Nguyễn Văn Á' }));
    expect(f.componentInstance.choDangKy()).toBeNull();
  });

  it('server loi khi dang ky thi hien nut gui lai, khong phat hanh lai', async () => {
    const the = theGia({ trangThai: 1, tenTrangThai: 'CHO_DOI_PIN', maThe: '001260000011' });
    const server = serverGia();
    server.dangKyThe.and.returnValue(Promise.reject(new LoiServer('Không kết nối được server', 0)));
    const f = await tao(the, server);
    f.componentInstance.choDangKy.set('001260000011');
    await f.componentInstance.ghiHoSo();
    f.detectChanges();
    expect(f.nativeElement.querySelector('[data-test=gui-lai-server]')).toBeTruthy();
    server.dangKyThe.and.returnValue(Promise.resolve({ maThe: '001260000011' }));
    await f.componentInstance.guiLaiServer();
    expect(f.componentInstance.choDangKy()).toBeNull();
    expect(the.phatHanh).not.toHaveBeenCalled();
  });

  it('nap tien: tao lenh tren server, PIN xuong bridge, gui bien nhan len server', async () => {
    const the = theGia({ trangThai: 2, tenTrangThai: 'HOAT_DONG', maThe: '001260000011' });
    const server = serverGia();
    const f = await tao(the, server);
    f.componentInstance.soTienNap = 500000;
    f.componentInstance.pinNap = '654321';
    await f.componentInstance.napTien();
    f.detectChanges();
    expect(server.taoLenhNap).toHaveBeenCalledWith('001260000011', 500000, 'TIEN_MAT');
    expect(the.xacThucPin).toHaveBeenCalledWith('654321');
    expect(the.nap).toHaveBeenCalledWith(500000, '7');
    expect(server.guiBienNhan).toHaveBeenCalledWith('AB');
    expect(f.componentInstance.pinNap).toBe('');
    expect(chu(f)).toContain('HOP_LE');
    // Nguyen tac I: server khong bao gio nhan PIN
    for (const s of [server.taoLenhNap, server.guiBienNhan]) {
      expect(JSON.stringify(s.calls.allArgs())).not.toContain('654321');
    }
  });

  it('the tu choi nap thi huy lenh nap tren server', async () => {
    const the = theGia({ trangThai: 2, tenTrangThai: 'HOAT_DONG', maThe: '001260000011' });
    the.nap.and.returnValue(Promise.reject(new LoiBridge('Số dư sau khi nạp vượt mức tối đa', '6A84', undefined, 400)));
    const server = serverGia();
    const f = await tao(the, server);
    f.componentInstance.pinNap = '654321';
    await f.componentInstance.napTien();
    expect(server.huyLenhNap).toHaveBeenCalledWith('7');
    expect(server.guiBienNhan).not.toHaveBeenCalled();
    expect(f.componentInstance.thongBao()?.loai).toBe('loi');
  });

  it('QR phai xac nhan da nhan tien', async () => {
    const the = theGia({ trangThai: 2, tenTrangThai: 'HOAT_DONG', maThe: '001260000011' });
    const server = serverGia();
    const f = await tao(the, server);
    f.componentInstance.hinhThuc = 'QR';
    await f.componentInstance.napTien();
    expect(server.taoLenhNap).not.toHaveBeenCalled();
  });
});

describe('QuayComponent: ma the 12 so theo tinh', () => {
  it('dinh dang ma the de doc', () => {
    expect(dinhDangMaThe('001260000011')).toBe('001 26 000001 1');
    expect(dinhDangMaThe('abc')).toBe('abc');
    expect(dinhDangMaThe(null)).toBe('');
  });
});

describe('QuayComponent: cap lai va thu hoi (7b)', () => {
  it('tao yeu cau cap lai voi ma the cu', async () => {
    const server = serverGia();
    const f = await tao(theGia(), server);
    const c = f.componentInstance;
    c.capLaiMaCu = '001260000011';
    c.capLaiLyDo = 'Mất thẻ';
    await c.taoCapLai();
    expect(server.taoCapLai).toHaveBeenCalledWith('001260000011', 'Mất thẻ');
    expect(c.thongBao()?.noiDung).toContain('Chờ admin duyệt');
  });

  it('the trang -> cap the thay the cung tinh, doi PIN, ghi ho so -> chuyen so du va hoan tat', async () => {
    const the = theGia();
    const server = serverGia();
    const f = await tao(the, server);
    const c = f.componentInstance;
    await c.taiCapLai();
    f.detectChanges();
    const y = c.dsCapLai()![0];
    expect(f.nativeElement.querySelector('[data-test=phat-hanh-thay-the]')).toBeTruthy();
    the.phatHanh.and.returnValue(Promise.resolve({ maThe: '001260000029', pinMacDinh: '111111' }));
    await c.phatHanhThayThe(y);
    expect(server.capMaThe).toHaveBeenCalledWith('001');                 // cung tinh voi the cu
    expect(c.hoSo.hoTen).toBe('Nguyễn Văn An');                         // ho so tu server
    expect(c.capLai()?.id).toBe('4');

    // khach doi PIN xong (the HOAT_DONG), nhan vien ghi ho so
    the.trangThai.and.returnValue(Promise.resolve({ trangThai: 2, tenTrangThai: 'HOAT_DONG', lanPin: 5,
      maThe: '001260000029', cheDo: 'jCardSim', maLenhCuoi: '0' }));
    await c.ghiHoSo();
    expect(server.capLaiTheMoi).toHaveBeenCalledWith('4', '001260000029', jasmine.any(String));
    expect(server.dangKyThe).not.toHaveBeenCalled();
    expect(the.nap).toHaveBeenCalledWith(300000, '15');
    expect(server.guiBienNhan).toHaveBeenCalledWith('AB');
    expect(server.hoanTatCapLai).toHaveBeenCalledWith('4');
    expect(c.thongBao()?.noiDung).toContain('Cấp lại xong');
    expect(c.capLai()).toBeNull();
  });

  it('thu hoi: nonce the -> server ky -> the xoa', async () => {
    const the = theGia({ trangThai: 2, tenTrangThai: 'HOAT_DONG', lanPin: 5, maThe: '001260000011' });
    const server = serverGia();
    const f = await tao(the, server);
    const c = f.componentInstance;
    expect(f.nativeElement.querySelector('[data-test=thu-hoi-the]')).toBeTruthy();
    c.hoanTienKhiThuHoi = true;
    await c.thuHoiThe();
    expect(server.thuHoiThe).toHaveBeenCalledWith('001260000011', '11'.repeat(16), true);
    expect(the.thuHoi).toHaveBeenCalledWith('EE'.repeat(128));
    expect(c.thongBao()?.noiDung).toContain('Đã thu hồi');
  });

  it('thu hoi bi server tu choi (con so du) thi khong xoa the', async () => {
    const the = theGia({ trangThai: 2, tenTrangThai: 'HOAT_DONG', lanPin: 5, maThe: '001260000011' });
    const server = serverGia();
    server.thuHoiThe.and.returnValue(Promise.reject(new LoiServer('Thẻ còn 120000 đ', 409)));
    const f = await tao(the, server);
    await f.componentInstance.thuHoiThe();
    expect(the.thuHoi).not.toHaveBeenCalled();
    expect(f.componentInstance.thongBao()?.loai).toBe('loi');
  });
});
