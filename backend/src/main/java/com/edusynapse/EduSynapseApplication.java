package com.edusynapse;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class EduSynapseApplication {
    public static void main(String[] args) {
        SpringApplication.run(EduSynapseApplication.class, args);
    }
}
