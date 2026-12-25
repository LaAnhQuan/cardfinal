package thesac.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import thesac.server.du_lieu.BangGiaRepository;
import thesac.server.du_lieu.Tram;
import thesac.server.du_lieu.TramRepository;

/** T009: server khoi dong tren database test, Flyway chay V1+V2, Hibernate validate dat, doc duoc tram 1. */
@SpringBootTest
@ActiveProfiles("test")
class KhoiDongTest {
    @Autowired Flyway flyway;
    @Autowired TramRepository tramRepo;
    @Autowired BangGiaRepository bangGiaRepo;

    @Test
    void flywayDaChayV1DenV10() { // V3: nguoi_dung; V4: tram 2; V5: tai khoan chu the; V6: challenge the; V7: khoi phuc; V8: nhat ky, danh sach den; V9: ma the 12 so; V10: cap lai, thu hoi
        var daChay = flyway.info().applied();
        assertEquals(10, daChay.length);
        assertEquals("1", daChay[0].getVersion().getVersion());
        assertEquals("2", daChay[1].getVersion().getVersion());
        assertEquals("3", daChay[2].getVersion().getVersion());
        assertEquals("4", daChay[3].getVersion().getVersion());
        assertEquals("5", daChay[4].getVersion().getVersion());
        assertEquals("6", daChay[5].getVersion().getVersion());
        assertEquals("7", daChay[6].getVersion().getVersion());
    }

    @Test
    void docDuocTram1() {
        Tram t = tramRepo.findById(1).orElseThrow();
        assertEquals("CCS2", t.getLoaiCong());
        assertEquals(60000, t.getCongSuatToiDaW());
        assertFalse(t.getTen().isBlank());
    }

    @Test
    void coBangGiaCcs2VaType2() {
        assertTrue(bangGiaRepo.findAll().stream().anyMatch(g -> g.getLoaiCong().equals("CCS2")));
        assertTrue(bangGiaRepo.findAll().stream().anyMatch(g -> g.getLoaiCong().equals("TYPE2")));
    }

    @Test
    void tram2DungCongType2() {
        Tram t = tramRepo.findById(2).orElseThrow();
        assertEquals("TYPE2", t.getLoaiCong());
        assertEquals(22000, t.getCongSuatToiDaW());
    }
}
