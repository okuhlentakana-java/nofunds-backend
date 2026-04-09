package com.nofunds.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.nofunds.backend.model.PaymentRequest;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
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

    private static final String SANDBOX_HOST = "https://sandbox.payfast.co.za/eng/process";
    private static final String LIVE_HOST    = "https://www.payfast.co.za/eng/process";

    // ── Build payment payload (EXACT order required by PayFast) ─────────────

    public Map<String, Object> buildPaymentPayload(PaymentRequest req) {
        Map<String, String> fields = new LinkedHashMap<>();

        // 1. Merchant details
        fields.put("merchant_id",  merchantId);
        fields.put("merchant_key", merchantKey);
        fields.put("return_url",   returnUrl);
        fields.put("cancel_url",   cancelUrl);
        fields.put("notify_url",   notifyUrl);

        // 2. Buyer details (must appear even if empty, to preserve order)
        fields.put("name_first",   "First Name");
        fields.put("name_last",    "Last Name");
        fields.put("email_address", req.getEmail() != null ? req.getEmail().trim() : "");
        fields.put("cell_number",  req.getPhone() != null ? req.getPhone().trim() : "");

        // 3. Transaction details
        fields.put("m_payment_id", UUID.randomUUID().toString());
        fields.put("amount",       String.format(Locale.US, "%.2f", req.getAmount()));
        fields.put("item_name",    req.getItemName().trim());

        // Generate signature using the exact insertion order
        String signature = generateRedirectSignature(fields);
        fields.put("signature", signature);

        log.info("Redirect signature: " + signature);

        Map<String, Object> response = new HashMap<>();
        response.put("payfast_url", sandbox ? SANDBOX_HOST : LIVE_HOST);
        response.put("fields",      fields);
        response.put("payment_id",  fields.get("m_payment_id"));
        log.info("Final fields map being sent to frontend: " + fields);
        return response;
    }

    // ── Redirect signature (insertion order, URL‑encoded, passphrase appended) ─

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
        log.info("✅ Payment confirmed — Order: " + params.get("m_payment_id")
                + " | PF ID: " + params.get("pf_payment_id")
                + " | Amount: R" + params.get("amount_gross"));
        // TODO: update DB, activate bundle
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