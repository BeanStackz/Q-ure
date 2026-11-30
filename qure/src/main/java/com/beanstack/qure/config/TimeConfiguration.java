package com.beanstack.qure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.ZoneId;

@Configuration
public class TimeConfiguration {

    @Bean
    public ZoneId clinicZoneId(
            @Value("${app.clinic.time-zone}") String timeZone
    ) {
        return ZoneId.of(timeZone);
    }
}