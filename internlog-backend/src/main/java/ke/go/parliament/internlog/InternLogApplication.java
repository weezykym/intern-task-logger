package ke.go.parliament.internlog;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Parliamentary Internship Activity Log System
 * Multi-tenant task tracking for SENATE, NATIONAL_ASSEMBLY, and JPS interns.
 */
@SpringBootApplication
@EnableScheduling   // enables @Scheduled for token cleanup job
public class InternLogApplication {

    public static void main(String[] args) {
        SpringApplication.run(InternLogApplication.class, args);
    }
}
