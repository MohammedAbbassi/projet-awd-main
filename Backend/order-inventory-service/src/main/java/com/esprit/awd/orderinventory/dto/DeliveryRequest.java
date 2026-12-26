package com.esprit.awd.orderinventory.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;

public class DeliveryRequest {

    @NotBlank(message = "L'adresse de livraison est obligatoire")
    private String address;

    private String city;
    private String country;
    private String carrier;
    private LocalDateTime estimatedDeliveryDate;

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getCarrier() {
        return carrier;
    }

    public void setCarrier(String carrier) {
        this.carrier = carrier;
    }

    public LocalDateTime getEstimatedDeliveryDate() {
        return estimatedDeliveryDate;
    }

    public void setEstimatedDeliveryDate(LocalDateTime estimatedDeliveryDate) {
        this.estimatedDeliveryDate = estimatedDeliveryDate;
    }
}
