package com.pawsome.rescue.features.casemanagement;

import com.pawsome.rescue.auth.entity.User;
import com.pawsome.rescue.features.casemanagement.entity.RescueCase;
import com.pawsome.rescue.features.casemanagement.entity.Team;
import com.pawsome.rescue.features.casemanagement.repository.TeamRepository;
import com.pawsome.rescue.features.casemanagement.entity.TeamMember;
import com.pawsome.rescue.features.casemanagement.dto.CaseCompletionDetailsDto;
import com.pawsome.rescue.features.casemanagement.repository.RescueCaseRepository;
import com.pawsome.rescue.features.chat.entity.ChatGroup;
import com.pawsome.rescue.features.chat.repository.*;
import com.pawsome.rescue.features.incident.dto.IncidentDto;
import com.pawsome.rescue.features.incident.IncidentService;
import com.pawsome.rescue.features.incident.repository.IncidentMediaRepository;
import com.pawsome.rescue.features.incident.repository.IncidentRepository;
import com.pawsome.rescue.features.incident.repository.InterestedVolunteerRepository;
import com.pawsome.rescue.features.incident.entity.Incident;
import com.pawsome.rescue.features.incident.entity.IncidentMedia;
import com.pawsome.rescue.features.gdrive.GoogleDriveService;
import com.pawsome.rescue.features.user.entity.UserStats;
import com.pawsome.rescue.features.user.repository.UserStatsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RescueCaseService {

    @Autowired private RescueCaseRepository rescueCaseRepository;
    @Autowired private IncidentService incidentService;
    @Autowired private UserStatsRepository userStatsRepository;
    @Autowired private InterestedVolunteerRepository interestedVolunteerRepository;
    @Autowired private GoogleDriveService googleDriveService;
    @Autowired private IncidentMediaRepository incidentMediaRepository;
    @Autowired private ChatGroupRepository chatGroupRepository;
    @Autowired private ParticipantRepository participantRepository;
    @Autowired private MessageRepository messageRepository;
    @Autowired private ReactionRepository reactionRepository;
    @Autowired private ReadReceiptRepository readReceiptRepository;
    @Autowired private IncidentRepository incidentRepository;
    @Autowired private TeamRepository teamRepository;

    public List<IncidentDto> getMyCases(Long userId) {
        List<RescueCase> myCases = rescueCaseRepository.findActiveCasesByUserId(userId);
        return myCases.stream()
                .map(RescueCase::getIncident)
                .map(incidentService::convertToDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public void closeCase(Long incidentId, CaseCompletionDetailsDto details, List<MultipartFile> mediaFiles) {
        RescueCase rescueCase = rescueCaseRepository.findByIncidentIdAndIsActiveTrue(incidentId)
                .orElseThrow(() -> new IllegalArgumentException("Active case not found for incident ID: " + incidentId));

        Incident incident = rescueCase.getIncident();

        rescueCase.setActive(false);
        rescueCase.setResolutionNotes(details.getResolutionNotes());
        rescueCase.setClosedAt(LocalDateTime.now());
        incident.setStatus(Incident.IncidentStatus.ONGOING);
        incident.setCaseCount(incident.getCaseCount() + 1);

        Team assignedTeam = rescueCase.getAssignedTeam();
        if (assignedTeam != null) {
            assignedTeam.setCaseCount(assignedTeam.getCaseCount() + 1);
            teamRepository.save(assignedTeam);
        }

        if (details.getFinalLatitude() != null && details.getFinalLongitude() != null) {
            incident.setLatitude(details.getFinalLatitude());
            incident.setLongitude(details.getFinalLongitude());
        }

        if (mediaFiles != null && !mediaFiles.isEmpty()) {
            for (MultipartFile file : mediaFiles) {
                try {
                    String fileId = googleDriveService.uploadFile(file);
                    IncidentMedia media = new IncidentMedia();
                    media.setIncident(incident);
                    media.setRescueCase(rescueCase);
                    media.setFilePath(fileId);
                    media.setMediaType(incidentService.getMediaType(file.getContentType()));
                    incidentMediaRepository.save(media);
                } catch (IOException e) {
                    System.err.println("Could not upload file to Google Drive: " + file.getOriginalFilename());
                    e.printStackTrace();
                }
            }
        }

        updateVolunteerStats(rescueCase, details);
        interestedVolunteerRepository.deleteAllByIncidentId(incident.getId());

        ChatGroup chatGroupToDelete = rescueCase.getChatGroup();
        if (chatGroupToDelete != null) {
            String chatGroupId = chatGroupToDelete.getId();

            // First, break the link from the case and save it
            rescueCase.setChatGroup(null);
            rescueCaseRepository.save(rescueCase);

            // Now, delete all chat-related data
            reactionRepository.deleteAllByChatGroupId(chatGroupId);
            readReceiptRepository.deleteAllByChatGroupId(chatGroupId);
            messageRepository.deleteAllByChatGroupId(chatGroupId);
            participantRepository.deleteAllByChatGroupId(chatGroupId);
            chatGroupRepository.delete(chatGroupToDelete);
        }

        rescueCaseRepository.save(rescueCase);
        incidentRepository.save(incident);
    }

    private void updateVolunteerStats(RescueCase rescueCase, CaseCompletionDetailsDto details) {
        Incident incident = rescueCase.getIncident();
        Set<Long> interestedUserIds = interestedVolunteerRepository.findByIncidentId(incident.getId())
                .stream()
                .map(iv -> iv.getUser().getId())
                .collect(Collectors.toSet());

        List<TeamMember> teamMembers = rescueCase.getAssignedTeam().getTeamMembers();

        for (TeamMember member : teamMembers) {
            User user = member.getUser();

            UserStats stats = userStatsRepository.findById(user.getId())
                    .orElseThrow(() -> new IllegalStateException("UserStats not found for user ID: " + user.getId()));

            // Apply points and hearts updates
            if (interestedUserIds.contains(user.getId())) {
                stats.setPoints(stats.getPoints() + 5);
                stats.setHearts(stats.getHearts() + 1);
            } else {
                stats.setPoints(stats.getPoints() + 4);
            }

            Double distance = TeamAssignmentService.calculateDistance(
                    user.getLatitude(), user.getLongitude(),
                    incident.getLatitude(), incident.getLongitude()
            );

            if (distance != null) {
                stats.setDistanceTraveled(stats.getDistanceTraveled() + distance);
            }

            stats.setCasesCompleted(stats.getCasesCompleted() + 1);

            userStatsRepository.save(stats);
        }
    }
}