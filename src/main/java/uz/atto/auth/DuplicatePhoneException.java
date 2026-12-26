package uz.atto.auth;

public class DuplicatePhoneException extends RuntimeException {
    public DuplicatePhoneException() {
        super("Bu telefon raqami bilan hisob mavjud.");
    }
}