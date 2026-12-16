# Luồng code hệ thống thẻ sạc xe điện (mốc 1, mốc 2, mốc 3 bước 1)

Tài liệu này đi theo **từng luồng**: bấm nút nào trên web → hàm nào chạy → gọi tiếp hàm nào, ở file nào → thẻ làm gì → kết quả quay về ra sao.

---

## 0. Bức tranh tổng

```
┌──────────────────────┐   HTTP + JSON    ┌──────────────────────────┐   APDU (byte)   ┌──────────────────────┐
│  WEB (Angular)       │ ───────────────→ │  BACKEND (Spring Boot)   │ ──────────────→ │  THẺ (applet Java    │
│  localhost:4300      │ ←─────────────── │  127.0.0.1:8090          │ ←────────────── │  Card)               │
└──────────────────────┘                  └──────────────────────────┘                 └──────────────────────┘
  hiện giao diện,                           đổi yêu cầu web thành                         lưu PIN, hồ sơ, ảnh,
  nhận nút bấm                              lệnh APDU, đổi byte                           kiểm tra PIN, mã hóa
                                            thành JSON
```

### Các file của từng tầng

| Tầng | File | Vai trò |
|---|---|---|
| Web | `web\src\app\quay\quay.component.html` | Giao diện: nút, ô nhập |
| Web | `web\src\app\quay\quay.component.ts` | Xử lý khi bấm nút (`phatHanh()`, `xacThuc()`, `doiPin()`…) |
| Web | `web\src\app\the.service.ts` | Gọi HTTP tới backend (`TheService`) |
| Backend | `backend\...\TheController.java` | Nhận HTTP `/api/...`, trả JSON |
| Backend | `backend\...\DichVuThe.java` | Tạo lệnh APDU, gửi xuống thẻ, đổi kết quả |
| Backend | `backend\...\HoSo.java` | Đổi hồ sơ chữ ⇄ 128 byte |
| Backend | `backend\...\KetNoiThe.java` | "Ổ cắm" chung để gửi APDU |
| Backend | `backend\...\TheJCardSim.java` | Thẻ giả lập (mặc định) |
| Backend | `backend\...\ThePcsc.java` | Thẻ qua đầu đọc: JCIDE hoặc thẻ thật |
| Backend | `backend\...\LoiThe.java` | Đổi mã lỗi thẻ (SW) thành câu tiếng Việt |
| Backend | `backend\...\XuLyLoi.java` | Mọi lỗi → JSON `{ok:false, loi, sw, conLai}` |
| Backend | `backend\...\CauHinhThe.java` | Chọn thẻ sim hay pcsc lúc khởi động |
| Thẻ | `applet\src\thesac\TheSacApplet.java` | Nhận APDU, chia việc theo mã lệnh INS |
| Thẻ | `applet\src\thesac\QuanLyPin.java` | PIN, PUK, khóa K |
| Thẻ | `applet\src\thesac\MatMa.java` | SHA-256, AES, RSA, số ngẫu nhiên |
| Thẻ | `applet\src\thesac\HoSo.java` | Lưu hồ sơ 128 byte và ảnh 8 KB |
| Thẻ | `applet\src\thesac\Ma.java` | Hằng số: mã lệnh, trạng thái, độ dài, mã lỗi |

