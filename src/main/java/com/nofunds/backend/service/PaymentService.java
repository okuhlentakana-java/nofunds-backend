package com.nofunds.backend.service;

import com.nofunds.backend.model.Payment;
import com.nofunds.backend.model.Users;
import com.nofunds.backend.repository.PaymentRepository;
import com.nofunds.backend.repository.UsersRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class PaymentService {

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Transactional
    public Payment saveUserAndPayment(String phone, String itemName, Double amount, String mPaymentId) {
        // Find or create the user by phone number
        Users user = usersRepository.findByPhoneNumber(phone)
                .orElseGet(() -> {
                    Users newUser = new Users();
                    newUser.setPhoneNumber(phone);
                    newUser.setCreatedAt(LocalDateTime.now());
                    return usersRepository.save(newUser);
                });

        // Create a PENDING payment record
        Payment payment = new Payment(user, itemName, amount, mPaymentId, "PENDING");
        return paymentRepository.save(payment);
    }
}