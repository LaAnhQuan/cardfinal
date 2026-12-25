import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { AuthService, canVaiTro, ganToken } from './auth.service';
import { SERVER } from './server.service';
import { BRIDGE } from './the.service';

describe('AuthService', () => {
  let auth: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideRouter([{ path: 'dang-nhap', children: [] }, { path: 'tram', children: [] }]),
        provideHttpClient(withInterceptors([ganToken])), provideHttpClientTesting()],
    });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => sessionStorage.clear());

  async function dangNhap(vaiTro: string) {
    const p = auth.dangNhap('nv1', 'matkhau123');
    http.expectOne(SERVER + '/dang-nhap').flush({ token: 'T0K', tenDangNhap: 'nv1', hoTen: 'NV 1', vaiTro });
    await p;
  }

  it('dang nhap luu nguoi dung va trang chinh theo vai tro', async () => {
    await dangNhap('TRAM');
    expect(auth.daDangNhap()).toBeTrue();
    expect(auth.trangChinh()).toBe('/tram');
  });

  it('chu the vao trang The cua toi, khong vao duoc quay/tram', async () => {
    await dangNhap('CHU_THE');
    expect(auth.trangChinh()).toBe('/cua-toi');
    expect(auth.co('NHAN_VIEN', 'ADMIN')).toBeFalse();
    expect(auth.co('TRAM', 'ADMIN')).toBeFalse();
  });

  it('gan token cho server, KHONG gui token cho card-bridge', async () => {
    await dangNhap('NHAN_VIEN');
    const c = TestBed.inject(HttpClient);
    void firstValueFrom(c.get(SERVER + '/tram/1'));
    expect(http.expectOne(SERVER + '/tram/1').request.headers.get('Authorization')).toBe('Bearer T0K');
    void firstValueFrom(c.get(BRIDGE + '/trang-thai'));
    expect(http.expectOne(BRIDGE + '/trang-thai').request.headers.has('Authorization')).toBeFalse();
  });

  it('server tra 401 thi dang xuat', async () => {
    await dangNhap('NHAN_VIEN');
    const c = TestBed.inject(HttpClient);
    firstValueFrom(c.get(SERVER + '/the')).catch(() => undefined);
    http.expectOne(SERVER + '/the').flush({ ok: false }, { status: 401, statusText: 'Unauthorized' });
    await Promise.resolve();
    expect(auth.daDangNhap()).toBeFalse();
  });

  it('chan trang theo vai tro', async () => {
    const router = TestBed.inject(Router);
    const chay = (g: ReturnType<typeof canVaiTro>) =>
      TestBed.runInInjectionContext(() => g({} as never, {} as never));
    expect(router.serializeUrl(chay(canVaiTro('ADMIN')) as never)).toBe('/dang-nhap');
    await dangNhap('TRAM');
    expect(chay(canVaiTro('TRAM', 'ADMIN'))).toBeTrue();
    expect(router.serializeUrl(chay(canVaiTro('NHAN_VIEN', 'ADMIN')) as never)).toBe('/tram');
  });
});
