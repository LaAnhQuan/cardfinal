package thesac.server;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Moi loi deu tra JSON {"ok":false,"loi":"..."} kem ma HTTP. */
@RestControllerAdvice
class XuLyLoi {

    @ExceptionHandler(LoiNghiepVu.class)
    ResponseEntity<Map<String, Object>> loiNghiepVu(LoiNghiepVu e) {
        return ResponseEntity.status(e.http).body(loi(e.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String, Object>> jsonHong(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(loi("Dữ liệu gửi lên không phải JSON hợp lệ"));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<Map<String, Object>> khongCo(NoResourceFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(loi("Không có đường dẫn /" + e.getResourcePath()));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<Map<String, Object>> saiMethod(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(loi("Đường dẫn không hỗ trợ " + e.getMethod()));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Map<String, Object>> khac(Exception e) {
        return ResponseEntity.internalServerError().body(loi("Lỗi server: " + e));
    }

    private static Map<String, Object> loi(String loi) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", false);
        m.put("loi", loi);
        return m;
    }
}
