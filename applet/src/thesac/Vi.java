package thesac;

import javacard.framework.*;

// Vi tien va phien sac tren the (moc 3 buoc 1).
// So nhieu byte: big-endian, khong dau. Khong dung int (Java Card 2.2.2).
// Quy tac ghi: tinh het tren RAM tam (duoc dung NonAtomic), roi MOT transaction chi dung
// Util.arrayCopy / gan truc tiep de chep ket qua vao mang lau dai (research muc 2).
public class Vi implements Ma
{
	// ---- Du lieu lau dai (data-model muc 1) ----
	private byte[] soDu;        // 4
	private byte[] tongChi;     // 4
	private byte hang;          // 0 Standard, 1 Silver, 2 Gold
	private byte[] counter;     // 4
	private byte[] maLenhCuoi;  // 8
	private byte coPhien;       // 0/1
	private byte[] maPhien;     // 8
	private byte[] maTram;      // 4
	private byte[] tgBatDau;    // 4
	private byte[] maPhienCuoi; // 8
	private byte[] bienNhan;    // 50
	private byte[] chuKy;       // 128: SHA256withRSA cua the tren 50 byte bien nhan
	private MatMa matMa;
	// Vung tam trong bo dem APDU de ky: [128..256) (du lieu lenh nam o [5..25), khong de len)
	private static final short VT_KY = 128;

	// RAM tam 64 byte: [0..50) bien nhan moi, [50..54) so du moi, [54..58) tong chi moi, [58] hang moi
	private byte[] tam;
	private static final short T_SO_DU = 50;
	private static final short T_TONG_CHI = 54;
	private static final short T_HANG = 58;

	// Vi tri trong bien nhan (data-model muc 2)
	static final short BN_PHIEN_BAN = 0;
	static final short BN_LOAI = 1;
	static final short BN_MA_THE = 2;
	static final short BN_COUNTER = 14;
	static final short BN_THAM_CHIEU = 18;
	static final short BN_MA_TRAM = 26;
	static final short BN_SO_TIEN = 30;
	static final short BN_WH = 34;
	static final short BN_SO_DU = 38;
	static final short BN_TONG_CHI = 42;
	static final short BN_THOI_DIEM = 46;
	static final byte PHIEN_BAN = 2;   // 2: ma the 12 chu so (1: ma the 8 byte "EV" + 6 so, da bo)

	private static final byte[] MOT = { 0, 0, 0, 1 };
	// Hang so 4 byte (research muc 4)
	static final byte[] SO_DU_TOI_DA  = { (byte) 0x02, (byte) 0xFA, (byte) 0xF0, (byte) 0x80 }; // 50.000.000
	static final byte[] NGUONG_SILVER = { (byte) 0x00, (byte) 0x1E, (byte) 0x84, (byte) 0x80 }; // 2.000.000
	static final byte[] NGUONG_GOLD   = { (byte) 0x00, (byte) 0x4C, (byte) 0x4B, (byte) 0x40 }; // 5.000.000

	Vi(MatMa matMa)
	{
		this.matMa = matMa;
		soDu = new byte[DAI_SO];
		tongChi = new byte[DAI_SO];
		counter = new byte[DAI_SO];
		maLenhCuoi = new byte[DAI_MA];
		maPhien = new byte[DAI_MA];
		maTram = new byte[DAI_SO];
		tgBatDau = new byte[DAI_SO];
		maPhienCuoi = new byte[DAI_MA];
		bienNhan = new byte[DAI_BIEN_NHAN];
		chuKy = new byte[DAI_CHU_KY];
		tam = JCSystem.makeTransientByteArray((short) 64, JCSystem.CLEAR_ON_DESELECT);
	}

	byte hang() { return hang; }

	// Xoa vi ve nhu the trang (REVOKE va ISSUE). Khong can giao dich: trang thai the la CHUA_PHAT_HANH.
	void xoa()
	{
		Util.arrayFillNonAtomic(soDu, (short) 0, DAI_SO, (byte) 0);
		Util.arrayFillNonAtomic(tongChi, (short) 0, DAI_SO, (byte) 0);
		Util.arrayFillNonAtomic(counter, (short) 0, DAI_SO, (byte) 0);
		Util.arrayFillNonAtomic(maLenhCuoi, (short) 0, DAI_MA, (byte) 0);
		Util.arrayFillNonAtomic(maPhien, (short) 0, DAI_MA, (byte) 0);
		Util.arrayFillNonAtomic(maTram, (short) 0, DAI_SO, (byte) 0);
		Util.arrayFillNonAtomic(tgBatDau, (short) 0, DAI_SO, (byte) 0);
		Util.arrayFillNonAtomic(maPhienCuoi, (short) 0, DAI_MA, (byte) 0);
		Util.arrayFillNonAtomic(bienNhan, (short) 0, DAI_BIEN_NHAN, (byte) 0);
		Util.arrayFillNonAtomic(chuKy, (short) 0, DAI_CHU_KY, (byte) 0);
		hang = 0;
		coPhien = 0;
	}
	boolean coPhien() { return coPhien != 0; }

