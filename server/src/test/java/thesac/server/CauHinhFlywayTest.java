package thesac.server;

import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** Profile test: moi lan khoi dong xoa sach database test roi chay lai V1, V2 (research muc 7). */
@Configuration
@Profile("test")
class CauHinhFlywayTest {
    @Bean
    FlywayMigrationStrategy xoaRoiTaoLai() {
        return f -> {
            f.clean();
            f.migrate();
        };
    }
}
