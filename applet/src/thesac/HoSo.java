package thesac;

import javacard.framework.*;

// Ho so khach hang 128 byte va anh dai dien, luu dang ma AES bang khoa K (moc 2).
// - Ho so: maHoSo = IV 16 | AES-CBC(K, ho so 128). IV moi moi lan ghi.
// - Anh: moi khoi 240 byte la mot chuoi CBC rieng, IV_i = AES-ECB(K, 14 byte dau ivAnh | i).
//   Khoi ngan hon 240 thi dem byte 0 toi boi 16; doDaiAnh la do dai that.
// Moi ham ma/giai can K dang mo trong ram (applet kiem PIN truoc khi goi).
public class HoSo
{
	static final short KHOI_ANH = 240;

	private byte[] maHoSo;   // IV 16 | ban ma 128
	private boolean coHoSo;  // false: chua ghi lan nao, doc tra 128 byte 0
	private byte[] anh;      // ban ma anh
	private byte[] ivAnh;
	private short doDaiAnh;  // so byte anh that (chua dem)
	private MatMa matMa;

	HoSo(MatMa matMa)
	{
		this.matMa = matMa;
		maHoSo = new byte[(short) (16 + Ma.DAI_HO_SO)];
		anh = new byte[Ma.DAI_ANH];
		ivAnh = new byte[16];
	}

	// Xoa ho so va anh (REVOKE va ISSUE).
	void xoa()
	{
		coHoSo = false;
		doDaiAnh = 0;
		Util.arrayFillNonAtomic(maHoSo, (short) 0, (short) maHoSo.length, (byte) 0);
		Util.arrayFillNonAtomic(ivAnh, (short) 0, (short) 16, (byte) 0);
		Util.arrayFillNonAtomic(anh, (short) 0, (short) anh.length, (byte) 0);
	}

	short doDaiAnh()
	{
		return doDaiAnh;
	}

	// Ghi mot goi anh (n <= 240) tai vi tri vt (boi cua 240). vt = 0 la anh moi.
	// buf[tu..tu+240+16) phai con cho de dem. Kiem tra vt, n o noi goi.
	void ghiAnh(short vt, byte[] buf, short tu, short n)
	{
		if (vt == 0) {
			doDaiAnh = 0;
			matMa.ngauNhien(ivAnh, (short) 0, (short) 16);
		}
		if (n == 0) return;
		short dem = boi16(n);
		Util.arrayFillNonAtomic(buf, (short) (tu + n), (short) (dem - n), (byte) 0);
		matMa.maKhoiAnh(ivAnh, (short) (vt / KHOI_ANH), buf, tu, dem, true);
		Util.arrayCopyNonAtomic(buf, tu, anh, vt, dem);
		short cuoi = (short) (vt + n);
		if (cuoi > doDaiAnh) doDaiAnh = cuoi;
	}

	// Doc khoi anh tai vt (boi cua 240) ra buf[tu..). Tra ve so byte that, toi da 'toiDa'
	// (0 neu het anh). buf phai co cho cho ca khoi da dem (toi da 240 byte).
	short docAnh(short vt, byte[] buf, short tu, short toiDa)
	{
		if (vt >= doDaiAnh) return 0;
		short n = (short) (doDaiAnh - vt);
		if (n > KHOI_ANH) n = KHOI_ANH;
		short dem = boi16(n);
		Util.arrayCopyNonAtomic(anh, vt, buf, tu, dem);
		matMa.maKhoiAnh(ivAnh, (short) (vt / KHOI_ANH), buf, tu, dem, false);
		if (n > toiDa) n = toiDa;
		return n;
	}

	// Ghi ho so: ma tai cho trong buf, roi chep IV + ban ma trong MOT giao dich
	// (mat dien giua chung thi giu ban cu). Ho so ro trong buf bi thay bang ban ma.
	void ghi(byte[] buf, short vt)
	{
		byte[] ram = matMa.ram;
		matMa.ngauNhien(ram, (short) 32, (short) 16);      // IV moi, de o ram[32..48)
		matMa.maCbc(ram, (short) 32, buf, vt, Ma.DAI_HO_SO);
		JCSystem.beginTransaction();
		Util.arrayCopy(ram, (short) 32, maHoSo, (short) 0, (short) 16);
		Util.arrayCopy(buf, vt, maHoSo, (short) 16, Ma.DAI_HO_SO);
		coHoSo = true;
		JCSystem.commitTransaction();
		Util.arrayFillNonAtomic(ram, (short) 32, (short) 16, (byte) 0);
	}

	short doc(byte[] buf, short vt)
	{
		if (!coHoSo) {
			Util.arrayFillNonAtomic(buf, vt, Ma.DAI_HO_SO, (byte) 0);
			return Ma.DAI_HO_SO;
		}
		Util.arrayCopyNonAtomic(maHoSo, (short) 16, buf, vt, Ma.DAI_HO_SO);
		matMa.giaiCbc(maHoSo, (short) 0, buf, vt, Ma.DAI_HO_SO);
		return Ma.DAI_HO_SO;
	}

	private static short boi16(short n)
	{
		return (short) ((short) (n + 15) & (short) 0xFFF0);
	}
}
