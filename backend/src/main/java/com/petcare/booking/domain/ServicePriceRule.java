package com.petcare.booking.domain;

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
import jakarta.persistence.Table;
import java.math.BigDecimal;

/**
 * Weight- and species-tiered VND pricing and duration rule for a {@link ServiceItem}.
 */
@Entity
@Table(name = "service_price_rules")
public class ServicePriceRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private ServiceItem service;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PriceRuleSpecies species;

    @Column(name = "min_weight_kg", nullable = false, precision = 5, scale = 2)
    private BigDecimal minWeightKg;

    @Column(name = "max_weight_kg", nullable = false, precision = 5, scale = 2)
    private BigDecimal maxWeightKg;

    @Column(nullable = false)
    private Long price;

    @Column(name = "duration_minutes", nullable = false)
    private Integer durationMinutes;

    public Long getId() {
        return id;
    }

    public ServiceItem getService() {
        return service;
    }

    public void setService(ServiceItem service) {
        this.service = service;
    }

    public PriceRuleSpecies getSpecies() {
        return species;
    }

    public void setSpecies(PriceRuleSpecies species) {
        this.species = species;
    }

    public BigDecimal getMinWeightKg() {
        return minWeightKg;
    }

    public void setMinWeightKg(BigDecimal minWeightKg) {
        this.minWeightKg = minWeightKg;
    }

    public BigDecimal getMaxWeightKg() {
        return maxWeightKg;
    }

    public void setMaxWeightKg(BigDecimal maxWeightKg) {
        this.maxWeightKg = maxWeightKg;
    }

    public Long getPrice() {
        return price;
    }

    public void setPrice(Long price) {
        this.price = price;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(Integer durationMinutes) {
        this.durationMinutes = durationMinutes;
    }
}
