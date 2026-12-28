package com.petcare;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@ConfigurationPropertiesScan("com.petcare")
@ComponentScan(
        basePackages = "com.petcare",
        excludeFilters = @ComponentScan.Filter(type = FilterType.REGEX, pattern = "com\\.petcare\\.boot\\..*")
)
public class PetCareApplication {

    public static void main(String[] args) {
        loadLocalDotenvIfPresent();
        SpringApplication.run(PetCareApplication.class, args);
    }

    /**
     * Loads key=value pairs from project .env (when launched from IDE or mvn without `source .env`)
     * without overriding already-set OS environment variables or JVM -D system properties.
     */
    private static void loadLocalDotenvIfPresent() {
        for (Path candidate : List.of(Path.of(".env"), Path.of("../.env"))) {
            if (!Files.isRegularFile(candidate)) {
                continue;
            }
            try {
                for (String rawLine : Files.readAllLines(candidate, StandardCharsets.UTF_8)) {
                    String line = rawLine.trim();
                    if (line.isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    int eqIndex = line.indexOf('=');
                    if (eqIndex <= 0) {
                        continue;
                    }
                    String key = line.substring(0, eqIndex).trim();
                    String val = line.substring(eqIndex + 1).trim();
                    if ((val.startsWith("\"") && val.endsWith("\""))
                            || (val.startsWith("'") && val.endsWith("'"))) {
                        if (val.length() >= 2) {
                            val = val.substring(1, val.length() - 1);
                        }
                    }
                    if (!key.isEmpty()
                            && System.getenv(key) == null
                            && System.getProperty(key) == null) {
                        System.setProperty(key, val);
                    }
                }
            } catch (IOException ignored) {
                // Ignore unreadable .env and fall back to standard environment configuration
            }
            break;
        }
    }
}
