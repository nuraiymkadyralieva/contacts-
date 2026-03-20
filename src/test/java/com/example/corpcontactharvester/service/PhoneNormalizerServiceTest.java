package com.example.corpcontactharvester.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PhoneNormalizerServiceTest {

    private final PhoneNormalizerService service = new PhoneNormalizerService();

    @Test
    void normalizesRussianMobileFromEight() {
        assertThat(service.normalizeToRussianMobile("8 (916) 123-45-67"))
                .contains("+79161234567");
    }

    @Test
    void rejectsCityPhone() {
        assertThat(service.normalizeToRussianMobile("+7 (495) 123-45-67"))
                .isEmpty();
    }
}
