package thesac.backend;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * So khoa cong khai cua cac the da phat hanh: ma the -> modulus RSA-1024 (128 byte).
 * Moc 2: giu trong RAM (tat backend la mat; the JCIDE se bao "chua dang ky" toi khi phat hanh lai).
 * Moc 3: thay bang bang `the` trong MySQL cua server.
 */
class SoKhoaThe {
    private final Map<String, byte[]> khoa = new ConcurrentHashMap<>();

    void luu(String maThe, byte[] modulus) { khoa.put(maThe, modulus.clone()); }

    /** null neu chua dang ky. */
    byte[] lay(String maThe) {
        byte[] m = khoa.get(maThe);
        return m == null ? null : m.clone();
    }

    void xoa(String maThe) { khoa.remove(maThe); }
}
