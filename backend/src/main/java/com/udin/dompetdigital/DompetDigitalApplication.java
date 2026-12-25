package com.udin.dompetdigital;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Pintu masuk utama aplikasi Spring Boot (mirip public/index.php + artisan serve di Laravel).
 * Anotasi @SpringBootApplication memindai semua class di package com.udin.dompetdigital
 * (Controller, Filter, Service, Repository, Entity) dan menyalakan server Tomcat di port 8080.
 */
@SpringBootApplication
@EnableScheduling
public class DompetDigitalApplication {

    /**
     * Method pertama yang dijalankan JVM saat aplikasi start.
     * Menyerahkan kontrol ke SpringApplication untuk membaca application.properties dan mendaftarkan semua Bean.
     */
    public static void main(String[] args) {
        SpringApplication.run(DompetDigitalApplication.class, args);
    }

}
