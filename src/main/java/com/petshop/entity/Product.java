package com.petshop.entity;

import lombok.Data;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @Column(nullable = false)
    private String name;

    private String subtitle;

    @Column(name = "main_image")
    private String mainImage;

    @Column(name = "sub_images", columnDefinition = "TEXT")
    private String subImages;

    @Column(columnDefinition = "TEXT")
    private String detail;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "promotion_price", precision = 10, scale = 2)
    private BigDecimal promotionPrice;

    @Column(nullable = false, columnDefinition = "int default 0")
    private Integer stock = 0;

    @Column(columnDefinition = "int default 0")
    private Integer sales = 0;

    private String unit;

    private String brand;

    private String spec;

    @Column(columnDefinition = "int default 1")
    private Integer status = 1;

    @Column(name = "is_hot", columnDefinition = "int default 0")
    private Integer isHot = 0;

    @Column(name = "is_new", columnDefinition = "int default 0")
    private Integer isNew = 0;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @PrePersist
    protected void onCreate() {
        createTime = LocalDateTime.now();
        updateTime = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updateTime = LocalDateTime.now();
    }

    public BigDecimal getShowPrice() {
        return promotionPrice != null ? promotionPrice : price;
    }
}
