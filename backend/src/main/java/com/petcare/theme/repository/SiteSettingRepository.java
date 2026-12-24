package com.petcare.theme.repository;

import com.petcare.theme.domain.SiteSetting;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for reading and updating global site configuration entries.
 */
public interface SiteSettingRepository extends JpaRepository<SiteSetting, String> {
}
