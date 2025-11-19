package com.example.mcp;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
@ConfigurationProperties(prefix = "mcp")
public class McpProperties {

    private String rootPath;
    private Map<String, String> datasources = new HashMap<>();
    private Map<String, String> datasourcePaths = new HashMap<>();

    public String getRootPath() {
        return rootPath;
    }

    public void setRootPath(String rootPath) {
        this.rootPath = rootPath;
    }

    public Map<String, String> getDatasources() {
        return datasources;
    }

    public void setDatasources(Map<String, String> datasources) {
        this.datasources = datasources;
    }

    public Map<String, String> getDatasourcePaths() {
        return datasourcePaths;
    }

    public void setDatasourcePaths(Map<String, String> datasourcePaths) {
        this.datasourcePaths = datasourcePaths;
    }
}
