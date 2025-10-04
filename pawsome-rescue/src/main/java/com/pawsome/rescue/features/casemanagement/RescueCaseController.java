package com.pawsome.rescue.features.casemanagement;

import com.pawsome.rescue.features.casemanagement.dto.CaseCompletionDetailsDto;
import com.pawsome.rescue.features.incident.dto.IncidentDto;
import com.pawsome.rescue.auth.repository.CredentialsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/cases")
public class RescueCaseController {

    @Autowired
    private RescueCaseService rescueCaseService;

    @Autowired
    private CredentialsRepository credentialsRepository;

    @GetMapping("/my-cases")
    public ResponseEntity<List<IncidentDto>> getMyCases(Authentication authentication) {
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        Long userId = credentialsRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found")).getUser().getId();

        List<IncidentDto> myCases = rescueCaseService.getMyCases(userId);
        return ResponseEntity.ok(myCases);
    }

    @PostMapping(value = "/{incidentId}/close", consumes = {"multipart/form-data"})
    public ResponseEntity<?> closeCase(@PathVariable Long incidentId,
                                       @RequestPart("details") CaseCompletionDetailsDto details,
                                       @RequestPart(value = "mediaFiles", required = false) List<MultipartFile> mediaFiles) {
        try {
            rescueCaseService.closeCase(incidentId, details, mediaFiles);
            return ResponseEntity.ok().body("Case closed successfully.");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}