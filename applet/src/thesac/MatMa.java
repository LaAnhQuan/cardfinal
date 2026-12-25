package thesac;

import javacard.framework.*;
import javacard.security.*;
import javacardx.crypto.Cipher;

// Moi doi tuong mat ma cua the. Tat ca tao MOT LAN trong constructor
// (tao lai luc chay se het RAM - da do o phan 0).
public class MatMa
{
	// Vung RAM dung chung, tu xoa khi bo chon applet.
	// [0..32) vung tam (dau vao bam, IV/khoi dang xu ly), [32..64) ket qua bam, [64..80) khoa K
	byte[] ram;

	private MessageDigest sha;
	private AESKey khoaTam;      // khoa AES tam (khoa tu PIN), nam trong RAM
	private Cipher aesEcb;
	private Cipher rsaNoPad;     // ky: tu ghep dem PKCS#1 v1.5 (JCIDE khong co ALG_RSA_SHA_256_PKCS1)
	private Cipher rsaPkcs1;     // khoi phuc: ma K bang khoa server, giai K bang khoa rieng cua the
	private RandomData ngauNhien;
	private KeyPair khoaThe;     // cap khoa RSA-1024 cua the
	private RSAPublicKey khoaServer;

	// ===== PBKDF2-HMAC-SHA256 (RFC 8018), dan xuat khoa boc K tu PIN =====
	// So vong lap. Moi vong = 1 HMAC = 2 lan SHA-256. Chon theo thoi gian mo the chap nhan duoc
	// (xem docs/luong-code.md muc 17). Doi so nay thi moi the cu phai phat hanh lai.
	static final short SO_VONG = 1000;
	private static final byte IPAD = (byte) 0x36;
	private static final byte OPAD = (byte) 0x5C;
	private static final short KHOI_SHA = 64;   // do dai khoi cua SHA-256
	private static final short DAI_BAM = 32;    // do dai ket qua SHA-256
	// Vung RAM rieng cho PBKDF2 (192 byte, tu xoa khi bo chon applet):
	// [0..64) khoi PIN xor ipad | [64..128) khoi PIN xor opad | [128..160) U (vong hien tai) | [160..192) bam trong
	private static final short VT_IPAD = 0;
	private static final short VT_OPAD = 64;
	private static final short VT_U    = 128;
	private static final short VT_TRONG = 160;
	private static final byte[] SO_KHOI_1 = { 0, 0, 0, 1 }; // INT(1): chi can 1 khoi vi khoa 16 byte < 32
	private byte[] kdf;

	MatMa()
	{
		ram = JCSystem.makeTransientByteArray((short) 128, JCSystem.CLEAR_ON_DESELECT);
		kdf = JCSystem.makeTransientByteArray((short) 192, JCSystem.CLEAR_ON_DESELECT);
		sha = MessageDigest.getInstance(MessageDigest.ALG_SHA_256, false);
		khoaTam = (AESKey) KeyBuilder.buildKey(KeyBuilder.TYPE_AES_TRANSIENT_DESELECT,
			KeyBuilder.LENGTH_AES_128, false);
		aesEcb = Cipher.getInstance(Cipher.ALG_AES_BLOCK_128_ECB_NOPAD, false);
		rsaNoPad = Cipher.getInstance(Cipher.ALG_RSA_NOPAD, false);
		rsaPkcs1 = Cipher.getInstance(Cipher.ALG_RSA_PKCS1, false);
		ngauNhien = RandomData.getInstance(RandomData.ALG_SECURE_RANDOM);
		khoaThe = new KeyPair(KeyPair.ALG_RSA, KeyBuilder.LENGTH_RSA_1024);
		khoaServer = (RSAPublicKey) KeyBuilder.buildKey(KeyBuilder.TYPE_RSA_PUBLIC,
			KeyBuilder.LENGTH_RSA_1024, false);
	}

	void ngauNhien(byte[] dich, short vt, short dai)
	{
		ngauNhien.generateData(dich, vt, dai);
	}

	// Vi tri trong ram
	static final short VT_K        = 64; // khoa K, 16 byte
	static final short VT_SALT_MOI = 80; // salt moi khi doi PIN, 16 byte
	static final short VT_HOP_MOI  = 96; // hop moi khi doi PIN, 16 byte

