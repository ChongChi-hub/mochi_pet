package com.petcare.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.petcare.common.domain.OrderChannel;
import com.petcare.common.domain.OrderPaymentStatus;
import com.petcare.common.domain.OrderStatus;
import com.petcare.common.domain.PaymentMethod;
import com.petcare.order.domain.Order;
import org.junit.jupiter.api.Test;

class CommerceOrderUnitTest {

    @Test
    void orderStoresScalarIdsAndSnapshotsWithoutCrossServiceEntityRefs() {
        Order order = new Order();
        order.setCode("MP-20261228-UNIT01");
        order.setUserId(42L);
        order.setShipperId(99L);
        order.setShipperName("Shipper An");
        order.setShipperPhone("0909123456");
        order.setOrderChannel(OrderChannel.ONLINE);
        order.setStatus(OrderStatus.SHIPPING);
        order.setPaymentMethod(PaymentMethod.COD);
        order.setPaymentStatus(OrderPaymentStatus.PENDING);

        assertThat(order.getUserId()).isEqualTo(42L);
        assertThat(order.getShipperId()).isEqualTo(99L);
        assertThat(order.getShipperName()).isEqualTo("Shipper An");
    }
}
