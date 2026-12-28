package com.petcare.boot.booking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = {
        "com.petcare.common",
        "com.petcare.booking"
})
@EntityScan({"com.petcare.common.outbox", "com.petcare.booking"})
@EnableJpaRepositories({"com.petcare.common.outbox", "com.petcare.booking"})
@ConfigurationPropertiesScan({"com.petcare.common", "com.petcare.booking"})
@EnableScheduling
public class BookingServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(BookingServiceApplication.class, args);
    }
}
