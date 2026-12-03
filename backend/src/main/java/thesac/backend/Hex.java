package thesac.backend;

final class Hex {
    private Hex() {}

    /** "80 01 00 00" hoac "80010000" -> byte. */
    static byte[] tu(String s) {
        String t = s == null ? "" : s.replaceAll("\\s", "");
        if (t.length() % 2 != 0 || !t.matches("[0-9A-Fa-f]*"))
            throw new IllegalArgumentException("Chuỗi hex không hợp lệ");
        byte[] r = new byte[t.length() / 2];
        for (int i = 0; i < r.length; i++) r[i] = (byte) Integer.parseInt(t.substring(2 * i, 2 * i + 2), 16);
        return r;
    }

    static String sang(byte[] b, int tu, int den) {
        StringBuilder s = new StringBuilder();
        for (int i = tu; i < den; i++) s.append(String.format("%02X", b[i]));
        return s.toString();
    }

    static String sang(byte[] b) { return sang(b, 0, b.length); }
}
