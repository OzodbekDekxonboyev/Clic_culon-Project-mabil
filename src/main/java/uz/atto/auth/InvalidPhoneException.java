package uz.atto.auth;

public class InvalidPhoneException extends RuntimeException {
    public InvalidPhoneException() {
        super("Telefon raqami O‘zbekiston formati uchun yaroqsiz.");
    }
}