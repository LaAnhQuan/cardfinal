import { TestBed } from '@angular/core/testing';
import { DauDocComponent } from './dau-doc.component';
import { LoiBridge, TheService } from '../the.service';

function theGia() {
  return jasmine.createSpyObj<TheService>('TheService', {
    theGia: Promise.resolve({ the: [{ so: 1, maThe: '001260000011', dangCam: false }, { so: 2, maThe: null, dangCam: true }],
      cheDo: 'jCardSim' }),
    camTheGia: Promise.resolve(),
    rutTheRa: Promise.resolve(),
    theMoi: Promise.resolve(),
  });
}

async function tao(the: jasmine.SpyObj<TheService>) {
  await TestBed.configureTestingModule({
    imports: [DauDocComponent], providers: [{ provide: TheService, useValue: the }],
  }).compileComponents();
  const f = TestBed.createComponent(DauDocComponent);
  f.detectChanges();
  await f.whenStable();
  f.detectChanges();
  return f;
}

describe('DauDocComponent', () => {
  it('liet ke the gia lap, cam the khac thi bao trang cha', async () => {
    const the = theGia();
    const f = await tao(the);
    expect(f.nativeElement.textContent).toContain('Thẻ 1: 001260000011');
    expect(f.nativeElement.textContent).toContain('Thẻ 2: trắng');
    let daBao = false;
    f.componentInstance.doiThe.subscribe(() => (daBao = true));
    await f.componentInstance.cam(1);
    expect(the.camTheGia).toHaveBeenCalledWith(1);
    expect(daBao).toBeTrue();
  });

  it('che do pcsc: an danh sach the', async () => {
    const the = theGia();
    the.theGia.and.returnValue(Promise.reject(new LoiBridge('Chỉ dùng được với thẻ giả lập (jCardSim)')));
    const f = await tao(the);
    expect(f.componentInstance.dsThe()).toBeNull();
    expect(f.nativeElement.textContent).toContain('Chỉ dùng được với thẻ giả lập');
  });
});
