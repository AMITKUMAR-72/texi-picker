package com.example.registry;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.net.eureka.server.EnableEurekaServer;

@SpringBootApplication
@EnableEurekaServer
public class UberprojectServiceregistryApplication {

	public static void main(String[] args) {
		SpringApplication.run(UberprojectServiceregistryApplication.class, args);
	}

}

