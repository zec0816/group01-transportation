package com.masai.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Module 5 - turns on the settings and the scheduled reminder job. */
@Configuration
@EnableScheduling
@EnableConfigurationProperties(FeedbackProperties.class)
public class FeedbackConfig {
}
