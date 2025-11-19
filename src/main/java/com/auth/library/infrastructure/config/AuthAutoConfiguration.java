package com.auth.library.infrastructure.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AuthProperties.class)
@ComponentScan(basePackages = "com.auth.library")
public class AuthAutoConfiguration {
}
