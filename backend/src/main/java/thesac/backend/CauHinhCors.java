package thesac.backend;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Chi cho trang chay tren chinh may nay (localhost, moi cong) goi /api. */
@Configuration
class CauHinhCors implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry r) {
        r.addMapping("/api/**")
            .allowedOriginPatterns("http://localhost:[*]", "http://127.0.0.1:[*]", "http://localhost", "http://127.0.0.1")
            .allowedMethods("GET", "POST", "PUT", "OPTIONS")
            .allowedHeaders("Content-Type");
    }
}
