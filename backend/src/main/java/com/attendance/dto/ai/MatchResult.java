package com.attendance.dto.ai;

import com.attendance.entity.UserEntity;

public record MatchResult(
        UserEntity user,
        double score
) {
}