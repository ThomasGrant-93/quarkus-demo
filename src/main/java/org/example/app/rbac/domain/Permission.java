package org.example.app.rbac.domain;

import io.quarkus.hibernate.reactive.panache.PanacheEntityBase;
import jakarta.persistence.*;

@Entity
@Table(name = "permissions")
public class Permission extends PanacheEntityBase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 128)
    public String code;

    public String description;

    public Permission() {
    }

    public Long getId() {
        return id;
    }
}
