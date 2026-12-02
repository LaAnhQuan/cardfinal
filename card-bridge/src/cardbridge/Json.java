package cardbridge;

import java.util.LinkedHashMap;
import java.util.Map;

/** JSON toi thieu: doc doi tuong phang {"k": "v", ...}, viet Map/String/so/boolean/null. */
final class Json {
    private Json() {}

    /** Doc doi tuong phang. Gia tri chuoi giu nguyen; so/true/false giu dang chu; null -> null. */
    static Map<String, String> doc(String s) {
        return new Doc(s).doiTuong();
    }

    static String viet(Object o) {
        StringBuilder b = new StringBuilder();
        viet(b, o);
        return b.toString();
    }

    private static void viet(StringBuilder b, Object o) {
        if (o == null) b.append("null");
        else if (o instanceof String s) vietChuoi(b, s);
        else if (o instanceof Number || o instanceof Boolean) b.append(o);
        else if (o instanceof Map<?, ?> m) {
            b.append('{');
            boolean dau = true;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (!dau) b.append(',');
                dau = false;
                vietChuoi(b, String.valueOf(e.getKey()));
                b.append(':');
                viet(b, e.getValue());
            }
            b.append('}');
        } else throw new IllegalArgumentException("Khong viet duoc JSON cho " + o.getClass());
    }

    private static void vietChuoi(StringBuilder b, String s) {
        b.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\n' -> b.append("\\n");
                case '\r' -> b.append("\\r");
                case '\t' -> b.append("\\t");
                default -> {
                    if (c < 0x20) b.append(String.format("\\u%04x", (int) c));
                    else b.append(c);
                }
            }
        }
        b.append('"');
    }

    private static final class Doc {
        private final String s;
        private int i;

        Doc(String s) { this.s = s == null ? "" : s; }

        Map<String, String> doiTuong() {
            Map<String, String> m = new LinkedHashMap<>();
            boQua();
            can('{');
            boQua();
            if (xem() == '}') {
                i++;
            } else {
                while (true) {
                    boQua();
                    String k = chuoi();
                    boQua();
                    can(':');
                    boQua();
                    m.put(k, giaTri());
                    boQua();
                    char c = lay();
                    if (c == '}') break;
                    if (c != ',') throw loi();
                }
            }
            boQua();
            if (i != s.length()) throw loi();
            return m;
        }

        private String giaTri() {
            if (xem() == '"') return chuoi();
            int dau = i;
            while (i < s.length() && ",}".indexOf(s.charAt(i)) < 0 && !Character.isWhitespace(s.charAt(i))) i++;
            String t = s.substring(dau, i);
            if (t.equals("null")) return null;
            if (t.equals("true") || t.equals("false") || t.matches("-?\\d+(\\.\\d+)?([eE][+-]?\\d+)?")) return t;
            throw loi();
        }

        private String chuoi() {
            can('"');
            StringBuilder b = new StringBuilder();
            while (true) {
                char c = lay();
                if (c == '"') return b.toString();
                if (c < 0x20) throw loi();
                if (c != '\\') { b.append(c); continue; }
                char e = lay();
                switch (e) {
                    case '"' -> b.append('"');
                    case '\\' -> b.append('\\');
                    case '/' -> b.append('/');
                    case 'b' -> b.append('\b');
                    case 'f' -> b.append('\f');
                    case 'n' -> b.append('\n');
                    case 'r' -> b.append('\r');
                    case 't' -> b.append('\t');
                    case 'u' -> {
                        if (i + 4 > s.length()) throw loi();
                        b.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                        i += 4;
                    }
                    default -> throw loi();
                }
            }
        }

        private void boQua() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }
        private char xem() { if (i >= s.length()) throw loi(); return s.charAt(i); }
        private char lay() { char c = xem(); i++; return c; }
        private void can(char c) { if (lay() != c) throw loi(); }
        private IllegalArgumentException loi() { return new IllegalArgumentException("JSON không hợp lệ (vị trí " + i + ")"); }
    }
}
