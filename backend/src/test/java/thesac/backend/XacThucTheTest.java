package thesac.backend;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Moc 2: xac thuc the bang RSA (the ky so ngau nhien, backend kiem bang khoa cong khai da luu). */
class XacThucTheTest {

    @Test
    void theThatSauPhatHanh() {
        DichVuThe dv = DichVuTheTest.moi();
        dv.phatHanh("001260000011");
        Map<String, Object> kq = dv.xacThucThe();
        assertEquals(true, kq.get("thatThe"));
        assertEquals("001260000011", kq.get("maThe"));
    }

    @Test
    void khongCanPin() {
        DichVuThe dv = DichVuTheTest.moi();
        dv.phatHanh("001260000011");
        dv.rutThe(); // cam lai, chua nhap PIN
        assertEquals(true, dv.xacThucThe().get("thatThe"));
    }

    @Test
    void chuaDangKyKhiSoKhongCoKhoa() {
        DichVuThe dv = DichVuTheTest.moi();
        dv.phatHanh("001260000011");
        dv.soKhoa().xoa("001260000011");
        Map<String, Object> kq = dv.xacThucThe();
        assertEquals(false, kq.get("thatThe"));
        assertEquals("Thẻ chưa đăng ký với hệ thống", kq.get("lyDo"));
    }

    @Test
    void khoaKhacThiChuKySai() {
        DichVuThe dv = DichVuTheTest.moi();
        dv.phatHanh("001260000011");
        byte[] gia = new byte[128];
        Arrays.fill(gia, (byte) 0xB7);
        gia[127] |= 1;
        dv.soKhoa().luu("001260000011", gia); // gia nhu khoa da luu la cua the khac
        Map<String, Object> kq = dv.xacThucThe();
        assertEquals(false, kq.get("thatThe"));
        assertEquals("Chữ ký sai — thẻ giả", kq.get("lyDo"));
    }

    @Test
    void theTrangBaoLoi() {
        DichVuThe dv = DichVuTheTest.moi();
        assertEquals(409, DichVuTheTest.loi(dv::xacThucThe).http);
    }

    @Test
    void kiemChuKyDungChuan() throws Exception {
        // Ham kiem cua backend phai chap nhan chu ky "SHA256withRSA" chuan cua JDK
        java.security.KeyPairGenerator g = java.security.KeyPairGenerator.getInstance("RSA");
        g.initialize(1024);
        java.security.KeyPair kp = g.generateKeyPair();
        byte[] mod = DichVuThe.khongDau128(((java.security.interfaces.RSAPublicKey) kp.getPublic()).getModulus());
        byte[] r = new byte[16];
        byte[] m = DichVuThe.thongDiepXacThuc("001260000094", r);
        java.security.Signature s = java.security.Signature.getInstance("SHA256withRSA");
        s.initSign(kp.getPrivate());
        s.update(m);
        assertTrue(DichVuThe.kiemChuKy(mod, m, s.sign()));
        assertFalse(DichVuThe.kiemChuKy(mod, DichVuThe.thongDiepXacThuc("001260000086", r), s.sign()));
    }

    // ----- Hop 16/12: server sinh challenge, bridge chi chuyen xuong the -----

    @Test
    void kyThachThucCuaServerVaKiemDuocBangKhoaCongKhai() {
        DichVuThe dv = DichVuTheTest.moi();
        dv.phatHanh("001260000011");
        byte[] mod = Hex.tu((String) dv.khoaCongKhai().get("modulus")); // server luu khoa nay trong MySQL
        dv.rutThe(); // khong can PIN
        String r = "00112233445566778899AABBCCDDEEFF";
        Map<String, Object> kq = dv.kyThachThuc(r);
        assertEquals("001260000011", kq.get("maThe"));
        byte[] chuKy = Hex.tu((String) kq.get("chuKy"));
        assertEquals(128, chuKy.length);
        assertTrue(DichVuThe.kiemChuKy(mod, DichVuThe.thongDiepXacThuc("001260000011", Hex.tu(r)), chuKy));
        // chu ky khong dung cho R khac (chong phat lai)
        assertFalse(DichVuThe.kiemChuKy(mod, DichVuThe.thongDiepXacThuc("001260000011", new byte[16]), chuKy));
    }

    @Test
    void kyThachThucSaiDinhDangHoacTheTrang() {
        DichVuThe dv = DichVuTheTest.moi();
        assertEquals(409, DichVuTheTest.loi(() -> dv.kyThachThuc("00112233445566778899AABBCCDDEEFF")).http);
        dv.phatHanh("001260000011");
        assertEquals(400, DichVuTheTest.loi(() -> dv.kyThachThuc("abcd")).http);
        assertEquals(400, DichVuTheTest.loi(() -> dv.kyThachThuc("zz")).http);
        assertEquals(400, DichVuTheTest.loi(() -> dv.kyThachThuc(null)).http);
    }
}
