package com.tijara360.store.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

@Entity
@Table(name = "categories", uniqueConstraints = @UniqueConstraint(columnNames = {"name","store_id"}))
public class Category {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotBlank @Column(nullable=false, length=100)
    private String name;
    @Column(length=300)
    private String description;
    @JsonIgnore
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="store_id", nullable=false)
    private Store store;

    public Category() {}
    public Long getId(){return id;} public String getName(){return name;}
    public void setName(String name){this.name=name;} public String getDescription(){return description;}
    public void setDescription(String description){this.description=description;}
    public Store getStore(){return store;} public void setStore(Store store){this.store=store;}
}
