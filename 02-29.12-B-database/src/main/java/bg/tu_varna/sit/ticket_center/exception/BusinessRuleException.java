package bg.tu_varna.sit.ticket_center.exception;

/** Нарушено правило на предметната област. Съобщението се показва на потребителя. */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
