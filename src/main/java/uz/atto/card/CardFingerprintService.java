package uz.atto.card;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

@Component
public class CardFingerprintService {
    private final byte[] secret;

    public CardFingerprintService(@Value("${app.security.card-fingerprint-secret}") String secret) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        if (this.secret.length < 32) {
            throw new IllegalArgumentException("CARD_FINGERPRINT_SECRET kamida 32 bayt bo‘lishi kerak.");
        }
    }

    public String fingerprint(String normalizedCardNumber) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(normalizedCardNumber.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Karta identifikatorini qayta ishlash amalga oshmadi.", exception);
        }
    }
}