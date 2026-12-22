package com.nicabstation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class NicabStationApplication {

	public static void main(String[] args) {
		SpringApplication.run(NicabStationApplication.class, args);
	}

}