	// hop = AES-ECB(khoa tu PIN, K), khoa tu PIN = PBKDF2-HMAC-SHA256(PIN, salt). K nam o ram[64..80).
	void bocK(byte[] biMat, short vtBiMat, short daiBiMat,
		byte[] salt, short vtSalt, byte[] hop, short vtHop)
	{
		datKhoaTam(biMat, vtBiMat, daiBiMat, salt, vtSalt);
		aesEcb.init(khoaTam, Cipher.MODE_ENCRYPT);
		aesEcb.doFinal(ram, VT_K, (short) 16, hop, vtHop);
		khoaTam.clearKey();
	}

	// Nguoc lai bocK: giai hop, dat K vao ram[64..80).
	void moK(byte[] biMat, short vtBiMat, short daiBiMat, byte[] salt, byte[] hop)
	{
		datKhoaTam(biMat, vtBiMat, daiBiMat, salt, (short) 0);
		aesEcb.init(khoaTam, Cipher.MODE_DECRYPT);
		aesEcb.doFinal(hop, (short) 0, (short) 16, ram, VT_K);
		khoaTam.clearKey();
	}

	// khoaTam = PBKDF2-HMAC-SHA256(PIN, salt, SO_VONG, 16 byte). Xoa ram[0..64) sau khi dung, giu K.
	private void datKhoaTam(byte[] biMat, short vtBiMat, short daiBiMat, byte[] salt, short vtSalt)
	{
		danXuatKhoa(biMat, vtBiMat, daiBiMat, salt, vtSalt, ram, (short) 32);
		khoaTam.setKey(ram, (short) 32);
		Util.arrayFillNonAtomic(ram, (short) 0, (short) 64, (byte) 0); // xoa bi mat, giu K
	}

	// PBKDF2-HMAC-SHA256 voi do dai khoa 16 byte (mot khoi):
	//   U1 = HMAC(PIN, salt | 00000001),  Ui = HMAC(PIN, U(i-1)),  T = U1 xor U2 xor ... xor U(SO_VONG)
	// Ghi 32 byte T vao ra[vtRa..+32); khoa AES-128 la 16 byte dau. PIN (<= 64 byte) dung lam khoa HMAC.
	// 'ra' khong duoc la kdf. 'salt' khong duoc nam trong ra[vtRa..+32).
	void danXuatKhoa(byte[] biMat, short vtBiMat, short daiBiMat, byte[] salt, short vtSalt,
		byte[] ra, short vtRa)
	{
		// Khoi khoa HMAC: PIN bu 0 cho du 64 byte, roi xor ipad / opad (tinh mot lan, dung cho moi vong)
		Util.arrayFillNonAtomic(kdf, VT_IPAD, KHOI_SHA, IPAD);
		Util.arrayFillNonAtomic(kdf, VT_OPAD, KHOI_SHA, OPAD);
		for (short i = 0; i < daiBiMat; i++) {
			byte b = biMat[(short) (vtBiMat + i)];
			kdf[(short) (VT_IPAD + i)] ^= b;
			kdf[(short) (VT_OPAD + i)] ^= b;
		}

		// Vong 1: U1 = HMAC(PIN, salt | 00000001)
		sha.reset();
		sha.update(kdf, VT_IPAD, KHOI_SHA);
		sha.update(salt, vtSalt, (short) 16);
		sha.doFinal(SO_KHOI_1, (short) 0, (short) 4, kdf, VT_TRONG);
		hmacNgoai();
		Util.arrayCopyNonAtomic(kdf, VT_U, ra, vtRa, DAI_BAM);            // T = U1

		// Vong 2..SO_VONG: Ui = HMAC(PIN, U(i-1)); T ^= Ui
		for (short v = 1; v < SO_VONG; v++) {
			sha.reset();
			sha.update(kdf, VT_IPAD, KHOI_SHA);
			sha.doFinal(kdf, VT_U, DAI_BAM, kdf, VT_TRONG);
			hmacNgoai();
			for (short i = 0; i < DAI_BAM; i++) ra[(short) (vtRa + i)] ^= kdf[(short) (VT_U + i)];
		}
		Util.arrayFillNonAtomic(kdf, (short) 0, (short) 192, (byte) 0);    // xoa PIN va ket qua trung gian
	}

