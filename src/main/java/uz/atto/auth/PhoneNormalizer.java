package uz.atto.auth;

import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class PhoneNormalizer {
    private static final Pattern ALLOWED_CHARACTERS = Pattern.compile("^[+0-9()\\s-]+$");

    public String normalize(String phone) {
        if (phone == null) {
            throw new InvalidPhoneException();
        }

        String value = phone.trim();
        if (value.isEmpty() || !ALLOWED_CHARACTERS.matcher(value).matches()
                || value.indexOf('+') > 0 || value.indexOf('+') != value.lastIndexOf('+')) {
            throw new InvalidPhoneException();
        }

        String digits = value.replaceAll("\\D", "");
        if (value.startsWith("+") && !digits.startsWith("998")) {
            throw new InvalidPhoneException();
        }
        if (digits.length() == 12 && digits.startsWith("998")) {
            digits = digits.substring(3);
        } else if (digits.length() == 10 && digits.startsWith("0")) {
            digits = digits.substring(1);
        }

        if (digits.length() != 9) {
            throw new InvalidPhoneException();
        }
        return "+998" + digits;
    }
}