package thesac;

import javacard.framework.*;

// Applet the sac xe dien.
// Moc 1: GET_STATUS, ISSUE, GET_PUBKEY, VERIFY/CHANGE PIN, READ/WRITE PROFILE/PHOTO.
// Sau hop 16/12: bo PUK, ISSUE dat PIN mac dinh 111111 (bat doi lan dau).
// Moc 2: AUTHENTICATE (the ky RSA), ho so va anh luu dang ma AES.
// Moc 3 buoc 1: vi (GET_BALANCE, TOPUP chua chu ky), phien sac (BEGIN/END/GET_SESSION), GET_LAST_RECEIPT.
public class TheSacApplet extends Applet implements Ma
{
	private byte trangThai;      // CHUA_PHAT_HANH ... KHOA
	private byte[] maThe;
	private MatMa matMa;
	private QuanLyPin quanLyPin;
	private HoSo hoSo;
	private Vi vi;

	private TheSacApplet()
	{
		trangThai = CHUA_PHAT_HANH;
		maThe = new byte[DAI_MA_THE];
		matMa = new MatMa();
		quanLyPin = new QuanLyPin(matMa);
		hoSo = new HoSo(matMa);
		vi = new Vi(matMa);
	}

	public static void install(byte[] bArray, short bOffset, byte bLength)
	{
		new TheSacApplet().register(bArray, (short) (bOffset + 1), bArray[bOffset]);
	}

	// Moi lan applet duoc chon hoac bo chon: bat nhap lai PIN.
	public boolean select()
	{
		quanLyPin.dangXuat();
		return true;
	}

