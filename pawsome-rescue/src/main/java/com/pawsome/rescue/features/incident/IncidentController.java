package com.pawsome.rescue.features.incident;

import com.pawsome.rescue.features.incident.dto.*;
import com.pawsome.rescue.features.incident.entity.Incident;
import com.pawsome.rescue.features.user.dto.UpdateLocationDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

    @Autowired
    private IncidentService incidentService;

    @GetMapping
    public ResponseEntity<List<IncidentDto>> getAllIncidents() {
        List<IncidentDto> incidents = incidentService.getAllIncidents();
        return ResponseEntity.ok(incidents);
    }

    @GetMapping("/summary")
    public ResponseEntity<List<IncidentSummaryDto>> getAllIncidentsSummary() {
        List<IncidentSummaryDto> incidents = incidentService.getAllIncidentsSummary();
        return ResponseEntity.ok(incidents);
    }

    @GetMapping("/live")
    public ResponseEntity<List<IncidentSummaryDto>> getLiveIncidents() {
        List<IncidentSummaryDto> incidents = incidentService.getLiveIncidentsSummary();
        return ResponseEntity.ok(incidents);
    }

    @PostMapping(value = "/report", consumes = {"multipart/form-data"})
    public ResponseEntity<?> reportIncident(@RequestPart("incident") IncidentReportDto reportDto,
                                            @RequestPart(value = "media", required = false) List<MultipartFile> mediaFiles) {
        try {
            Incident newIncident = incidentService.reportIncident(reportDto, mediaFiles);
            return ResponseEntity.ok(Collections.singletonMap("message", "Incident reported successfully with ID: " + newIncident.getId()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Collections.singletonMap("message", "Failed to report incident."));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<IncidentDto> getIncidentById(@PathVariable Long id) {
        Optional<IncidentDto> incident = incidentService.getIncidentById(id);
        return incident.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<IncidentDto>> getIncidentsByStatus(@PathVariable("status") String status) {
        try {
            Incident.IncidentStatus incidentStatus = Incident.IncidentStatus.valueOf(status.toUpperCase());
            List<IncidentDto> incidents = incidentService.getIncidentsByStatus(incidentStatus);
            return ResponseEntity.ok(incidents);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @PutMapping("/{id}/location")
    public ResponseEntity<Incident> updateIncidentLocation(@PathVariable Long id, @RequestBody UpdateLocationDto locationDto) {
        Optional<Incident> updatedIncident = incidentService.updateIncidentLocation(id, locationDto);
        return updatedIncident.map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<Incident> updateIncidentStatus(@PathVariable Long id, @RequestBody UpdateStatusDto statusDto) {
        Optional<Incident> updatedIncident = incidentService.updateIncidentStatus(id, statusDto.getStatus());
        return updatedIncident.map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/initiate")
    public ResponseEntity<?> initiateCase(@PathVariable Long id) {
        try {
            Optional<Incident> updatedIncident = incidentService.initiateCase(id);
            return updatedIncident.map(ResponseEntity::ok)
                    .orElseGet(() -> ResponseEntity.notFound().build());
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PutMapping("/{id}/resolve")
    public ResponseEntity<?> resolveIncident(@PathVariable Long id) {
        try {
            Optional<Incident> updatedIncident = incidentService.resolveIncident(id);
            return updatedIncident.map(ResponseEntity::ok)
                    .orElseGet(() -> ResponseEntity.notFound().build());
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
    @PutMapping("/{id}/close")
    public ResponseEntity<?> closeIncident(@PathVariable Long id, @RequestBody CloseIncidentDto closeDto) {
        try {
            Optional<Incident> updatedIncident = incidentService.closeIncident(id, closeDto.getReason());
            return updatedIncident.map(ResponseEntity::ok)
                    .orElseGet(() -> ResponseEntity.notFound().build());
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<IncidentHistoryDto> getIncidentHistory(@PathVariable Long id) {
        try {
            IncidentHistoryDto history = incidentService.getIncidentHistory(id);
            return ResponseEntity.ok(history);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }
    @DeleteMapping("/{id}/media")
    public ResponseEntity<?> deleteAllMedia(@PathVariable Long id) {
        try {
            incidentService.deleteAllMediaForIncident(id);
            return ResponseEntity.ok().body("All media for incident " + id + " deleted successfully.");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Failed to delete media for incident " + id + ".");
        }
    }
    @PutMapping("/{id}/reactivate")
    public ResponseEntity<?> reactivateIncident(@PathVariable Long id) {
        try {
            Optional<Incident> updatedIncident = incidentService.reactivateIncident(id);
            return updatedIncident.map(ResponseEntity::ok)
                    .orElseGet(() -> ResponseEntity.notFound().build());
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteIncident(@PathVariable Long id) {
        try {
            incidentService.deleteIncident(id);
            return ResponseEntity.ok().body(Collections.singletonMap("message", "Incident " + id + " deleted successfully."));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
}