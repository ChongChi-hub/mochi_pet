package com.petcare.boot.engagement;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = {
        "com.petcare.common",
        "com.petcare.notification",
        "com.petcare.support",
        "com.petcare.report",
        "com.petcare.navigation",
        "com.petcare.theme",
        "com.petcare.ai"
})
@EntityScan({
        "com.petcare.common.outbox",
        "com.petcare.notification",
        "com.petcare.support",
        "com.petcare.report",
        "com.petcare.navigation",
        "com.petcare.theme",
        "com.petcare.ai"
})
@EnableJpaRepositories({
        "com.petcare.common.outbox",
        "com.petcare.notification",
        "com.petcare.support",
        "com.petcare.report",
        "com.petcare.navigation",
        "com.petcare.theme",
        "com.petcare.ai"
})
@ConfigurationPropertiesScan({
        "com.petcare.common",
        "com.petcare.notification",
        "com.petcare.support",
        "com.petcare.report",
        "com.petcare.navigation",
        "com.petcare.theme",
        "com.petcare.ai"
})
public class EngagementServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EngagementServiceApplication.class, args);
    }
}
