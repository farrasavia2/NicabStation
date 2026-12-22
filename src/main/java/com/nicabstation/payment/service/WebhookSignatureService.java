package com.nicabstation.payment.service;

import com.nicabstation.common.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
@Profile("local")
public class WebhookSignatureService {

    private final SecretKeySpec secretKey;

    public WebhookSignatureService(
            @Value("${nicab.payment.mock.webhook-secret}")
            String secret
    ) {
        byte[] key = Base64.getDecoder().decode(secret);

        if (key.length != 32) {
            throw new IllegalArgumentException(
                    "Webhook secret must be 256-bit"
            );
        }

        this.secretKey = new SecretKeySpec(
                key,
                "HmacSHA256"
        );
    }

    public String verify(
            String timestamp,
            String signature,
            byte[] rawBody
    ) {
        long requestTime;

        try {
            requestTime = Long.parseLong(timestamp);
        } catch (NumberFormatException e) {
            throw invalidSignature();
        }

        long now = Instant.now().getEpochSecond();

        if (requestTime < now - 300 ||
                requestTime > now + 300) {
            throw invalidSignature();
        }

        if (!signature.matches("[0-9a-fA-F]{64}")) {
            throw invalidSignature();
        }

        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(secretKey);

            mac.update(
                    (timestamp + ".")
                            .getBytes(StandardCharsets.UTF_8)
            );

            byte[] expected = mac.doFinal(rawBody);

            byte[] received = HexFormat.of()
                    .parseHex(signature);

            if (!MessageDigest.isEqual(expected, received)) {
                throw invalidSignature();
            }

            byte[] payloadHash = MessageDigest
                    .getInstance("SHA-256")
                    .digest(rawBody);

            return HexFormat.of().formatHex(payloadHash);

        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(
                    "Webhook verification failed", e
            );
        }
    }

    private BusinessException invalidSignature() {

        return new BusinessException(
                "INVALID_WEBHOOK_SIGNATURE",
                "Invalid webhook signature or timestamp",
                HttpStatus.UNAUTHORIZED
        );
    }
}