	// Nua ngoai cua HMAC: U = SHA-256(PIN xor opad | bam trong)
	private void hmacNgoai()
	{
		sha.reset();
		sha.update(kdf, VT_OPAD, KHOI_SHA);
		sha.doFinal(kdf, VT_TRONG, DAI_BAM, kdf, VT_U);
	}

	void xoaRam()
	{
		Util.arrayFillNonAtomic(ram, (short) 0, (short) 128, (byte) 0);
	}

	void datKhoaServer(byte[] buf, short vt)
	{
		khoaServer.setModulus(buf, vt, Ma.DAI_KHOA_RSA);
		ram[0] = (byte) 0x01; // so mu 65537 = 01 00 01
		ram[1] = (byte) 0x00;
		ram[2] = (byte) 0x01;
		khoaServer.setExponent(ram, (short) 0, (short) 3);
		ram[0] = 0;
		ram[2] = 0;
	}

	void sinhKhoaThe()
	{
		khoaThe.genKeyPair();
	}

	// REVOKE: xoa khoa rieng cua the (ISSUE lan sau sinh cap moi).
	void xoaKhoaThe()
	{
		khoaThe.getPrivate().clearKey();
	}

	// Ghi modulus khoa cong khai cua the vao buf, tra ve so byte
	short layKhoaCongKhai(byte[] buf, short vt)
	{
		return ((RSAPublicKey) khoaThe.getPublic()).getModulus(buf, vt);
	}

	// ===== Moc 2: chu ky RSA cua the =====

	// DigestInfo cua SHA-256 (PKCS#1 v1.5)
	private static final byte[] DIGEST_INFO = {
		(byte) 0x30, (byte) 0x31, (byte) 0x30, (byte) 0x0D, (byte) 0x06, (byte) 0x09, (byte) 0x60,
		(byte) 0x86, (byte) 0x48, (byte) 0x01, (byte) 0x65, (byte) 0x03, (byte) 0x04, (byte) 0x02,
		(byte) 0x01, (byte) 0x05, (byte) 0x00, (byte) 0x04, (byte) 0x20 };

	// Ky 'dai' byte tai (vao, vtVao) bang khoa rieng cua the, chuan "SHA256withRSA".
	// 'vao' khong duoc nam trong ram[32..64). em[vtEm..+128) la vung tam 128 byte;
	// chu ky 128 byte ghi vao (ra, vtRa), duoc trung voi em. Khong dung ram[64..80) (K).
	void ky(byte[] vao, short vtVao, short dai, byte[] em, short vtEm, byte[] ra, short vtRa)
	{
		sha.reset();
		sha.doFinal(vao, vtVao, dai, ram, (short) 32);
		// EM = 00 01 FF..FF(74) 00 | DigestInfo 19 | bam 32
		em[vtEm] = 0;
		em[(short) (vtEm + 1)] = 1;
		Util.arrayFillNonAtomic(em, (short) (vtEm + 2), (short) 74, (byte) 0xFF);
		em[(short) (vtEm + 76)] = 0;
		Util.arrayCopyNonAtomic(DIGEST_INFO, (short) 0, em, (short) (vtEm + 77), (short) 19);
		Util.arrayCopyNonAtomic(ram, (short) 32, em, (short) (vtEm + 96), (short) 32);
		Util.arrayFillNonAtomic(ram, (short) 32, (short) 32, (byte) 0);
		rsaNoPad.init(khoaThe.getPrivate(), Cipher.MODE_ENCRYPT);
		try {
			rsaNoPad.doFinal(em, vtEm, Ma.DAI_KHOA_RSA, ra, vtRa);       // the that, JCIDE: du 128 byte
		} catch (CryptoException e) {
			// jCardSim (BouncyCastle) chi nhan toi da 127 byte o che do ma.
			// EM bat dau bang 00 nen bo byte do khong doi gia tri so.
			if (e.getReason() != CryptoException.ILLEGAL_USE) throw e;
			rsaNoPad.doFinal(em, (short) (vtEm + 1), (short) (Ma.DAI_KHOA_RSA - 1), ra, vtRa);
		}
	}

