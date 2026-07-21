package com.example.taskmaster.dto;

import com.example.taskmaster.enums.TeamRole;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class TeamDto {
    private Long id;
    private String name;
    private String description;
    private LocalDateTime createdAt;
    private List<MemberDto> members;

    @Data
    @Builder
    public static class MemberDto {
        private Long userId;
        private String fullName;
        private String email;
        private TeamRole role;
        private LocalDateTime joinedAt;
    }
}
