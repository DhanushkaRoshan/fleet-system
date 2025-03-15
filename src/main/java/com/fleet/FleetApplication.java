package com.fleet;

import jakarta.annotation.PostConstruct;
import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class FleetApplication {

    /**
     * The app runs in UTC, deliberately and everywhere.
     *
     * <p>Business times such as {@code schedule.start_at} are {@link java.time.LocalDateTime}
     * and are meant to be stored exactly as typed. The MySQL driver, however, converts
     * {@code java.sql.Timestamp} between the JVM zone and the connection zone, so on a laptop
     * at UTC-5 a trip booked for 06:00 lands in the database as 11:00 - disagreeing with the
     * rows the Flyway seed inserts through plain SQL. Pinning the JVM to UTC removes the
     * offset entirely and makes a developer machine behave like the container.
     */
    @PostConstruct
    void useUtc() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    public static void main(String[] args) {
        // Set before the context starts so the connection pool and Hibernate both see UTC.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(FleetApplication.class, args);
    }
}
