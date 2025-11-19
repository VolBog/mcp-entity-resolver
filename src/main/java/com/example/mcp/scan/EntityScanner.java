package com.example.mcp.scan;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.expr.NormalAnnotationExpr;
import com.github.javaparser.ast.expr.SingleMemberAnnotationExpr;

import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Component
public class EntityScanner {

    private final DatasourceResolver datasourceResolver;
    private final java.util.Map<String, List<EntityDefinition>> cache = new java.util.concurrent.ConcurrentHashMap<>();

    @Autowired
    public EntityScanner(DatasourceResolver datasourceResolver) {
        this.datasourceResolver = datasourceResolver;
    }

    public List<EntityDefinition> scan(String rootPath) {
        // Use configured root path if argument is null or empty
        String path = (rootPath != null && !rootPath.isEmpty()) ? rootPath : 
                      (datasourceResolver.getMcpProperties().getRootPath() != null ? datasourceResolver.getMcpProperties().getRootPath() : System.getProperty("user.dir"));

        if (cache.containsKey(path)) {
            return cache.get(path);
        }

        List<EntityDefinition> entities = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(Paths.get(path))) {
            paths.filter(Files::isRegularFile)
                 .filter(p -> p.toString().endsWith(".java"))
                 .forEach(p -> scanFile(p.toFile()).ifPresent(entities::add));
        } catch (IOException e) {
            e.printStackTrace();
        }
        
        cache.put(path, entities);
        return entities;
    }

    public void invalidateCache() {
        cache.clear();
    }

    private Optional<EntityDefinition> scanFile(File file) {
        try {
            CompilationUnit cu = StaticJavaParser.parse(file);
            Optional<ClassOrInterfaceDeclaration> classDecl = cu.findFirst(ClassOrInterfaceDeclaration.class);

            if (classDecl.isPresent() && isEntity(classDecl.get())) {
                ClassOrInterfaceDeclaration cls = classDecl.get();
                EntityDefinition entity = new EntityDefinition();
                entity.setClassName(cls.getNameAsString());
                entity.setPackageName(cu.getPackageDeclaration().map(pd -> pd.getNameAsString()).orElse(""));
                entity.setTableName(extractTableName(cls));
                entity.setDatasource(datasourceResolver.resolve(entity.getPackageName(), entity.getClassName(), file.getAbsolutePath()));

                for (FieldDeclaration field : cls.getFields()) {
                    field.getVariables().forEach(var -> {
                        EntityDefinition.FieldDefinition fieldDef = new EntityDefinition.FieldDefinition(
                                var.getNameAsString(), var.getTypeAsString());
                        
                        extractRelation(field).ifPresent(rel -> {
                            fieldDef.setRelationType(rel.type);
                            fieldDef.setTargetEntity(rel.target);
                        });

                        // Enhanced Metadata Extraction
                        fieldDef.setId(field.getAnnotationByName("Id").isPresent());
                        fieldDef.setGenerated(field.getAnnotationByName("GeneratedValue").isPresent());
                        
                        field.getAnnotationByName("NotNull").ifPresent(a -> fieldDef.getValidationConstraints().add("NotNull"));
                        field.getAnnotationByName("Size").ifPresent(a -> fieldDef.getValidationConstraints().add("Size"));
                        field.getAnnotationByName("Min").ifPresent(a -> fieldDef.getValidationConstraints().add("Min"));
                        field.getAnnotationByName("Max").ifPresent(a -> fieldDef.getValidationConstraints().add("Max"));
                        
                        entity.getFields().add(fieldDef);
                    });
                }
                return Optional.of(entity);
            }
        } catch (IOException e) {
            // Ignore parse errors
        }
        return Optional.empty();
    }

    private boolean isEntity(ClassOrInterfaceDeclaration cls) {
        return cls.getAnnotationByName("Entity").isPresent();
    }

    private String extractTableName(ClassOrInterfaceDeclaration cls) {
        Optional<AnnotationExpr> tableAnn = cls.getAnnotationByName("Table");
        if (tableAnn.isPresent()) {
            if (tableAnn.get().isNormalAnnotationExpr()) {
                NormalAnnotationExpr normal = tableAnn.get().asNormalAnnotationExpr();
                for (var pair : normal.getPairs()) {
                    if (pair.getNameAsString().equals("name")) {
                        return pair.getValue().toString().replace("\"", "");
                    }
                }
            }
        }
        return cls.getNameAsString(); // Default to class name
    }

    private static class RelationInfo {
        String type;
        String target;
        RelationInfo(String type, String target) { this.type = type; this.target = target; }
    }

    private Optional<RelationInfo> extractRelation(FieldDeclaration field) {
        if (field.getAnnotationByName("OneToMany").isPresent()) return Optional.of(new RelationInfo("OneToMany", getGenericType(field)));
        if (field.getAnnotationByName("ManyToOne").isPresent()) return Optional.of(new RelationInfo("ManyToOne", field.getElementType().asString()));
        if (field.getAnnotationByName("OneToOne").isPresent()) return Optional.of(new RelationInfo("OneToOne", field.getElementType().asString()));
        if (field.getAnnotationByName("ManyToMany").isPresent()) return Optional.of(new RelationInfo("ManyToMany", getGenericType(field)));
        return Optional.empty();
    }

    private String getGenericType(FieldDeclaration field) {
        String type = field.getElementType().asString();
        if (type.contains("<") && type.contains(">")) {
            return type.substring(type.indexOf("<") + 1, type.indexOf(">"));
        }
        return type;
    }
}
