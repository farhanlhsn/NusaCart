package com.TryCatch.NusaCart.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AddressDTO {

    private Integer addressId;

    @NotBlank(message = "Nama penerima tidak boleh kosong")
    private String namaPenerima;

    @NotBlank(message = "Jalan tidak boleh kosong")
    private String jalan;

    @NotBlank(message = "Kelurahan tidak boleh kosong")
    private String kelurahan;

    @NotBlank(message = "Kecamatan tidak boleh kosong")
    private String kecamatan;

    @NotBlank(message = "Kota/Kabupaten tidak boleh kosong")
    private String kotaKabupaten;

    @NotBlank(message = "Provinsi tidak boleh kosong")
    private String provinsi;

    @NotBlank(message = "Kode pos tidak boleh kosong")
    @Pattern(regexp = "^\\d{5}$", message = "Kode pos harus 5 digit angka")
    private String kodePos;

    @NotBlank(message = "Nomor telepon tidak boleh kosong")
    @Pattern(regexp = "^\\+?\\d{8,15}$", message = "Nomor telepon harus 8-15 digit angka")
    private String phoneNumber;

    /**
     * Alamat utama. Nama properti JSON dikunci ke {@code isUtama}. Pada permintaan ubah, null berarti status
     * utama tidak diubah; alamat utama hanya berpindah dengan menjadikan alamat lain utama.
     */
    @JsonProperty("isUtama")
    private Boolean isUtama;
}
