package com.nofunds.backend.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.nofunds.backend.dto.PaymentRequest;
import com.nofunds.backend.service.PayFastService;
import com.nofunds.backend.service.PaymentService;

import java.util.Map;

@RestController
@RequestMapping("/api/payment")
public class PayFastController {

    @Autowired
    private PayFastService payFastService;
    @Autowired
    private PaymentService paymentService;
    private static final java.util.logging.Logger log =
    java.util.logging.Logger.getLogger(PayFastController.class.getName());


    /**
     * Frontend POSTs { itemName, amount, phone, email } here.
     * Returns payfast_url + signed fields — frontend submits a hidden form.
     */
    @PostMapping("/initiate")
    public ResponseEntity<Map<String, Object>> initiatePayment(
            @RequestBody PaymentRequest request) {
        Map<String, Object> response = payFastService.buildOnsiteIdentifier(request);
         String mPaymentId = (String) response.get("payment_id");
    paymentService.saveUserAndPayment(
            request.getPhone(),
            request.getItemName(),
            request.getAmount(),
            mPaymentId
    );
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
 * For onsite payments: PayFast engine pings this URL internally.
 * Must return 200 OK — no redirect.
 */
@GetMapping("/return")
public ResponseEntity<String> paymentReturn(
        @RequestParam(required = false) String m_payment_id) {
    log.info("PayFast return ping — payment_id: " + m_payment_id);
    return ResponseEntity.ok("OK");
}

/**
 * For onsite payments: PayFast engine pings this URL internally.
 * Must return 200 OK — no redirect.
 */
@GetMapping("/cancel")
public ResponseEntity<String> paymentCancel() {
    log.info("PayFast cancel ping");
    return ResponseEntity.ok("OK");
}
}