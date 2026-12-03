import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ANH_CAO, ANH_RONG, ANH_TOI_DA, QuayComponent, nenAnh } from './quay.component';
import { LoiBridge, TheService, TrangThaiThe } from '../the.service';

/** The gia: TheService gia lap, khong goi HTTP. */
function theGia(tt: Partial<TrangThaiThe> = {}) {
  const trangThai: TrangThaiThe = {
    trangThai: 0, tenTrangThai: 'CHUA_PHAT_HANH', lanPin: 0, lanPuk: 0, maThe: null, cheDo: 'jCardSim', ...tt,
  };
  return jasmine.createSpyObj<TheService>('TheService', {
    trangThai: Promise.resolve(trangThai),
    phatHanh: Promise.resolve({ maThe: 'EV000001', pinTam: '709742', puk: '031457198606' }),
    xacThucPin: Promise.resolve(),
    doiPin: Promise.resolve(),
    moKhoaPin: Promise.resolve(),
    docHoSo: Promise.resolve({ hoTen: 'Nguyễn Văn Á', soDienThoai: '', bienSo: '', loaiXe: '', congSac: '' }),
    ghiHoSo: Promise.resolve(),
    rutThe: Promise.resolve(),
    theMoi: Promise.resolve(),
    docAnh: Promise.resolve('/9j/BB=='),
    ghiAnh: Promise.resolve(),
  });
}

async function tao(the: jasmine.SpyObj<TheService>): Promise<ComponentFixture<QuayComponent>> {
  await TestBed.configureTestingModule({
    imports: [QuayComponent],
    providers: [{ provide: TheService, useValue: the }],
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

  it('phat hanh xong hien PIN tam va PUK', async () => {
    const the = theGia();
    const f = await tao(the);
    await f.componentInstance.phatHanh();
    f.detectChanges();
    expect(the.phatHanh).toHaveBeenCalledWith('EV000001');
    expect(chu(f)).toContain('709742');
    expect(chu(f)).toContain('031457198606');
  });

  it('sai PIN hien so lan con lai', async () => {
    const the = theGia({ trangThai: 1, tenTrangThai: 'CHO_DOI_PIN', lanPin: 5, lanPuk: 10, maThe: 'EV000001' });
    the.xacThucPin.and.returnValue(Promise.reject(new LoiBridge('Sai PIN, còn 4 lần', '63C4', 4, 401)));
    const f = await tao(the);
    f.componentInstance.pin = '000000';
    await f.componentInstance.xacThuc();
    f.detectChanges();
    expect(chu(f)).toContain('Sai PIN, còn 4 lần');
    expect(f.componentInstance.daXacThuc()).toBeFalse();
  });

  it('doi PIN: hai lan nhap khong khop thi khong gui xuong the', async () => {
    const the = theGia({ trangThai: 1, tenTrangThai: 'CHO_DOI_PIN', lanPin: 5, lanPuk: 10, maThe: 'EV000001' });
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
    const the = theGia({ trangThai: 2, tenTrangThai: 'HOAT_DONG', lanPin: 5, lanPuk: 10, maThe: 'EV000001' });
    const f = await tao(the);
    f.componentInstance.anh.set('/9j/AA==');
    await f.componentInstance.ghiHoSo();
    expect(the.ghiHoSo).toHaveBeenCalled();
    expect(the.ghiAnh).toHaveBeenCalledWith('/9j/AA==');
  });

  it('doc ho so hien anh tu the', async () => {
    const the = theGia({ trangThai: 2, tenTrangThai: 'HOAT_DONG', lanPin: 5, lanPuk: 10, maThe: 'EV000001' });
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
    const the = theGia({ trangThai: 2, tenTrangThai: 'HOAT_DONG', lanPin: 5, lanPuk: 10, maThe: 'EV000001' });
    const f = await tao(the);
    f.componentInstance.pin = '654321';
    await f.componentInstance.xacThuc();
    expect(f.componentInstance.daXacThuc()).toBeTrue();
    await f.componentInstance.rutThe();
    expect(f.componentInstance.daXacThuc()).toBeFalse();
  });
});
