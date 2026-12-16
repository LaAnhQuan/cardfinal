package thesac.server.dich_vu;

import thesac.server.LoiNghiepVu;

/**
 * Chi phi sac: soTien = floor(wh * giaKwh * (100 - phanTramGiam) / 100000).
 * Tinh bang long, NHAN HET roi moi chia mot lan (chia tung buoc se lam tron sai).
 * Wh < 2^32 (4 byte tren the) nen voi gia <= ~21 trieu d/kWh tich khong tran long; vuot thi bao loi thay vi tran.
 */
public final class TinhTien {
    private static final long WH_TOI_DA = 0xFFFF_FFFFL;

    private TinhTien() {}

    public static long soTien(long wh, long giaKwh, int phanTramGiam) {
        if (wh < 0 || wh > WH_TOI_DA) throw LoiNghiepVu.saiDuLieu("Wh phải trong khoảng 0 – " + WH_TOI_DA);
        if (giaKwh < 0) throw LoiNghiepVu.saiDuLieu("Giá điện không được âm");
        if (phanTramGiam < 0 || phanTramGiam > 100) throw LoiNghiepVu.saiDuLieu("Phần trăm giảm phải trong 0 – 100");
        try {
            long tich = Math.multiplyExact(Math.multiplyExact(wh, giaKwh), 100L - phanTramGiam);
            return tich / 100_000L;
        } catch (ArithmeticException e) {
            throw LoiNghiepVu.saiDuLieu("Số tiền quá lớn, không tính được");
        }
    }
}
