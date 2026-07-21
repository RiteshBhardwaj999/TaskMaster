package com.example.taskmaster.service;

import com.example.taskmaster.dto.TeamDto;
import com.example.taskmaster.dto.TeamRequest;
import com.example.taskmaster.entity.Team;
import com.example.taskmaster.entity.TeamMembership;
import com.example.taskmaster.entity.User;
import com.example.taskmaster.enums.TeamRole;
import com.example.taskmaster.exception.BadRequestException;
import com.example.taskmaster.exception.ResourceNotFoundException;
import com.example.taskmaster.exception.UnauthorizedException;
import com.example.taskmaster.mapper.EntityMapper;
import com.example.taskmaster.repository.TeamMembershipRepository;
import com.example.taskmaster.repository.TeamRepository;
import com.example.taskmaster.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Team/Project business logic.
 *
 * Design philosophy:
 *   - The user who creates a team automatically becomes the OWNER
 *   - OWNERs and ADMINs can add/remove members
 *   - Any team member can view the team and its tasks
 */
@Service
@RequiredArgsConstructor
@Transactional
public class TeamService {

    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final TeamMembershipRepository membershipRepository;
    private final EntityMapper mapper;

    /**
     * Create a new team. Creator becomes OWNER.
     */
    public TeamDto createTeam(Long userId, TeamRequest.Create request) {
        User creator = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        Team team = Team.builder()
                .name(request.getName())
                .description(request.getDescription())
                .build();

        team = teamRepository.save(team);

        // Add creator as OWNER
        TeamMembership membership = TeamMembership.builder()
                .user(creator)
                .team(team)
                .role(TeamRole.OWNER)
                .build();
        membershipRepository.save(membership);

        // Reload to get memberships populated
        team = teamRepository.findById(team.getId()).orElseThrow();
        return mapper.toTeamDto(team);
    }

    /**
     * Get a team by ID. Only members can view.
     */
    @Transactional(readOnly = true)
    public TeamDto getTeam(Long userId, Long teamId) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team", "id", teamId));
        validateMembership(userId, teamId);
        return mapper.toTeamDto(team);
    }

    /**
     * Get all teams the user belongs to.
     */
    @Transactional(readOnly = true)
    public List<TeamDto> getMyTeams(Long userId) {
        return teamRepository.findTeamsByUserId(userId).stream()
                .map(mapper::toTeamDto)
                .collect(Collectors.toList());
    }

    /**
     * Add a member to the team by email.
     * Only OWNER and ADMIN can add members.
     */
    public TeamDto addMember(Long userId, Long teamId, TeamRequest.AddMember request) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team", "id", teamId));

        // Check if the requesting user has permission
        TeamMembership requesterMembership = membershipRepository.findByUserIdAndTeamId(userId, teamId)
                .orElseThrow(() -> new UnauthorizedException("You are not a member of this team"));

        if (requesterMembership.getRole() != TeamRole.OWNER
                && requesterMembership.getRole() != TeamRole.ADMIN) {
            throw new UnauthorizedException("Only team owners and admins can add members");
        }

        // Find the user to add
        User newMember = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", request.getEmail()));

        // Check if already a member
        if (membershipRepository.existsByUserIdAndTeamId(newMember.getId(), teamId)) {
            throw new BadRequestException("User is already a member of this team");
        }

        TeamMembership membership = TeamMembership.builder()
                .user(newMember)
                .team(team)
                .role(TeamRole.MEMBER)
                .build();
        membershipRepository.save(membership);

        // Reload team with updated memberships
        team = teamRepository.findById(teamId).orElseThrow();
        return mapper.toTeamDto(team);
    }

    /**
     * Remove a member from the team.
     * OWNERs can remove anyone. ADMINs can remove MEMBERs.
     * OWNERs cannot be removed.
     */
    public TeamDto removeMember(Long userId, Long teamId, Long memberUserId) {
        TeamMembership requesterMembership = membershipRepository.findByUserIdAndTeamId(userId, teamId)
                .orElseThrow(() -> new UnauthorizedException("You are not a member of this team"));

        TeamMembership targetMembership = membershipRepository.findByUserIdAndTeamId(memberUserId, teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found in this team"));

        // Cannot remove the owner
        if (targetMembership.getRole() == TeamRole.OWNER) {
            throw new BadRequestException("Cannot remove the team owner");
        }

        // Only owner and admin can remove members
        if (requesterMembership.getRole() != TeamRole.OWNER
                && requesterMembership.getRole() != TeamRole.ADMIN) {
            throw new UnauthorizedException("You don't have permission to remove members");
        }

        membershipRepository.delete(targetMembership);

        Team team = teamRepository.findById(teamId).orElseThrow();
        return mapper.toTeamDto(team);
    }

    /**
     * Delete a team. Only the OWNER can delete.
     */
    public void deleteTeam(Long userId, Long teamId) {
        TeamMembership membership = membershipRepository.findByUserIdAndTeamId(userId, teamId)
                .orElseThrow(() -> new UnauthorizedException("You are not a member of this team"));

        if (membership.getRole() != TeamRole.OWNER) {
            throw new UnauthorizedException("Only the team owner can delete the team");
        }

        teamRepository.deleteById(teamId);
    }

    private void validateMembership(Long userId, Long teamId) {
        if (!membershipRepository.existsByUserIdAndTeamId(userId, teamId)) {
            throw new UnauthorizedException("You are not a member of this team");
        }
    }
}
