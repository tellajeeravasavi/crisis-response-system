package com.project.crisisresponse.system;

import com.project.crisisresponse.system.dto.DatabaseInfo;
import com.project.crisisresponse.system.dto.SystemInfoResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
public class SystemInfoService {

    private final SystemInfoRepository repository;
    private final String applicationName;
    private final String version;

    public SystemInfoService(SystemInfoRepository repository,
                             @Value("${spring.application.name}") String applicationName,
                             ObjectProvider<BuildProperties> buildProperties) {
        this.repository = repository;
        this.applicationName = applicationName;
        BuildProperties build = buildProperties.getIfAvailable();
        this.version = build != null ? build.getVersion() : "dev";
    }

    @Transactional(readOnly = true)
    public SystemInfoResponse getSystemInfo() {
        Optional<String> pgvector = repository.extensionVersion("vector");
        DatabaseInfo database = new DatabaseInfo(
                repository.databaseVersion(),
                pgvector.isPresent(),
                pgvector.orElse(null));
        return new SystemInfoResponse(applicationName, version, "UP", Instant.now(), database);
    }
}
