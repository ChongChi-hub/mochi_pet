package com.petcare.boot.payment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = {
        "com.petcare.common",
        "com.petcare.payment"
})
@EntityScan({"com.petcare.common.outbox", "com.petcare.payment"})
@EnableJpaRepositories({"com.petcare.common.outbox", "com.petcare.payment"})
@ConfigurationPropertiesScan({"com.petcare.common", "com.petcare.payment"})
public class PaymentServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaymentServiceApplication.class, args);
    }
}
