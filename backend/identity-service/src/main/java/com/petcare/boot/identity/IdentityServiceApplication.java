package com.petcare.boot.identity;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = {
        "com.petcare.common",
        "com.petcare.auth",
        "com.petcare.user",
        "com.petcare.pet"
})
@EntityScan({"com.petcare.common.outbox", "com.petcare.auth", "com.petcare.user", "com.petcare.pet"})
@EnableJpaRepositories({"com.petcare.common.outbox", "com.petcare.auth", "com.petcare.user", "com.petcare.pet"})
@ConfigurationPropertiesScan({"com.petcare.common", "com.petcare.auth", "com.petcare.user", "com.petcare.pet"})
@EnableScheduling
public class IdentityServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(IdentityServiceApplication.class, args);
    }
}
