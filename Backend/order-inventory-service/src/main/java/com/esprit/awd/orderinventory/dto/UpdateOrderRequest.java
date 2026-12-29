package com.esprit.awd.orderinventory.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public class UpdateOrderRequest {

    @Size(max = 120, message = "Le nom du client ne doit pas depasser 120 caracteres")
    private String customerName;

    @Email(message = "L'adresse email du client est invalide")
    @Size(max = 150, message = "L'email ne doit pas depasser 150 caracteres")
    private String customerEmail;

    @Size(max = 40, message = "Le numero de telephone ne doit pas depasser 40 caracteres")
    private String customerPhone;

    @Size(max = 500, message = "Les notes ne doivent pas depasser 500 caracteres")
    private String notes;

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public void setCustomerEmail(String customerEmail) {
        this.customerEmail = customerEmail;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
