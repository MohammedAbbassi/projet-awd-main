package com.esprit.awd.identity.dto;

/**
 * Partial profile update payload (PATCH /api/v1/users/me).
 * All fields are optional; {@code fullName} is split into first/last name.
 */
public class UpdateProfileRequest {

    private String fullName;
    private String firstName;
    private String lastName;
    private String phone;
    private String bio;
    private String country;

    public UpdateProfileRequest() {}

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }
}
