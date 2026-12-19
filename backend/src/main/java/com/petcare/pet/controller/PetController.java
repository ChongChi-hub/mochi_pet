package com.petcare.pet.controller;

import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.pet.dto.PetAvatarRequest;
import com.petcare.pet.dto.PetReminderResponse;
import com.petcare.pet.dto.PetRequest;
import com.petcare.pet.dto.PetResponse;
import com.petcare.pet.dto.VaccinationRequest;
import com.petcare.pet.dto.VaccinationResponse;
import com.petcare.pet.service.PetService;
import com.petcare.pet.service.PetVaccinationService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for pet profile management and owner/RBAC-scoped retrieval.
 */
@RestController
@RequestMapping("/api/v1/pets")
public class PetController {

    private final PetService petService;
    private final PetVaccinationService petVaccinationService;

    public PetController(PetService petService, PetVaccinationService petVaccinationService) {
        this.petService = petService;
        this.petVaccinationService = petVaccinationService;
    }

    @GetMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<List<PetResponse>>> listMyPets(
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(petService.listMyPets(principal)));
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<PetResponse>> createPet(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody PetRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(petService.createPet(principal, request)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'SALES', 'GROOMER', 'ADMIN')")
    public ResponseEntity<ApiResponse<PetResponse>> getPet(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(petService.getPet(id, principal)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<PetResponse>> updatePet(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody PetRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(petService.updatePet(id, principal, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<Void>> deletePet(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id
    ) {
        petService.deletePet(id, principal);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @PutMapping("/{id}/avatar")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<PetResponse>> updateAvatar(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody PetAvatarRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(petService.updateAvatar(id, principal, request)));
    }

    @GetMapping("/{id}/vaccinations")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<List<VaccinationResponse>>> listVaccinations(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(petVaccinationService.listVaccinations(id, principal)));
    }

    @PostMapping("/{id}/vaccinations")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<VaccinationResponse>> createVaccination(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody VaccinationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(petVaccinationService.createVaccination(id, principal, request)));
    }

    @PutMapping("/{id}/vaccinations/{vid}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<VaccinationResponse>> updateVaccination(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id,
            @PathVariable Long vid,
            @Valid @RequestBody VaccinationRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(petVaccinationService.updateVaccination(id, vid, principal, request)));
    }

    @DeleteMapping("/{id}/vaccinations/{vid}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<Void>> deleteVaccination(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id,
            @PathVariable Long vid
    ) {
        petVaccinationService.deleteVaccination(id, vid, principal);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @GetMapping("/{id}/reminders")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<List<PetReminderResponse>>> listReminders(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(petVaccinationService.listReminders(id, principal)));
    }
}
