package uz.atto.auth;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PhoneNormalizerTest {
    private final PhoneNormalizer phoneNormalizer = new PhoneNormalizer();

    @Test
    void normalizesLocalAndInternationalUzbekNumbers() {
        assertThat(phoneNormalizer.normalize("90 123-45-67")).isEqualTo("+998901234567");
        assertThat(phoneNormalizer.normalize("0 (90) 123 45 67")).isEqualTo("+998901234567");
        assertThat(phoneNormalizer.normalize("+998 90 123 45 67")).isEqualTo("+998901234567");
        assertThat(phoneNormalizer.normalize("998901234567")).isEqualTo("+998901234567");
    }

    @Test
    void rejectsNumbersOutsideUzbekFormat() {
        assertThatThrownBy(() -> phoneNormalizer.normalize("+1 202 555 0100"))
                .isInstanceOf(InvalidPhoneException.class);
        assertThatThrownBy(() -> phoneNormalizer.normalize("+90 123 45 67"))
                .isInstanceOf(InvalidPhoneException.class);
        assertThatThrownBy(() -> phoneNormalizer.normalize("90abc1234567"))
                .isInstanceOf(InvalidPhoneException.class);
        assertThatThrownBy(() -> phoneNormalizer.normalize("+998901234567+"))
                .isInstanceOf(InvalidPhoneException.class);
    }
}