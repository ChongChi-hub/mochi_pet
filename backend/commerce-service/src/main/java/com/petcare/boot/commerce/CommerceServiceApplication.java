package com.petcare.boot.commerce;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = {
        "com.petcare.common",
        "com.petcare.catalog",
        "com.petcare.order",
        "com.petcare.voucher",
        "com.petcare.branch"
})
@EntityScan({
        "com.petcare.common.outbox",
        "com.petcare.catalog",
        "com.petcare.order",
        "com.petcare.voucher",
        "com.petcare.branch"
})
@EnableJpaRepositories({
        "com.petcare.common.outbox",
        "com.petcare.catalog",
        "com.petcare.order",
        "com.petcare.voucher",
        "com.petcare.branch"
})
@ConfigurationPropertiesScan({
        "com.petcare.common",
        "com.petcare.catalog",
        "com.petcare.order",
        "com.petcare.voucher",
        "com.petcare.branch"
})
@EnableScheduling
public class CommerceServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CommerceServiceApplication.class, args);
    }
}