	public void deselect()
	{
		quanLyPin.dangXuat();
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
		case INS_AUTHENTICATE: xacThuc(apdu, buf);    break;
		case INS_VERIFY_PIN:    kiemTraPin(apdu, buf); break;
		case INS_CHANGE_PIN:    doiPin(apdu, buf);     break;
		case INS_READ_PROFILE:  docHoSo(apdu, buf);    break;
		case INS_WRITE_PROFILE: ghiHoSo(apdu, buf);    break;
		case INS_WRITE_PHOTO:   ghiAnh(apdu, buf);     break;
		case INS_READ_PHOTO:    docAnh(apdu, buf);     break;
		case INS_GET_RECOVERY: layDuPhong(apdu, buf); break;
		case INS_RESTORE_KEY:  khoiPhucKhoa(apdu, buf); break;
		case INS_GET_REVOKE_NONCE: layNonceThuHoi(apdu, buf); break;
		case INS_REVOKE:       thuHoi(apdu, buf);      break;
		case INS_GET_BALANCE:      layVi(apdu, buf);       break;
		case INS_TOPUP:            nap(apdu, buf);         break;
		case INS_BEGIN_SESSION:    batDauPhien(apdu, buf); break;
		case INS_END_SESSION:      ketThucPhien(apdu, buf); break;
		case INS_GET_SESSION:      layPhien(apdu, buf);    break;
		case INS_GET_LAST_RECEIPT: layBienNhan(apdu, buf); break;
		default: ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
		}
	}

	// GET_STATUS 29 byte: trang thai | lan PIN | 0 (giu cho) | hang | ma the 12 | co phien | counter 4 | ma lenh nap 8
	private void layTrangThai(APDU apdu, byte[] buf)
	{
		Util.arrayFillNonAtomic(buf, (short) 0, DAI_STATUS, (byte) 0);
		if (trangThai != CHUA_PHAT_HANH) {  // the trang: tra toan 0
			buf[0] = trangThai;
			buf[1] = quanLyPin.soLanPin();
			Util.arrayCopyNonAtomic(maThe, (short) 0, buf, (short) 4, DAI_MA_THE);
			vi.dienTrangThai(buf); // hang, co phien, counter, ma lenh nap gan nhat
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
		if (!QuanLyPin.laMaThe(buf, (short) (d + VT_MA_THE))) ISOException.throwIt(SW_DU_LIEU_SAI);

		// 2. Ghi. Mat dien giua chung thi the van trang va ISSUE lai duoc,
		//    vi trang thai doi o buoc cuoi cung. Xoa vi, ho so con sot (the thu hoi bi mat dien giua chung).
		vi.xoa();
		hoSo.xoa();
		Util.arrayCopy(buf, (short) (d + VT_MA_THE), maThe, (short) 0, DAI_MA_THE);
		matMa.datKhoaServer(buf, (short) (d + VT_KHOA_SV));
		quanLyPin.khoiTao(); // PIN mac dinh 111111, K moi boc bang khoa tu PIN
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

	// AUTHENTICATE: R 16 byte -> chu ky 128 byte tren "EVA1" | ma the 12 | R (SHA256withRSA).
	// Xac thuc THE (khong phai nguoi) nen khong can PIN; moi trang thai da phat hanh.
	private void xacThuc(APDU apdu, byte[] buf)
	{
		if (trangThai == CHUA_PHAT_HANH) ISOException.throwIt(SW_SAI_TRANG_THAI);
		kiemDoDai(buf, DAI_THACH_THUC);
		nhanDu(apdu, DAI_THACH_THUC);

		byte[] ram = matMa.ram;
		ram[0] = (byte) 'E'; ram[1] = (byte) 'V'; ram[2] = (byte) 'A'; ram[3] = (byte) '1';
		Util.arrayCopyNonAtomic(maThe, (short) 0, ram, (short) 4, DAI_MA_THE);
		Util.arrayCopyNonAtomic(buf, ISO7816.OFFSET_CDATA, ram, (short) (4 + DAI_MA_THE), DAI_THACH_THUC);
		// EM o buf[0..128), chu ky ra buf[128..256)
		short n = (short) (4 + DAI_MA_THE + DAI_THACH_THUC);
		matMa.ky(ram, (short) 0, n, buf, (short) 0, buf, DAI_KHOA_RSA);
		Util.arrayFillNonAtomic(ram, (short) 0, n, (byte) 0);
		apdu.setOutgoingAndSend(DAI_KHOA_RSA, DAI_KHOA_RSA);
	}

	// VERIFY_PIN: PIN 6. Sai tra 63Cx (con x lan); het lan tra 6983.
	private void kiemTraPin(APDU apdu, byte[] buf)
	{
		if (trangThai != CHO_DOI_PIN && trangThai != HOAT_DONG && trangThai != KHOA)
			ISOException.throwIt(SW_SAI_TRANG_THAI);
		if (quanLyPin.soLanPin() == 0) ISOException.throwIt(SW_DA_BI_KHOA);
		kiemDoDai(buf, DAI_PIN);
		nhanDu(apdu, DAI_PIN);

		boolean dung = quanLyPin.kiemPin(buf, ISO7816.OFFSET_CDATA);
		xoaDuLieu(buf, DAI_PIN);
		if (!dung) ISOException.throwIt((short) (SW_SAI_PIN | quanLyPin.soLanPin()));
	}

	// CHANGE_PIN: PIN cu 6 | PIN moi 6. Can da VERIFY. Lan dau doi: CHO_DOI_PIN -> HOAT_DONG.
	private void doiPin(APDU apdu, byte[] buf)
	{
		if (trangThai != CHO_DOI_PIN && trangThai != HOAT_DONG) ISOException.throwIt(SW_SAI_TRANG_THAI);
		if (!quanLyPin.daXacThuc()) ISOException.throwIt(SW_CHUA_XAC_THUC);
		kiemDoDai(buf, (short) (DAI_PIN + DAI_PIN));
		nhanDu(apdu, (short) (DAI_PIN + DAI_PIN));

		short cu = ISO7816.OFFSET_CDATA;
		short moi = (short) (cu + DAI_PIN);
		// PIN moi: 6 chu so, khac PIN cu, khac PIN mac dinh 111111 (khong quay lai PIN ai cung biet)
		if (!QuanLyPin.laChuSo(buf, moi, DAI_PIN)
			|| Util.arrayCompare(buf, cu, buf, moi, DAI_PIN) == 0
			|| Util.arrayCompare(buf, moi, QuanLyPin.PIN_MAC_DINH, (short) 0, DAI_PIN) == 0) {
			xoaDuLieu(buf, (short) (DAI_PIN + DAI_PIN));
			ISOException.throwIt(SW_DU_LIEU_SAI);
		}
		if (!quanLyPin.kiemPin(buf, cu)) {
			xoaDuLieu(buf, (short) (DAI_PIN + DAI_PIN));
			ISOException.throwIt((short) (SW_SAI_PIN | quanLyPin.soLanPin()));
		}
		quanLyPin.datPinMoi(buf, moi);
		xoaDuLieu(buf, (short) (DAI_PIN + DAI_PIN));
		if (trangThai == CHO_DOI_PIN) trangThai = HOAT_DONG;
	}

	// READ_PROFILE: -> 128 byte. Chi o HOAT_DONG, can PIN.
	private void docHoSo(APDU apdu, byte[] buf)
	{
		if (trangThai != HOAT_DONG) ISOException.throwIt(SW_SAI_TRANG_THAI);
		if (!quanLyPin.daXacThuc()) ISOException.throwIt(SW_CHUA_XAC_THUC);
		short n = hoSo.doc(buf, (short) 0);
		apdu.setOutgoingAndSend((short) 0, n);
	}

	// WRITE_PROFILE: 128 byte. O CHO_DOI_PIN (quay ghi luc phat hanh) va HOAT_DONG, can PIN.
	private void ghiHoSo(APDU apdu, byte[] buf)
	{
		if (trangThai != CHO_DOI_PIN && trangThai != HOAT_DONG) ISOException.throwIt(SW_SAI_TRANG_THAI);
		if (!quanLyPin.daXacThuc()) ISOException.throwIt(SW_CHUA_XAC_THUC);
		kiemDoDai(buf, DAI_HO_SO);
		nhanDu(apdu, DAI_HO_SO);
		hoSo.ghi(buf, ISO7816.OFFSET_CDATA);
	}

	// WRITE_PHOTO: P1P2 = vi tri (boi cua 240), du lieu = mot goi anh (toi da 240 byte, moc 2: ma AES).
	// Khong co du lieu va vi tri 0 = xoa anh. Cung trang thai va dieu kien PIN nhu WRITE_PROFILE.
	private void ghiAnh(APDU apdu, byte[] buf)
	{
		if (trangThai != CHO_DOI_PIN && trangThai != HOAT_DONG) ISOException.throwIt(SW_SAI_TRANG_THAI);
		if (!quanLyPin.daXacThuc()) ISOException.throwIt(SW_CHUA_XAC_THUC);
		short vt = Util.getShort(buf, ISO7816.OFFSET_P1);
		if (vt < 0) ISOException.throwIt(ISO7816.SW_WRONG_P1P2);

		short n = apdu.setIncomingAndReceive();
		if (n > 0) {
			short dai = (short) (buf[ISO7816.OFFSET_LC] & 0xFF);
			while (n < dai) {
				short them = apdu.receiveBytes((short) (ISO7816.OFFSET_CDATA + n));
				if (them <= 0) ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
				n = (short) (n + them);
			}
		}
		if (n > HoSo.KHOI_ANH) ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
		if (vt > DAI_ANH || (short) (vt + n) > DAI_ANH) ISOException.throwIt(ISO7816.SW_FILE_FULL);
		if ((short) (vt % HoSo.KHOI_ANH) != 0) ISOException.throwIt(ISO7816.SW_WRONG_P1P2);
		if (vt > hoSo.doDaiAnh()) ISOException.throwIt(ISO7816.SW_WRONG_P1P2);
		if (n == 0 && vt != 0) ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
		hoSo.ghiAnh(vt, buf, ISO7816.OFFSET_CDATA, n);
	}

	// READ_PHOTO: P1P2 = vi tri (boi cua 240), Le = so byte muon doc (toi da 1 khoi 240). Tra it hon Le nghia la het anh.
	private void docAnh(APDU apdu, byte[] buf)
	{
		if (trangThai != HOAT_DONG) ISOException.throwIt(SW_SAI_TRANG_THAI);
		if (!quanLyPin.daXacThuc()) ISOException.throwIt(SW_CHUA_XAC_THUC);
		short vt = Util.getShort(buf, ISO7816.OFFSET_P1);
		if (vt < 0) ISOException.throwIt(ISO7816.SW_WRONG_P1P2);

		if ((short) (vt % HoSo.KHOI_ANH) != 0) ISOException.throwIt(ISO7816.SW_WRONG_P1P2);

		short le = apdu.setOutgoing();
		short n = hoSo.docAnh(vt, buf, (short) 0, le);
		apdu.setOutgoingLength(n);
		apdu.sendBytes((short) 0, n);
	}

	// ---------- Moc 3 buoc 1: vi va phien sac ----------

	// GET_BALANCE: so du 4 | tong chi 4 | hang 1. HOAT_DONG hoac KHOA, can PIN.
	private void layVi(APDU apdu, byte[] buf)
	{
		if (trangThai != HOAT_DONG && trangThai != KHOA) ISOException.throwIt(SW_SAI_TRANG_THAI);
		if (!quanLyPin.daXacThuc()) ISOException.throwIt(SW_CHUA_XAC_THUC);
		apdu.setOutgoingAndSend((short) 0, vi.layVi(buf));
	}

	// TOPUP: so tien 4 | ma lenh 8 | thoi diem 4 -> bien nhan 178. Kiem dung thu tu contracts/apdu.md.
	private void nap(APDU apdu, byte[] buf)
	{
		if (trangThai != HOAT_DONG) ISOException.throwIt(SW_SAI_TRANG_THAI);
		if (vi.coPhien()) ISOException.throwIt(SW_SAI_TRANG_THAI);
		if (!quanLyPin.daXacThuc()) ISOException.throwIt(SW_CHUA_XAC_THUC);
		kiemDoDai(buf, DAI_TOPUP);
		nhanDu(apdu, DAI_TOPUP);
		apdu.setOutgoingAndSend((short) 0, vi.nap(buf, ISO7816.OFFSET_CDATA, maThe));
	}

	// BEGIN_SESSION: ma phien 8 | ma tram 4 | thoi diem 4.
	private void batDauPhien(APDU apdu, byte[] buf)
	{
		if (trangThai != HOAT_DONG) ISOException.throwIt(SW_SAI_TRANG_THAI);
		if (vi.coPhien()) ISOException.throwIt(SW_SAI_TRANG_THAI);
		if (!quanLyPin.daXacThuc()) ISOException.throwIt(SW_CHUA_XAC_THUC);
		kiemDoDai(buf, DAI_BEGIN);
		nhanDu(apdu, DAI_BEGIN);
		vi.batDau(buf, ISO7816.OFFSET_CDATA);
	}

	// END_SESSION: ma phien 8 | so tien 4 | Wh 4 | thoi diem 4 -> bien nhan 178.
	// Duoc o KHOA: the bi khoa giua phien van phai ket thuc va tru tien.
	private void ketThucPhien(APDU apdu, byte[] buf)
	{
		if (trangThai != HOAT_DONG && trangThai != KHOA) ISOException.throwIt(SW_SAI_TRANG_THAI);
		if (!quanLyPin.daXacThuc()) ISOException.throwIt(SW_CHUA_XAC_THUC);
		kiemDoDai(buf, DAI_END);
		nhanDu(apdu, DAI_END);
		apdu.setOutgoingAndSend((short) 0, vi.ketThuc(buf, ISO7816.OFFSET_CDATA, maThe));
	}

	// ===== Dot 2: admin khoi phuc khi quen PIN =====

	// GET_RECOVERY: -> nonce 16 | ban du phong 128. Khong can PIN (ban du phong chi server mo duoc).
	private void layDuPhong(APDU apdu, byte[] buf)
	{
		if (trangThai == CHUA_PHAT_HANH) ISOException.throwIt(SW_SAI_TRANG_THAI);
		apdu.setOutgoingAndSend((short) 0, quanLyPin.layDuPhong(buf));
	}

	// RESTORE_KEY: hai goi vi 256 byte khong vua mot APDU.
	//   P1=01: K ma bang khoa cong khai cua the (128 byte, server lam)
	//   P1=02: chu ky server tren "EVR1" | ma the | nonce | goi 1 (128 byte)
	// Dung: K boc lai bang PIN 111111, PIN mo khoa, trang thai CHO_DOI_PIN. Du lieu giu nguyen.
	// Chu ky sai -> 6982 (phai GET_RECOVERY lai). Goi sai thu tu -> 6985.
	private void khoiPhucKhoa(APDU apdu, byte[] buf)
	{
		if (trangThai == CHUA_PHAT_HANH) ISOException.throwIt(SW_SAI_TRANG_THAI);
		byte p1 = buf[ISO7816.OFFSET_P1];
		if (p1 != (byte) 1 && p1 != (byte) 2) ISOException.throwIt(ISO7816.SW_INCORRECT_P1P2);
		kiemDoDai(buf, DAI_KHOA_RSA);
		nhanDu(apdu, DAI_KHOA_RSA);
		if (p1 == (byte) 1) {
			quanLyPin.nhanKhoaMoi(buf, ISO7816.OFFSET_CDATA);
			return;
		}
		quanLyPin.chuanBiKhoiPhuc(maThe, buf, ISO7816.OFFSET_CDATA);
		JCSystem.beginTransaction();
		quanLyPin.ghiKhoiPhuc();
		trangThai = CHO_DOI_PIN;
		JCSystem.commitTransaction();
		quanLyPin.dangXuat(); // xoa K khoi RAM, bat nhap PIN
	}

	// GET_REVOKE_NONCE: 16 byte, khong can PIN (the co the da bi khoa PIN khi thu hoi).
	private void layNonceThuHoi(APDU apdu, byte[] buf)
	{
		if (trangThai == CHUA_PHAT_HANH) ISOException.throwIt(SW_SAI_TRANG_THAI);
		apdu.setOutgoingAndSend((short) 0, quanLyPin.layNonceThuHoi(buf));
	}

	// REVOKE: chu ky server 128 byte tren "EVX1" | ma the | nonce. Server chi ky khi admin thu hoi va so du
	// tren server da chuyen/hoan het. Khong can PIN (chu the co the vang mat hoac quen PIN).
	// 1. Trang thai ve CHUA_PHAT_HANH truoc (gan mot byte la nguyen tu): tu day moi lenh nghiep vu bi 6985.
	// 2. Xoa hop K va ban du phong (K mat -> ho so, anh da ma khong mo duoc), khoa rieng, vi, ho so, ma the.
	//    Mat dien giua buoc 2: the van la the trang, ISSUE lan sau sinh K, khoa moi va xoa lai vi, ho so.
	private void thuHoi(APDU apdu, byte[] buf)
	{
		if (trangThai == CHUA_PHAT_HANH) ISOException.throwIt(SW_SAI_TRANG_THAI);
		kiemDoDai(buf, DAI_KHOA_RSA);
		nhanDu(apdu, DAI_KHOA_RSA);
		quanLyPin.kiemThuHoi(maThe, buf, ISO7816.OFFSET_CDATA);

		trangThai = CHUA_PHAT_HANH;
		quanLyPin.xoaKhoa();
		quanLyPin.dangXuat();
		matMa.xoaKhoaThe();
		vi.xoa();
		hoSo.xoa();
		Util.arrayFillNonAtomic(maThe, (short) 0, DAI_MA_THE, (byte) 0);
	}

	// GET_SESSION: 17 byte, khong can PIN.
	private void layPhien(APDU apdu, byte[] buf)
	{
		if (trangThai == CHUA_PHAT_HANH) ISOException.throwIt(SW_SAI_TRANG_THAI);
		apdu.setOutgoingAndSend((short) 0, vi.layPhien(buf));
	}

	// GET_LAST_RECEIPT: 178 byte, khong can PIN (de tram/quay gui lai bien nhan len server).
	private void layBienNhan(APDU apdu, byte[] buf)
	{
		if (trangThai == CHUA_PHAT_HANH) ISOException.throwIt(SW_SAI_TRANG_THAI);
		apdu.setOutgoingAndSend((short) 0, vi.layBienNhan(buf));
	}

	private void kiemDoDai(byte[] buf, short dai)
	{
		if ((short) (buf[ISO7816.OFFSET_LC] & 0xFF) != dai) ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
	}

	// Xoa PIN khoi bo dem APDU sau khi dung
	private void xoaDuLieu(byte[] buf, short dai)
	{
		Util.arrayFillNonAtomic(buf, ISO7816.OFFSET_CDATA, dai, (byte) 0);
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
