package cardbridge;

import static org.junit.jupiter.api.Assertions.*;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class JsonTest {

    @Test
    void docDoiTuongPhang() {
        Map<String, String> m = Json.doc(" {\"a\" : \"x\\\"y\", \"b\":12, \"c\":null, \"d\":\"\\u1EA0\"} ");
        assertEquals("x\"y", m.get("a"));
        assertEquals("12", m.get("b"));
        assertTrue(m.containsKey("c"));
        assertNull(m.get("c"));
        assertEquals("Ạ", m.get("d"));
    }

    @Test
    void docRong() {
        assertTrue(Json.doc("{}").isEmpty());
    }

    @Test
    void jsonHong() {
        assertThrows(IllegalArgumentException.class, () -> Json.doc("{\"a\":"));
        assertThrows(IllegalArgumentException.class, () -> Json.doc("{\"a\":1} rac"));
        assertThrows(IllegalArgumentException.class, () -> Json.doc("[1]"));
    }

    @Test
    void vietCoThoat() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("s", "a\"b\\c\n");
        m.put("n", 5);
        m.put("t", true);
        m.put("z", null);
        m.put("o", Map.of("k", "v"));
        assertEquals("{\"s\":\"a\\\"b\\\\c\\n\",\"n\":5,\"t\":true,\"z\":null,\"o\":{\"k\":\"v\"}}", Json.viet(m));
    }
}
