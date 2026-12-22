package com.nicabstation;

import org.springframework.boot.SpringApplication;

public class TestNicabStationApplication {

	public static void main(String[] args) {
		SpringApplication.from(NicabStationApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