	// ===== Dot 2: khoi phuc master key K khi quen PIN =====

	static final byte[] NHAN_KHOI_PHUC = { 'E', 'V', 'R', '1' };
	static final byte[] NHAN_THU_HOI = { 'E', 'V', 'X', '1' };

	// Ban du phong = RSA-PKCS1(khoa cong khai server, K). K dang o ram[64..80). Ghi 128 byte vao ra[vt..).
	// Chi server (giu khoa rieng) mo duoc; ban nay nam tren the, khong luu o CSDL.
	void maDuPhong(byte[] ra, short vt)
	{
		rsaPkcs1.init(khoaServer, Cipher.MODE_ENCRYPT);
		rsaPkcs1.doFinal(ram, VT_K, (short) 16, ra, vt);
	}

	// Kiem chu ky server (SHA256withRSA) tren nhan 4 | ma the 12 | tam[vt..vt+dai).
	//   Khoi phuc: "EVR1" | ma the | nonce 16 | K ma bang khoa the 128.  Thu hoi: "EVX1" | ma the | nonce 16.
	// Dung ram[0..128) lam EM mong doi va kdf[0..128) lam ket qua RSA; xoa ca hai truoc khi tra.
	boolean kiemChuKyServer(byte[] nhan, byte[] maThe, byte[] tam, short vt, short daiDl, byte[] chuKy, short vtChuKy)
	{
		sha.reset();
		sha.update(nhan, (short) 0, (short) 4);
		sha.update(maThe, (short) 0, Ma.DAI_MA_THE);
		sha.doFinal(tam, vt, daiDl, ram, (short) 96);
		// EM = 00 01 FF..FF(74) 00 | DigestInfo 19 | bam 32 (bam da o ram[96..128))
		ram[0] = 0;
		ram[1] = 1;
		Util.arrayFillNonAtomic(ram, (short) 2, (short) 74, (byte) 0xFF);
		ram[76] = 0;
		Util.arrayCopyNonAtomic(DIGEST_INFO, (short) 0, ram, (short) 77, (short) 19);

		// chu ky ^ 65537 mod n. The that: MODE_ENCRYPT nhan du 128 byte.
		// jCardSim chi nhan 127 byte o che do ma -> dung MODE_DECRYPT (van la phep mu bang khoa cong khai,
		// ket qua bo byte 00 dau nen con 127 byte).
		short dai;
		try {
			rsaNoPad.init(khoaServer, Cipher.MODE_ENCRYPT);
			dai = rsaNoPad.doFinal(chuKy, vtChuKy, Ma.DAI_KHOA_RSA, kdf, (short) 0);
		} catch (CryptoException e) {
			if (e.getReason() != CryptoException.ILLEGAL_USE) throw e;
			rsaNoPad.init(khoaServer, Cipher.MODE_DECRYPT);
			dai = rsaNoPad.doFinal(chuKy, vtChuKy, Ma.DAI_KHOA_RSA, kdf, (short) 0);
		}
		boolean dung = (dai == Ma.DAI_KHOA_RSA || dai == (short) (Ma.DAI_KHOA_RSA - 1))
			&& Util.arrayCompare(ram, (short) (Ma.DAI_KHOA_RSA - dai), kdf, (short) 0, dai) == 0;
		Util.arrayFillNonAtomic(kdf, (short) 0, (short) 192, (byte) 0);
		Util.arrayFillNonAtomic(ram, (short) 0, (short) 128, (byte) 0);
		return dung;
	}

	// Giai "K ma bang khoa cong khai cua the" bang khoa rieng cua the -> K vao ram[64..80). Sai do dai -> false.
	boolean giaiKhoaMoi(byte[] tam, short vt)
	{
		rsaPkcs1.init(khoaThe.getPrivate(), Cipher.MODE_DECRYPT);
		short dai;
		try {
			dai = rsaPkcs1.doFinal(tam, vt, Ma.DAI_KHOA_RSA, kdf, (short) 0);
		} catch (CryptoException e) {
			return false; // dem PKCS#1 sai
		}
		if (dai == 16) Util.arrayCopyNonAtomic(kdf, (short) 0, ram, VT_K, (short) 16);
		Util.arrayFillNonAtomic(kdf, (short) 0, (short) 192, (byte) 0);
		return dai == 16;
	}

