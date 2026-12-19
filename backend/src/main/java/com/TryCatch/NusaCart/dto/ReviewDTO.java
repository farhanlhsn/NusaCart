package com.TryCatch.NusaCart.dto;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Ulasan yang ditampilkan. Isi permintaan buat/ubah memakai {@link ReviewRequestDTO}. */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ReviewDTO {
    private Integer reviewId;

    private Integer userId;

    /** Nama penulis ulasan. */
    private String userName;

    private Integer productId;

    private int rating;

    private String comment;

    private Date createdAt;

    /** Ulasan milik user yang sedang login (selalu false untuk tamu). */
    @JsonProperty("isMine")
    private Boolean isMine;
}
