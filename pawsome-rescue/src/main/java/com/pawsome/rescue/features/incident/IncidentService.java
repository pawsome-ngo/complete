package com.pawsome.rescue.features.incident;

import com.pawsome.rescue.features.casemanagement.dto.TeamMemberDto;
import com.pawsome.rescue.features.incident.dto.*;
import com.pawsome.rescue.features.incident.entity.Incident;
import com.pawsome.rescue.features.incident.entity.IncidentMedia;
import com.pawsome.rescue.features.casemanagement.entity.RescueCase;
import com.pawsome.rescue.auth.entity.User;
import com.pawsome.rescue.features.incident.repository.IncidentMediaRepository;
import com.pawsome.rescue.features.incident.repository.IncidentRepository;
import com.pawsome.rescue.features.incident.repository.InterestedVolunteerRepository;
import com.pawsome.rescue.features.gdrive.FileStorageService;
import com.pawsome.rescue.features.gdrive.GoogleDriveService;
import com.pawsome.rescue.features.user.dto.UpdateLocationDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.pawsome.rescue.features.casemanagement.dto.RescueCaseHistoryDto;
import com.pawsome.rescue.features.chat.entity.ChatGroup;
import com.pawsome.rescue.features.chat.repository.ChatGroupRepository;
import com.pawsome.rescue.features.chat.repository.MessageRepository;
import com.pawsome.rescue.features.chat.repository.ParticipantRepository;
import com.pawsome.rescue.features.chat.repository.ReactionRepository;
import com.pawsome.rescue.features.chat.repository.ReadReceiptRepository;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class IncidentService {

    private static final Logger logger = LoggerFactory.getLogger(IncidentService.class);

    @Autowired
    private IncidentRepository incidentRepository;

    @Autowired
    private IncidentMediaRepository incidentMediaRepository;

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private InterestedVolunteerRepository interestedVolunteerRepository; // Inject the repository

    @Autowired
    private GoogleDriveService googleDriveService;

    @Autowired private ReactionRepository reactionRepository;
    @Autowired private ReadReceiptRepository readReceiptRepository;
    @Autowired private MessageRepository messageRepository;
    @Autowired private ParticipantRepository participantRepository;
    @Autowired private ChatGroupRepository chatGroupRepository;


    @Transactional
    public Optional<Incident> initiateCase(Long id) {
        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Incident not found with ID: " + id));

        // Enforce the workflow rule
        if (incident.getStatus() != Incident.IncidentStatus.ASSIGNED) {
            throw new IllegalStateException("Only an ASSIGNED case can be initiated.");
        }

        incident.setStatus(Incident.IncidentStatus.IN_PROGRESS);
        return Optional.of(incidentRepository.save(incident));
    }

    @Transactional
    public Incident reportIncident(IncidentReportDto reportDto, List<MultipartFile> mediaFiles) {
        Incident incident = new Incident();
        incident.setInformerName(reportDto.getInformerName());
        incident.setContactNumber(reportDto.getContactNumber());
        incident.setLatitude(reportDto.getLatitude());
        incident.setLongitude(reportDto.getLongitude());
        incident.setLocation(reportDto.getLocation());
        incident.setAnimalType(reportDto.getAnimalType());
        incident.setDescription(reportDto.getDescription());
        Incident savedIncident = incidentRepository.save(incident);

        if (mediaFiles != null && !mediaFiles.isEmpty()) {
            for (MultipartFile file : mediaFiles) {
                try {
                    String fileId = googleDriveService.uploadFile(file);
                    IncidentMedia media = new IncidentMedia();
                    media.setIncident(savedIncident);
                    // --- MODIFIED: Store the File ID ---
                    media.setFilePath(fileId);
                    media.setMediaType(getMediaType(file.getContentType()));
                    incidentMediaRepository.save(media);
                } catch (IOException e) {
                    logger.error("Could not upload file to Google Drive: {}", file.getOriginalFilename(), e);
                }
            }
        }
        return savedIncident;
    }

    public List<IncidentDto> getAllIncidents() {
        return incidentRepository.findAll().stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    public Optional<IncidentDto> getIncidentById(Long id) {
        return incidentRepository.findById(id).map(this::convertToDto);
    }

    public List<IncidentDto> getIncidentsByStatus(Incident.IncidentStatus status) {
        return incidentRepository.findByStatus(status).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public Optional<Incident> updateIncidentLocation(Long id, UpdateLocationDto locationDto) {
        Optional<Incident> incidentOptional = incidentRepository.findById(id);
        if (incidentOptional.isPresent()) {
            Incident incident = incidentOptional.get();
            incident.setLatitude(locationDto.getLatitude());
            incident.setLongitude(locationDto.getLongitude());
            return Optional.of(incidentRepository.save(incident));
        }
        return Optional.empty();
    }

    public Resource loadMediaFile(String filename) {
        return fileStorageService.loadFileAsResource(filename);
    }

    public IncidentDto convertToDto(Incident incident) {
        IncidentDto dto = new IncidentDto();

        // --- All fields are now correctly set ---
        dto.setId(incident.getId());
        dto.setInformerName(incident.getInformerName());
        dto.setContactNumber(incident.getContactNumber());
        dto.setLatitude(incident.getLatitude());
        dto.setLongitude(incident.getLongitude());
        dto.setLocation(incident.getLocation());
        dto.setAnimalType(incident.getAnimalType());
        dto.setDescription(incident.getDescription());
        dto.setStatus(incident.getStatus()); // This will no longer be null
        dto.setReportedAt(incident.getReportedAt());
        dto.setCaseCount(incident.getCases().size());


        List<IncidentMediaDto> mediaDtos = incident.getMediaFiles().stream()
                .map(media -> {
                    String fileId = media.getFilePath();
                    String webLink = "https://drive.google.com/file/d/" + fileId + "/view";
                    // Pass the case ID (or null) to the DTO constructor
                    Long caseId = media.getRescueCase() != null ? media.getRescueCase().getId() : null;
                    return new IncidentMediaDto(media.getId(), webLink, media.getMediaType(), caseId);
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        dto.setMediaFiles(mediaDtos);


        // Map the interested volunteers
        List<InterestedUserDto> interestedUserDtos = interestedVolunteerRepository.findByIncidentId(incident.getId()).stream()
                .map(interestedVolunteer -> {
                    User user = interestedVolunteer.getUser();
                    InterestedUserDto userDto = new InterestedUserDto();
                    userDto.setId(user.getId());
                    userDto.setFirstName(user.getFirstName());
                    return userDto;
                })
                .collect(Collectors.toList());
        dto.setInterestedUsers(interestedUserDtos);

        return dto;
    }
    // --- NEW: Methods to pass file data to the controller ---
    public com.google.api.services.drive.model.File getFileMetadata(String fileId) throws IOException {
        return googleDriveService.getFileMetadata(fileId);
    }

    public void downloadFileToOutputStream(String fileId, OutputStream outputStream) throws IOException {
        googleDriveService.downloadFile(fileId, outputStream);
    }

    public IncidentMedia.MediaType getMediaType(String contentType) {
        if (contentType == null) {
            return null;
        }
        if (contentType.startsWith("image")) {
            return IncidentMedia.MediaType.IMAGE;
        } else if (contentType.startsWith("video")) {
            return IncidentMedia.MediaType.VIDEO;
        } else if (contentType.startsWith("audio")) {
            return IncidentMedia.MediaType.AUDIO;
        }
        return null;
    }

    @Transactional
    public Optional<Incident> updateIncidentStatus(Long id, Incident.IncidentStatus newStatus) {
        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Incident not found with ID: " + id));

        // --- New Logic: Enforce valid workflow ---
        switch (incident.getStatus()) {
            case ASSIGNED:
                if (newStatus != Incident.IncidentStatus.IN_PROGRESS) {
                    throw new IllegalStateException("An ASSIGNED case can only be moved to IN_PROGRESS.");
                }
                break;
            // You can add more rules for other statuses here if needed
            default:
                // Allows updates for other states, can be made stricter later
                break;
        }

        incident.setStatus(newStatus);
        return Optional.of(incidentRepository.save(incident));
    }

    @Transactional
    public Optional<Incident> resolveIncident(Long id) {
        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Incident not found with ID: " + id));

        if (incident.getStatus() != Incident.IncidentStatus.ONGOING) {
            throw new IllegalStateException("Only an ONGOING case can be resolved.");
        }

        incident.setStatus(Incident.IncidentStatus.RESOLVED);
        return Optional.of(incidentRepository.save(incident));
    }

    @Transactional
    public Optional<Incident> closeIncident(Long id, String reason) {
        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Incident not found with ID: " + id));

        if (incident.getStatus() != Incident.IncidentStatus.REPORTED) {
            throw new IllegalStateException("Only a REPORTED case can be closed.");
        }

        incident.setStatus(Incident.IncidentStatus.CLOSED);
        incident.setClosingReason(reason);
        return Optional.of(incidentRepository.save(incident));
    }

    public List<IncidentSummaryDto> getAllIncidentsSummary() {
        return incidentRepository.findAll().stream()
                .map(this::convertToSummaryDto)
                .collect(Collectors.toList());
    }

    private IncidentSummaryDto convertToSummaryDto(Incident incident) {
        IncidentSummaryDto dto = new IncidentSummaryDto();
        dto.setId(incident.getId());
        dto.setInformerName(incident.getInformerName());
        dto.setLocation(incident.getLocation());
        dto.setAnimalType(incident.getAnimalType());
        dto.setStatus(incident.getStatus());
        dto.setCaseCount(incident.getCaseCount()); // Add case count
        return dto;
    }

    public List<IncidentSummaryDto> getLiveIncidentsSummary() {
        List<Incident.IncidentStatus> excludedStatuses = List.of(Incident.IncidentStatus.RESOLVED, Incident.IncidentStatus.CLOSED);
        return incidentRepository.findAll().stream()
                .filter(incident -> !excludedStatuses.contains(incident.getStatus()))
                .map(this::convertToSummaryDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public IncidentHistoryDto getIncidentHistory(Long incidentId) {
        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new IllegalArgumentException("Incident not found with ID: " + incidentId));

        List<RescueCaseHistoryDto> caseHistories = incident.getCases().stream()
                .filter(rescueCase -> !rescueCase.isActive()) // Get only inactive/closed cases
                .map(this::convertToCaseHistoryDto)
                .collect(Collectors.toList());

        IncidentHistoryDto historyDto = new IncidentHistoryDto();
        historyDto.setCases(caseHistories);
        return historyDto;
    }

    private RescueCaseHistoryDto convertToCaseHistoryDto(RescueCase rescueCase) {
        RescueCaseHistoryDto dto = new RescueCaseHistoryDto();
        dto.setCaseId(rescueCase.getId());
        dto.setResolutionNotes(rescueCase.getResolutionNotes());
        dto.setClosedAt(rescueCase.getClosedAt());
        // The voiceNoteUrl mapping has been removed from here.

        if (rescueCase.getAssignedBy() != null) {
            dto.setAssignedBy(rescueCase.getAssignedBy().getFirstName());
        }

        if (rescueCase.getAssignedTeam() != null) {
            dto.setTeamName(rescueCase.getAssignedTeam().getName());
            List<TeamMemberDto> memberDtos = rescueCase.getAssignedTeam().getTeamMembers().stream()
                    .map(member -> {
                        TeamMemberDto memberDto = new TeamMemberDto();
                        memberDto.setUserId(member.getUser().getId());
                        memberDto.setFirstName(member.getUser().getFirstName());
                        return memberDto;
                    })
                    .collect(Collectors.toList());
            dto.setTeamMembers(memberDtos);
        }

        return dto;
    }

    // --- NEW METHOD TO DELETE ALL MEDIA ---
    @Transactional
    public void deleteAllMediaForIncident(Long incidentId) {
        // First, find all media records for this incident from the database
        List<IncidentMedia> mediaList = incidentMediaRepository.findByIncidentId(incidentId);

        // Loop through each record and delete the file from Google Drive
        for (IncidentMedia media : mediaList) {
            try {
                googleDriveService.deleteFile(media.getFilePath()); // Use the stored File ID
            } catch (IOException e) {
                // Log the error but continue trying to delete others
                logger.error("Failed to delete file from Google Drive with ID: {}", media.getFilePath(), e);
            }
        }

        // After attempting to delete from Drive, delete all records from the database
        incidentMediaRepository.deleteAll(mediaList);
    }
    @Transactional
    public Optional<Incident> reactivateIncident(Long id) {
        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Incident not found with ID: " + id));

        if (incident.getStatus() != Incident.IncidentStatus.RESOLVED) {
            throw new IllegalStateException("Only a RESOLVED incident can be reactivated.");
        }

        incident.setStatus(Incident.IncidentStatus.ONGOING);
        return Optional.of(incidentRepository.save(incident));
    }

    @Transactional
    public void deleteIncident(Long id) {
        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Incident not found with ID: " + id));

        if (incident.getStatus() != Incident.IncidentStatus.RESOLVED && incident.getStatus() != Incident.IncidentStatus.CLOSED) {
            throw new IllegalStateException("Only RESOLVED or CLOSED incidents can be deleted.");
        }

        // 1. Delete all media from Google Drive and the database
        deleteAllMediaForIncident(id);

        // 2. Delete all interests associated with the incident
        interestedVolunteerRepository.deleteAllByIncidentId(id);

        // 3. Delete all chat groups and related data associated with the incident's cases
        for (RescueCase rescueCase : incident.getCases()) {
            ChatGroup chatGroup = rescueCase.getChatGroup();
            if (chatGroup != null) {
                String chatGroupId = chatGroup.getId();
                reactionRepository.deleteAllByChatGroupId(chatGroupId);
                readReceiptRepository.deleteAllByChatGroupId(chatGroupId);
                messageRepository.deleteAllByChatGroupId(chatGroupId);
                participantRepository.deleteAllByChatGroupId(chatGroupId);
                rescueCase.setChatGroup(null); // break the link
                chatGroupRepository.delete(chatGroup);
            }
        }

        // 4. Delete the incident. Related cases will be deleted by cascade.
        incidentRepository.delete(incident);
    }
}