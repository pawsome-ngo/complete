package com.pawsome.rescue.features.casemanagement;

import com.pawsome.rescue.auth.entity.User;
import com.pawsome.rescue.auth.repository.UserRepository;
import com.pawsome.rescue.features.casemanagement.dto.*;
import com.pawsome.rescue.features.casemanagement.entity.RescueCase;
import com.pawsome.rescue.features.casemanagement.entity.Team;
import com.pawsome.rescue.features.casemanagement.entity.TeamMember;
import com.pawsome.rescue.features.casemanagement.repository.RescueCaseRepository;
import com.pawsome.rescue.features.casemanagement.repository.TeamRepository;
import com.pawsome.rescue.features.chat.entity.ChatGroup;
import com.pawsome.rescue.features.incident.repository.IncidentRepository;
import com.pawsome.rescue.features.incident.repository.InterestedVolunteerRepository;
import com.pawsome.rescue.features.incident.entity.Incident;
import com.pawsome.rescue.features.chat.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TeamAssignmentService {

    @Autowired private UserRepository userRepository;
    @Autowired private InterestedVolunteerRepository interestedVolunteerRepository;
    @Autowired private IncidentRepository incidentRepository;
    @Autowired private TeamRepository teamRepository;
    @Autowired private RescueCaseRepository rescueCaseRepository;
    @Autowired private ChatService chatService;

    private static final String[] TEAM_NAMES = {"Alpha", "Bravo", "Charlie", "Delta", "Echo", "Foxtrot", "Golf", "Hotel", "India", "Juliett", "Kilo", "Lima", "Mike", "November", "Oscar", "Papa", "Quebec", "Romeo", "Sierra", "Tango", "Uniform", "Victor", "Whiskey", "X-ray", "Yankee", "Zulu"};

    public List<AvailableVolunteerDto> getAvailableVolunteersForIncident(Long incidentId) {
        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new IllegalArgumentException("Incident not found."));
        List<User> availableUsers = userRepository.findByAvailabilityStatus(User.AvailabilityStatus.Available);
        Set<Long> interestedUserIds = interestedVolunteerRepository.findByIncidentId(incidentId)
                .stream()
                .map(interest -> interest.getUser().getId())
                .collect(Collectors.toSet());
        Set<Long> engagedUserIds = rescueCaseRepository.findByIsActiveTrue()
                .stream()
                .filter(rescueCase -> !rescueCase.getIncident().getId().equals(incidentId)) // Exclude the current incident
                .flatMap(rescueCase -> rescueCase.getAssignedTeam().getTeamMembers().stream())
                .map(teamMember -> teamMember.getUser().getId())
                .collect(Collectors.toSet());

        // --- NEW LOGIC: Find users who have worked on this incident before ---
        Set<Long> previouslyWorkedUserIds = incident.getCases().stream()
                .filter(c -> !c.isActive()) // Look at closed/inactive cases for this incident
                .flatMap(c -> c.getAssignedTeam().getTeamMembers().stream())
                .map(tm -> tm.getUser().getId())
                .collect(Collectors.toSet());

        List<AvailableVolunteerDto> volunteers = availableUsers.stream()
                .map(user -> {
                    AvailableVolunteerDto dto = new AvailableVolunteerDto();
                    dto.setUserId(user.getId());
                    dto.setFirstName(user.getFirstName());
                    dto.setHasVehicle(user.getHasVehicle());
                    dto.setHasMedicineBox(user.getHasMedicineBox());
                    dto.setExperienceLevel(user.getExperienceLevel());
                    dto.setHasShownInterest(interestedUserIds.contains(user.getId()));
                    dto.setIsEngagedInActiveCase(engagedUserIds.contains(user.getId()));
                    dto.setDistanceFromIncident(calculateDistance(
                            user.getLatitude(), user.getLongitude(),
                            incident.getLatitude(), incident.getLongitude()
                    ));
                    // --- SET THE NEW FIELD ---
                    dto.setHasPreviouslyWorkedOnIncident(previouslyWorkedUserIds.contains(user.getId()));
                    return dto;
                })
                .collect(Collectors.toList());

        volunteers.sort(Comparator
                // --- ADD NEW SORTING CRITERION ---
                .comparing(AvailableVolunteerDto::getHasPreviouslyWorkedOnIncident, Comparator.reverseOrder())
                .thenComparing(AvailableVolunteerDto::getHasShownInterest, Comparator.reverseOrder())
                .thenComparing(AvailableVolunteerDto::getDistanceFromIncident, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(AvailableVolunteerDto::getExperienceLevel, Comparator.reverseOrder())
        );

        return volunteers;
    }

    public static Double calculateDistance(Double lat1, Double lon1, Double lat2, Double lon2) {
        if (lat1 == null || lon1 == null || lat2 == null || lon2 == null) {
            return null;
        }
        final int R = 6371; // Radius of the earth in km
        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    @Transactional
    public AssignTeamResponseDto assignTeamToIncident(Long incidentId, AssignTeamDto assignTeamDto, Long assignerId) {
        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new IllegalArgumentException("Incident not found."));
        List<User> users = userRepository.findAllById(assignTeamDto.getUserIds());
        if (users.size() != assignTeamDto.getUserIds().size()) {
            throw new IllegalArgumentException("One or more users not found.");
        }
        User assigner = userRepository.findById(assignerId)
                .orElseThrow(() -> new IllegalArgumentException("Assigner not found."));

        incident.getCases().forEach(c -> c.setActive(false));

        Team teamToAssign = findOrCreateTeam(users);

        String chatGroupName = teamToAssign.getName() + " - Incident #" + incident.getId();
        ChatGroup chatGroup = chatService.createChatGroup(assignTeamDto.getUserIds(), chatGroupName, "INCIDENT", incident.getId());

        RescueCase rescueCase = new RescueCase();
        rescueCase.setIncident(incident);
        rescueCase.setAssignedTeam(teamToAssign);
        rescueCase.setChatGroup(chatGroup);
        rescueCase.setAssignedBy(assigner);
        rescueCase.setActive(true);
        RescueCase savedCase = rescueCaseRepository.save(rescueCase);

        incident.setStatus(Incident.IncidentStatus.ASSIGNED);
        incidentRepository.save(incident);

        // Convert the final result to the new DTO
        return convertToDto(savedCase);
    }

    private AssignTeamResponseDto convertToDto(RescueCase rescueCase) {
        AssignTeamResponseDto dto = new AssignTeamResponseDto();
        dto.setCaseId(rescueCase.getId());
        dto.setIncidentId(rescueCase.getIncident().getId());
        dto.setTeamName(rescueCase.getAssignedTeam().getName());
        dto.setChatGroupId(rescueCase.getChatGroup().getId());

        List<TeamMemberDto> memberDtos = rescueCase.getAssignedTeam().getTeamMembers().stream()
                .map(member -> {
                    TeamMemberDto memberDto = new TeamMemberDto();
                    memberDto.setUserId(member.getUser().getId());
                    memberDto.setFirstName(member.getUser().getFirstName());
                    memberDto.setFullName(member.getUser().getFirstName() + " " + member.getUser().getLastName());
                    return memberDto;
                })
                .collect(Collectors.toList());
        dto.setTeamMembers(memberDtos);

        return dto;
    }

    private Team findOrCreateTeam(List<User> users) {
        List<Long> userIds = users.stream().map(User::getId).collect(Collectors.toList());
        List<Team> existingTeams = teamRepository.findTeamsByExactMembers(userIds.size(), userIds);
        if (!existingTeams.isEmpty()) {
            return existingTeams.get(0);
        }
        Team newTeam = new Team();
        newTeam.setName("Team " + TEAM_NAMES[(int) (teamRepository.count() % TEAM_NAMES.length)]);
        for (User user : users) {
            TeamMember member = new TeamMember();
            member.setTeam(newTeam);
            member.setUser(user);
            newTeam.getTeamMembers().add(member);
        }
        return teamRepository.save(newTeam);
    }
    @Transactional(readOnly = true)
    public TeamDetailsDto getTeamDetailsByIncidentId(Long incidentId) {
        RescueCase rescueCase = rescueCaseRepository.findByIncidentIdAndIsActiveTrue(incidentId)
                .orElseThrow(() -> new IllegalArgumentException("No active case found for this incident."));

        Team team = rescueCase.getAssignedTeam();
        if (team == null) {
            throw new IllegalArgumentException("No team assigned to this case.");
        }

        TeamDetailsDto dto = new TeamDetailsDto();
        dto.setTeamName(team.getName());

        if (rescueCase.getAssignedBy() != null) {
            dto.setAssignedBy(rescueCase.getAssignedBy().getFirstName());
        }

        List<TeamMemberDto> memberDtos = team.getTeamMembers().stream()
                .map(member -> {
                    TeamMemberDto memberDto = new TeamMemberDto();
                    memberDto.setUserId(member.getUser().getId());
                    memberDto.setFirstName(member.getUser().getFirstName());
                    memberDto.setFullName(member.getUser().getFirstName() + " " + member.getUser().getLastName());
                    return memberDto;
                })
                .collect(Collectors.toList());
        dto.setTeamMembers(memberDtos);

        return dto;
    }
}