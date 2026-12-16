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
	private AESKey khoaTam;      // khoa AES tam (KPIN, KPUK), nam trong RAM
	private Cipher aesEcb;
	private Cipher rsaNoPad;     // ky: tu ghep dem PKCS#1 v1.5 (JCIDE khong co ALG_RSA_SHA_256_PKCS1)
	private RandomData ngauNhien;
	private KeyPair khoaThe;     // cap khoa RSA-1024 cua the
	private RSAPublicKey khoaServer;

	MatMa()
	{
		ram = JCSystem.makeTransientByteArray((short) 128, JCSystem.CLEAR_ON_DESELECT);
		sha = MessageDigest.getInstance(MessageDigest.ALG_SHA_256, false);
		khoaTam = (AESKey) KeyBuilder.buildKey(KeyBuilder.TYPE_AES_TRANSIENT_DESELECT,
			KeyBuilder.LENGTH_AES_128, false);
		aesEcb = Cipher.getInstance(Cipher.ALG_AES_BLOCK_128_ECB_NOPAD, false);
		rsaNoPad = Cipher.getInstance(Cipher.ALG_RSA_NOPAD, false);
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

	// hop = AES-ECB(16 byte dau SHA-256(biMat | salt), K). K nam o ram[64..80).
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

	// khoaTam = 16 byte dau SHA-256(biMat | salt). Xoa ram[0..64) sau khi dung.
	private void datKhoaTam(byte[] biMat, short vtBiMat, short daiBiMat, byte[] salt, short vtSalt)
	{
		Util.arrayCopyNonAtomic(biMat, vtBiMat, ram, (short) 0, daiBiMat);
		Util.arrayCopyNonAtomic(salt, vtSalt, ram, daiBiMat, (short) 16);
		sha.reset();
		sha.doFinal(ram, (short) 0, (short) (daiBiMat + 16), ram, (short) 32);
		khoaTam.setKey(ram, (short) 32);
		Util.arrayFillNonAtomic(ram, (short) 0, (short) 64, (byte) 0); // xoa bi mat, giu K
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