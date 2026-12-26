package uz.atto.auth;

public class PasswordMismatchException extends RuntimeException {
    public PasswordMismatchException() {
        super("Parol va tasdiqlash maydonlari mos emas.");
    }
}