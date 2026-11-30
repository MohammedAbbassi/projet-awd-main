package com.esprit.awd.orderinventory.dto;

import jakarta.validation.constraints.NotBlank;

public class DeliveryRequest {

    @NotBlank(message = "L'adresse de livraison est obligatoire")
    private String address;

    private String city;
    private String country;
    private String carrier;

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
}
