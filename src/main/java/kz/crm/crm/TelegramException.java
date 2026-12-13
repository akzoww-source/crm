package kz.crm.crm;

public class TelegramException extends RuntimeException {

    private final int status;

    public TelegramException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}