	// GET_STATUS: hang o byte 3, co phien 16, counter 17..21, ma lenh nap 21..29
	void dienTrangThai(byte[] buf)
	{
		buf[3] = hang;
		buf[16] = coPhien;
		Util.arrayCopyNonAtomic(counter, (short) 0, buf, (short) 17, DAI_SO);
		Util.arrayCopyNonAtomic(maLenhCuoi, (short) 0, buf, (short) 21, DAI_MA);
	}

	// GET_BALANCE: so du 4 | tong chi 4 | hang 1
	short layVi(byte[] buf)
	{
		Util.arrayCopyNonAtomic(soDu, (short) 0, buf, (short) 0, DAI_SO);
		Util.arrayCopyNonAtomic(tongChi, (short) 0, buf, DAI_SO, DAI_SO);
		buf[8] = hang;
		return DAI_GET_BALANCE;
	}

	// GET_SESSION: co 1 | ma phien 8 | ma tram 4 | thoi diem 4 (khong phien: toan 0)
	short layPhien(byte[] buf)
	{
		Util.arrayFillNonAtomic(buf, (short) 0, DAI_GET_SESSION, (byte) 0);
		if (coPhien != 0) {
			buf[0] = 1;
			Util.arrayCopyNonAtomic(maPhien, (short) 0, buf, (short) 1, DAI_MA);
			Util.arrayCopyNonAtomic(maTram, (short) 0, buf, (short) 9, DAI_SO);
			Util.arrayCopyNonAtomic(tgBatDau, (short) 0, buf, (short) 13, DAI_SO);
		}
		return DAI_GET_SESSION;
	}

	// Bien nhan gan nhat + chu ky = 178 byte
	short layBienNhan(byte[] buf)
	{
		Util.arrayCopyNonAtomic(bienNhan, (short) 0, buf, (short) 0, DAI_BIEN_NHAN);
		Util.arrayCopyNonAtomic(chuKy, (short) 0, buf, DAI_BIEN_NHAN, DAI_CHU_KY);
		return DAI_TRA_BIEN_NHAN;
	}

	// TOPUP. Applet da kiem: trang thai, khong phien, PIN, Lc = 16.
	// Du lieu tai buf[d]: so tien 4 | ma lenh 8 | thoi diem 4. Tra so byte ra (178).
	// Bien nhan duoc THE KY bang khoa rieng sinh tren the (server doi soat bang khoa cong khai da dang ky).
	short nap(byte[] buf, short d, byte[] maThe)
	{
		short vtTien = d;
		short vtMa = (short) (d + 4);
		short vtTg = (short) (d + 12);

		// 5. Gui lai cung ma lenh
		if (!laKhong(buf, vtMa, DAI_MA)
			&& Util.arrayCompare(buf, vtMa, maLenhCuoi, (short) 0, DAI_MA) == 0) {
			if (bienNhan[BN_LOAI] == 1
				&& Util.arrayCompare(bienNhan, BN_THAM_CHIEU, buf, vtMa, DAI_MA) == 0)
				return layBienNhan(buf);
			ISOException.throwIt(SW_DA_THUC_HIEN);
		}
		// 6. Ma lenh cu / bang 0, so tien 0
		if (laKhong(buf, vtMa, DAI_MA) || laKhong(buf, vtTien, DAI_SO)
			|| soSanh(buf, vtMa, maLenhCuoi, (short) 0, DAI_MA) < 0)
			ISOException.throwIt(SW_DU_LIEU_SAI);
		// 7. So du moi khong vuot toi da
		if (cong(soDu, (short) 0, buf, vtTien, tam, T_SO_DU, DAI_SO)
			|| soSanh(tam, T_SO_DU, SO_DU_TOI_DA, (short) 0, DAI_SO) > 0)
			ISOException.throwIt(SW_SO_DU);

		dungBienNhan((byte) 1, maThe, buf, vtMa, null, buf, vtTien, null, (short) 0, tongChi, buf, vtTg);
		Util.arrayCopyNonAtomic(tongChi, (short) 0, tam, T_TONG_CHI, DAI_SO);
		kyBienNhan(buf);

		JCSystem.beginTransaction();
		Util.arrayCopy(tam, T_SO_DU, soDu, (short) 0, DAI_SO);
		Util.arrayCopy(tam, BN_COUNTER, counter, (short) 0, DAI_SO);
		Util.arrayCopy(buf, vtMa, maLenhCuoi, (short) 0, DAI_MA);
		Util.arrayCopy(tam, (short) 0, bienNhan, (short) 0, DAI_BIEN_NHAN);
		Util.arrayCopy(buf, VT_KY, chuKy, (short) 0, DAI_CHU_KY);
		JCSystem.commitTransaction();

		return layBienNhan(buf);
	}