	// ===== Moc 2: ma hoa du lieu bang khoa K (AES-CBC tu lam tren ECB) =====
	// Can K dang mo o ram[64..80) (da VERIFY_PIN / UNBLOCK_PIN). Dung ram[0..32) lam vung tam.

	private static final short VT_TRUOC = 0;  // khoi ma truoc (chuoi CBC), 16 byte
	private static final short VT_GIU   = 16; // ban ma dang giai, 16 byte

	// Ma CBC tai cho: d[vt..vt+n), n boi 16, IV = iv[vtIv..+16)
	void maCbc(byte[] iv, short vtIv, byte[] d, short vt, short n)
	{
		Util.arrayCopyNonAtomic(iv, vtIv, ram, VT_TRUOC, (short) 16);
		khoaTam.setKey(ram, VT_K);
		aesEcb.init(khoaTam, Cipher.MODE_ENCRYPT);
		maCbcDaCoKhoa(d, vt, n);
		khoaTam.clearKey();
		Util.arrayFillNonAtomic(ram, (short) 0, (short) 32, (byte) 0);
	}

	private void maCbcDaCoKhoa(byte[] d, short vt, short n)
	{
		for (short b = vt; b < (short) (vt + n); b += 16) {
			for (short i = 0; i < 16; i++) d[(short) (b + i)] ^= ram[(short) (VT_TRUOC + i)];
			aesEcb.doFinal(d, b, (short) 16, d, b);
			Util.arrayCopyNonAtomic(d, b, ram, VT_TRUOC, (short) 16);
		}
	}

	// Giai CBC tai cho
	void giaiCbc(byte[] iv, short vtIv, byte[] d, short vt, short n)
	{
		Util.arrayCopyNonAtomic(iv, vtIv, ram, VT_TRUOC, (short) 16);
		khoaTam.setKey(ram, VT_K);
		aesEcb.init(khoaTam, Cipher.MODE_DECRYPT);
		giaiCbcDaCoKhoa(d, vt, n);
		khoaTam.clearKey();
		Util.arrayFillNonAtomic(ram, (short) 0, (short) 32, (byte) 0);
	}

	private void giaiCbcDaCoKhoa(byte[] d, short vt, short n)
	{
		for (short b = vt; b < (short) (vt + n); b += 16) {
			Util.arrayCopyNonAtomic(d, b, ram, VT_GIU, (short) 16);
			aesEcb.doFinal(d, b, (short) 16, d, b);
			for (short i = 0; i < 16; i++) d[(short) (b + i)] ^= ram[(short) (VT_TRUOC + i)];
			Util.arrayCopyNonAtomic(ram, VT_GIU, ram, VT_TRUOC, (short) 16);
		}
	}

	// Ma / giai mot khoi anh thu 'khoi': IV_khoi = AES-ECB(K, 14 byte dau ivAnh | khoi 2 byte)
	void maKhoiAnh(byte[] ivAnh, short khoi, byte[] d, short vt, short n, boolean ma)
	{
		Util.arrayCopyNonAtomic(ivAnh, (short) 0, ram, VT_TRUOC, (short) 14);
		Util.setShort(ram, (short) (VT_TRUOC + 14), khoi);
		khoaTam.setKey(ram, VT_K);
		aesEcb.init(khoaTam, Cipher.MODE_ENCRYPT);
		aesEcb.doFinal(ram, VT_TRUOC, (short) 16, ram, VT_TRUOC);
		if (ma) {
			maCbcDaCoKhoa(d, vt, n);
		} else {
			aesEcb.init(khoaTam, Cipher.MODE_DECRYPT);
			giaiCbcDaCoKhoa(d, vt, n);
		}
		khoaTam.clearKey();
		Util.arrayFillNonAtomic(ram, (short) 0, (short) 32, (byte) 0);
	}
}