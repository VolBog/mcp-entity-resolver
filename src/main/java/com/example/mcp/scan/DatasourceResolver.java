package com.example.mcp.scan;

import org.springframework.stereotype.Component;
import java.util.Map;

@Component
public class DatasourceResolver {

    private final McpProperties mcpProperties;

    public DatasourceResolver(McpProperties mcpProperties) {
        this.mcpProperties = mcpProperties;
    }

    public McpProperties getMcpProperties() {
        return mcpProperties;
    }

    public String resolve(String packageName, String className, String filePath) {
        // 1. Check path-based configuration first
        if (filePath != null) {
            for (Map.Entry<String, String> entry : mcpProperties.getDatasourcePaths().entrySet()) {
                if (filePath.startsWith(entry.getKey())) {
                    return entry.getValue();
                }
            }
        }

        // 2. Fallback to package-based configuration
        for (Map.Entry<String, String> entry : mcpProperties.getDatasources().entrySet()) {
            if (packageName.startsWith(entry.getKey())) {
                return entry.getValue();
            }
        }
        
        // Default fallback
        return "DefaultDatasource";
    }
}
