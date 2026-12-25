/**
 * Cau hinh "may" theo tung tab trinh duyet: tab nay noi voi dau doc (card-bridge) cong nao, la tram so may.
 * Dat bang dia chi: http://localhost:4300/tram?bridge=8091&tram=2 — nho trong sessionStorage (rieng tung tab),
 * nen mo nhieu tab = gia lap nhieu may (quay, tram 1, tram 2...).
 */
const K_BRIDGE = 'thesac.bridge';
const K_TRAM = 'thesac.tram';
export const CONG_MAC_DINH = 8090;

/** Doc ?bridge=&tram= tren dia chi (goi mot lan luc khoi dong). */
export function docThamSoMay(search: string = window.location.search) {
  const q = new URLSearchParams(search);
  const b = q.get('bridge');
  const t = q.get('tram');
  if (b) datMay(Number(b), undefined);
  if (t) datMay(undefined, Number(t));
}

export function datMay(cong?: number, tram?: number) {
  if (cong !== undefined && Number.isInteger(cong) && cong >= 1024 && cong <= 65535)
    sessionStorage.setItem(K_BRIDGE, String(cong));
  if (tram !== undefined && Number.isInteger(tram) && tram >= 1) sessionStorage.setItem(K_TRAM, String(tram));
}

export function congBridge(): number {
  return Number(sessionStorage.getItem(K_BRIDGE) ?? CONG_MAC_DINH);
}

export function bridgeUrl(): string {
  return `http://127.0.0.1:${congBridge()}/api`;
}

export function maTramMay(): number {
  return Number(sessionStorage.getItem(K_TRAM) ?? 1);
}
