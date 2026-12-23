package com.petcare.branch.controller;

import com.petcare.branch.dto.BranchResponse;
import com.petcare.branch.service.StoreBranchService;
import com.petcare.common.api.ApiResponse;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public REST endpoint returning active store branches for customers and storefront map views.
 */
@RestController
@RequestMapping("/api/v1/branches")
public class PublicBranchController {

    private final StoreBranchService storeBranchService;

    public PublicBranchController(StoreBranchService storeBranchService) {
        this.storeBranchService = storeBranchService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<BranchResponse>>> listActiveBranches() {
        return ResponseEntity.ok(ApiResponse.ok(storeBranchService.listActiveBranches()));
    }
}
