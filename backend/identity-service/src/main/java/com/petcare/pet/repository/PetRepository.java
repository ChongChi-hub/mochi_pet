package com.petcare.pet.repository;

import com.petcare.pet.domain.Pet;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for active {@link Pet} profiles.
 */
public interface PetRepository extends JpaRepository<Pet, Long> {

    List<Pet> findByOwnerIdAndDeletedAtIsNullOrderByCreatedAtDesc(Long ownerId);

    Optional<Pet> findByIdAndDeletedAtIsNull(Long id);

    Optional<Pet> findByIdAndOwnerIdAndDeletedAtIsNull(Long id, Long ownerId);
}
