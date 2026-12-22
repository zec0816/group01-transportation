package com.masai.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Module 2 - Java-based bean configuration.
 *
 * The Clock is a bean so that every Module 2 service gets "now" through
 * dependency injection; tests replace it with a fixed clock to make expiry and
 * past-date rules repeatable.
 */
@Configuration
@EnableConfigurationProperties(SchedulingProperties.class)
public class SchedulingConfig {

	@Bean
	public Clock clock() {
		return Clock.system(ZoneId.of("Asia/Kuala_Lumpur"));
	}
}
