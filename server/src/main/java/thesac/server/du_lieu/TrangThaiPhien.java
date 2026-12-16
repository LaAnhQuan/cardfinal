package thesac.server.du_lieu;

/**
 * TAO --/bat-dau--> DANG_SAC --/ket-thuc--> CHO_BIEN_NHAN --bien nhan--> KET_THUC
 * TAO --/ket-thuc--> CHO_BIEN_NHAN (phien do); TAO --/huy--> HUY; HUY --bien nhan den sau--> KET_THUC.
 */
public enum TrangThaiPhien { TAO, DANG_SAC, CHO_BIEN_NHAN, KET_THUC, HUY }
