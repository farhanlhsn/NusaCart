package com.TryCatch.NusaCart;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class NusaCartApplication {

	public static void main(String[] args) {
		SpringApplication.run(NusaCartApplication.class, args);
		System.out.println("Hello NusaCart");
	}

}
