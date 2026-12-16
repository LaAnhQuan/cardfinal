package thesac.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Server nghiep vu the sac xe dien: gia dien, lenh nap, phien sac, doi soat bien nhan (MySQL).
 * Chay:  .\chay.ps1  (can bien moi truong THESAC_DB_PASSWORD).
 * Server KHONG co API nao nhan PIN/PUK: PIN chi di tu web qua bridge xuong the.
 */
@SpringBootApplication
public class ServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(ServerApplication.class, args);
    }
}
