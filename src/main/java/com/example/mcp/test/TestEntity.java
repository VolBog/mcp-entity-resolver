package com.example.mcp.test;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.OneToMany;
import java.util.List;

@Entity
@Table(name = "test_users")
public class TestEntity {
    @Id
    private Long id;
    
    private String username;
    
    @OneToMany
    private List<String> orders;
}
