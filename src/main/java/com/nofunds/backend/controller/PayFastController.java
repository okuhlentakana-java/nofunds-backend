package com.nofunds.backend.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;

import com.nofunds.backend.model.PaymentRequest;
import com.nofunds.backend.service.PayFastService;

import java.util.Map;

@RestController
@RequestMapping("/api/payment")
public class PayFastController {

    @Autowired
    private PayFastService payFastService;

    @Value("${frontend.url}")
    private String frontendUrl;

    /**
     * Frontend POSTs { itemName, amount, phone, email } here.
     * Returns payfast_url + signed fields — frontend submits a hidden form.
     */
    @PostMapping("/initiate")
    public ResponseEntity<Map<String, Object>> initiatePayment(
            @RequestBody PaymentRequest request) {
        Map<String, Object> response = payFastService.buildPaymentPayload(request);
        return ResponseEntity.ok(response);
    }

    /**
     * PayFast ITN — server-to-server POST after every transaction.
     * Must be publicly reachable via ngrok.
     */
    @PostMapping("/notify")
    public ResponseEntity<String> handleITN(
            @RequestParam Map<String, String> params) {
        boolean valid = payFastService.validateITN(params);
        if (valid) {
            payFastService.processSuccessfulPayment(params);
            return ResponseEntity.ok("OK");
        }
        return ResponseEntity.badRequest().body("Invalid ITN");
    }

    /**
     * PayFast redirects the USER'S BROWSER here after successful payment.
     * 302 redirect → React frontend at localhost:5173?payment=success
     */
    @GetMapping("/return")
    public RedirectView paymentReturn(
            @RequestParam(required = false) String m_payment_id) {
        String url = frontendUrl + "?payment=success"
                + (m_payment_id != null ? "&payment_id=" + m_payment_id : "");
        RedirectView redirect = new RedirectView();
        redirect.setUrl(url);
        redirect.setHttp10Compatible(false); // 302 not 301
        return redirect;
    }

    /**
     * PayFast redirects the USER'S BROWSER here on cancel.
     * 302 redirect → React frontend at localhost:5173?payment=cancelled
     */
    @GetMapping("/cancel")
    public RedirectView paymentCancel() {
        RedirectView redirect = new RedirectView();
        redirect.setUrl(frontendUrl + "?payment=cancelled");
        redirect.setHttp10Compatible(false);
        return redirect;
    }
}