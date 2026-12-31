package bg.tu_varna.sit.ticket_center.activity;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.InteractiveAuthenticationSuccessEvent;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Журнал на събитията в системата: записва през Log4j2 кой какво е направил във файла logs/audit.log. */
@Component
public class AuditListener {

    private static final Logger AUDIT = LogManager.getLogger("AUDIT");
    private static final String SYSTEM = "система";

    /** Записва се чак след успешен край на транзакцията - отменените действия не влизат в журнала. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onActivity(Activity activity) {
        write(currentUsername(), activity.action(), activity.details());
    }

    /** Само входът през формата; при REST API името и паролата идват с всяка заявка. */
    @EventListener
    public void onLogin(InteractiveAuthenticationSuccessEvent event) {
        write(event.getAuthentication().getName(), "ВХОД", "Успешен вход");
    }

    @EventListener
    public void onFailedLogin(AbstractAuthenticationFailureEvent event) {
        // Името идва от формата за вход, затова се маха всичко, което би подправило журнала.
        String name = String.valueOf(event.getAuthentication().getName()).replaceAll("[^\\p{L}\\p{N}._@-]", "_");
        write(name, "НЕУСПЕШЕН ВХОД", event.getException().getClass().getSimpleName());
    }

    private void write(String username, String action, String details) {
        AUDIT.info("{} | {} | {}", username, action, details);
    }

    private String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null ? SYSTEM : authentication.getName();
    }
}
