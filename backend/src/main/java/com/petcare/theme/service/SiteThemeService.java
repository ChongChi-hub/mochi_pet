package com.petcare.theme.service;

import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.notification.event.ThemePushEvent;
import com.petcare.theme.domain.SiteSetting;
import com.petcare.theme.domain.SiteTheme;
import com.petcare.theme.dto.ThemeResponse;
import com.petcare.theme.dto.UpdateThemeRequest;
import com.petcare.theme.repository.SiteSettingRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages the active site-wide visual theme persisted in PostgreSQL and broadcasts changes via STOMP.
 */
@Service
public class SiteThemeService {

    public static final String ACTIVE_THEME_KEY = "ACTIVE_THEME";

    private final SiteSettingRepository siteSettingRepository;
    private final ApplicationEventPublisher eventPublisher;

    public SiteThemeService(
            SiteSettingRepository siteSettingRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.siteSettingRepository = siteSettingRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public ThemeResponse getActiveTheme() {
        return siteSettingRepository.findById(ACTIVE_THEME_KEY)
                .map(setting -> new ThemeResponse(
                        SiteTheme.fromId(setting.getSettingValue())
                                .map(SiteTheme::getId)
                                .orElse(SiteTheme.CHRISTMAS.getId()),
                        setting.getUpdatedAt()
                ))
                .orElseGet(() -> new ThemeResponse(SiteTheme.CHRISTMAS.getId(), null));
    }

    @Transactional
    public ThemeResponse updateActiveTheme(UpdateThemeRequest request, Long actorUserId) {
        SiteTheme selected = SiteTheme.fromId(request.activeTheme())
                .orElseThrow(() -> new AppException(
                        ErrorCode.VALIDATION_ERROR,
                        "Chủ đề giao diện không hợp lệ. Vui lòng chọn một trong các chủ đề hỗ trợ của hệ thống."
                ));

        SiteSetting setting = siteSettingRepository.findById(ACTIVE_THEME_KEY)
                .map(existing -> {
                    existing.updateValue(selected.getId(), actorUserId);
                    return existing;
                })
                .orElseGet(() -> new SiteSetting(ACTIVE_THEME_KEY, selected.getId(), actorUserId));

        SiteSetting saved = siteSettingRepository.saveAndFlush(setting);
        eventPublisher.publishEvent(new ThemePushEvent(saved.getSettingValue(), saved.getUpdatedAt()));
        return new ThemeResponse(saved.getSettingValue(), saved.getUpdatedAt());
    }
}
