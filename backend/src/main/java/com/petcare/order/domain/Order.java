package com.petcare.order.domain;

import com.petcare.common.domain.OrderStatus;
import com.petcare.common.domain.OrderPaymentStatus;
import com.petcare.common.domain.PaymentMethod;
import com.petcare.common.domain.OrderChannel;
import com.petcare.branch.domain.StoreBranch;
import com.petcare.common.domain.MembershipTier;
import com.petcare.common.domain.NameTagType;
import com.petcare.voucher.domain.Voucher;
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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Customer e-commerce order with server-calculated VND totals and shipping snapshot.
 */
@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus status;

    @Column(nullable = false)
    private Long subtotal;

    @Column(name = "shipping_fee", nullable = false)
    private Long shippingFee;

    @Column(nullable = false)
    private Long discount = 0L;

    @Column(nullable = false)
    private Long total;

    @Column(name = "receiver_name", nullable = false, length = 150)
    private String receiverName;

    @Column(name = "receiver_phone", nullable = false, length = 30)
    private String receiverPhone;

    @Column(name = "shipping_address", nullable = false, length = 500)
    private String shippingAddress;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 20)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 20)
    private OrderPaymentStatus paymentStatus;

    @Column(columnDefinition = "TEXT")
    private String note;

    @Column(name = "shipper_id")
    private Long shipperId;

    @Column(name = "shipper_name", length = 150)
    private String shipperName;

    @Column(name = "shipper_phone", length = 30)
    private String shipperPhone;

    @Column(name = "shipper_assigned_at")
    private Instant shipperAssignedAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "delivery_failure_reason", length = 500)
    private String deliveryFailureReason;

    @Column(name = "delivery_failed_at")
    private Instant deliveryFailedAt;

    @Column(name = "delivery_attempt_count", nullable = false)
    private Integer deliveryAttemptCount = 0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "branch_id")
    private StoreBranch branch;

    @Column(name = "shipping_distance_km")
    private Double shippingDistanceKm;

    @Column(name = "shipping_lat")
    private Double shippingLat;

    @Column(name = "shipping_lng")
    private Double shippingLng;

    @Column(name = "shipper_lat")
    private Double shipperLat;

    @Column(name = "shipper_lng")
    private Double shipperLng;

    @Column(name = "shipper_location_updated_at")
    private Instant shipperLocationUpdatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "voucher_id")
    private Voucher voucher;

    @Column(name = "voucher_code", length = 40)
    private String voucherCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shipping_voucher_id")
    private Voucher shippingVoucher;

    @Column(name = "shipping_voucher_code", length = 40)
    private String shippingVoucherCode;

    @Column(name = "shipping_discount", nullable = false)
    private Long shippingDiscount = 0L;

    @Column(name = "shipper_current_road", length = 255)
    private String shipperCurrentRoad;

    @Enumerated(EnumType.STRING)
    @Column(name = "order_channel", nullable = false, length = 20)
    private OrderChannel orderChannel = OrderChannel.ONLINE;

    @Column(name = "member_discount", nullable = false)
    private Long memberDiscount = 0L;

    @Enumerated(EnumType.STRING)
    @Column(name = "member_tier", length = 20)
    private MembershipTier memberTier;

    @Column(name = "created_by_staff_id")
    private Long createdByStaffId;

    @Enumerated(EnumType.STRING)
    @Column(name = "name_tag_type", nullable = false, length = 20)
    private NameTagType nameTagType = NameTagType.NONE;

    @Column(name = "name_tag_boss_name", length = 60)
    private String nameTagBossName;

    @Column(name = "name_tag_sen_name", length = 60)
    private String nameTagSenName;

    @Column(name = "name_tag_fee", nullable = false)
    private Long nameTagFee = 0L;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        if (discount == null) {
            discount = 0L;
        }
        if (shippingDiscount == null) {
            shippingDiscount = 0L;
        }
        if (memberDiscount == null) {
            memberDiscount = 0L;
        }
        if (nameTagType == null) {
            nameTagType = NameTagType.NONE;
        }
        if (nameTagFee == null) {
            nameTagFee = 0L;
        }
        if (deliveryAttemptCount == null) {
            deliveryAttemptCount = 0;
        }
        if (orderChannel == null) {
            orderChannel = OrderChannel.ONLINE;
        }
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public Long getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(Long subtotal) {
        this.subtotal = subtotal;
    }

    public Long getShippingFee() {
        return shippingFee;
    }

    public void setShippingFee(Long shippingFee) {
        this.shippingFee = shippingFee;
    }

    public Long getDiscount() {
        return discount;
    }

    public void setDiscount(Long discount) {
        this.discount = discount;
    }

    public Long getTotal() {
        return total;
    }

    public void setTotal(Long total) {
        this.total = total;
    }

    public String getReceiverName() {
        return receiverName;
    }

    public void setReceiverName(String receiverName) {
        this.receiverName = receiverName;
    }

    public String getReceiverPhone() {
        return receiverPhone;
    }

    public void setReceiverPhone(String receiverPhone) {
        this.receiverPhone = receiverPhone;
    }

    public String getShippingAddress() {
        return shippingAddress;
    }

    public void setShippingAddress(String shippingAddress) {
        this.shippingAddress = shippingAddress;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public OrderPaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(OrderPaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public Long getShipperId() {
        return shipperId;
    }

    public void setShipperId(Long shipperId) {
        this.shipperId = shipperId;
    }

    public String getShipperName() {
        return shipperName;
    }

    public void setShipperName(String shipperName) {
        this.shipperName = shipperName;
    }

    public String getShipperPhone() {
        return shipperPhone;
    }

    public void setShipperPhone(String shipperPhone) {
        this.shipperPhone = shipperPhone;
    }

    public Instant getShipperAssignedAt() {
        return shipperAssignedAt;
    }

    public void setShipperAssignedAt(Instant shipperAssignedAt) {
        this.shipperAssignedAt = shipperAssignedAt;
    }

    public Instant getDeliveredAt() {
        return deliveredAt;
    }

    public void setDeliveredAt(Instant deliveredAt) {
        this.deliveredAt = deliveredAt;
    }

    public String getDeliveryFailureReason() {
        return deliveryFailureReason;
    }

    public void setDeliveryFailureReason(String deliveryFailureReason) {
        this.deliveryFailureReason = deliveryFailureReason;
    }

    public Instant getDeliveryFailedAt() {
        return deliveryFailedAt;
    }

    public void setDeliveryFailedAt(Instant deliveryFailedAt) {
        this.deliveryFailedAt = deliveryFailedAt;
    }

    public Integer getDeliveryAttemptCount() {
        return deliveryAttemptCount;
    }

    public void setDeliveryAttemptCount(Integer deliveryAttemptCount) {
        this.deliveryAttemptCount = deliveryAttemptCount;
    }

    public StoreBranch getBranch() {
        return branch;
    }

    public void setBranch(StoreBranch branch) {
        this.branch = branch;
    }

    public Double getShippingDistanceKm() {
        return shippingDistanceKm;
    }

    public void setShippingDistanceKm(Double shippingDistanceKm) {
        this.shippingDistanceKm = shippingDistanceKm;
    }

    public Double getShippingLat() {
        return shippingLat;
    }

    public void setShippingLat(Double shippingLat) {
        this.shippingLat = shippingLat;
    }

    public Double getShippingLng() {
        return shippingLng;
    }

    public void setShippingLng(Double shippingLng) {
        this.shippingLng = shippingLng;
    }

    public Double getShipperLat() {
        return shipperLat;
    }

    public void setShipperLat(Double shipperLat) {
        this.shipperLat = shipperLat;
    }

    public Double getShipperLng() {
        return shipperLng;
    }

    public void setShipperLng(Double shipperLng) {
        this.shipperLng = shipperLng;
    }

    public Instant getShipperLocationUpdatedAt() {
        return shipperLocationUpdatedAt;
    }

    public void setShipperLocationUpdatedAt(Instant shipperLocationUpdatedAt) {
        this.shipperLocationUpdatedAt = shipperLocationUpdatedAt;
    }

    public Voucher getVoucher() {
        return voucher;
    }

    public void setVoucher(Voucher voucher) {
        this.voucher = voucher;
    }

    public String getVoucherCode() {
        return voucherCode;
    }

    public void setVoucherCode(String voucherCode) {
        this.voucherCode = voucherCode;
    }

    public Voucher getShippingVoucher() {
        return shippingVoucher;
    }

    public void setShippingVoucher(Voucher shippingVoucher) {
        this.shippingVoucher = shippingVoucher;
    }

    public String getShippingVoucherCode() {
        return shippingVoucherCode;
    }

    public void setShippingVoucherCode(String shippingVoucherCode) {
        this.shippingVoucherCode = shippingVoucherCode;
    }

    public Long getShippingDiscount() {
        return shippingDiscount != null ? shippingDiscount : 0L;
    }

    public void setShippingDiscount(Long shippingDiscount) {
        this.shippingDiscount = shippingDiscount != null ? Math.max(0L, shippingDiscount) : 0L;
    }

    public String getShipperCurrentRoad() {
        return shipperCurrentRoad;
    }

    public void setShipperCurrentRoad(String shipperCurrentRoad) {
        this.shipperCurrentRoad = shipperCurrentRoad;
    }

    public OrderChannel getOrderChannel() {
        return orderChannel != null ? orderChannel : OrderChannel.ONLINE;
    }

    public void setOrderChannel(OrderChannel orderChannel) {
        this.orderChannel = orderChannel != null ? orderChannel : OrderChannel.ONLINE;
    }

    public Long getMemberDiscount() {
        return memberDiscount != null ? memberDiscount : 0L;
    }

    public void setMemberDiscount(Long memberDiscount) {
        this.memberDiscount = memberDiscount != null ? Math.max(0L, memberDiscount) : 0L;
    }

    public MembershipTier getMemberTier() {
        return memberTier;
    }

    public void setMemberTier(MembershipTier memberTier) {
        this.memberTier = memberTier;
    }

    public Long getCreatedByStaffId() {
        return createdByStaffId;
    }

    public void setCreatedByStaffId(Long createdByStaffId) {
        this.createdByStaffId = createdByStaffId;
    }

    public NameTagType getNameTagType() {
        return nameTagType != null ? nameTagType : NameTagType.NONE;
    }

    public void setNameTagType(NameTagType nameTagType) {
        this.nameTagType = nameTagType != null ? nameTagType : NameTagType.NONE;
    }

    public String getNameTagBossName() {
        return nameTagBossName;
    }

    public void setNameTagBossName(String nameTagBossName) {
        this.nameTagBossName = nameTagBossName;
    }

    public String getNameTagSenName() {
        return nameTagSenName;
    }

    public void setNameTagSenName(String nameTagSenName) {
        this.nameTagSenName = nameTagSenName;
    }

    public Long getNameTagFee() {
        return nameTagFee != null ? nameTagFee : 0L;
    }

    public void setNameTagFee(Long nameTagFee) {
        this.nameTagFee = nameTagFee != null ? Math.max(0L, nameTagFee) : 0L;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
