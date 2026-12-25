package com.attendance.entity;

import java.time.LocalDateTime;

import com.attendance.entity.converter.DoubleArrayJsonConverter;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "face_embeddings")
public class FaceEmbeddingEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Convert(converter = DoubleArrayJsonConverter.class)
    @Column(name = "embedding_json", nullable = false, columnDefinition = "json")
    private double[] embedding;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, columnDefinition = "ENUM('ENROLL', 'APPEND')")
    private EmbeddingSourceType sourceType = EmbeddingSourceType.ENROLL;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public FaceEmbeddingEntity() {
    }

    public FaceEmbeddingEntity(UserEntity user, double[] embedding, EmbeddingSourceType sourceType) {
        this.user = user;
        this.embedding = embedding;
        this.sourceType = sourceType;
    }

    @PrePersist
    protected void onCreate() {
        if (this.sourceType == null) {
            this.sourceType = EmbeddingSourceType.ENROLL;
        }
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public UserEntity getUser() {
        return user;
    }

    public void setUser(UserEntity user) {
        this.user = user;
    }

    public double[] getEmbedding() {
        return embedding;
    }

    public void setEmbedding(double[] embedding) {
        this.embedding = embedding;
    }

    public EmbeddingSourceType getSourceType() {
        return sourceType;
    }

    public void setSourceType(EmbeddingSourceType sourceType) {
        this.sourceType = sourceType;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}