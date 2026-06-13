package com.drumlink.api.global.config;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EntityScan(basePackages = "com.drumlink.domain")
@EnableJpaRepositories(basePackages = "com.drumlink.infra.persistence")
public class PersistenceConfig {
}
