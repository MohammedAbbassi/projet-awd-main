package com.tijara360.store.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;

@Entity
@Table(name = "stores")
public class Store {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotBlank @Column(nullable = false, length = 120)
    private String name;
    @Column(length = 500)
    private String description;
    @Column(length = 255)
    private String imageUrl;
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Store() {}
    public Store(String name, String description, String imageUrl) {
        this.name = name; this.description = description; this.imageUrl = imageUrl;
    }
    public Long getId(){return id;} public String getName(){return name;}
    public void setName(String name){this.name=name;} public String getDescription(){return description;}
    public void setDescription(String description){this.description=description;}
    public String getImageUrl(){return imageUrl;} public void setImageUrl(String imageUrl){this.imageUrl=imageUrl;}
    public LocalDateTime getCreatedAt(){return createdAt;}
}
