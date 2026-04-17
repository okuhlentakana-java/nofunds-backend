package com.nofunds.backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private Users user;

    @Column(nullable = false)
    private String itemName;

    @Column(nullable = false)
    private Double amount;

    @Column(unique = true, nullable = false)
    private String mPaymentId;   // our internal payment ID (UUID)

    private String pfPaymentId;  // PayFast's payment ID

    @Column(nullable = false)
    private String status;       // PENDING, COMPLETED, CANCELLED, FAILED

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // constructors, getters, setters
    public Payment() {}

    public Payment(Users user, String itemName, Double amount, String mPaymentId, String status) {
        this.user = user;
        this.itemName = itemName;
        this.amount = amount;
        this.mPaymentId = mPaymentId;
        this.status = status;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // getters & setters (generate via IDE)
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Users getUser() { return user; }
    public void setUser(Users user) { this.user = user; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }
    public String getMPaymentId() { return mPaymentId; }
    public void setMPaymentId(String mPaymentId) { this.mPaymentId = mPaymentId; }
    public String getPfPaymentId() { return pfPaymentId; }
    public void setPfPaymentId(String pfPaymentId) { this.pfPaymentId = pfPaymentId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}