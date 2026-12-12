package com.TryCatch.NusaCart.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.TryCatch.NusaCart.entity.PaymentMethodEntity;
import com.TryCatch.NusaCart.repository.PaymentMethodRepository;

/** Checkout butuh metode BANK_TRANSFER aktif, juga di DB produksi yang sudah berisi metode tipe lain. */
class DataSeederTest {

    private PaymentMethodRepository repository;
    private DataSeeder seeder;

    @BeforeEach
    void setUp() {
        repository = mock(PaymentMethodRepository.class);
        seeder = new DataSeeder(repository);
    }

    private static PaymentMethodEntity method(int id, String type, boolean active) {
        return PaymentMethodEntity.builder().id(id).name("Metode " + id).type(type).isActive(active).build();
    }

    @Test
    void createsBankTransferWhenOnlyOtherTypesExist() {
        when(repository.findAll()).thenReturn(List.of(method(1, "E_WALLET", true), method(2, "COD", true)));

        seeder.run();

        ArgumentCaptor<PaymentMethodEntity> saved = ArgumentCaptor.forClass(PaymentMethodEntity.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getId()).isNull();
        assertThat(saved.getValue().getType()).isEqualTo("BANK_TRANSFER");
        assertThat(saved.getValue().getIsActive()).isTrue();
    }

    @Test
    void createsBankTransferOnEmptyTable() {
        when(repository.findAll()).thenReturn(List.of());

        seeder.run();

        verify(repository).save(any(PaymentMethodEntity.class));
    }

    @Test
    void leavesActiveBankTransferUntouched() {
        when(repository.findAll()).thenReturn(List.of(method(1, "E_WALLET", true), method(2, "bank_transfer", true)));

        seeder.run();
        seeder.run();

        verify(repository, never()).save(any());
    }

    @Test
    void reactivatesExistingInactiveBankTransfer() {
        PaymentMethodEntity inactive = method(3, "BANK_TRANSFER", false);
        when(repository.findAll()).thenReturn(List.of(method(1, "E_WALLET", true), inactive));

        seeder.run();

        verify(repository).save(inactive);
        assertThat(inactive.getIsActive()).isTrue();
    }
}
