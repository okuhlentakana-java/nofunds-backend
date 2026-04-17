package com.nofunds.backend.repository;

import com.nofunds.backend.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @Query("SELECT p FROM Payment p WHERE p.mPaymentId = :mPaymentId")
    Optional<Payment> findByMPaymentId(@Param("mPaymentId") String mPaymentId);
}