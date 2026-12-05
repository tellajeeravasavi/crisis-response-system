package com.project.crisisresponse.system;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class SystemInfoRepository {

    private final JdbcTemplate jdbcTemplate;

    public SystemInfoRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public String databaseVersion() {
        return jdbcTemplate.queryForObject("SELECT version()", String.class);
    }

    public Optional<String> extensionVersion(String extensionName) {
        return jdbcTemplate
                .queryForList("SELECT extversion FROM pg_extension WHERE extname = ?", String.class, extensionName)
                .stream()
                .findFirst();
    }
}
