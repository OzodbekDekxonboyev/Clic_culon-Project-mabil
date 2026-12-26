package uz.atto.auth;

public class InvalidPasswordException extends RuntimeException {
    public InvalidPasswordException() {
        super("Parol belgilangan xavfsiz uzunlik talabiga mos emas.");
    }
}