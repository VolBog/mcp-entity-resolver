package com.example.mcp.scan;

import java.util.ArrayList;
import java.util.List;

public class EntityDefinition {
    private String className;
    private String packageName;
    private String tableName;
    private String datasource;
    private List<FieldDefinition> fields = new ArrayList<>();

    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    public String getPackageName() { return packageName; }
    public void setPackageName(String packageName) { this.packageName = packageName; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getDatasource() { return datasource; }
    public void setDatasource(String datasource) { this.datasource = datasource; }

    public List<FieldDefinition> getFields() { return fields; }
    public void setFields(List<FieldDefinition> fields) { this.fields = fields; }

    public static class FieldDefinition {
        private String name;
        private String type;
        private String relationType; // e.g., OneToMany, ManyToOne
        private String targetEntity; // for relations
        private boolean isId;
        private boolean isGenerated;
        private List<String> validationConstraints = new ArrayList<>();

        public FieldDefinition(String name, String type) {
            this.name = name;
            this.type = type;
        }

        public String getName() { return name; }
        public String getType() { return type; }
        
        public String getRelationType() { return relationType; }
        public void setRelationType(String relationType) { this.relationType = relationType; }

        public String getTargetEntity() { return targetEntity; }
        public void setTargetEntity(String targetEntity) { this.targetEntity = targetEntity; }

        public boolean isId() { return isId; }
        public void setId(boolean id) { isId = id; }

        public boolean isGenerated() { return isGenerated; }
        public void setGenerated(boolean generated) { isGenerated = generated; }

        public List<String> getValidationConstraints() { return validationConstraints; }
        public void setValidationConstraints(List<String> validationConstraints) { this.validationConstraints = validationConstraints; }
    }
}
