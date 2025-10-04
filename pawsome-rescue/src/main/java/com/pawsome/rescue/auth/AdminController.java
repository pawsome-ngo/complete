package com.pawsome.rescue.auth;

import com.pawsome.rescue.auth.dto.PendingUserDto;
import com.pawsome.rescue.auth.entity.User;
import com.pawsome.rescue.exception.UnauthorizedActionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Autowired
    private AdminService adminService;

    @GetMapping("/pending-users")
    public ResponseEntity<List<PendingUserDto>> getPendingUsers() {
        return ResponseEntity.status(HttpStatus.OK).body(adminService.findPendingUsers());
    }

    @PutMapping("/authorize/{userId}")
    public ResponseEntity<?> authorizeUser(@PathVariable Long userId) {
        try {
            adminService.authorizeUser(userId);
            return ResponseEntity.status(HttpStatus.OK).body(Collections.singletonMap("message", "User authorized successfully."));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Collections.singletonMap("message", e.getMessage()));
        }
    }

    @DeleteMapping("/deny/{userId}")
    public ResponseEntity<?> denyUser(@PathVariable Long userId) {
        try {
            adminService.denyUser(userId);
            return ResponseEntity.status(HttpStatus.OK).body(Collections.singletonMap("message", "User denied and removed successfully."));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Collections.singletonMap("message", e.getMessage()));
        }
    }

    @DeleteMapping("/reset-application")
    public ResponseEntity<?> resetApplication() {
        try {
            adminService.resetApplicationData();
            return ResponseEntity.status(HttpStatus.OK).body(Collections.singletonMap("message", "Application data has been reset successfully."));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Collections.singletonMap("message", "An error occurred during the reset process: " + e.getMessage()));
        }
    }

    @PutMapping("/users/{userId}/position")
    @PreAuthorize("hasAuthority('ROLE_SUPER_ADMIN')")
    public ResponseEntity<?> updateUserPosition(@PathVariable Long userId, @RequestBody Map<String, String> body) {
        try {
            User.Position position = User.Position.valueOf(body.get("position"));
            adminService.updateUserPosition(userId, position);
            return ResponseEntity.status(HttpStatus.OK).body(Collections.singletonMap("message", "User position updated successfully."));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Collections.singletonMap("message", "Invalid position or user ID."));
        }
    }

    @PutMapping("/users/{userId}/roles")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_SUPER_ADMIN')")
    public ResponseEntity<?> updateUserRoles(@PathVariable Long userId, @RequestBody List<String> roleNames, Authentication authentication) {
        try {
            adminService.updateUserRoles(userId, roleNames, authentication);
            return ResponseEntity.status(HttpStatus.OK).body(Collections.singletonMap("message", "User roles updated successfully."));
        } catch (UnauthorizedActionException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Collections.singletonMap("message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Collections.singletonMap("message", e.getMessage()));
        }
    }
}