package com.TryCatch.NusaCart.controller;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/** Validasi parameter {@code page}/{@code size} untuk endpoint katalog; pelanggaran menjadi 400. */
final class Pagination {

    static final int MAX_SIZE = 100;

    private Pagination() {
    }

    static PageRequest of(int page, int size, Sort sort) {
        if (page < 0) {
            throw new IllegalArgumentException("Nomor halaman tidak boleh negatif");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("Ukuran halaman harus antara 1 dan " + MAX_SIZE);
        }
        // Offset dikirim ke DB sebagai int; halaman yang terlalu jauh akan meluap.
        if ((long) page * size > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Nomor halaman terlalu besar");
        }
        return PageRequest.of(page, size, sort);
    }
}
