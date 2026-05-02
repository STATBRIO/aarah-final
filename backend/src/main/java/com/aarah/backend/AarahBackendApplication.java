package com.aarah.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AarahBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(AarahBackendApplication.class, args);
	}

}
