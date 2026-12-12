package com.TryCatch.NusaCart.config;

import java.util.List;
import java.util.Optional;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.TryCatch.NusaCart.entity.PaymentMethodEntity;
import com.TryCatch.NusaCart.repository.PaymentMethodRepository;
import com.TryCatch.NusaCart.service.payment.ManualTransferProvider;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Data referensi minimum: checkout butuh metode pembayaran aktif bertipe {@code BANK_TRANSFER}.
 * Dicek per tipe (bukan "tabel kosong") agar DB produksi yang hanya berisi tipe lain juga terisi.
 * Idempoten: tidak membuat duplikat, dan metode transfer bank yang nonaktif diaktifkan kembali.
 */
@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final PaymentMethodRepository paymentMethodRepository;

    @Override
    @Transactional
    public void run(String... args) {
        List<PaymentMethodEntity> bankTransfers = paymentMethodRepository.findAll().stream()
                .filter(method -> ManualTransferProvider.CODE.equalsIgnoreCase(method.getType()))
                .toList();
        if (bankTransfers.stream().anyMatch(method -> Boolean.TRUE.equals(method.getIsActive()))) {
            return;
        }
        Optional<PaymentMethodEntity> inactive = bankTransfers.stream().findFirst();
        if (inactive.isPresent()) {
            PaymentMethodEntity method = inactive.get();
            method.setIsActive(true);
            paymentMethodRepository.save(method);
            log.info("Metode pembayaran transfer bank (id {}) diaktifkan kembali", method.getId());
            return;
        }
        paymentMethodRepository.save(PaymentMethodEntity.builder()
                .name("Transfer Bank")
                .description("Transfer manual ke rekening NusaCart; pembayaran dikonfirmasi penjual")
                .type(ManualTransferProvider.CODE)
                .isActive(true)
                .build());
        log.info("Metode pembayaran 'Transfer Bank' dibuat");
    }
}
