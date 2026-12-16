package thesac.server;

/** Loi nghiep vu tra cho giao dien: ma HTTP + cau bao tieng Viet. */
public final class LoiNghiepVu extends RuntimeException {
    public final int http;

    public LoiNghiepVu(int http, String loi) {
        super(loi);
        this.http = http;
    }

    public static LoiNghiepVu saiDuLieu(String loi) { return new LoiNghiepVu(400, loi); }

    public static LoiNghiepVu khongCo(String loi) { return new LoiNghiepVu(404, loi); }

    public static LoiNghiepVu xungDot(String loi) { return new LoiNghiepVu(409, loi); }
}
