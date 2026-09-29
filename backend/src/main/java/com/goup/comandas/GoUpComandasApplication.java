package com.goup.comandas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class GoUpComandasApplication {

    public static void main(String[] args) {
        SpringApplication.run(GoUpComandasApplication.class, args);
    }
}
