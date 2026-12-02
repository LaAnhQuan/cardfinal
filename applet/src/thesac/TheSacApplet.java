package thesac;

import javacard.framework.*;

// Applet the sac xe dien. Phan 1a: GET_STATUS, ISSUE, GET_PUBKEY.
public class TheSacApplet extends Applet implements Ma
{
	private byte trangThai;      // CHUA_PHAT_HANH ... KHOA_HAN
	private byte[] maThe;
	private MatMa matMa;
	private QuanLyPin quanLyPin;

	private TheSacApplet()
	{
		trangThai = CHUA_PHAT_HANH;
		maThe = new byte[DAI_MA_THE];
		matMa = new MatMa();
		quanLyPin = new QuanLyPin(matMa);
	}

	public static void install(byte[] bArray, short bOffset, byte bLength)
	{
		new TheSacApplet().register(bArray, (short) (bOffset + 1), bArray[bOffset]);
	}

	public void process(APDU apdu)
	{
		if (selectingApplet()) return;

		byte[] buf = apdu.getBuffer();
		if (buf[ISO7816.OFFSET_CLA] != CLA) ISOException.throwIt(ISO7816.SW_CLA_NOT_SUPPORTED);

		switch (buf[ISO7816.OFFSET_INS]) {
		case INS_GET_STATUS: layTrangThai(apdu, buf); break;
		case INS_ISSUE:      phatHanh(apdu, buf);     break;
		case INS_GET_PUBKEY: layKhoaCongKhai(apdu, buf); break;
		default: ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
		}
	}

	// GET_STATUS: 25 byte, khong can PIN.
	// trang thai | lan PIN | lan PUK | hang | ma the 8 | co phien | counter 4 | ma lenh nap 8
	private void layTrangThai(APDU apdu, byte[] buf)
	{
		Util.arrayFillNonAtomic(buf, (short) 0, DAI_STATUS, (byte) 0);
		if (trangThai != CHUA_PHAT_HANH) {  // the trang: tra toan 0
			buf[0] = trangThai;
			buf[1] = quanLyPin.soLanPin();
			buf[2] = quanLyPin.soLanPuk();
			// buf[3] hang, buf[12] co phien, counter, ma lenh nap: phan 1d, 1e
			Util.arrayCopyNonAtomic(maThe, (short) 0, buf, (short) 4, DAI_MA_THE);
		}
		apdu.setOutgoingAndSend((short) 0, DAI_STATUS);
	}

	// ISSUE: bien the trang thanh the cua khach.
	private void phatHanh(APDU apdu, byte[] buf)
	{
		// 1. Kiem tra theo dung thu tu, chua ghi gi
		if (trangThai != CHUA_PHAT_HANH) ISOException.throwIt(SW_SAI_TRANG_THAI);
		if ((short) (buf[ISO7816.OFFSET_LC] & 0xFF) != DAI_ISSUE) ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
		nhanDu(apdu, DAI_ISSUE);

		short d = ISO7816.OFFSET_CDATA;
		if (buf[d] != (byte) 'E' || buf[(short) (d + 1)] != (byte) 'V'
			|| !QuanLyPin.laChuSo(buf, (short) (d + 2), (short) 6)) ISOException.throwIt(SW_DU_LIEU_SAI);
		if (!QuanLyPin.laChuSo(buf, (short) (d + VT_PIN), DAI_PIN)
			|| !QuanLyPin.laChuSo(buf, (short) (d + VT_PUK), DAI_PUK)) ISOException.throwIt(SW_DU_LIEU_SAI);

		// 2. Ghi. Mat dien giua chung thi the van trang va ISSUE lai duoc,
		//    vi trang thai doi o buoc cuoi cung.
		Util.arrayCopy(buf, (short) (d + VT_MA_THE), maThe, (short) 0, DAI_MA_THE);
		matMa.datKhoaServer(buf, (short) (d + VT_KHOA_SV));
		quanLyPin.khoiTao(buf, (short) (d + VT_PIN), (short) (d + VT_PUK));
		Util.arrayFillNonAtomic(buf, (short) (d + VT_PIN), (short) (DAI_PIN + DAI_PUK), (byte) 0);
		matMa.sinhKhoaThe();

		trangThai = CHO_DOI_PIN; // buoc cuoi
	}

	// GET_PUBKEY: modulus 128 byte cua khoa cong khai cua the.
	private void layKhoaCongKhai(APDU apdu, byte[] buf)
	{
		if (trangThai == CHUA_PHAT_HANH) ISOException.throwIt(SW_SAI_TRANG_THAI);
		short n = matMa.layKhoaCongKhai(buf, (short) 0);
		apdu.setOutgoingAndSend((short) 0, n);
	}

	// Nhan du 'dai' byte du lieu vao buf tu vi tri OFFSET_CDATA
	private void nhanDu(APDU apdu, short dai)
	{
		short tong = apdu.setIncomingAndReceive();
		while (tong < dai) {
			short n = apdu.receiveBytes((short) (ISO7816.OFFSET_CDATA + tong));
			if (n <= 0) ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
			tong = (short) (tong + n);
		}
	}
}