(`backend\...` = `backend\src\main\java\thesac\backend\`)

---

## 1. Phần chung: mọi luồng đều đi qua đây

Mọi luồng đều theo **cùng một khuôn**. Hiểu phần này trước, các luồng sau chỉ khác tên hàm và mã lệnh.

```
quay.component.ts          the.service.ts          TheController.java        DichVuThe.java            KetNoiThe            TheSacApplet.java
  nút bấm ──→ chay(...) ──→ goi(method, url) ──HTTP──→ @XxxMapping ──→ dv.xxx() ──→ gui(INS,...) ──→ truyen(apdu) ──→ process(apdu)
                                                                                                                          │ switch(INS)
                                                                                                                          ▼
                                                                                                                     hàm xử lý
  hiện kết quả ←── {ok:true,...} ←────────────── return Map ←── byte[] ←── kiểm tra SW ←── byte[] + SW ←───────── gửi byte + 90 00
```

### 1.1 Web: `QuayComponent.chay()` (quay.component.ts)

Mọi nút bấm đều chạy qua hàm này:

```ts
private async chay(viec: () => Promise<string>, xoaO?: () => void) {
  this.dangChay.set(true);                 // khóa các nút trong lúc chờ
  this.thongBao.set(null);
  try {
    this.thongBao.set({ loai: 'ok', noiDung: await viec() });   // chạy việc chính → dòng xanh
  } catch (e) {
    this.baoLoi(e);                                              // lỗi → dòng đỏ
  } finally {
    xoaO?.();                              // xóa ô PIN/PUK (không để PIN nằm lại trên màn hình)
    await this.lamMoi();                   // đọc lại trạng thái thẻ (GET /api/trang-thai)
    this.dangChay.set(false);
  }
}
```

### 1.2 Web: `TheService.goi()` (the.service.ts)

Gửi HTTP tới `http://127.0.0.1:8090/api` và đổi lỗi HTTP thành `LoiBridge`:

```ts
private async goi<T>(method: string, duong: string, body?: unknown): Promise<T> {
  try {
    return await firstValueFrom(this.http.request<T>(method, BRIDGE + duong, { body }));
  } catch (e) {
    if (e instanceof HttpErrorResponse) {
      if (e.status === 0) throw new LoiBridge('Không kết nối được ...');   // backend chưa chạy
      const b = e.error;                       // JSON lỗi từ backend: {ok:false, loi, sw, conLai}
      throw new LoiBridge(b?.loi, b?.sw, b?.conLai, e.status);
    }
    throw e;
  }
}
```

### 1.3 Backend: `TheController` (TheController.java)

Mỗi hàm gắn với một đường dẫn. Spring tự đọc JSON gửi lên thành `Map` và đổi `Map` trả về thành JSON:

```java
@RestController
@RequestMapping("/api")          // mọi đường dẫn bắt đầu bằng /api
class TheController {
    private final DichVuThe dv;   // Spring tự đưa vào (tạo ở CauHinhThe)
    ...
    private static Map<String, Object> ok(Map<String, ?> them) {   // thêm "ok": true vào kết quả
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", true);
        if (them != null) m.putAll(them);
        return m;
    }
}
```

### 1.4 Backend: `DichVuThe.gui()` (DichVuThe.java), trái tim của backend

Mọi lệnh xuống thẻ đều đi qua hàm này:

```java
private byte[] gui(int ins, int p1p2, byte[] data, int le, String khiSaiTrangThai, boolean laPuk) {
    // 1. Ghép APDU: CLA INS P1 P2 [Lc data] [Le]
    int n = data == null ? 0 : data.length;
    byte[] c = new byte[4 + (n > 0 ? 1 + n : 0) + (le >= 0 ? 1 : 0)];
    c[0] = (byte) 0x80;          // CLA: lệnh riêng của ứng dụng
    c[1] = (byte) ins;           // INS: mã lệnh (01, 02, 10, 11, ...)
    c[2] = (byte) (p1p2 >> 8);   // P1
    c[3] = (byte) p1p2;          // P2
    ... chép data, Le ...

    // 2. Gửi xuống thẻ (jCardSim hoặc PC/SC)
    byte[] r = the.truyen(c);

    // 3. Tách SW = 2 byte cuối
    int sw = (r[r.length - 2] & 0xFF) << 8 | (r[r.length - 1] & 0xFF);
    if (sw != 0x9000) throw LoiThe.tuSw(sw, khiSaiTrangThai, laPuk);   // lỗi → ném LoiThe

    // 4. Trả phần dữ liệu (bỏ SW)
    return Arrays.copyOf(r, r.length - 2);
}
```

Có thêm bản ngắn `gui(ins, data, le, ...)` với P1P2 = 0, dùng cho hầu hết các lệnh.

### 1.5 Backend: `KetNoiThe` và 2 cách cài đặt

```java
interface KetNoiThe {
    byte[] truyen(byte[] apdu);   // gửi APDU, nhận phản hồi (gồm SW)
    void rutThe();
    void theMoi();
    String moTa();
}
```

| Lớp | `truyen()` làm gì |
|---|---|
| `TheJCardSim` | `sim.transmitCommand(apdu)`: gọi thẳng vào applet chạy trong bộ nhớ |
| `ThePcsc` | `kenh.transmit(new CommandAPDU(apdu))`: gửi qua đầu đọc (JCIDE/thẻ thật). Lần đầu tự tìm đầu đọc và SELECT applet |

**Chọn lớp nào?** `CauHinhThe.ketNoiThe()` đọc `the.che-do` trong `application.properties` (hoặc tham số `--the.che-do=pcsc`):

```java
@Bean
KetNoiThe ketNoiThe(@Value("${the.che-do:sim}") String cheDo) {
    return switch (cheDo) {
        case "sim"  -> new TheJCardSim();
        case "pcsc" -> new ThePcsc();
        ...
    };
}
```

### 1.6 Backend: lỗi đi đâu? `LoiThe.tuSw()` → `XuLyLoi`

```
thẻ trả 63 C4 → gui() thấy sw ≠ 9000 → LoiThe.tuSw(0x63C4) → new LoiThe(401, "Sai PIN, còn 4 lần", "63C4", 4)
→ ném ra khỏi TheController → XuLyLoi.loiThe() bắt → HTTP 401 {"ok":false,"loi":"Sai PIN, còn 4 lần","sw":"63C4","conLai":4}
→ web: TheService.goi() đổi thành LoiBridge → QuayComponent.baoLoi() → dòng đỏ
```

| SW thẻ trả | HTTP | Câu báo |
|---|---|---|
| `9000` | 200 | (thành công) |
| `63Cx` | 401 | Sai PIN/PUK, còn x lần |
| `6982` | 403 | Chưa nhập PIN |
| `6983` | 403 | PIN đã bị khóa / PUK bị khóa |
| `6985` | 409 | Sai trạng thái (tùy lệnh) |
| `6A80`, `6700` | 400 | Dữ liệu sai / sai độ dài |
| `6A84`, `6B00` | 400 | Ảnh quá lớn / sai vị trí ảnh |

### 1.7 Thẻ: `TheSacApplet.process()` (TheSacApplet.java)

Thẻ nhận MỌI APDU ở đây rồi chia theo byte INS:

```java
public void process(APDU apdu) {
    if (selectingApplet()) return;                      // lệnh SELECT: bỏ qua
    byte[] buf = apdu.getBuffer();                      // buf = các byte APDU vừa nhận
    if (buf[ISO7816.OFFSET_CLA] != CLA) ISOException.throwIt(ISO7816.SW_CLA_NOT_SUPPORTED);  // CLA phải 80

    switch (buf[ISO7816.OFFSET_INS]) {
    case INS_GET_STATUS:    layTrangThai(apdu, buf);   break;   // 01
    case INS_ISSUE:         phatHanh(apdu, buf);       break;   // 02
    case INS_GET_PUBKEY:    layKhoaCongKhai(apdu, buf); break;  // 03
    case INS_VERIFY_PIN:    kiemTraPin(apdu, buf);     break;   // 10
    case INS_CHANGE_PIN:    doiPin(apdu, buf);         break;   // 11
    case INS_UNBLOCK_PIN:   moKhoaPin(apdu, buf);      break;   // 12
    case INS_READ_PROFILE:  docHoSo(apdu, buf);        break;   // 20
    case INS_WRITE_PROFILE: ghiHoSo(apdu, buf);        break;   // 21
    case INS_WRITE_PHOTO:   ghiAnh(apdu, buf);         break;   // 22
    case INS_READ_PHOTO:    docAnh(apdu, buf);         break;   // 23
    default: ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);   // 6D00
    }
}
```

- Hàm xử lý chạy hết mà không ném lỗi → thẻ tự trả `90 00`.
- `ISOException.throwIt(x)` → thẻ dừng ngay và trả SW = x.

Applet có sẵn 3 đối tượng, tạo **một lần** lúc cài applet (constructor):

```java
private TheSacApplet() {
    trangThai = CHUA_PHAT_HANH;
    maThe = new byte[DAI_MA_THE];
    matMa = new MatMa();                  // SHA-256, AES, RSA, random
    quanLyPin = new QuanLyPin(matMa);     // PIN 5 lần, PUK 10 lần, khóa K
    hoSo = new HoSo();                    // 128 byte hồ sơ + 8192 byte ảnh
}
```

---

## 2. Luồng khởi động backend

```
bấm ▶ BackendApplication (IntelliJ) hoặc .\chay.ps1
→ BackendApplication.main() → SpringApplication.run(...)
→ Spring đọc application.properties: cổng 8090, chỉ nghe 127.0.0.1, the.che-do=sim
→ Spring tạo các "bean":
    CauHinhThe.ketNoiThe("sim")       → new TheJCardSim()
                                          → theMoi(): tạo Simulator, cài TheSacApplet, SELECT applet
                                          → applet chạy constructor (mục 1.7): thẻ trắng
    CauHinhThe.dichVuThe(ketNoiThe)   → taoModulusServer(): sinh RSA-1024 tạm của server
                                      → new DichVuThe(the, modulus)
    new TheController(dichVuThe, ketNoiThe)
    CauHinhCors: chỉ cho trang localhost gọi /api
→ Tomcat started on port 8090
```

---

## 3. Luồng đọc trạng thái thẻ (không cần PIN)

**Khi nào chạy:** mở trang, bấm "Đọc lại thẻ", và sau MỌI nút khác (vì `chay()` gọi `lamMoi()` ở cuối).

```
① quay.component.ts   lamMoi()
     this.trangThai.set(await this.the.trangThai());
② the.service.ts       trangThai() → goi('GET', '/trang-thai')
       ─── HTTP GET http://127.0.0.1:8090/api/trang-thai ───→
③ TheController.java   @GetMapping("/trang-thai") trangThai()
     Map m = ok(dv.trangThai());   m.put("cheDo", the.moTa());
④ DichVuThe.java       trangThai()
     byte[] r = gui(0x01, null, 0x19, "", false);       // APDU: 80 01 00 00 19
⑤ KetNoiThe.truyen()   → jCardSim / JCIDE
⑥ TheSacApplet.java    process() → case 01 → layTrangThai()
```

**⑥ Thẻ làm gì:**

```java
private void layTrangThai(APDU apdu, byte[] buf) {
    Util.arrayFillNonAtomic(buf, (short) 0, DAI_STATUS, (byte) 0);   // 25 byte = 0
    if (trangThai != CHUA_PHAT_HANH) {                 // thẻ trắng: trả toàn 0
        buf[0] = trangThai;                            // byte 0: trạng thái
        buf[1] = quanLyPin.soLanPin();                 // byte 1: PIN còn mấy lần
        buf[2] = quanLyPin.soLanPuk();                 // byte 2: PUK còn mấy lần
        Util.arrayCopyNonAtomic(maThe, (short) 0, buf, (short) 4, DAI_MA_THE);   // byte 4–11: mã thẻ
    }
    apdu.setOutgoingAndSend((short) 0, DAI_STATUS);    // gửi 25 byte + 90 00
}
```

**Đi ngược về (④ → ①):**

```java
// DichVuThe.trangThai(), sau khi gui() trả r (25 byte)
int tt = r[0] & 0xFF;
m.put("trangThai", tt);                                   // 2
m.put("tenTrangThai", TEN_TRANG_THAI[tt]);                // "HOAT_DONG"
m.put("lanPin", (int) r[1]);                              // 5
m.put("lanPuk", (int) r[2]);                              // 10
m.put("maThe", tt == 0 ? null : new String(r, 4, 8, US_ASCII));   // "EV000001"
```
→ JSON `{"ok":true,"trangThai":2,"tenTrangThai":"HOAT_DONG","lanPin":5,"lanPuk":10,"maThe":"EV000001","cheDo":"jCardSim (thẻ giả lập)"}`
→ web gán vào signal `trangThai` → ô thẻ trên cùng tự vẽ lại.

---

## 4. Luồng phát hành thẻ

**Nút:** mục "1. Phát hành thẻ" → **Phát hành** (chỉ hiện khi thẻ trắng: `@if (tt() === 0)`).

```
① quay.component.ts   phatHanh()
     const kq = await this.the.phatHanh(this.maThe.trim().toUpperCase());
     this.phatHanhXong.set(kq);                  // hiện phiếu PIN tạm + PUK
② the.service.ts       phatHanh(maThe) → goi('POST', '/phat-hanh', { maThe })
       ─── HTTP POST /api/phat-hanh  {"maThe":"EV000001"} ───→
③ TheController.java   @PostMapping("/phat-hanh") phatHanh(@RequestBody Map v)
     return ok(dv.phatHanh(v.get("maThe")));
④ DichVuThe.java       phatHanh(maThe)
⑤ TheSacApplet.java    process() → case 02 → phatHanh()
⑥                       → MatMa.datKhoaServer(), QuanLyPin.khoiTao(), MatMa.sinhKhoaThe()
```

**④ Backend chuẩn bị dữ liệu:**

```java
synchronized Map<String, Object> phatHanh(String maThe) {
    if (maThe == null || !maThe.matches("EV\\d{6}"))
        throw new LoiThe(400, "Mã thẻ phải có dạng EV + 6 chữ số ...");  // chặn sớm, không gửi xuống thẻ
    String pin = soNgauNhien(6);        // PIN tạm, SecureRandom
    String puk = soNgauNhien(12);       // PUK
    byte[] d = new byte[154];           // mã thẻ 8 | khóa server 128 | PIN 6 | PUK 12
    chep(maThe, d, 0);
    System.arraycopy(modulusServer, 0, d, 8, 128);
    chep(pin, d, 136);
    chep(puk, d, 142);
    gui(0x02, d, -1, "Thẻ này đã được phát hành rồi", false);   // APDU: 80 02 00 00 9A <154 byte>
    return {maThe, pinTam: pin, puk};   // trả về web ĐÚNG 1 LẦN, không lưu ở đâu
}
```

**⑤ Thẻ: `TheSacApplet.phatHanh()`:**

```java
private void phatHanh(APDU apdu, byte[] buf) {
    // 1. Kiểm tra, chưa ghi gì
    if (trangThai != CHUA_PHAT_HANH) ISOException.throwIt(SW_SAI_TRANG_THAI);      // 6985
    if ((buf[ISO7816.OFFSET_LC] & 0xFF) != DAI_ISSUE) ISOException.throwIt(SW_WRONG_LENGTH);  // phải 154
    nhanDu(apdu, DAI_ISSUE);                 // nhận đủ 154 byte vào buf
    ... kiểm tra mã thẻ "EV" + 6 số, PIN/PUK toàn chữ số → sai: 6A80

    // 2. Ghi
    Util.arrayCopy(buf, d + VT_MA_THE, maThe, 0, DAI_MA_THE);     // lưu mã thẻ
    matMa.datKhoaServer(buf, d + VT_KHOA_SV);                      // lưu khóa công khai server
    quanLyPin.khoiTao(buf, d + VT_PIN, d + VT_PUK);                // ⑥ PIN, PUK, khóa K
    Util.arrayFillNonAtomic(buf, d + VT_PIN, DAI_PIN + DAI_PUK, 0);  // xóa PIN/PUK khỏi bộ đệm
    matMa.sinhKhoaThe();                                           // sinh cặp RSA-1024 của thẻ

    trangThai = CHO_DOI_PIN;   // BƯỚC CUỐI: mất điện trước dòng này thì thẻ vẫn trắng, phát hành lại được
}
```

**⑥ `QuanLyPin.khoiTao()`: tạo PIN, PUK và khóa K:**

```java
void khoiTao(byte[] buf, short vtPin, short vtPuk) {
    pin.update(buf, vtPin, DAI_PIN);       // OwnerPIN: 6 số, 5 lần thử
    puk.update(buf, vtPuk, DAI_PUK);       // OwnerPIN: 12 số, 10 lần thử
    matMa.ngauNhien(saltPin, 0, 16);       // salt ngẫu nhiên
    matMa.ngauNhien(saltPuk, 0, 16);
    matMa.ngauNhien(matMa.ram, VT_K, 16);  // K = 16 byte ngẫu nhiên (để mã hóa hồ sơ ở mốc 2)
    matMa.bocK(buf, vtPin, DAI_PIN, saltPin, 0, hopPin, 0);   // hopPin = AES(SHA256(PIN|salt), K)
    matMa.bocK(buf, vtPuk, DAI_PUK, saltPuk, 0, hopPuk, 0);   // hopPuk = AES(SHA256(PUK|salt), K)
    matMa.xoaRam();                        // xóa K khỏi RAM: K chỉ còn ở dạng đã bọc
}
```

`MatMa.bocK()` → `datKhoaTam()` (băm SHA-256 của bí mật + salt, lấy 16 byte đầu làm khóa AES) → `aesEcb.doFinal()` mã hóa K.

**Kết quả về web:** `{"ok":true,"maThe":"EV000001","pinTam":"709742","puk":"031457198606"}` → hiện phiếu → nhân viên bấm "Đã giao cho khách" → `phatHanhXong.set(null)` (phiếu biến mất, không xem lại được).

---

## 5. Luồng kiểm tra PIN

**Nút:** mục "2. Kiểm tra PIN" → **Kiểm tra**.

```
① quay.component.ts   xacThuc()
     await this.the.xacThucPin(this.pin);  this.daXacThuc.set(true);
     (finally: this.pin = '' — xóa ô PIN)
② the.service.ts       xacThucPin(pin) → goi('POST', '/pin/xac-thuc', { pin })
③ TheController.java   @PostMapping("/pin/xac-thuc") → dv.xacThucPin(v.get("pin"))
④ DichVuThe.java       xacThucPin(pin)
     kiemSo(pin, 6, "PIN");                         // phải đúng 6 chữ số, sai → 400, không gửi
     gui(0x10, ascii(pin), -1, THE_KHONG_DUNG, false);   // APDU: 80 10 00 00 06 <6 byte ASCII>
⑤ TheSacApplet.java    case 10 → kiemTraPin()
⑥ QuanLyPin.java       kiemPin() → OwnerPIN.check() → MatMa.moK()
```

**⑤ Thẻ:**

```java
private void kiemTraPin(APDU apdu, byte[] buf) {
    if (trangThai != CHO_DOI_PIN && trangThai != HOAT_DONG && trangThai != KHOA)
        ISOException.throwIt(SW_SAI_TRANG_THAI);                         // 6985
    if (quanLyPin.soLanPin() == 0) ISOException.throwIt(SW_DA_BI_KHOA);  // 6983: hết lần
    kiemDoDai(buf, DAI_PIN);                                             // Lc phải = 6
    nhanDu(apdu, DAI_PIN);

    boolean dung = quanLyPin.kiemPin(buf, ISO7816.OFFSET_CDATA);         // ⑥
    xoaDuLieu(buf, DAI_PIN);                                             // xóa PIN khỏi bộ đệm
    if (!dung) ISOException.throwIt((short) (SW_SAI_PIN | quanLyPin.soLanPin()));  // 63C4, 63C3...
}
```

**⑥ `QuanLyPin.kiemPin()`:**

```java
boolean kiemPin(byte[] buf, short vt) {
    if (!pin.check(buf, vt, DAI_PIN)) return false;    // OwnerPIN tự trừ 1 lần nếu sai
    matMa.moK(buf, vt, DAI_PIN, saltPin, hopPin);      // đúng: mở K vào RAM (ram[64..80))
    return true;                                       // OwnerPIN ghi nhớ "đã xác thực"
}
```

- Đúng → `90 00` → web: "PIN đúng", 🔓.
- Sai → `63C4` → `LoiThe` 401 "Sai PIN, còn 4 lần" → web dòng đỏ, `daXacThuc = false`.
- Sai đủ 5 lần → còn 0 → lần sau `6983` "PIN đã bị khóa, cần mở khóa bằng PUK".

---

## 6. Luồng đổi PIN

**Nút:** mục "3. Đổi PIN" → **Đổi PIN**. Phải **kiểm tra PIN trước** (mục 5).

```
① quay.component.ts   doiPin()
     if (this.pinMoi !== this.pinMoi2) throw new LoiBridge('Hai lần nhập PIN mới không khớp');  // dừng ở web
     await this.the.doiPin(this.pinCu, this.pinMoi);
     (finally: xóa 3 ô PIN)
② the.service.ts       doiPin(pinCu, pinMoi) → goi('POST', '/pin/doi', { pinCu, pinMoi })
③ TheController.java   @PostMapping("/pin/doi") → dv.doiPin(v.get("pinCu"), v.get("pinMoi"))
④ DichVuThe.java       doiPin()
     kiemSo(pinCu, 6, ...); kiemSo(pinMoi, 6, ...);
     if (pinCu.equals(pinMoi)) throw new LoiThe(400, "PIN mới phải khác PIN cũ");
     gui(0x11, ascii(pinCu + pinMoi), -1, ...);     // APDU: 80 11 00 00 0C <cũ 6><mới 6>
⑤ TheSacApplet.java    case 11 → doiPin()
⑥ QuanLyPin.java       kiemPin() (PIN cũ) → datPinMoi() (PIN mới)
```

**⑤ Thẻ:**

```java
private void doiPin(APDU apdu, byte[] buf) {
    if (trangThai != CHO_DOI_PIN && trangThai != HOAT_DONG) ISOException.throwIt(SW_SAI_TRANG_THAI);
    if (!quanLyPin.daXacThuc()) ISOException.throwIt(SW_CHUA_XAC_THUC);   // 6982: chưa kiểm tra PIN
    kiemDoDai(buf, 12);
    nhanDu(apdu, 12);

    short cu = ISO7816.OFFSET_CDATA, moi = cu + 6;
    if (!laChuSo(buf, moi, 6) || PIN mới == PIN cũ) { xóa; ISOException.throwIt(SW_DU_LIEU_SAI); }  // 6A80
    if (!quanLyPin.kiemPin(buf, cu)) { xóa; ISOException.throwIt(SW_SAI_PIN | soLanPin()); }      // kiểm lại PIN cũ
    quanLyPin.datPinMoi(buf, moi);                                // ⑥
    xoaDuLieu(buf, 12);
    if (trangThai == CHO_DOI_PIN) trangThai = HOAT_DONG;          // lần đầu đổi: thẻ bắt đầu hoạt động
}
```

**⑥ `QuanLyPin.datPinMoi()`: đổi PIN an toàn khi mất điện:**

```java
void datPinMoi(byte[] buf, short vt) {
    // K đang nằm trong RAM (do kiemPin vừa mở)
    matMa.ngauNhien(ram, VT_SALT_MOI, 16);                               // salt mới (trong RAM)
    matMa.bocK(buf, vt, DAI_PIN, ram, VT_SALT_MOI, ram, VT_HOP_MOI);     // bọc K bằng PIN mới (trong RAM)

    JCSystem.beginTransaction();               // ── GIAO DỊCH: hoặc ghi đủ cả 3, hoặc không ghi gì
    Util.arrayCopy(ram, VT_SALT_MOI, saltPin, 0, 16);
    Util.arrayCopy(ram, VT_HOP_MOI, hopPin, 0, 16);
    pin.update(buf, vt, DAI_PIN);
    JCSystem.commitTransaction();              // ──

    Util.arrayFillNonAtomic(ram, VT_SALT_MOI, 32, 0);   // xóa nháp
    pin.check(buf, vt, DAI_PIN);                         // vẫn ở trạng thái đã xác thực
}
```

Vì sao cần giao dịch? Nếu mất điện sau khi đổi PIN nhưng trước khi lưu K bọc bằng PIN mới, thì PIN mới mở K ra sẽ sai, và hồ sơ đã mã hóa (mốc 2) mất vĩnh viễn. Giao dịch bảo đảm 3 thứ đổi cùng lúc.

**Kết quả:** `90 00` → web: "Đã đổi PIN. Thẻ chuyển sang Đang hoạt động." → `lamMoi()` đọc lại trạng thái → ô thẻ hiện "Đang hoạt động".

---

## 7. Luồng quên PIN: mở khóa bằng PUK

**Nút:** mục "4. Quên PIN" → **Mở khóa**. Không cần PIN.

```
quay.component.ts moKhoa() → the.service.ts moKhoaPin(puk, pinMoi) → POST /api/pin/mo-khoa
→ TheController → DichVuThe.moKhoaPin(): kiemSo(puk,12), kiemSo(pinMoi,6)
     gui(0x12, ascii(puk + pinMoi), -1, ..., laPuk = true)   // APDU: 80 12 00 00 12 <PUK 12><PIN mới 6>
→ TheSacApplet.moKhoaPin()
     nếu PUK đã hết lần → trangThai = KHOA_HAN, 6983
     quanLyPin.kiemPuk(PUK)          // đúng: mở K bằng hopPuk
        sai → còn 0 lần → trangThai = KHOA_HAN (khóa vĩnh viễn); trả 63Cx
     quanLyPin.datPinMoi(PIN mới)    // giống đổi PIN; OwnerPIN.update đặt lại 5 lần thử
```

`laPuk = true` để `LoiThe.tuSw()` báo "Sai **PUK**" thay vì "Sai PIN".

---

## 8. Luồng ghi và đọc hồ sơ

### 8.1 Ghi hồ sơ (nút "Ghi lên thẻ")

```
① quay.component.ts   ghiHoSo()
     await this.the.ghiHoSo(this.hoSo);      // 5 trường chữ
     await this.the.ghiAnh(this.anh());      // ảnh (mục 9)
② the.service.ts       ghiHoSo(hoSo) → goi('PUT', '/ho-so', hoSo)
       ─── PUT /api/ho-so {"hoTen":"Nguyễn Văn Á","soDienThoai":"0912345678",...} ───→
③ TheController.java   @PutMapping("/ho-so") → dv.ghiHoSo(v)
④ DichVuThe.java       ghiHoSo(hoSo) → gui(0x21, HoSo.sangByte(hoSo), -1, ...)   // 80 21 00 00 80 <128 byte>
⑤ HoSo.java (backend)  sangByte(): chữ → 128 byte
⑥ TheSacApplet.java    case 21 → ghiHoSo() → HoSo.ghi() (applet)
```

**⑤ `HoSo.sangByte()` (backend):**

```java
static byte[] sangByte(Map<String, String> m) {
    byte[] r = new byte[128];                         // toàn 0
    int vt = 0;
    for (int i = 0; i < 5; i++) {                     // hoTen 64 | soDienThoai 16 | bienSo 16 | loaiXe 16 | congSac 16
        String v = m.get(TRUONG[i]) ... trim();
        byte[] b = v.getBytes(UTF_8);                 // "Á" → C3 81 (2 byte)
        if (b.length > DAI[i]) throw new LoiThe(400, TEN[i] + " quá dài ...");
        System.arraycopy(b, 0, r, vt, b.length);      // chép vào đúng ô, phần thừa giữ 0
        vt += DAI[i];
    }
    return r;
}
```

**⑥ Thẻ:**

```java
private void ghiHoSo(APDU apdu, byte[] buf) {
    if (trangThai != CHO_DOI_PIN && trangThai != HOAT_DONG) ISOException.throwIt(SW_SAI_TRANG_THAI);
    if (!quanLyPin.daXacThuc()) ISOException.throwIt(SW_CHUA_XAC_THUC);   // 6982
    kiemDoDai(buf, DAI_HO_SO);                                            // phải 128
    nhanDu(apdu, DAI_HO_SO);
    hoSo.ghi(buf, ISO7816.OFFSET_CDATA);
}
// HoSo.ghi(): Util.arrayCopy(buf, vt, duLieu, 0, 128)  — arrayCopy có giao dịch: mất điện thì giữ bản cũ
```

### 8.2 Đọc hồ sơ (nút "Đọc từ thẻ")

```
quay.component.ts docHoSo()
     this.hoSo = await this.the.docHoSo();      // điền lại 5 ô
     this.anh.set(await this.the.docAnh());     // ảnh (mục 9)
→ the.service.ts docHoSo() → GET /api/ho-so → lấy .hoSo
→ TheController @GetMapping("/ho-so") → ok(Map.of("hoSo", dv.docHoSo()))
→ DichVuThe.docHoSo() → HoSo.tuByte(gui(0x20, null, 0x80, "Chưa đọc được hồ sơ: ...", false))   // 80 20 00 00 80
→ TheSacApplet.docHoSo()
     if (trangThai != HOAT_DONG) → 6985      // CHỜ ĐỔI PIN không đọc được (PIN tạm nhân viên biết)
     if (!daXacThuc()) → 6982
     hoSo.doc(buf, 0) → gửi 128 byte
← HoSo.tuByte(): mỗi ô đếm đến byte 0 đầu tiên → new String(..., UTF_8)
← {"ok":true,"hoSo":{"hoTen":"Nguyễn Văn Á",...}}
```

---

## 9. Luồng ghi và đọc ảnh đại diện

Ảnh tối đa 8192 byte, mà một APDU chỉ chở được 255 byte, nên backend **chia thành gói 240 byte** và dùng **P1P2 = vị trí** trong ảnh.

### 9.1 Chọn ảnh (chỉ trên web, chưa gửi gì)

```
quay.component.html  <input type="file" (change)="chonAnh($event)">
→ quay.component.ts  chonAnh() → nenAnh(tep)
     createImageBitmap(tep)            // không phải ảnh → "Tệp này không phải ảnh"
     vẽ lên canvas 96×120, cắt giữa theo tỉ lệ 4:5
     thử JPEG chất lượng 0.9, 0.8, ... đến khi ≤ 8192 byte
     → base64 → this.anh.set(...)      // ô ảnh hiện xem trước, "Đang dùng x/8192 byte"
```

### 9.2 Ghi ảnh (cùng nút "Ghi lên thẻ")

```
the.service.ts ghiAnh(anh) → PUT /api/anh {"anh":"<base64>"}
→ TheController @PutMapping("/anh") → dv.ghiAnh(v.get("anh"))
→ DichVuThe.ghiAnh():
     a = Base64.decode(...)                  // hỏng → 400
     a.length > 8192 → 400 "Ảnh quá lớn"
     không bắt đầu FF D8 → 400 "Ảnh phải là JPEG"
     a rỗng → gui(0x22, vt=0, không data)   // xóa ảnh
     for (vt = 0; vt < a.length; vt += 240)
         gui(0x22, vt, a[vt .. vt+240], ...)   // 80 22 <P1P2 = vt> <Lc> <gói>
→ TheSacApplet.ghiAnh():
     kiểm tra trạng thái, PIN (giống ghiHoSo)
     vt = P1P2;  vt < 0 → 6B00
     nhận gói
     vt + n > 8192 → 6A84
     vt > độ dài ảnh hiện có → 6B00   // không cho ghi nhảy cóc
→ HoSo.ghiAnh(vt, buf, ...) (applet):
     if (vt == 0) doDaiAnh = 0;          // gói đầu = bắt đầu ảnh mới
     chép gói vào anh[vt...]
     doDaiAnh = max(doDaiAnh, vt + n)
```

### 9.3 Đọc ảnh (cùng nút "Đọc từ thẻ")

```
the.service.ts docAnh() → GET /api/anh
→ DichVuThe.docAnh():
     for (vt = 0; ; vt += 240) {
         goi = gui(0x23, vt, null, 240, ...)    // 80 23 <P1P2 = vt> F0
         ghép goi vào kết quả
         if (goi.length < 240) break;           // thẻ trả ít hơn 240 = hết ảnh
     }
     → base64
→ TheSacApplet.docAnh():
     trạng thái HOAT_DONG + đã xác thực
     le = apdu.setOutgoing()               // số byte xin (240)
     n = hoSo.docAnh(vt, buf, 0, le)       // HoSo: chép min(le, doDaiAnh - vt) byte, hết ảnh → 0
     apdu.setOutgoingLength(n); apdu.sendBytes(0, n);
← {"ok":true,"anh":"/9j/4AAQ..."} → web: anh.set(...) → <img src="data:image/jpeg;base64,...">
```

---

## 10. Luồng rút thẻ / chọn lại applet: tự quên PIN

**Nút:** "Rút thẻ & cắm lại".

```
quay.component.ts rutThe() → POST /api/rut-the → TheController → DichVuThe.rutThe() → the.rutThe()
   TheJCardSim.rutThe(): sim.reset(); sim.selectApplet(aid);
   ThePcsc.rutThe():     ngắt kết nối có reset thẻ; lần gửi sau tự kết nối và SELECT lại
→ Trên thẻ: SELECT applet → TheSacApplet.select() → quanLyPin.dangXuat()
```

```java
public boolean select()  { quanLyPin.dangXuat(); return true; }
public void deselect()   { quanLyPin.dangXuat(); }

// QuanLyPin
void dangXuat() {
    pin.reset();       // OwnerPIN quên trạng thái "đã xác thực"
    puk.reset();
    matMa.xoaRam();    // xóa K khỏi RAM
}
```

`OwnerPIN` chỉ tự quên khi thẻ reset, **không** tự quên khi SELECT lại applet. Vì vậy phải gọi `pin.reset()` trong `select()`. Đây là lỗi đã tìm ra khi chạy trên JCIDE và đã sửa.

**Nút "Đổi thẻ trắng mới"** (chỉ jCardSim): `TheJCardSim.theMoi()` tạo `Simulator` mới và cài lại applet → thẻ trắng, thẻ cũ mất.

---

## 11. Bảng tra nhanh

| Nút trên web | Hàm web (`quay.component.ts`) | HTTP | `TheController` | `DichVuThe` | APDU | Hàm applet |
|---|---|---|---|---|---|---|
| (tự động) / Đọc lại thẻ | `lamMoi()` | `GET /api/trang-thai` | `trangThai()` | `trangThai()` | `80 01` | `layTrangThai()` |
| Phát hành | `phatHanh()` | `POST /api/phat-hanh` | `phatHanh()` | `phatHanh()` | `80 02` | `phatHanh()` → `QuanLyPin.khoiTao()` |
| Kiểm tra (PIN) | `xacThuc()` | `POST /api/pin/xac-thuc` | `xacThucPin()` | `xacThucPin()` | `80 10` | `kiemTraPin()` → `QuanLyPin.kiemPin()` |
| Đổi PIN | `doiPin()` | `POST /api/pin/doi` | `doiPin()` | `doiPin()` | `80 11` | `doiPin()` → `kiemPin()` + `datPinMoi()` |
| Mở khóa (PUK) | `moKhoa()` | `POST /api/pin/mo-khoa` | `moKhoaPin()` | `moKhoaPin()` | `80 12` | `moKhoaPin()` → `kiemPuk()` + `datPinMoi()` |
| Ghi lên thẻ | `ghiHoSo()` | `PUT /api/ho-so` + `PUT /api/anh` | `ghiHoSo()`, `ghiAnh()` | `ghiHoSo()`, `ghiAnh()` | `80 21`, `80 22` ×n | `ghiHoSo()`, `ghiAnh()` |
| Đọc từ thẻ | `docHoSo()` | `GET /api/ho-so` + `GET /api/anh` | `docHoSo()`, `docAnh()` | `docHoSo()`, `docAnh()` | `80 20`, `80 23` ×n | `docHoSo()`, `docAnh()` |
| Rút thẻ & cắm lại | `rutThe()` | `POST /api/rut-the` | `rutThe()` | `rutThe()` | (reset + SELECT) | `select()` → `dangXuat()` |
| Đổi thẻ trắng mới | `theMoi()` | `POST /api/the-moi` | `theMoi()` | `theMoi()` | (thẻ mới) | constructor |
| (gỡ lỗi) | — | `POST /api/apdu` | `apdu()` | `guiTho()` | tùy ý | tùy lệnh |
| (mốc 2) | — | `GET /api/khoa-cong-khai` | `khoaCongKhai()` | `khoaCongKhai()` | `80 03` | `layKhoaCongKhai()` |

## 12. Cách tự lần theo code trong IntelliJ

- **Ctrl + Click** (hoặc **Ctrl + B**) vào tên hàm: nhảy tới chỗ hàm được viết. Ví dụ đứng ở `dv.trangThai()` trong `TheController` → nhảy sang `DichVuThe.trangThai()`.
- **Alt + F7** trên tên hàm: xem tất cả chỗ gọi hàm đó.
- **Ctrl + Shift + F**: tìm chữ trong cả project, ví dụ tìm `0x11` để thấy mọi chỗ dùng lệnh đổi PIN.
- **Đặt breakpoint** (bấm vào lề trái số dòng) trong `DichVuThe.gui()`, chạy backend bằng **Debug** (con bọ) thay vì Run, bấm nút trên web → IntelliJ dừng ở đó, xem được từng byte APDU gửi đi và nhận về.

## 13. Mốc 2: xác thực thẻ bằng RSA và mã hóa AES

### 13.1 Xác thực thẻ (nút "Xác thực thẻ" ở `/quay`)

```text
QuayComponent.xacThucThe()  →  TheService.xacThucThe()  →  POST /api/xac-thuc-the
  → TheController.xacThucThe() → DichVuThe.xacThucThe():
      1. GET_STATUS (01) lấy mã thẻ (thẻ trắng → 409)
      2. sinh R 16 byte bằng SecureRandom
      3. AUTHENTICATE (04) + R  → thẻ: TheSacApplet.xacThuc()
           ram[0..28) = "EVA1" | mã thẻ | R  →  MatMa.ky(): SHA-256, ghép EM PKCS#1 v1.5,
           RSA-NOPAD bằng khóa riêng → 128 byte chữ ký
      4. lấy modulus đã lưu lúc phát hành trong SoKhoaThe (phatHanh() gọi GET_PUBKEY và lưu)
      5. kiemChuKy(): Signature "SHA256withRSA" của JDK
  ← {thatThe:true, maThe} | {thatThe:false, lyDo:"Thẻ chưa đăng ký với hệ thống" | "Chữ ký sai — thẻ giả"}
```

Không cần PIN: đây là xác thực **thẻ**, không phải người. Lệnh không đụng `ram[64..80)` nên K không mất.

### 13.2 Hồ sơ mã hóa

- Ghi (`HoSo.ghi`): sinh IV vào `ram[32..48)` → `MatMa.maCbc()` mã tại chỗ trong bộ đệm APDU →
  một transaction chép IV + bản mã vào `maHoSo` (144 byte), đặt `coHoSo`.
- Đọc (`HoSo.doc`): chép bản mã ra bộ đệm APDU → `MatMa.giaiCbc()`; chưa ghi lần nào → 128 byte 0.
- Khóa AES = K (mở khi VERIFY/UNBLOCK đúng), nạp vào `khoaTam` ngay trước khi dùng, `clearKey()` ngay sau.
  CBC tự làm trên `ALG_AES_BLOCK_128_ECB_NOPAD` (chạy được cả JCIDE và jCardSim).

### 13.3 Ảnh mã hóa

- Vị trí phải là bội của 240; khối `i` là một chuỗi CBC riêng, `IV_i = AES-ECB(K, ivAnh[0..14) | i)`.
- Ghi ở vị trí 0 sinh `ivAnh` mới. Khối lẻ cuối đệm 0 tới bội 16; `doDaiAnh` giữ độ dài thật.
- Backend và web không đổi: backend vốn chia gói 240 byte.

## 14. Mốc 3 bước 1: ví, nạp tiền, phiên sạc

Giờ có **hai** chương trình phía sau trình duyệt:

```
Trình duyệt (Angular 4300)
  ├── TheService    → card-bridge 8090 (backend\) → thẻ      : PIN, ví, phiên trên thẻ
  └── ServerService → server 8080 (server\) → MySQL           : thẻ, lệnh nạp, phiên, biên nhận
```

Server **không** có API nào nhận PIN (`server.service.ts` không có tham số PIN; test `server.service.spec.ts`
kiểm điều này).

### 14.1 Trên thẻ: lớp `Vi` (`applet/src/thesac/Vi.java`)

| Lệnh | Hàm applet (`TheSacApplet`) | Hàm `Vi` | Ghi gì |
|---|---|---|---|
| `30` GET_BALANCE | `layVi` | `layVi` | – |
| `32` TOPUP | `nap` | `nap` | số dư, counter, mã lệnh gần nhất, biên nhận |
| `40` BEGIN_SESSION | `batDauPhien` | `batDau` | cờ phiên, mã phiên, mã trạm, thời điểm |
| `41` END_SESSION | `ketThucPhien` | `ketThuc` | số dư, tổng chi, hạng, counter, cờ phiên, mã phiên cuối, biên nhận |
| `42` GET_SESSION | `layPhien` | `layPhien` | – |
| `43` GET_LAST_RECEIPT | `layBienNhan` | `layBienNhan` | – |

Applet kiểm **trạng thái thẻ, PIN, độ dài**; `Vi` kiểm phần còn lại (gửi lại, mã cũ, số dư). Cách ghi luôn là:

1. Tính mọi thứ trên RAM tạm `tam` (64 byte, mất khi rút thẻ): biên nhận mới `[0..46)`, số dư mới `[46..50)`,
   tổng chi mới `[50..54)`, hạng mới `[54]`.
2. `JCSystem.beginTransaction()` → chỉ `Util.arrayCopy` và gán → `commitTransaction()`. Mất điện giữa chừng thì
   thẻ quay về như trước lệnh: không có chuyện trừ tiền mà không có biên nhận.
3. Sau commit mới chép 174 byte (biên nhận + chữ ký, bước 1 chữ ký toàn 0) ra APDU.

Số 4/8 byte là mảng byte big-endian; `Vi.cong`, `Vi.tru`, `Vi.soSanh` làm phép tính không dấu bằng `short`
(Java Card không có `int`).

**Chống trừ/cộng hai lần:** thẻ nhớ mã lệnh nạp gần nhất và mã phiên vừa đóng. Gửi lại đúng lệnh vừa làm → thẻ
trả lại **đúng biên nhận cũ**, không tính lần nữa. Gửi lại lệnh cũ hơn (biên nhận gần nhất đã là lệnh khác) →
`6A88`.

**Lưới an toàn cuối:** END_SESSION trừ `min(số tiền, số dư)`, nên số dư trên thẻ không bao giờ âm dù web/server
tính sai.

### 14.2 Luồng nạp tiền (`/quay`, mục 6)

```
quay.component.ts napTien()
  1. TheService.bienNhanCuoi()  → GET /api/bien-nhan  → 80 43 (gửi bù biên nhận chưa gửi)
     ServerService.guiBienNhan(hex) → POST /api/bien-nhan (server)
  2. ServerService.taoLenhNap(maThe, soTien, hinhThuc) → POST /api/lenh-nap → maLenh
  3. TheService.xacThucPin(pin) → 80 10 ;  TheService.nap(soTien, maLenh) → POST /api/nap → 80 32 → biên nhận
     (thẻ từ chối có SW → huyLenhNap; mất phản hồi → đọc GET_STATUS, nếu maLenhCuoi = maLenh thì lấy biên nhận)
  4. ServerService.guiBienNhan(hex) → HOP_LE / DA_NHAN / CAN_XEM
```

### 14.3 Luồng sạc (`/tram`, `tram.component.ts`)

```
camThe():  GET_STATUS, gửi biên nhận gần nhất, GET_SESSION (có phiên dở?)
nhapPin(): VERIFY_PIN, GET_BALANCE, đọc ảnh; huỷ phiên server còn ở TAO mà thẻ không có
batDau():  server POST /phien (chặn nếu số dư < 50.000) → bridge BEGIN_SESSION → server /bat-dau
nhip():    mỗi 0,5 s tăng Wh theo công suất × tốc độ; không vượt whToiDa(số dư); 5 s báo /tien-do
dungSac(): server /ket-thuc (tính soTien) → bridge END_SESSION → server /bien-nhan
ketThucPhienDo(): Wh = web còn giữ / whCuoi của server / 0 nếu server không biết phiên
```

Thử kịch bản phiên dở: đang sạc bấm **"Mô phỏng mất kết nối"** → cắm lại thẻ → nhập PIN → "Kết thúc phiên dở".

### 14.4 Server (`server\`)

`api/*Api.java` nhận HTTP → `dich_vu/*` làm nghiệp vụ → `du_lieu/*Repository` ghi MySQL (bảng tạo bằng Flyway
`db/migration/V1__tao_bang.sql`). `DoiSoat` đối chiếu từng biên nhận: trùng từng byte → `DA_NHAN`; cùng counter
khác byte → `CAN_XEM`; số tiền khác lệnh/phiên → vẫn cập nhật số dư theo thẻ (tiền trên thẻ đã đổi) nhưng
`CAN_XEM`; counter nhảy cóc → ghi chú counter thiếu; biên nhận đến muộn không ghi đè số dư mới hơn.

