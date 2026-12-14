package dev.chetan.categoriser;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class CategoriserApplication {

    public static void main(String[] args) {
        SpringApplication.run(CategoriserApplication.class, args);
    }
}
