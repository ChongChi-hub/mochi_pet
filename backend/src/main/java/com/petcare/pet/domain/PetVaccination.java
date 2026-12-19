package com.petcare.pet.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Vaccination or deworming record associated with a {@link Pet}.
 */
@Entity
@Table(name = "pet_vaccinations")
public class PetVaccination {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pet_id", nullable = false)
    private Pet pet;

    @Column(name = "vaccine_name", nullable = false, length = 150)
    private String vaccineName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VaccinationType type;

    @Column(name = "vaccinated_at", nullable = false)
    private LocalDate vaccinatedAt;

    @Column(name = "next_due_at")
    private LocalDate nextDueAt;

    @Column(name = "image_url", columnDefinition = "TEXT")
    private String imageUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VaccinationSource source = VaccinationSource.MANUAL;

    @Column(columnDefinition = "TEXT")
    private String note;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() {
        if (source == null) {
            source = VaccinationSource.MANUAL;
        }
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Pet getPet() {
        return pet;
    }

    public void setPet(Pet pet) {
        this.pet = pet;
    }

    public String getVaccineName() {
        return vaccineName;
    }

    public void setVaccineName(String vaccineName) {
        this.vaccineName = vaccineName;
    }

    public VaccinationType getType() {
        return type;
    }

    public void setType(VaccinationType type) {
        this.type = type;
    }

    public LocalDate getVaccinatedAt() {
        return vaccinatedAt;
    }

    public void setVaccinatedAt(LocalDate vaccinatedAt) {
        this.vaccinatedAt = vaccinatedAt;
    }

    public LocalDate getNextDueAt() {
        return nextDueAt;
    }

    public void setNextDueAt(LocalDate nextDueAt) {
        this.nextDueAt = nextDueAt;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public VaccinationSource getSource() {
        return source;
    }

    public void setSource(VaccinationSource source) {
        this.source = source;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
