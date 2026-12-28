package com.petcare.branch.service;

import com.petcare.branch.domain.StoreBranch;
import com.petcare.branch.dto.BranchRequest;
import com.petcare.branch.dto.BranchResponse;
import com.petcare.branch.repository.StoreBranchRepository;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.validation.InputValidationSupport;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for managing store branches and maintaining the single-headquarters invariant.
 */
@Service
public class StoreBranchService {

    private final StoreBranchRepository storeBranchRepository;

    public StoreBranchService(StoreBranchRepository storeBranchRepository) {
        this.storeBranchRepository = storeBranchRepository;
    }

    @Transactional(readOnly = true)
    public List<BranchResponse> listAllBranches() {
        return storeBranchRepository.findAllByOrderByIsHeadquartersDescIdAsc().stream()
                .map(BranchResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BranchResponse> listActiveBranches() {
        return storeBranchRepository.findByIsActiveTrueOrderByIsHeadquartersDescIdAsc().stream()
                .map(BranchResponse::from)
                .toList();
    }

    @Transactional
    public BranchResponse createBranch(BranchRequest request) {
        boolean makeHq = Boolean.TRUE.equals(request.isHeadquarters());
        if (makeHq) {
            demoteExistingHeadquarters(null);
        }

        StoreBranch branch = new StoreBranch();
        boolean active = request.isActive() == null || Boolean.TRUE.equals(request.isActive());
        applyBranchFields(branch, request, makeHq, active);

        return BranchResponse.from(storeBranchRepository.saveAndFlush(branch));
    }

    @Transactional
    public BranchResponse updateBranch(Long id, BranchRequest request) {
        StoreBranch branch = storeBranchRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy chi nhánh"));

        boolean makeHq = Boolean.TRUE.equals(request.isHeadquarters());
        if (makeHq) {
            demoteExistingHeadquarters(branch.getId());
        }

        boolean active = request.isActive() != null ? Boolean.TRUE.equals(request.isActive()) : branch.isActive();
        applyBranchFields(branch, request, makeHq, active);

        return BranchResponse.from(storeBranchRepository.saveAndFlush(branch));
    }

    @Transactional
    public void deleteBranch(Long id) {
        StoreBranch branch = storeBranchRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy chi nhánh"));
        storeBranchRepository.delete(branch);
    }

    private void demoteExistingHeadquarters(Long excludedBranchId) {
        storeBranchRepository.findByIsHeadquartersTrue().ifPresent(existing -> {
            if (excludedBranchId == null || !existing.getId().equals(excludedBranchId)) {
                existing.setHeadquarters(false);
                storeBranchRepository.saveAndFlush(existing);
            }
        });
    }

    private void applyBranchFields(StoreBranch branch, BranchRequest request, boolean isHeadquarters, boolean isActive) {
        branch.setName(request.name().trim());
        branch.setHeadquarters(isHeadquarters);
        branch.setAddress(request.address().trim());
        branch.setPhone(request.phone().trim());
        branch.setLatitude(InputValidationSupport.validateOptionalLatitude(request.latitude()));
        branch.setLongitude(InputValidationSupport.validateOptionalLongitude(request.longitude()));
        branch.setActive(isActive);
    }
}
