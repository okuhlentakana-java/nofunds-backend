package com.nofunds.backend.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.nofunds.backend.dto.PaymentRequest;
import com.nofunds.backend.repository.PaymentRepository;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.logging.Logger;

@Service
public class PayFastService {

    private static final Logger log = Logger.getLogger(PayFastService.class.getName());

    @Value("${payfast.merchant.id}")
    private String merchantId;

    @Value("${payfast.merchant.key}")
    private String merchantKey;

    @Value("${payfast.passphrase:}")
    private String passphrase;

    @Value("${payfast.sandbox:true}")
    private boolean sandbox;

    @Value("${payfast.return.url}")
    private String returnUrl;

    @Value("${payfast.cancel.url}")
    private String cancelUrl;

    @Value("${payfast.notify.url}")
    private String notifyUrl;

    @Autowired
    private PaymentRepository paymentRepository;

    // ── Build payment payload ─────────────

    // In PayFastService.java — replace buildPaymentPayload with this:

public Map<String, Object> buildOnsiteIdentifier(PaymentRequest req) {
    Map<String, String> fields = new LinkedHashMap<>();

    // 1. Merchant details
    fields.put("merchant_id",  merchantId);
    fields.put("merchant_key", merchantKey);
    fields.put("return_url",   returnUrl);
    fields.put("cancel_url",   cancelUrl);
    fields.put("notify_url",   notifyUrl);

    // 2. Buyer details — omit blanks entirely to avoid signature issues
    // 2. Buyer details

    // email is REQUIRED for onsite
    fields.put("email_address", (req.getEmail() != null && !req.getEmail().isBlank())
        ? req.getEmail().trim()
        : "noreply@nofunds.co.ls");   // ← fallback placeholder



    // 3. Transaction details
    String paymentId = UUID.randomUUID().toString();
    fields.put("m_payment_id", paymentId);
    fields.put("amount",       String.format(Locale.US, "%.2f", req.getAmount()));
    fields.put("item_name",    req.getItemName().trim());

    // 4. Signature
    String signature = generateRedirectSignature(fields);
    fields.put("signature", signature);

    log.info("Onsite fields: " + fields);
    log.info("Onsite signature: " + signature);

    // 5. Build URL-encoded body
    StringBuilder form = new StringBuilder();
    for (Map.Entry<String, String> e : fields.entrySet()) {
        if (form.length() > 0) form.append("&");
        try {
            form.append(URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8.name()))
                .append("=")
                .append(URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8.name()));
        } catch (UnsupportedEncodingException ex) {
            throw new RuntimeException(ex);
        }
    }

    String identifierUrl = sandbox
        ? "https://sandbox.payfast.co.za/onsite/process"
        : "https://www.payfast.co.za/onsite/process";

    log.info("Posting to: " + identifierUrl);
    log.info("POST body: " + form);

    try {
        java.net.HttpURLConnection conn = (java.net.HttpURLConnection)
            new java.net.URL(identifierUrl).openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        conn.setRequestProperty("Accept", "application/json");

        byte[] bodyBytes = form.toString().getBytes(StandardCharsets.UTF_8);
        conn.setRequestProperty("Content-Length", String.valueOf(bodyBytes.length));
        conn.getOutputStream().write(bodyBytes);

        int status = conn.getResponseCode();
        log.info("PayFast response status: " + status);

        // ← KEY FIX: read error stream on non-2xx so we see PayFast's message
        java.io.InputStream stream = (status >= 200 && status < 300)
            ? conn.getInputStream()
            : conn.getErrorStream();

        String body = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        log.info("PayFast response body: " + body);

        if (status != 200) {
            throw new RuntimeException("PayFast returned " + status + ": " + body);
        }

        // Response is a plain UUID string
        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        com.fasterxml.jackson.databind.JsonNode json = mapper.readTree(body);
        String uuid = json.get("uuid").asText();
        Map<String, Object> response = new HashMap<>();
        response.put("uuid", uuid);
        response.put("payment_id", paymentId);
        return response;

    } catch (java.io.IOException e) {
        log.severe("PayFast onsite request failed: " + e.getMessage());
        throw new RuntimeException("Could not get PayFast payment identifier: " + e.getMessage(), e);
    }
}  // ── Redirect signature (insertion order, URL‑encoded, passphrase appended) ─

    private String generateRedirectSignature(Map<String, String> fields) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : fields.entrySet()) {
            String key = entry.getKey();
            if ("signature".equals(key)) continue;
            String val = entry.getValue();
            if (val == null || val.isBlank()) continue;

            sb.append(key).append("=").append(urlEncode(val.trim())).append("&");
        }
        if (sb.length() > 0) sb.setLength(sb.length() - 1);
        String paramString = sb.toString();

        if (passphrase != null && !passphrase.isBlank()) {
            paramString += "&passphrase=" + urlEncode(passphrase.trim());
        }

        log.fine("Redirect raw (encoded): " + paramString);
        return md5(paramString);
    }

    // ── ITN signature (alphabetical order, URL‑encoded, passphrase) ──────────

    private String generateITNSignature(Map<String, String> params) {
        TreeMap<String, String> sorted = new TreeMap<>();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            String key = entry.getKey();
            if ("signature".equals(key)) continue;
            String val = entry.getValue();
            if (val != null && !val.isBlank()) {
                sorted.put(key, val.trim());
            }
        }

        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : sorted.entrySet()) {
            sb.append(entry.getKey()).append("=").append(urlEncode(entry.getValue())).append("&");
        }
        if (sb.length() > 0) sb.setLength(sb.length() - 1);
        String paramString = sb.toString();

        if (passphrase != null && !passphrase.isBlank()) {
            paramString += "&passphrase=" + urlEncode(passphrase.trim());
        }

        log.fine("ITN raw (encoded): " + paramString);
        return md5(paramString);
    }

    // ── URL encode helper – exactly like PHP's urlencode (spaces become '+') ──

    private String urlEncode(String value) {
        try {
            // Do NOT replace '+' with '%20' – PayFast expects '+'
            return URLEncoder.encode(value, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException e) {
            throw new RuntimeException("Encoding error", e);
        }
    }

    // ── ITN validation (called from controller) ──────────────────────────────

    public boolean validateITN(Map<String, String> params) {
        String receivedSig = params.get("signature");
        if (receivedSig == null) {
            log.warning("ITN missing signature");
            return false;
        }

        String expectedSig = generateITNSignature(params);
        if (!expectedSig.equalsIgnoreCase(receivedSig)) {
            log.warning("ITN signature mismatch. Expected: " + expectedSig + " | Got: " + receivedSig);
            return false;
        }

        if (!"COMPLETE".equalsIgnoreCase(params.get("payment_status"))) {
            log.info("ITN status: " + params.get("payment_status"));
            return false;
        }

        if (!merchantId.equals(params.get("merchant_id"))) {
            log.warning("ITN merchant_id mismatch");
            return false;
        }

        return true;
    }

    public void processSuccessfulPayment(Map<String, String> params) {
    String mPaymentId = params.get("m_payment_id");
    String pfPaymentId = params.get("pf_payment_id");

    paymentRepository.findByMPaymentId(mPaymentId).ifPresent(payment -> {
        payment.setStatus("COMPLETED");
        payment.setPfPaymentId(pfPaymentId);
        payment.setUpdatedAt(LocalDateTime.now());
        paymentRepository.save(payment);
        log.info("Payment COMPLETED — m_payment_id: " + mPaymentId + " | pf_payment_id: " + pfPaymentId);
    });
}

    // ── MD5 ──────────────────────────────────────────────────────────────────

    private String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 not available", e);
        }
    }
}