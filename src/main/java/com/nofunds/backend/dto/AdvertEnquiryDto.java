package com.nofunds.backend.dto;

public class AdvertEnquiryDto {

    private String fullName;
    private String companyName;
    private String email;
    private String phone;
    private String campaign;   // matches the React form field name

    public String getFullName()              { return fullName; }
    public void setFullName(String v)        { this.fullName = v; }
    public String getCompanyName()           { return companyName; }
    public void setCompanyName(String v)     { this.companyName = v; }
    public String getEmail()                 { return email; }
    public void setEmail(String v)           { this.email = v; }
    public String getPhone()                 { return phone; }
    public void setPhone(String v)           { this.phone = v; }
    public String getCampaign()              { return campaign; }
    public void setCampaign(String v)        { this.campaign = v; }
}