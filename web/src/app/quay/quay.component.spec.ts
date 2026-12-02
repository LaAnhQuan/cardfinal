import { ComponentFixture, TestBed } from '@angular/core/testing';
import { QuayComponent } from './quay.component';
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
