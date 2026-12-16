package com.marketplace.marketplace_web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MarketplaceWebApplication {

	public static void main(String[] args) {
		SpringApplication.run(MarketplaceWebApplication.class, args);
	}

}
