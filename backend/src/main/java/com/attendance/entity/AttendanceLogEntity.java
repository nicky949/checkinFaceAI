package com.attendance.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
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
@Table(name = "attendance_logs")
public class AttendanceLogEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, columnDefinition = "ENUM('CHECK_IN', 'CHECK_OUT')")
    private AttendanceAction action;

    @Column(name = "sim_score", nullable = false, precision = 6, scale = 4)
    private BigDecimal simScore;

    @Column(name = "liveness_score", nullable = true, precision = 6, scale = 4)
    private BigDecimal livenessScore;

    @Column(name = "logged_at", nullable = false, columnDefinition = "DATETIME(6)")
    private LocalDateTime loggedAt;

    public AttendanceLogEntity() {
    }

    public AttendanceLogEntity(
            UserEntity user,
            AttendanceAction action,
            BigDecimal simScore,
            BigDecimal livenessScore,
            LocalDateTime loggedAt) {
        this.user = user;
        this.action = action;
        this.simScore = simScore;
        this.livenessScore = livenessScore;
        this.loggedAt = loggedAt;
    }

    @PrePersist
    protected void onCreate() {
        if (this.loggedAt == null) {
            this.loggedAt = LocalDateTime.now();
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

    public AttendanceAction getAction() {
        return action;
    }

    public void setAction(AttendanceAction action) {
        this.action = action;
    }

    public BigDecimal getSimScore() {
        return simScore;
    }

    public void setSimScore(BigDecimal simScore) {
        this.simScore = simScore;
    }

    public BigDecimal getLivenessScore() {
        return livenessScore;
    }

    public void setLivenessScore(BigDecimal livenessScore) {
        this.livenessScore = livenessScore;
    }

    public LocalDateTime getLoggedAt() {
        return loggedAt;
    }

    public void setLoggedAt(LocalDateTime loggedAt) {
        this.loggedAt = loggedAt;
    }
}