package com.project.crisisresponse.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Kept separate from the main class so slice tests like @WebMvcTest don't try to load JPA. */
@Configuration
@EnableJpaAuditing
public class JpaConfig {
}
