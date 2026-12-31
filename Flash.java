package bg.tu_varna.sit.ticket_center.controller.web;

import bg.tu_varna.sit.ticket_center.exception.BusinessRuleException;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Съобщение, което се показва веднъж след пренасочване. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class Flash {

    static void success(RedirectAttributes redirect, String message) {
        redirect.addFlashAttribute("success", message);
    }

    static void error(RedirectAttributes redirect, String message) {
        redirect.addFlashAttribute("error", message);
    }

    /** Изпълнява действие от бутон: при нарушено правило показва причината вместо грешка. */
    static void run(RedirectAttributes redirect, String message, Runnable action) {
        try {
            action.run();
            success(redirect, message);
        } catch (BusinessRuleException e) {
            error(redirect, e.getMessage());
        }
    }
}
