package com.TryCatch.NusaCart.service.payment;

/** Instruksi bayar yang ditampilkan ke pembeli: rekening tujuan dan nominal yang harus ditransfer. */
public record PaymentInstructions(String bankName, String accountNumber, String accountName, Double amount) {
}
