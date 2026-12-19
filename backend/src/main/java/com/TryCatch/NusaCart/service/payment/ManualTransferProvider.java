package com.TryCatch.NusaCart.service.payment;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Component;

import com.TryCatch.NusaCart.config.AppProperties;
import com.TryCatch.NusaCart.entity.OrderEntity;
import com.TryCatch.NusaCart.enums.OrderStatus;

import lombok.RequiredArgsConstructor;

/**
 * Transfer bank manual ke rekening dari {@code app.payment.manual.*}. Pembeli menandai sudah bayar,
 * seller yang mengonfirmasi. Nominal = total pesanan yang belum dibatalkan.
 */
@Component
@RequiredArgsConstructor
public class ManualTransferProvider implements PaymentProvider {

    public static final String CODE = "BANK_TRANSFER";

    private final AppProperties appProperties;

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public PaymentInstructions instructionsFor(List<OrderEntity> orders) {
        AppProperties.Manual account = appProperties.getPayment().getManual();
        double amount = orders.stream()
                .filter(order -> order.getOrderStatus() != OrderStatus.CANCELLED)
                .map(OrderEntity::getTotal)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .sum();
        return new PaymentInstructions(account.getBankName(), account.getAccountNumber(), account.getAccountName(),
                amount);
    }
}
