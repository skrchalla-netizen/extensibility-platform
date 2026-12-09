package com.poc.extensibilityservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class ExtensibilityServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(ExtensibilityServiceApplication.class, args);
	}

}
