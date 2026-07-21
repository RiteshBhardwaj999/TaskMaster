package com.example.taskmaster.controller;

import com.example.taskmaster.dto.ApiResponse;
import com.example.taskmaster.dto.TeamDto;
import com.example.taskmaster.dto.TeamRequest;
import com.example.taskmaster.security.CustomUserDetails;
import com.example.taskmaster.service.TeamService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Team/Project management controller.
 *
 * RESTful design:
 *   POST   /api/teams                          → Create team
 *   GET    /api/teams/{id}                      → Get team details
 *   GET    /api/teams/my                        → Get my teams
 *   POST   /api/teams/{id}/members              → Add member
 *   DELETE /api/teams/{id}/members/{userId}      → Remove member
 *   DELETE /api/teams/{id}                      → Delete team
 *
 * Notice how nested resources use nested URLs:
 *   /api/teams/{teamId}/members — members belong to a team
 *   This makes the API self-documenting and follows REST conventions.
 */
@RestController
@RequestMapping("/api/teams")
@RequiredArgsConstructor
public class TeamController {

    private final TeamService teamService;

    @PostMapping
    public ResponseEntity<ApiResponse<TeamDto>> createTeam(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @Valid @RequestBody TeamRequest.Create request) {
        TeamDto team = teamService.createTeam(currentUser.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "Team created successfully", team));
    }

    @GetMapping("/{teamId}")
    public ResponseEntity<ApiResponse<TeamDto>> getTeam(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long teamId) {
        TeamDto team = teamService.getTeam(currentUser.getId(), teamId);
        return ResponseEntity.ok(new ApiResponse<>(true, "Team retrieved", team));
    }

    @GetMapping("/my")
    public ResponseEntity<ApiResponse<List<TeamDto>>> getMyTeams(
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        List<TeamDto> teams = teamService.getMyTeams(currentUser.getId());
        return ResponseEntity.ok(new ApiResponse<>(true, "Teams retrieved", teams));
    }

    @PostMapping("/{teamId}/members")
    public ResponseEntity<ApiResponse<TeamDto>> addMember(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long teamId,
            @Valid @RequestBody TeamRequest.AddMember request) {
        TeamDto team = teamService.addMember(currentUser.getId(), teamId, request);
        return ResponseEntity.ok(new ApiResponse<>(true, "Member added successfully", team));
    }

    @DeleteMapping("/{teamId}/members/{memberUserId}")
    public ResponseEntity<ApiResponse<TeamDto>> removeMember(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long teamId,
            @PathVariable Long memberUserId) {
        TeamDto team = teamService.removeMember(currentUser.getId(), teamId, memberUserId);
        return ResponseEntity.ok(new ApiResponse<>(true, "Member removed successfully", team));
    }

    @DeleteMapping("/{teamId}")
    public ResponseEntity<ApiResponse<Void>> deleteTeam(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long teamId) {
        teamService.deleteTeam(currentUser.getId(), teamId);
        return ResponseEntity.ok(new ApiResponse<>(true, "Team deleted successfully"));
    }
}
