package com.example.mcp.service;

import com.example.mcp.scan.EntityDefinition;
import com.example.mcp.scan.EntityScanner;
import com.google.gson.Gson;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EntityMcpService {

    private final EntityScanner entityScanner;
    private final Gson gson = new Gson();

    public EntityMcpService(EntityScanner entityScanner) {
        this.entityScanner = entityScanner;
    }

    @Tool(description = "Scan the codebase for Hibernate entities and return their structure including fields and relationships. Takes an optional 'path' parameter to specify the root directory for scanning.")
    public String scanEntities(String path) {
        try {
            // Use provided path or fallback to current working directory
            String scanPath = (path != null && !path.isEmpty()) ? path : System.getProperty("user.dir");
            List<EntityDefinition> entities = entityScanner.scan(scanPath);
            return gson.toJson(entities);
        } catch (Exception e) {
            return "{\"error\": \"Failed to scan entities: " + e.getMessage() + "\"}";
        }
    }

    @Tool(description = "Find related entities starting from a given entity up to a specified depth (default 5). Returns the subgraph of related entities.")
    public String findRelatedEntities(String entityName, int depth) {
        try {
            int searchDepth = (depth > 0) ? depth : 5;
            String scanPath = System.getProperty("user.dir");
            List<EntityDefinition> allEntities = entityScanner.scan(scanPath);
            
            // Build lookup map
            java.util.Map<String, EntityDefinition> entityMap = new java.util.HashMap<>();
            for (EntityDefinition entity : allEntities) {
                entityMap.put(entity.getClassName(), entity);
            }

            if (!entityMap.containsKey(entityName)) {
                 // Try to find by simple name if full name not provided
                 java.util.Optional<EntityDefinition> match = allEntities.stream()
                     .filter(e -> e.getClassName().equals(entityName) || e.getClassName().endsWith("." + entityName))
                     .findFirst();
                 if (match.isPresent()) {
                     entityName = match.get().getClassName();
                 } else {
                    return "{\"error\": \"Entity not found: " + entityName + "\"}";
                 }
            }

            // BFS Traversal
            java.util.Set<String> visited = new java.util.HashSet<>();
            java.util.Queue<String> queue = new java.util.LinkedList<>();
            java.util.Map<String, Integer> levels = new java.util.HashMap<>();
            
            queue.add(entityName);
            visited.add(entityName);
            levels.put(entityName, 0);
            
            List<EntityDefinition> result = new java.util.ArrayList<>();
            
            while (!queue.isEmpty()) {
                String currentName = queue.poll();
                int currentLevel = levels.get(currentName);
                
                EntityDefinition currentEntity = entityMap.get(currentName);
                if (currentEntity != null) {
                    result.add(currentEntity);
                    
                    if (currentLevel < searchDepth) {
                        for (EntityDefinition.FieldDefinition field : currentEntity.getFields()) {
                            if (field.getTargetEntity() != null) {
                                String target = field.getTargetEntity();
                                String resolvedTarget = resolveTarget(target, entityMap.keySet());
                                
                                if (resolvedTarget != null && !visited.contains(resolvedTarget)) {
                                    visited.add(resolvedTarget);
                                    levels.put(resolvedTarget, currentLevel + 1);
                                    queue.add(resolvedTarget);
                                }
                            }
                        }
                    }
                }
            }

            return gson.toJson(result);
        } catch (Exception e) {
            return "{\"error\": \"Failed to resolve entities: " + e.getMessage() + "\"}";
        }
    }

    private String resolveTarget(String target, java.util.Set<String> availableClasses) {
        if (availableClasses.contains(target)) return target;
        for (String cls : availableClasses) {
            if (cls.endsWith("." + target) || cls.equals(target)) {
                return cls;
            }
        }
        return null;
    }

    @Tool(description = "Generate a Mermaid.js class diagram string representing the entity relationships.")
    public String generateEntityGraph() {
        try {
            String scanPath = System.getProperty("user.dir");
            List<EntityDefinition> entities = entityScanner.scan(scanPath);
            
            StringBuilder mermaid = new StringBuilder("classDiagram\n");
            
            for (EntityDefinition entity : entities) {
                mermaid.append("    class ").append(entity.getClassName()).append(" {\n");
                for (EntityDefinition.FieldDefinition field : entity.getFields()) {
                    String type = field.getType();
                    // Escape generic types for mermaid
                    type = type.replace("<", "~").replace(">", "~");
                    mermaid.append("        ").append(type).append(" ").append(field.getName()).append("\n");
                }
                mermaid.append("    }\n");
                
                for (EntityDefinition.FieldDefinition field : entity.getFields()) {
                    if (field.getTargetEntity() != null) {
                        String relation = "--"; // Default
                        if ("OneToMany".equals(field.getRelationType())) relation = "\"1\" --> \"*\"";
                        else if ("ManyToOne".equals(field.getRelationType())) relation = "\"*\" --> \"1\"";
                        else if ("OneToOne".equals(field.getRelationType())) relation = "\"1\" --> \"1\"";
                        else if ("ManyToMany".equals(field.getRelationType())) relation = "\"*\" --> \"*\"";
                        
                        // Simple target resolution for graph
                        String target = field.getTargetEntity();
                        // Try to find simple name match to avoid full package names in graph if possible
                        // or just use what we have. Mermaid handles dots fine usually.
                        
                        mermaid.append("    ").append(entity.getClassName()).append(" ").append(relation).append(" ").append(target).append("\n");
                    }
                }
            }
            
            return mermaid.toString();
        } catch (Exception e) {
            return "{\"error\": \"Failed to generate graph: " + e.getMessage() + "\"}";
        }
    }

    @Tool(description = "Clear the entity scanner cache to force a fresh scan on next request.")
    public String refreshCache() {
        entityScanner.invalidateCache();
        return "{\"status\": \"Cache cleared\"}";
    }
}";
        }
    }
}
