package vn.eduone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class EduoneBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(EduoneBackendApplication.class, args);
    }

}
