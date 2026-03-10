package ke.go.parliament.internlog;

// src/test/java/ke/go/parliament/internlog/HashGeneratorTest.java

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class HashGeneratorTest {

    @Test
    void printHashes() {
        BCryptPasswordEncoder enc = new BCryptPasswordEncoder();
        System.out.println("Senate:  " + enc.encode("Admin@Senate2026"));
        System.out.println("NA:      " + enc.encode("Admin@Na2026"));
        System.out.println("JPS:     " + enc.encode("Admin@Jps2026"));
    }
}
