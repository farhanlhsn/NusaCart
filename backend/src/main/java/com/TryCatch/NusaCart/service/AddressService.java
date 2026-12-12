package com.TryCatch.NusaCart.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.TryCatch.NusaCart.dto.AddressDTO;
import com.TryCatch.NusaCart.entity.AddressEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.exception.BusinessRuleException;
import com.TryCatch.NusaCart.exception.NotFoundException;
import com.TryCatch.NusaCart.repository.AddressRepository;

import lombok.RequiredArgsConstructor;

/**
 * Alamat pengiriman user yang login. Selama user punya alamat, tepat satu yang menjadi alamat utama. Setiap
 * operasi tulis berjalan dalam satu transaksi, jadi perpindahan alamat utama tidak pernah setengah jadi.
 */
@Service
@RequiredArgsConstructor
public class AddressService {

    private final AddressRepository addressRepository;
    private final UserService userService;

    @Transactional(readOnly = true)
    public List<AddressDTO> getAllAddressesForCurrentUser() {
        return addressRepository.findActiveByUser(userService.getCurrentUser()).stream()
                .map(this::toDTO)
                .toList();
    }

    /** Alamat pertama (atau saat belum ada alamat utama) otomatis menjadi alamat utama. */
    @Transactional
    public AddressDTO createAddress(AddressDTO dto) {
        UserEntity user = userService.getCurrentUser();
        List<AddressEntity> existing = addressRepository.findActiveByUser(user);

        AddressEntity address = toEntity(dto);
        address.setUser(user);
        boolean makeMain = Boolean.TRUE.equals(dto.getIsUtama()) || existing.stream().noneMatch(AddressEntity::isUtama);
        if (makeMain) {
            existing.forEach(other -> other.setUtama(false));
        }
        address.setUtama(makeMain);
        return toDTO(addressRepository.save(address));
    }

    /**
     * {@code isUtama=true} menjadikan alamat ini utama; null/false tidak mengubah status utama (alamat utama tidak
     * bisa dilepas tanpa memilih alamat lain).
     */
    @Transactional
    public AddressDTO updateAddress(Integer addressId, AddressDTO dto) {
        List<AddressEntity> all = addressRepository.findActiveByUser(userService.getCurrentUser());
        AddressEntity address = find(all, addressId);

        address.setNamaPenerima(dto.getNamaPenerima());
        address.setJalan(dto.getJalan());
        address.setKelurahan(dto.getKelurahan());
        address.setKecamatan(dto.getKecamatan());
        address.setKotaKabupaten(dto.getKotaKabupaten());
        address.setProvinsi(dto.getProvinsi());
        address.setKodePos(dto.getKodePos());
        address.setPhoneNumber(dto.getPhoneNumber());

        if (Boolean.TRUE.equals(dto.getIsUtama()) || all.stream().noneMatch(AddressEntity::isUtama)) {
            makeMain(all, address);
        }
        return toDTO(address);
    }

    /**
     * Soft delete: pesanan menyimpan snapshot alamat, tetapi baris lama masih mereferensikan alamat ini. Jika yang
     * dihapus alamat utama, alamat aktif terlama menjadi utama.
     */
    @Transactional
    public void deleteAddress(Integer addressId) {
        List<AddressEntity> all = addressRepository.findActiveByUser(userService.getCurrentUser());
        AddressEntity address = find(all, addressId);
        if (all.size() == 1) {
            throw new BusinessRuleException("Tidak dapat menghapus alamat terakhir.");
        }

        address.setDeleted(true);
        if (address.isUtama()) {
            address.setUtama(false);
            all.stream().filter(other -> other != address).findFirst().ifPresent(other -> other.setUtama(true));
        }
    }

    @Transactional
    public void setAsMainAddress(Integer addressId) {
        List<AddressEntity> all = addressRepository.findActiveByUser(userService.getCurrentUser());
        makeMain(all, find(all, addressId));
    }

    private static AddressEntity find(List<AddressEntity> addresses, Integer addressId) {
        return addresses.stream()
                .filter(address -> address.getAddressId().equals(addressId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Alamat tidak ditemukan"));
    }

    private static void makeMain(List<AddressEntity> addresses, AddressEntity main) {
        addresses.forEach(address -> address.setUtama(address == main));
    }

    private AddressDTO toDTO(AddressEntity entity) {
        return AddressDTO.builder()
                .addressId(entity.getAddressId())
                .namaPenerima(entity.getNamaPenerima())
                .jalan(entity.getJalan())
                .kelurahan(entity.getKelurahan())
                .kecamatan(entity.getKecamatan())
                .kotaKabupaten(entity.getKotaKabupaten())
                .provinsi(entity.getProvinsi())
                .kodePos(entity.getKodePos())
                .phoneNumber(entity.getPhoneNumber())
                .isUtama(entity.isUtama())
                .build();
    }

    private AddressEntity toEntity(AddressDTO dto) {
        return AddressEntity.builder()
                .namaPenerima(dto.getNamaPenerima())
                .jalan(dto.getJalan())
                .kelurahan(dto.getKelurahan())
                .kecamatan(dto.getKecamatan())
                .kotaKabupaten(dto.getKotaKabupaten())
                .provinsi(dto.getProvinsi())
                .kodePos(dto.getKodePos())
                .phoneNumber(dto.getPhoneNumber())
                .build();
    }
}
