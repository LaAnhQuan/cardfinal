package thesac.backend;

import static org.junit.jupiter.api.Assertions.*;

import java.security.Signature;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 7b thu hoi the qua bridge: the cap nonce, test dong vai server ky "EVX1" | ma the | nonce. */
class ThuHoiBridgeTest {
    @BeforeAll
    static void khoa() throws Exception {
        if (KhoiPhucBridgeTest.server == null) KhoiPhucBridgeTest.khoa();
    }

    static String ky(String maThe, String nonceHex) throws Exception {
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initSign(KhoiPhucBridgeTest.server.getPrivate());
        s.update("EVX1".getBytes());
        s.update(maThe.getBytes());
        s.update(Hex.tu(nonceHex));
        return Hex.sang(s.sign());
    }

    private static DichVuThe theCoTien() {
        DichVuThe dv = DichVuTheTest.moi();
        dv.phatHanh("001260000011", KhoiPhucBridgeTest.modServerHex);
        dv.xacThucPin("111111");
        dv.doiPin("111111", "654321");
        dv.ghiHoSo(DichVuTheTest.hoSoMau());
        return dv;
    }

    @Test
    void thuHoiXongLaTheTrangPhatHanhLaiDuoc() throws Exception {
        DichVuThe dv = theCoTien();
        Map<String, Object> n = dv.layNonceThuHoi();
        assertEquals("001260000011", n.get("maThe"));
        assertEquals(32, ((String) n.get("nonce")).length());
        dv.thuHoi(ky("001260000011", (String) n.get("nonce")));
        assertEquals(0, dv.trangThai().get("trangThai"));
        assertNull(dv.trangThai().get("maThe"));
        dv.phatHanh("001260000029", KhoiPhucBridgeTest.modServerHex);
        assertEquals("001260000029", dv.trangThai().get("maThe"));
    }

    @Test
    void chuKySai409VaTheGiuNguyen() throws Exception {
        DichVuThe dv = theCoTien();
        Map<String, Object> n = dv.layNonceThuHoi();
        LoiThe e = DichVuTheTest.loi(() -> dv.thuHoi(ky("001260000029", (String) n.get("nonce"))));
        assertEquals(409, e.http);
        assertEquals("6982", e.sw);
        assertEquals("001260000011", dv.trangThai().get("maThe"));
        assertEquals(400, DichVuTheTest.loi(() -> dv.thuHoi("1234")).http);
        assertEquals(409, DichVuTheTest.loi(() -> DichVuTheTest.moi().layNonceThuHoi()).http);
    }
}
