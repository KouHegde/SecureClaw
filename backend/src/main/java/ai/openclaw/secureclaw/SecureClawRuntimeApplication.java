package ai.openclaw.secureclaw;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SecureClawRuntimeApplication {

	public static void main(String[] args) {
		SpringApplication.run(SecureClawRuntimeApplication.class, args);
	}

}
