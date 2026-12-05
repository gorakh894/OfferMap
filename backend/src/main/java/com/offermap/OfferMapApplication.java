package com.offermap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class OfferMapApplication {

    public static void main(String[] args) {
        SpringApplication.run(OfferMapApplication.class, args);
    }
}