	// Ky 50 byte bien nhan tam[0..50) -> chu ky 128 byte o buf[128..256). Ghi vao chuKy CUNG giao dich voi
	// bien nhan, nen bien nhan va chu ky tren the luon khop nhau (mat dien giua chung: giu ca hai ban cu).
	private void kyBienNhan(byte[] buf)
	{
		matMa.ky(tam, (short) 0, DAI_BIEN_NHAN, buf, VT_KY, buf, VT_KY);
	}

	// BEGIN_SESSION. Applet da kiem: trang thai, khong phien, PIN, Lc = 16.
	// Du lieu: ma phien 8 | ma tram 4 | thoi diem 4.
	void batDau(byte[] buf, short d)
	{
		if (laKhong(buf, d, DAI_MA)
			|| Util.arrayCompare(buf, d, maPhienCuoi, (short) 0, DAI_MA) == 0)
			ISOException.throwIt(SW_DU_LIEU_SAI);
		if (laKhong(soDu, (short) 0, DAI_SO)) ISOException.throwIt(SW_SO_DU);

		JCSystem.beginTransaction();
		Util.arrayCopy(buf, d, maPhien, (short) 0, DAI_MA);
		Util.arrayCopy(buf, (short) (d + 8), maTram, (short) 0, DAI_SO);
		Util.arrayCopy(buf, (short) (d + 12), tgBatDau, (short) 0, DAI_SO);
		coPhien = 1;
		JCSystem.commitTransaction();
	}

	// END_SESSION. Applet da kiem: trang thai, PIN, Lc = 20.
	// Du lieu: ma phien 8 | so tien 4 | Wh 4 | thoi diem 4. Tra 178.
	short ketThuc(byte[] buf, short d, byte[] maThe)
	{
		short vtTien = (short) (d + 8);
		short vtWh = (short) (d + 12);
		short vtTg = (short) (d + 16);

		if (coPhien == 0) {
			// 4. Gui lai END cua phien vua dong
			if (!laKhong(buf, d, DAI_MA)
				&& Util.arrayCompare(buf, d, maPhienCuoi, (short) 0, DAI_MA) == 0) {
				if (bienNhan[BN_LOAI] == 2
					&& Util.arrayCompare(bienNhan, BN_THAM_CHIEU, buf, d, DAI_MA) == 0)
					return layBienNhan(buf);
				ISOException.throwIt(SW_DA_THUC_HIEN);
			}
			ISOException.throwIt(SW_SAI_TRANG_THAI); // 5
		}
		// 6. Dung phien dang mo
		if (Util.arrayCompare(buf, d, maPhien, (short) 0, DAI_MA) != 0) ISOException.throwIt(SW_DU_LIEU_SAI);

		// Tien tru = min(so tien, so du): luoi an toan cuoi, so du khong bao gio am.
		// Dat tien tru vao cho so tien trong bien nhan tam.
		if (soSanh(buf, vtTien, soDu, (short) 0, DAI_SO) > 0)
			Util.arrayCopyNonAtomic(soDu, (short) 0, tam, BN_SO_TIEN, DAI_SO);
		else
			Util.arrayCopyNonAtomic(buf, vtTien, tam, BN_SO_TIEN, DAI_SO);
		tru(soDu, (short) 0, tam, BN_SO_TIEN, tam, T_SO_DU, DAI_SO);
		if (cong(tongChi, (short) 0, tam, BN_SO_TIEN, tam, T_TONG_CHI, DAI_SO))
			Util.arrayFillNonAtomic(tam, T_TONG_CHI, DAI_SO, (byte) 0xFF); // khong the xay ra thuc te: giu o muc lon nhat

		// Hang moi = max(hang cu, hang theo tong chi)
		byte h = 0;
		if (soSanh(tam, T_TONG_CHI, NGUONG_GOLD, (short) 0, DAI_SO) >= 0) h = 2;
		else if (soSanh(tam, T_TONG_CHI, NGUONG_SILVER, (short) 0, DAI_SO) >= 0) h = 1;
		if (h < hang) h = hang;
		tam[T_HANG] = h;

		dungBienNhan((byte) 2, maThe, buf, d, maTram, tam, BN_SO_TIEN, buf, vtWh, tam, buf, vtTg);
		kyBienNhan(buf);

		JCSystem.beginTransaction();
		Util.arrayCopy(tam, T_SO_DU, soDu, (short) 0, DAI_SO);
		Util.arrayCopy(tam, T_TONG_CHI, tongChi, (short) 0, DAI_SO);
		hang = tam[T_HANG];
		Util.arrayCopy(tam, BN_COUNTER, counter, (short) 0, DAI_SO);
		coPhien = 0;
		Util.arrayCopy(buf, d, maPhienCuoi, (short) 0, DAI_MA);
		Util.arrayCopy(tam, (short) 0, bienNhan, (short) 0, DAI_BIEN_NHAN);
		Util.arrayCopy(buf, VT_KY, chuKy, (short) 0, DAI_CHU_KY);
		JCSystem.commitTransaction();

		return layBienNhan(buf);
	}

