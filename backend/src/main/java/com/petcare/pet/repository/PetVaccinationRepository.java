package com.petcare.pet.repository;

import com.petcare.pet.domain.PetVaccination;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link PetVaccination} records.
 */
public interface PetVaccinationRepository extends JpaRepository<PetVaccination, Long> {

    List<PetVaccination> findByPetIdOrderByVaccinatedAtDescIdDesc(Long petId);

    List<PetVaccination> findByPetIdAndNextDueAtIsNotNullOrderByNextDueAtAscIdAsc(Long petId);

    Optional<PetVaccination> findByIdAndPetId(Long id, Long petId);
}
