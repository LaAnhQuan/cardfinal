package thesac.backend;

import java.util.List;
import javax.smartcardio.Card;
import javax.smartcardio.CardChannel;
import javax.smartcardio.CardException;
import javax.smartcardio.CardTerminal;
import javax.smartcardio.CardTerminals;
import javax.smartcardio.CommandAPDU;
import javax.smartcardio.TerminalFactory;

/** The that qua PC/SC: dau doc the, hoac dau doc ao cua simulator JCIDE. */
final class ThePcsc implements KetNoiThe {
    private static final byte[] SELECT = Hex.tu("00A4040008" + TheJCardSim.AID_APPLET);
    private Card the;
    private CardChannel kenh;
    private String tenDauDoc;

    @Override
    public synchronized byte[] truyen(byte[] apdu) {
        if (kenh == null) ketNoi();
        try {
            return kenh.transmit(new CommandAPDU(apdu)).getBytes();
        } catch (CardException | IllegalStateException e) {
            dong();
            throw new LoiThe(503, "Mất kết nối với thẻ: " + e.getMessage());
        }
    }

    private void ketNoi() {
        try {
            List<CardTerminal> ds = TerminalFactory.getDefault().terminals().list(CardTerminals.State.CARD_PRESENT);
            if (ds.isEmpty()) throw new LoiThe(503, "Chưa cắm thẻ vào đầu đọc");
            CardTerminal dauDoc = ds.get(0);
            the = dauDoc.connect("*");
            kenh = the.getBasicChannel();
            tenDauDoc = dauDoc.getName();
            byte[] r = kenh.transmit(new CommandAPDU(SELECT)).getBytes();
            int sw = (r[r.length - 2] & 0xFF) << 8 | (r[r.length - 1] & 0xFF);
            if (sw != 0x9000) {
                dong();
                throw new LoiThe(503, String.format("Thẻ không có applet thẻ sạc (SELECT trả %04X)", sw));
            }
        } catch (CardException e) {
            dong();
            throw new LoiThe(503, "Không thấy đầu đọc thẻ: " + e.getMessage());
        }
    }

    /** Ngat ket noi va reset the; lan gui sau se ket noi + SELECT lai. */
    @Override
    public synchronized void rutThe() { dong(); }

    private void dong() {
        if (the != null) {
            try { the.disconnect(true); } catch (Exception ignored) { }
        }
        the = null;
        kenh = null;
    }

    @Override
    public void theMoi() {
        throw new LoiThe(400, "Đang dùng thẻ thật: hãy đổi thẻ khác trên đầu đọc");
    }

    @Override
    public String moTa() { return "PC/SC" + (tenDauDoc == null ? "" : " (" + tenDauDoc + ")"); }
}
