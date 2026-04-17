package com.nofunds.backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class AdvertEnquiry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false)
    private String companyName;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String phone;

    @Column(columnDefinition = "TEXT")
    private String campaignInterest;

    @Column(nullable = false)
    private String status;   // NEW, CONTACTED, CLOSED

    private LocalDateTime createdAt;

    public AdvertEnquiry() {}

    public AdvertEnquiry(String fullName, String companyName, String email,
                         String phone, String campaignInterest) {
        this.fullName         = fullName;
        this.companyName      = companyName;
        this.email            = email;
        this.phone            = phone;
        this.campaignInterest = campaignInterest;
        this.status           = "NEW";
        this.createdAt        = LocalDateTime.now();
    }

    public Long getId()                    { return id; }
    public void setId(Long id)             { this.id = id; }
    public String getFullName()            { return fullName; }
    public void setFullName(String v)      { this.fullName = v; }
    public String getCompanyName()         { return companyName; }
    public void setCompanyName(String v)   { this.companyName = v; }
    public String getEmail()               { return email; }
    public void setEmail(String v)         { this.email = v; }
    public String getPhone()               { return phone; }
    public void setPhone(String v)         { this.phone = v; }
    public String getCampaignInterest()    { return campaignInterest; }
    public void setCampaignInterest(String v) { this.campaignInterest = v; }
    public String getStatus()              { return status; }
    public void setStatus(String v)        { this.status = v; }
    public LocalDateTime getCreatedAt()    { return createdAt; }
    public void setCreatedAt(LocalDateTime v) { this.createdAt = v; }
}