package com.bookstore.api.domain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;

@Entity @Table(name = "articles") @Getter @Setter @NoArgsConstructor
public class ArticleEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 250) private String title;
    @Column(nullable = false, unique = true, length = 280) private String slug;
    @Column(nullable = false, columnDefinition = "text") private String content;
    @Column(nullable = false, length = 20) private String status = "DRAFT";
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();
    @Column(name = "updated_at", nullable = false) private Instant updatedAt = Instant.now();

    @PreUpdate
    public void updateTimestamp() {
        updatedAt = Instant.now();
    }
}