	// Dung 50 byte bien nhan moi trong tam[0..50). So du sau lay tu tam[T_SO_DU].
	// tram == null -> ma tram 0; wh == null -> Wh 0; tongChiSau: mang + vi tri (null = this.tongChi).
	private void dungBienNhan(byte loai, byte[] maThe, byte[] ma, short vtMa, byte[] tram,
		byte[] tien, short vtTien, byte[] wh, short vtWh, byte[] tongChiSau, byte[] tg, short vtTg)
	{
		// Chep so tien truoc vi co the dang nam san o tam[BN_SO_TIEN]
		if (tien != tam || vtTien != BN_SO_TIEN)
			Util.arrayCopyNonAtomic(tien, vtTien, tam, BN_SO_TIEN, DAI_SO);
		tam[BN_PHIEN_BAN] = PHIEN_BAN;
		tam[BN_LOAI] = loai;
		Util.arrayCopyNonAtomic(maThe, (short) 0, tam, BN_MA_THE, DAI_MA_THE);
		cong(counter, (short) 0, MOT, (short) 0, tam, BN_COUNTER, DAI_SO);
		Util.arrayCopyNonAtomic(ma, vtMa, tam, BN_THAM_CHIEU, DAI_MA);
		if (tram == null) Util.arrayFillNonAtomic(tam, BN_MA_TRAM, DAI_SO, (byte) 0);
		else Util.arrayCopyNonAtomic(tram, (short) 0, tam, BN_MA_TRAM, DAI_SO);
		if (wh == null) Util.arrayFillNonAtomic(tam, BN_WH, DAI_SO, (byte) 0);
		else Util.arrayCopyNonAtomic(wh, vtWh, tam, BN_WH, DAI_SO);
		Util.arrayCopyNonAtomic(tam, T_SO_DU, tam, BN_SO_DU, DAI_SO);
		if (tongChiSau == tam) Util.arrayCopyNonAtomic(tam, T_TONG_CHI, tam, BN_TONG_CHI, DAI_SO);
		else Util.arrayCopyNonAtomic(tongChiSau, (short) 0, tam, BN_TONG_CHI, DAI_SO);
		Util.arrayCopyNonAtomic(tg, vtTg, tam, BN_THOI_DIEM, DAI_SO);
	}

	// ---- So hoc khong dau tren mang byte big-endian ----

	// kq = a + b (dai byte). Tra true neu tran. kq co the trung a hoac b.
	static boolean cong(byte[] a, short va, byte[] b, short vb, byte[] kq, short vk, short dai)
	{
		short nho = 0;
		for (short i = (short) (dai - 1); i >= 0; i--) {
			short t = (short) ((short) (a[(short) (va + i)] & 0xFF) + (short) (b[(short) (vb + i)] & 0xFF) + nho);
			kq[(short) (vk + i)] = (byte) t;
			nho = (short) (t >> 8);
		}
		return nho != 0;
	}

	// kq = a - b. Tra true neu muon (a < b).
	static boolean tru(byte[] a, short va, byte[] b, short vb, byte[] kq, short vk, short dai)
	{
		short muon = 0;
		for (short i = (short) (dai - 1); i >= 0; i--) {
			short t = (short) ((short) (a[(short) (va + i)] & 0xFF) - (short) (b[(short) (vb + i)] & 0xFF) - muon);
			muon = 0;
			if (t < 0) { t = (short) (t + 256); muon = 1; }
			kq[(short) (vk + i)] = (byte) t;
		}
		return muon != 0;
	}

	// So sanh khong dau: -1, 0, 1.
	static byte soSanh(byte[] a, short va, byte[] b, short vb, short dai)
	{
		for (short i = 0; i < dai; i++) {
			short x = (short) (a[(short) (va + i)] & 0xFF);
			short y = (short) (b[(short) (vb + i)] & 0xFF);
			if (x != y) return (x > y) ? (byte) 1 : (byte) -1;
		}
		return 0;
	}

	static boolean laKhong(byte[] a, short v, short dai)
	{
		for (short i = 0; i < dai; i++) if (a[(short) (v + i)] != 0) return false;
		return true;
	}
}
