package com.petcare.support.service;

import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.port.IdentityPort;
import com.petcare.common.port.IdentityPort.UserSnapshot;
import com.petcare.common.validation.InputValidationSupport;
import com.petcare.notification.event.SupportPushEvent;
import com.petcare.support.domain.SupportMessage;
import com.petcare.support.domain.SupportTicket;
import com.petcare.support.domain.SupportTicketStatus;
import com.petcare.support.dto.CreateSupportTicketRequest;
import com.petcare.support.dto.SupportMessageRequest;
import com.petcare.support.dto.SupportMessageResponse;
import com.petcare.support.dto.SupportTicketDetailResponse;
import com.petcare.support.dto.SupportTicketResponse;
import com.petcare.support.dto.UpdateSupportStatusRequest;
import com.petcare.support.repository.SupportMessageRepository;
import com.petcare.support.repository.SupportTicketRepository;
import jakarta.persistence.criteria.Predicate;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for CSKH customer support tickets, threaded messages, unread tracking, and WebSocket pushes.
 */
@Service
public class SupportService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final String TICKET_CODE_ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final DateTimeFormatter TICKET_DATE_FORMATTER =
            DateTimeFormatter.BASIC_ISO_DATE.withZone(ZoneOffset.UTC);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final SupportTicketRepository supportTicketRepository;
    private final SupportMessageRepository supportMessageRepository;
    private final IdentityPort identityPort;
    private final ApplicationEventPublisher eventPublisher;

    public SupportService(
            SupportTicketRepository supportTicketRepository,
            SupportMessageRepository supportMessageRepository,
            IdentityPort identityPort,
            ApplicationEventPublisher eventPublisher
    ) {
        this.supportTicketRepository = supportTicketRepository;
        this.supportMessageRepository = supportMessageRepository;
        this.identityPort = identityPort;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Lists support tickets owned by the authenticated customer ordered by latest message timestamp descending.
     */
    @Transactional(readOnly = true)
    public Page<SupportTicketResponse> listCustomerTickets(Long customerId, int page, int size) {
        requireUserId(customerId);
        Pageable pageable = buildPageable(page, size, Sort.unsorted());
        Page<SupportTicket> tickets = supportTicketRepository
                .findByCustomerIdOrderByLastMessageAtDescIdDesc(customerId, pageable);
        return mapTicketPage(tickets);
    }

    /**
     * Creates a new support ticket and its initial customer message, marking it unread for admin.
     */
    @Transactional
    public SupportTicketDetailResponse createTicket(Long customerId, CreateSupportTicketRequest request) {
        UserSnapshot customer = requireUser(customerId);
        String subject = requireNonBlankText(request.subject(), "Tiêu đề không được để trống");
        String initialContent = requireNonBlankText(request.message(), "Nội dung tin nhắn không được để trống");
        Instant now = Instant.now();

        SupportTicket ticket = new SupportTicket();
        ticket.setCode(generateTicketCode(now));
        ticket.setCustomerId(customer.id());
        ticket.setCustomerName(customer.fullName());
        ticket.setCustomerEmail(customer.email());
        ticket.setSubject(subject);
        ticket.setStatus(SupportTicketStatus.OPEN);
        ticket.setUnreadByCustomer(false);
        ticket.setUnreadByAdmin(true);
        ticket.setLastMessageAt(now);
        ticket = supportTicketRepository.saveAndFlush(ticket);

        SupportMessage message = persistMessage(ticket, customer, initialContent, now);
        SupportMessageResponse messageResponse = SupportMessageResponse.from(message);
        eventPublisher.publishEvent(new SupportPushEvent(ticket.getId(), customer.id(), messageResponse));

        return new SupportTicketDetailResponse(
                SupportTicketResponse.from(ticket, message.getContent()),
                List.of(messageResponse)
        );
    }

    /**
     * Returns ticket details and messages for the owning customer, clearing {@code unreadByCustomer}.
     */
    @Transactional
    public SupportTicketDetailResponse getCustomerTicket(Long customerId, Long ticketId) {
        SupportTicket ticket = findAndVerifyCustomerTicket(customerId, ticketId);
        if (ticket.isUnreadByCustomer()) {
            ticket.setUnreadByCustomer(false);
            ticket = supportTicketRepository.saveAndFlush(ticket);
        }
        return buildDetailResponse(ticket);
    }

    /**
     * Appends a customer reply to an open/answered ticket and notifies admins after commit.
     */
    @Transactional
    public SupportTicketDetailResponse addCustomerMessage(
            Long customerId,
            Long ticketId,
            SupportMessageRequest request
    ) {
        SupportTicket ticket = findAndVerifyCustomerTicket(customerId, ticketId);
        if (ticket.getStatus() == SupportTicketStatus.CLOSED) {
            throw new AppException(ErrorCode.CONFLICT, "Yêu cầu hỗ trợ này đã đóng");
        }

        UserSnapshot customer = requireUser(customerId);
        String content = requireNonBlankText(request.content(), "Nội dung tin nhắn không được để trống");
        Instant now = Instant.now();

        SupportMessage message = persistMessage(ticket, customer, content, now);
        ticket.setStatus(SupportTicketStatus.OPEN);
        ticket.setUnreadByAdmin(true);
        ticket.setUnreadByCustomer(false);
        ticket.setLastMessageAt(message.getCreatedAt());
        ticket = supportTicketRepository.saveAndFlush(ticket);

        SupportMessageResponse messageResponse = SupportMessageResponse.from(message);
        eventPublisher.publishEvent(new SupportPushEvent(ticket.getId(), ticket.getCustomerId(), messageResponse));

        return buildDetailResponse(ticket);
    }

    /**
     * Lists all support tickets for the admin queue with optional status, unread-only, and text filters.
     */
    @Transactional(readOnly = true)
    public Page<SupportTicketResponse> listAdminTickets(
            SupportTicketStatus status,
            Boolean unreadOnly,
            String q,
            int page,
            int size
    ) {
        Sort sort = Sort.by(
                Sort.Order.desc("unreadByAdmin"),
                Sort.Order.desc("lastMessageAt"),
                Sort.Order.desc("id")
        );
        Pageable pageable = buildPageable(page, size, sort);
        String normalizedQuery = InputValidationSupport.normalizeOptionalText(q);

        Specification<SupportTicket> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (Boolean.TRUE.equals(unreadOnly)) {
                predicates.add(cb.isTrue(root.get("unreadByAdmin")));
            }
            if (normalizedQuery != null) {
                String pattern = "%" + escapeLike(normalizedQuery.toLowerCase(Locale.ROOT)) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("code")), pattern, '!'),
                        cb.like(cb.lower(root.get("subject")), pattern, '!'),
                        cb.like(cb.lower(root.get("customerName")), pattern, '!'),
                        cb.like(cb.lower(root.get("customerEmail")), pattern, '!')
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<SupportTicket> tickets = supportTicketRepository.findAll(spec, pageable);
        return mapTicketPage(tickets);
    }

    /**
     * Returns ticket details and messages for an admin, clearing {@code unreadByAdmin}.
     */
    @Transactional
    public SupportTicketDetailResponse getAdminTicket(Long ticketId) {
        SupportTicket ticket = findTicketOrThrow(ticketId);
        if (ticket.isUnreadByAdmin()) {
            ticket.setUnreadByAdmin(false);
            ticket = supportTicketRepository.saveAndFlush(ticket);
        }
        return buildDetailResponse(ticket);
    }

    /**
     * Appends an admin reply to a ticket, sets status to {@code ANSWERED}, and pushes to WebSocket subscribers.
     */
    @Transactional
    public SupportTicketDetailResponse replyAdminTicket(
            Long adminId,
            Long ticketId,
            SupportMessageRequest request
    ) {
        SupportTicket ticket = findTicketOrThrow(ticketId);
        UserSnapshot admin = requireUser(adminId);
        String content = requireNonBlankText(request.content(), "Nội dung tin nhắn không được để trống");
        Instant now = Instant.now();

        SupportMessage message = persistMessage(ticket, admin, content, now);
        ticket.setStatus(SupportTicketStatus.ANSWERED);
        ticket.setUnreadByCustomer(true);
        ticket.setUnreadByAdmin(false);
        ticket.setLastMessageAt(message.getCreatedAt());
        ticket = supportTicketRepository.saveAndFlush(ticket);

        SupportMessageResponse messageResponse = SupportMessageResponse.from(message);
        eventPublisher.publishEvent(new SupportPushEvent(ticket.getId(), ticket.getCustomerId(), messageResponse));

        return buildDetailResponse(ticket);
    }

    /**
     * Updates the lifecycle status of a support ticket.
     */
    @Transactional
    public SupportTicketDetailResponse updateAdminTicketStatus(Long ticketId, UpdateSupportStatusRequest request) {
        SupportTicket ticket = findTicketOrThrow(ticketId);
        ticket.setStatus(request.status());
        ticket = supportTicketRepository.saveAndFlush(ticket);
        return buildDetailResponse(ticket);
    }

    private SupportMessage persistMessage(SupportTicket ticket, UserSnapshot sender, String content, Instant createdAt) {
        SupportMessage message = new SupportMessage();
        message.setTicket(ticket);
        message.setSenderId(sender.id());
        message.setSenderName(sender.fullName());
        message.setSenderRole(sender.role());
        message.setContent(content);
        message.setCreatedAt(createdAt);
        return supportMessageRepository.saveAndFlush(message);
    }

    private SupportTicketDetailResponse buildDetailResponse(SupportTicket ticket) {
        List<SupportMessage> messages = supportMessageRepository
                .findByTicketIdWithSenderOrderByCreatedAtAscIdAsc(ticket.getId());
        List<SupportMessageResponse> messageResponses = messages.stream()
                .map(SupportMessageResponse::from)
                .toList();
        String lastMessageContent = messages.isEmpty() ? "" : messages.getLast().getContent();
        return new SupportTicketDetailResponse(
                SupportTicketResponse.from(ticket, lastMessageContent),
                messageResponses
        );
    }

    private Page<SupportTicketResponse> mapTicketPage(Page<SupportTicket> tickets) {
        List<SupportTicket> content = tickets.getContent();
        if (content.isEmpty()) {
            return tickets.map(ticket -> SupportTicketResponse.from(ticket, ""));
        }
        List<Long> ticketIds = content.stream().map(SupportTicket::getId).toList();
        Map<Long, String> latestContentByTicketId = new HashMap<>();
        for (Object[] row : supportMessageRepository.findLatestMessageContentsByTicketIds(ticketIds)) {
            Long ticketId = ((Number) row[0]).longValue();
            String messageContent = (String) row[1];
            latestContentByTicketId.putIfAbsent(ticketId, messageContent);
        }
        return tickets.map(ticket -> SupportTicketResponse.from(
                ticket,
                latestContentByTicketId.getOrDefault(ticket.getId(), "")
        ));
    }

    private SupportTicket findAndVerifyCustomerTicket(Long customerId, Long ticketId) {
        requireUserId(customerId);
        SupportTicket ticket = findTicketOrThrow(ticketId);
        if (!Objects.equals(ticket.getCustomerId(), customerId)) {
            throw new AppException(ErrorCode.FORBIDDEN, "Bạn không có quyền truy cập yêu cầu hỗ trợ này");
        }
        return ticket;
    }

    private SupportTicket findTicketOrThrow(Long ticketId) {
        if (ticketId == null) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy yêu cầu hỗ trợ");
        }
        return supportTicketRepository.findById(ticketId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy yêu cầu hỗ trợ"));
    }

    private UserSnapshot requireUser(Long userId) {
        requireUserId(userId);
        return identityPort.findUserById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED, "Không tìm thấy tài khoản"));
    }

    private static void requireUserId(Long userId) {
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập");
        }
    }

    private static String requireNonBlankText(String rawValue, String errorMessage) {
        String normalized = InputValidationSupport.normalizeOptionalText(rawValue);
        if (normalized == null) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, errorMessage);
        }
        return normalized;
    }

    private static Pageable buildPageable(int page, int size, Sort sort) {
        int clampedPage = Math.max(0, page);
        int clampedSize = Math.min(MAX_PAGE_SIZE, Math.max(1, size));
        return sort.isSorted()
                ? PageRequest.of(clampedPage, clampedSize, sort)
                : PageRequest.of(clampedPage, clampedSize);
    }

    private static String generateTicketCode(Instant now) {
        String datePart = TICKET_DATE_FORMATTER.format(now);
        StringBuilder suffix = new StringBuilder(8);
        for (int i = 0; i < 8; i++) {
            suffix.append(TICKET_CODE_ALPHABET.charAt(SECURE_RANDOM.nextInt(TICKET_CODE_ALPHABET.length())));
        }
        return "SUP-" + datePart + "-" + suffix;
    }

    private static String escapeLike(String value) {
        return value
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }
}
