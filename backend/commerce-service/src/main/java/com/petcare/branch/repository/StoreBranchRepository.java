package com.petcare.branch.repository;

import com.petcare.branch.domain.StoreBranch;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link StoreBranch}.
 */
public interface StoreBranchRepository extends JpaRepository<StoreBranch, Long> {

    List<StoreBranch> findByIsActiveTrueOrderByIsHeadquartersDescIdAsc();

    List<StoreBranch> findAllByOrderByIsHeadquartersDescIdAsc();

    Optional<StoreBranch> findByIsHeadquartersTrue();
}
