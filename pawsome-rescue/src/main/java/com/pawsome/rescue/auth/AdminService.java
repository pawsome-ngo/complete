package com.pawsome.rescue.auth;

import com.pawsome.rescue.auth.dto.PendingUserDto;
import com.pawsome.rescue.auth.entity.Credentials;
import com.pawsome.rescue.auth.entity.Role;
import com.pawsome.rescue.auth.entity.User;
import com.pawsome.rescue.auth.entity.UserRole;
import com.pawsome.rescue.auth.repository.CredentialsRepository;
import com.pawsome.rescue.auth.repository.RoleRepository;
import com.pawsome.rescue.auth.repository.UserRepository;
import com.pawsome.rescue.auth.repository.UserRoleRepository;
import com.pawsome.rescue.features.casemanagement.repository.RescueCaseRepository;
import com.pawsome.rescue.features.casemanagement.repository.TeamRepository;
import com.pawsome.rescue.features.chat.repository.ChatGroupRepository;
import com.pawsome.rescue.exception.UnauthorizedActionException;
import com.pawsome.rescue.features.incident.repository.IncidentMediaRepository;
import com.pawsome.rescue.features.incident.repository.IncidentRepository;
import com.pawsome.rescue.features.incident.entity.IncidentMedia;
import com.pawsome.rescue.features.gdrive.GoogleDriveService;
import com.pawsome.rescue.features.user.entity.UserStats;
import com.pawsome.rescue.features.user.repository.UserStatsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AdminService {

    @Autowired private CredentialsRepository credentialsRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private IncidentRepository incidentRepository;
    @Autowired private IncidentMediaRepository incidentMediaRepository;
    @Autowired private GoogleDriveService googleDriveService;
    @Autowired private TeamRepository teamRepository;
    @Autowired private ChatGroupRepository chatGroupRepository;
    @Autowired private UserStatsRepository userStatsRepository;
    @Autowired private RescueCaseRepository rescueCaseRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRoleRepository userRoleRepository;


    @Transactional(readOnly = true)
    public List<PendingUserDto> findPendingUsers() {
        return credentialsRepository.findByIsAuthorized(false).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public void authorizeUser(Long userId) {
        Credentials credentials = credentialsRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Credentials for user not found"));
        credentials.setIsAuthorized(true);
        credentialsRepository.save(credentials);
    }

    @Transactional
    public void denyUser(Long userId) {
        if (userRepository.existsById(userId)) {
            userRepository.deleteById(userId);
        } else {
            throw new IllegalArgumentException("User not found");
        }
    }

    private PendingUserDto convertToDto(Credentials credentials) {
        User user = credentials.getUser();
        PendingUserDto dto = new PendingUserDto();
        dto.setUserId(user.getId());
        dto.setFirstName(user.getFirstName());
        dto.setLastName(user.getLastName());
        dto.setPhoneNumber(user.getPhoneNumber());
        dto.setAddress(user.getAddress());
        dto.setMotivation(user.getMotivation());
        dto.setHasVehicle(user.getHasVehicle());
        dto.setVehicleType(user.getVehicleType());
        dto.setCanProvideShelter(user.getCanProvideShelter());
        dto.setHasMedicineBox(user.getHasMedicineBox());
        dto.setExperienceLevel(user.getExperienceLevel());
        return dto;
    }

    @Transactional
    public void resetApplicationData() {
        // 1. Delete all media from Google Drive
        List<IncidentMedia> allMedia = incidentMediaRepository.findAll();
        for (IncidentMedia media : allMedia) {
            try {
                googleDriveService.deleteFile(media.getFilePath());
            } catch (IOException e) {
                System.err.println("Failed to delete file from Google Drive: " + media.getFilePath());
            }
        }

        // 2. Delete all data from transactional tables.
        incidentRepository.deleteAll();
        chatGroupRepository.deleteAll();
        teamRepository.deleteAll();
        // Note: RescueCase is deleted by the cascade from Incident, no need to call deleteAll()

        // 3. Reset all user statistics
        List<UserStats> allStats = userStatsRepository.findAll();
        for (UserStats stats : allStats) {
            stats.setPoints(0);
            stats.setHearts(0);
            stats.setDistanceTraveled(0.0);
            stats.setCasesCompleted(0);
        }
        userStatsRepository.saveAll(allStats);

        // 4. --- NEW: Reset auto-increment counters ---
        incidentRepository.resetAutoIncrement();
        rescueCaseRepository.resetAutoIncrement();
        teamRepository.resetAutoIncrement();
    }

    @Transactional
    public void updateUserPosition(Long userId, User.Position position) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));
        user.setPosition(position);
        userRepository.save(user);
    }

    @Transactional
    public void updateUserRoles(Long userId, List<String> roleNames, Authentication currentUserAuth) {
        User userToUpdate = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));

        Collection<? extends GrantedAuthority> currentUserAuthorities = currentUserAuth.getAuthorities();
        boolean isSuperAdmin = currentUserAuthorities.stream()
                .anyMatch(auth -> auth.getAuthority().equals("ROLE_SUPER_ADMIN"));

        List<String> userToUpdateRoles = userToUpdate.getUserRoles().stream()
                .map(ur -> ur.getRole().getName().name())
                .collect(Collectors.toList());
        boolean isTargetSuperAdmin = userToUpdateRoles.contains("SUPER_ADMIN");
        boolean isTargetAdmin = userToUpdateRoles.contains("ADMIN");
        boolean isCurrentUserAdmin = currentUserAuthorities.stream()
                .anyMatch(auth -> auth.getAuthority().equals("ROLE_ADMIN"));

        List<Role.RoleName> finalRoles;

        if (isSuperAdmin) {
            // Check if Super Admin is trying to demote another Super Admin
            if (isTargetSuperAdmin && !roleNames.contains("SUPER_ADMIN")) {
                throw new UnauthorizedActionException("Super Admin role cannot be removed via this endpoint.");
            }
            // Allow Super Admin to freely add or remove any other role
            finalRoles = roleNames.stream().map(Role.RoleName::valueOf).collect(Collectors.toList());
        } else if (isCurrentUserAdmin) {
            // A regular Admin cannot modify an Admin or a Super Admin
            if (isTargetAdmin || isTargetSuperAdmin) {
                throw new UnauthorizedActionException("You are not authorized to modify the roles of an Admin or a Super Admin.");
            }
            // A regular Admin can only manage MEMBER and RESCUE_CAPTAIN roles
            List<Role.RoleName> allowedRoles = List.of(Role.RoleName.MEMBER, Role.RoleName.RESCUE_CAPTAIN);
            finalRoles = roleNames.stream()
                    .map(Role.RoleName::valueOf)
                    .filter(allowedRoles::contains)
                    .collect(Collectors.toList());
        } else {
            // For any other roles, apply a similar restriction if needed
            throw new UnauthorizedActionException("You are not authorized to modify user roles.");
        }

        // Clear existing roles and add the new, final list of roles
        userRoleRepository.deleteAll(userToUpdate.getUserRoles());
        userToUpdate.getUserRoles().clear();

        List<Role> newRoles = roleRepository.findAllByNameIn(finalRoles);
        for (Role role : newRoles) {
            UserRole userRole = new UserRole();
            userRole.setUser(userToUpdate);
            userRole.setRole(role);
            userToUpdate.getUserRoles().add(userRole);
        }
        userRepository.save(userToUpdate);
    }
}