package com.example.oneline_e_voting_system.voting_system.model;

import jakarta.persistence.*;

@Entity
@Table(name = "aadhaar_fake_db")
public class AadhaarFakeDb {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "aadhaar_number", length = 12, nullable = false, unique = true)
    private String aadhaarNumber;

    @Column(name = "full_name", length = 100)
    private String fullName;

    @Column(name = "gender", length = 10)
    private String gender;

    @Column(name = "date_of_birth")
    private java.time.LocalDate dateOfBirth;

    @Column(name = "house_no", length = 50)
    private String houseNo;

    @Column(name = "street", length = 150)
    private String street;

    @Column(name = "locality", length = 150)
    private String locality;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "district", length = 100)
    private String district;

    @Column(name = "state", length = 100)
    private String state;

    @Column(name = "pincode", length = 10)
    private String pincode;

    @Column(name = "phone_number", length = 15)
    private String phoneNumber;

    // ---------- Getters ----------

    public Long getId() { return id; }
    public String getAadhaarNumber() { return aadhaarNumber; }
    public String getFullName() { return fullName; }
    public String getGender() { return gender; }
    public java.time.LocalDate getDateOfBirth() { return dateOfBirth; }
    public String getHouseNo() { return houseNo; }
    public String getStreet() { return street; }
    public String getLocality() { return locality; }
    public String getCity() { return city; }
    public String getDistrict() { return district; }
    public String getState() { return state; }
    public String getPincode() { return pincode; }
    public String getPhoneNumber() { return phoneNumber; }
}
