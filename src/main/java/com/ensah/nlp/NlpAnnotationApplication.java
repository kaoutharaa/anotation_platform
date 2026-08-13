package com.ensah.nlp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class NlpAnnotationApplication {
    public static void main(String[] args) {
        SpringApplication.run(NlpAnnotationApplication.class, args);
    }
}
