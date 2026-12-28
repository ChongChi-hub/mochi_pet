package com.petcare.branch.controller;

import com.petcare.branch.dto.BranchRequest;
import com.petcare.branch.dto.BranchResponse;
import com.petcare.branch.service.StoreBranchService;
import com.petcare.common.api.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin-only REST endpoints for managing Mochi Pet store branches.
 */
@RestController
@RequestMapping("/api/v1/admin/branches")
@PreAuthorize("hasRole('ADMIN')")
public class AdminBranchController {

    private final StoreBranchService storeBranchService;

    public AdminBranchController(StoreBranchService storeBranchService) {
        this.storeBranchService = storeBranchService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<BranchResponse>>> listBranches() {
        return ResponseEntity.ok(ApiResponse.ok(storeBranchService.listAllBranches()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<BranchResponse>> createBranch(
            @Valid @RequestBody BranchRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(storeBranchService.createBranch(request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<BranchResponse>> updateBranch(
            @PathVariable Long id,
            @Valid @RequestBody BranchRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(storeBranchService.updateBranch(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteBranch(@PathVariable Long id) {
        storeBranchService.deleteBranch(id);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
