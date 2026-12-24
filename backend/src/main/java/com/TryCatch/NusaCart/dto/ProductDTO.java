package com.TryCatch.NusaCart.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.TryCatch.NusaCart.entity.ProductEntity;
import com.TryCatch.NusaCart.enums.GeneralCategory;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Produk untuk listing dan detail. {@code terjual}, {@code ratingAvg} (null jika belum ada ulasan),
 * {@code ratingCount}, dan {@code isWishlisted} (false untuk tamu) diisi service per halaman, bukan per produk.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductDTO {
    
    private Integer productId;
    private String productName;
    private String description;
    private Double price;
    private Integer stock;
    private Integer idToko;
    private String tokoName;
    private List<String> imageUrls;
    private Integer idCategory;
    private String categoryName;
    private GeneralCategory generalCategory;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean isWishlisted;
    private Long terjual;
    private Double ratingAvg;
    private Long ratingCount;

    public ProductDTO(ProductEntity product) {
        this.productId = product.getProductId();
        this.productName = product.getProductName();
        this.description = product.getDescription();
        this.price = product.getPrice();
        this.stock = product.getStock();
        this.idToko = product.getToko() != null ? product.getToko().getIdToko() : null;
        this.tokoName = product.getToko() != null ? product.getToko().getNamaToko() : null;
        this.imageUrls = product.getImageUrls();
        this.idCategory = product.getCategory() != null ? product.getCategory().getIdCategory() : null;
        this.categoryName = product.getCategory() != null ? product.getCategory().getNamaCategory() : null;
        this.generalCategory = product.getGeneralCategory();
        this.isActive = product.getIsActive();
        this.createdAt = product.getCreatedAt();
        this.updatedAt = product.getUpdatedAt();
        this.terjual = 0L;
        this.ratingCount = 0L;
    }
}