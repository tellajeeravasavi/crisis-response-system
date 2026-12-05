package com.project.crisisresponse.system.dto;

public record DatabaseInfo(String version, boolean pgvectorInstalled, String pgvectorVersion) {
}
