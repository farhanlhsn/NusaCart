package com.TryCatch.NusaCart.entity.converter;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.TryCatch.NusaCart.enums.OrderStatus;
import com.TryCatch.NusaCart.enums.PaymentStatus;

/** Kolom status tetap String: nilai baru ditulis apa adanya, nilai lama dipetakan saat dibaca. */
class StatusConverterTest {

    private final OrderStatusConverter orderConverter = new OrderStatusConverter();
    private final PaymentStatusConverter paymentConverter = new PaymentStatusConverter();

    @Test
    void writesEnumName() {
        assertThat(orderConverter.convertToDatabaseColumn(OrderStatus.PENDING_PAYMENT)).isEqualTo("PENDING_PAYMENT");
        assertThat(paymentConverter.convertToDatabaseColumn(PaymentStatus.WAITING_CONFIRMATION))
                .isEqualTo("WAITING_CONFIRMATION");
        assertThat(orderConverter.convertToDatabaseColumn(null)).isNull();
    }

    @Test
    void readsCurrentAndLegacyOrderStatuses() {
        for (OrderStatus status : OrderStatus.values()) {
            assertThat(orderConverter.convertToEntityAttribute(status.name())).isEqualTo(status);
        }
        assertThat(orderConverter.convertToEntityAttribute("CONFIRMED")).isEqualTo(OrderStatus.PAID);
        assertThat(OrderStatus.fromDb("processing")).isEqualTo(OrderStatus.PROCESSING);
        assertThat(orderConverter.convertToEntityAttribute(null)).isNull();
    }

    @Test
    void storedValuesIncludeLegacyAliasesReadAsThatStatus() {
        assertThat(OrderStatus.PAID.storedValues()).containsExactlyInAnyOrder("PAID", "CONFIRMED");
        assertThat(OrderStatus.PENDING_PAYMENT.storedValues()).containsExactlyInAnyOrder("PENDING_PAYMENT", "PENDING");
        assertThat(OrderStatus.CANCELLED.storedValues()).containsExactlyInAnyOrder("CANCELLED", "FAILED");
        assertThat(OrderStatus.SHIPPED.storedValues()).containsExactly("SHIPPED");
        for (OrderStatus status : OrderStatus.values()) {
            for (String stored : status.storedValues()) {
                assertThat(OrderStatus.fromDb(stored)).as(stored).isEqualTo(status);
            }
        }
    }

    @Test
    void readsCurrentAndLegacyPaymentStatuses() {
        for (PaymentStatus status : PaymentStatus.values()) {
            assertThat(paymentConverter.convertToEntityAttribute(status.name())).isEqualTo(status);
        }
        assertThat(paymentConverter.convertToEntityAttribute("PENDING")).isEqualTo(PaymentStatus.UNPAID);
        assertThat(paymentConverter.convertToEntityAttribute("FAILED")).isEqualTo(PaymentStatus.CANCELLED);
        assertThat(PaymentStatus.fromDb(" paid ")).isEqualTo(PaymentStatus.PAID);
        assertThat(paymentConverter.convertToEntityAttribute(null)).isNull();
    }
}
