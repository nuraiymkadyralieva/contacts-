package com.example.corpcontactharvester.service;

import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

@Service
public class PhoneNormalizerService {

    private static final Logger log = LoggerFactory.getLogger(PhoneNormalizerService.class);

    public Optional<String> normalizeToRussianMobile(String rawPhone) {
        if (rawPhone == null || rawPhone.isBlank()) {
            return Optional.empty();
        }
        String digits = rawPhone.replaceAll("\\D", "");
        if (digits.length() == 11 && digits.startsWith("8") && digits.charAt(1) == '9') {
            String normalized = "+7" + digits.substring(1);
            log.debug("Accepted mobile phone {} -> {}", rawPhone, normalized);
            return Optional.of(normalized);
        }
        if (digits.length() == 11 && digits.startsWith("79")) {
            String normalized = "+" + digits;
            log.debug("Accepted mobile phone {} -> {}", rawPhone, normalized);
            return Optional.of(normalized);
        }
        if (digits.length() == 10 && digits.startsWith("9")) {
            String normalized = "+7" + digits;
            log.debug("Accepted mobile phone {} -> {}", rawPhone, normalized);
            return Optional.of(normalized);
        }
        log.debug("Rejected phone {}, digits={}", rawPhone, digits);
        return Optional.empty();
    }
}
