import { bridgeUrl, congBridge, datMay, docThamSoMay, maTramMay } from './may';

describe('may (cau hinh tung tab)', () => {
  beforeEach(() => sessionStorage.clear());
  afterEach(() => sessionStorage.clear());

  it('mac dinh: cong 8090, tram 1', () => {
    expect(bridgeUrl()).toBe('http://127.0.0.1:8090/api');
    expect(maTramMay()).toBe(1);
  });

  it('doc ?bridge=&tram= tren dia chi', () => {
    docThamSoMay('?bridge=8091&tram=2');
    expect(congBridge()).toBe(8091);
    expect(bridgeUrl()).toBe('http://127.0.0.1:8091/api');
    expect(maTramMay()).toBe(2);
  });

  it('bo qua gia tri sai', () => {
    docThamSoMay('?bridge=80&tram=-1');
    datMay(99999, 0);
    expect(congBridge()).toBe(8090);
    expect(maTramMay()).toBe(1);
  });
});
