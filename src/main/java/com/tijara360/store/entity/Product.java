package com.tijara360.store.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name="products")
public class Product {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @NotBlank @Column(nullable=false, length=160)
    private String title;
    @Column(length=1000)
    private String description;
    @NotNull @DecimalMin(value="0.0", inclusive=false) @Digits(integer=10, fraction=2)
    @Column(nullable=false, precision=12, scale=2)
    private BigDecimal price;
    @Column(length=500)
    private String imageUrl;
    @Column(nullable=false, length=20)
    private String status = "ACTIVE";
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="store_id", nullable=false)
    private Store store;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="category_id")
    private Category category;
    @Column(nullable=false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Product() {}
    public Long getId(){return id;} public String getTitle(){return title;}
    public void setTitle(String title){this.title=title;} public String getDescription(){return description;}
    public void setDescription(String description){this.description=description;}
    public BigDecimal getPrice(){return price;} public void setPrice(BigDecimal price){this.price=price;}
    public String getImageUrl(){return imageUrl;} public void setImageUrl(String imageUrl){this.imageUrl=imageUrl;}
    public String getStatus(){return status;} public void setStatus(String status){this.status=status;}
    public Store getStore(){return store;} public void setStore(Store store){this.store=store;}
    public Category getCategory(){return category;} public void setCategory(Category category){this.category=category;}
    public LocalDateTime getCreatedAt(){return createdAt;}
}
