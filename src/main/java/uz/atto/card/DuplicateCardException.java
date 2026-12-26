package uz.atto.card;

public class DuplicateCardException extends RuntimeException {
    public DuplicateCardException() {
        super("Ushbu transport kartasi avval qo‘shilgan.");
    }
}