package com.petcare.user.service;

import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.validation.InputValidationSupport;
import com.petcare.common.event.BookingNotificationEvent;
import com.petcare.common.event.OrderNotificationEvent;
import com.petcare.common.domain.MembershipSourceType;
import com.petcare.common.domain.MembershipTier;
import com.petcare.user.domain.MembershipTransaction;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.common.dto.PosCustomerLookupResponse;
import com.petcare.user.dto.MembershipSummaryResponse;
import com.petcare.user.repository.MembershipTransactionRepository;
import com.petcare.user.repository.UserRepository;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages monotonic lifetime customer membership spend accumulation, tier upgrades, and POS phone suggestions.
 */
@Service
public class MembershipService {

    private final UserRepository userRepository;
    private final MembershipTransactionRepository transactionRepository;
    private final ApplicationEventPublisher eventPublisher;

    public MembershipService(
            UserRepository userRepository,
            MembershipTransactionRepository transactionRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Records qualified lifetime spend idempotently across Online, POS, and Spa channels and upgrades tier without ever downgrading.
     */
    @Transactional
    public void recordSpend(
            Long userId,
            MembershipSourceType sourceType,
            Long sourceId,
            String sourceCode,
            long amount
    ) {
        if (userId == null || sourceType == null || sourceId == null || amount <= 0) {
            return;
        }
        if (transactionRepository.existsBySourceTypeAndSourceId(sourceType, sourceId)) {
            return;
        }

        User user = userRepository.findByIdForUpdate(userId).orElse(null);
        if (user == null || user.getRole() != UserRole.CUSTOMER) {
            return;
        }

        MembershipTier tierBefore = user.getMembershipTier();
        long updatedSpent = Math.addExact(user.getTotalSpent(), amount);
        MembershipTier tierAfter = MembershipTier.maxTier(tierBefore, MembershipTier.fromSpend(updatedSpent));

        user.setTotalSpent(updatedSpent);
        user.setMembershipTier(tierAfter);
        userRepository.saveAndFlush(user);

        MembershipTransaction tx = new MembershipTransaction();
        tx.setUser(user);
        tx.setSourceType(sourceType);
        tx.setSourceId(sourceId);
        tx.setSourceCode(sourceCode != null ? sourceCode : String.valueOf(sourceId));
        tx.setAmount(amount);
        tx.setTierBefore(tierBefore);
        tx.setTierAfter(tierAfter);
        transactionRepository.saveAndFlush(tx);

        if (tierAfter.ordinal() > tierBefore.ordinal()) {
            String title = "Chúc mừng thăng hạng " + tierAfter.getLabelVi() + "!";
            String content = "Bạn đã đạt hạng thành viên " + tierAfter.getLabelVi()
                    + " và được giảm " + tierAfter.getDiscountPercent()
                    + "% cho các đơn hàng Online, tại quầy và dịch vụ Spa tiếp theo.";
            if (sourceType == MembershipSourceType.SPA_BOOKING) {
                eventPublisher.publishEvent(new BookingNotificationEvent(userId, title, content, "/profile"));
            } else {
                eventPublisher.publishEvent(new OrderNotificationEvent(userId, title, content, "/profile"));
            }
        }
    }

    /**
     * Returns full membership tier status, next tier progress, and recent spend ledger for the authenticated user.
     */
    @Transactional(readOnly = true)
    public MembershipSummaryResponse getMembershipSummary(Long userId) {
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập để tiếp tục");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập để tiếp tục"));

        MembershipTier current = user.getMembershipTier();
        long totalSpent = user.getTotalSpent();
        MembershipTier next = current.nextTier();
        Long nextMinSpend = next != null ? next.getMinSpendVnd() : null;
        long remaining = nextMinSpend != null ? Math.max(0L, nextMinSpend - totalSpent) : 0L;

        List<MembershipSummaryResponse.TierDefinition> allTiers = Arrays.stream(MembershipTier.values())
                .map(t -> new MembershipSummaryResponse.TierDefinition(
                        t,
                        t.getLabelVi(),
                        t.getMinSpendVnd(),
                        t.getDiscountPercent()
                ))
                .toList();

        List<MembershipSummaryResponse.TransactionItem> transactions = transactionRepository
                .findByUserIdOrderByCreatedAtDescIdDesc(userId, PageRequest.of(0, 20))
                .stream()
                .map(tx -> new MembershipSummaryResponse.TransactionItem(
                        tx.getId(),
                        tx.getSourceType(),
                        tx.getSourceCode(),
                        tx.getAmount(),
                        tx.getTierBefore(),
                        tx.getTierAfter(),
                        tx.getCreatedAt()
                ))
                .toList();

        return new MembershipSummaryResponse(
                current,
                current.getLabelVi(),
                current.getDiscountPercent(),
                totalSpent,
                next,
                next != null ? next.getLabelVi() : null,
                nextMinSpend,
                remaining,
                allTiers,
                transactions
        );
    }

    /**
     * Searches active CUSTOMER accounts by phone/name/email for live POS counter autocomplete suggestions.
     */
    @Transactional(readOnly = true)
    public List<PosCustomerLookupResponse> searchCustomersForPos(String rawQuery) {
        String query = InputValidationSupport.normalizeOptionalText(rawQuery);
        if (query == null) {
            return List.of();
        }
        String pattern = "%" + escapeLike(query.toLowerCase(Locale.ROOT)) + "%";
        return userRepository.searchActiveCustomersForPos(
                        UserRole.CUSTOMER,
                        UserStatus.ACTIVE,
                        pattern,
                        PageRequest.of(0, 8)
                )
                .stream()
                .map(user -> {
                    MembershipTier tier = user.getMembershipTier();
                    return new PosCustomerLookupResponse(
                            user.getId(),
                            user.getFullName(),
                            user.getPhone(),
                            user.getEmail(),
                            tier,
                            tier.getLabelVi(),
                            tier.getDiscountPercent(),
                            user.getTotalSpent()
                    );
                })
                .toList();
    }

    private static String escapeLike(String value) {
        return value
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }
}
