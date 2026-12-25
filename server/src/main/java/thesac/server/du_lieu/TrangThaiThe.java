package thesac.server.du_lieu;

/**
 * Trang thai the tren server. BAO_MAT: chu the bao mat -> khong nap, khong mo phien moi (quay mo lai duoc).
 * KHOA: admin dua vao danh sach den (gian lan, the bi danh cap...) kem ly do; chi admin mo lai.
 * DA_CAP_LAI: the cu sau khi admin duyet cap lai (so du chuyen sang the moi). THU_HOI: the da xoa sach de tai su dung.
 * Hai trang thai nay khong mo lai duoc.
 */
public enum TrangThaiThe { HOAT_DONG, BAO_MAT, KHOA, DA_CAP_LAI, THU_HOI }
