import { ServerService, hexSangBase64, tinhTien, whToiDa } from './server.service';

describe('server.service', () => {
  it('cong thuc tinh tien lam tron xuong', () => {
    expect(tinhTien(3500, 3858, 0)).toBe(13503);
    expect(tinhTien(3500, 3858, 5)).toBe(12827);
    expect(tinhTien(1, 3858, 10)).toBe(3);
    expect(tinhTien(0, 3858, 0)).toBe(0);
  });

  it('wh toi da khong vuot so du', () => {
    for (const [soDu, gia, giam] of [[60000, 3858, 0], [10000, 3858, 5], [1, 3858, 10], [0, 3858, 0]]) {
      const wh = whToiDa(soDu, gia, giam);
      expect(tinhTien(wh, gia, giam)).toBeLessThanOrEqual(soDu);
      expect(tinhTien(wh + 1, gia, giam)).toBeGreaterThan(soDu);
    }
  });

  it('hex sang base64', () => {
    expect(hexSangBase64('C1C1')).toBe(btoa('\xC1\xC1'));
  });

  it('nguyen tac I: khong ham nao cua ServerService nhan PIN', () => {
    const nguon = ServerService.toString();
    expect(nguon.toLowerCase()).not.toMatch(/\bpin\b|\bpuk\b/);
  });
});
