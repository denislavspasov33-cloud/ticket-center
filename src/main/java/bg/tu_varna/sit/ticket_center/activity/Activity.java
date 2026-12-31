package bg.tu_varna.sit.ticket_center.activity;

import bg.tu_varna.sit.ticket_center.model.entity.*;
import bg.tu_varna.sit.ticket_center.model.enums.EventStatus;

/**
 * Нещо, което се е случило в системата. Услугите само обявяват дейността, а
 * слушателите решават какво следва: известия, запис в журнала (шаблон Observer).
 */
public sealed interface Activity {

    /** Кратко име на действието за журнала. */
    String action();

    String details();

    record UserCreated(User user) implements Activity {
        public String action() {
            return "СЪЗДАДЕН ПРОФИЛ";
        }

        public String details() {
            return describe(user);
        }
    }

    record UserUpdated(User user) implements Activity {
        public String action() {
            return "ПРОМЕНЕН ПРОФИЛ";
        }

        public String details() {
            return describe(user);
        }
    }

    record UserStatusChanged(User user) implements Activity {
        public String action() {
            return user.isEnabled() ? "АКТИВИРАН ПРОФИЛ" : "ДЕАКТИВИРАН ПРОФИЛ";
        }

        public String details() {
            return describe(user);
        }
    }

    record PasswordChanged(User user) implements Activity {
        public String action() {
            return "СМЕНЕНА ПАРОЛА";
        }

        public String details() {
            return describe(user);
        }
    }

    record EventCreated(Event event) implements Activity {
        public String action() {
            return "СЪЗДАДЕНО СЪБИТИЕ";
        }

        public String details() {
            return describe(event);
        }
    }

    /** notable е true, когато промяната засяга и продажбите: заглавие, дата или място. */
    record EventUpdated(Event event, boolean notable) implements Activity {
        public String action() {
            return "РЕДАКТИРАНО СЪБИТИЕ";
        }

        public String details() {
            return describe(event);
        }
    }

    /** Събитието е приключило или е отменено. */
    record EventClosed(Event event) implements Activity {
        public String action() {
            return event.getStatus() == EventStatus.CANCELLED ? "ОТМЕНЕНО СЪБИТИЕ" : "ПРИКЛЮЧИЛО СЪБИТИЕ";
        }

        public String details() {
            return describe(event);
        }
    }

    record RequestSent(DistributionRequest request) implements Activity {
        public String action() {
            return "ИЗПРАТЕНА ЗАЯВКА";
        }

        public String details() {
            return describe(request);
        }
    }

    record RequestAnswered(DistributionRequest request) implements Activity {
        public String action() {
            return "ОТГОВОР НА ЗАЯВКА";
        }

        public String details() {
            return describe(request) + ": " + request.getStatus().getLabel().toLowerCase();
        }
    }

    record RequestWithdrawn(DistributionRequest request) implements Activity {
        public String action() {
            return "ОТТЕГЛЕНА ЗАЯВКА";
        }

        public String details() {
            return describe(request);
        }
    }

    record TicketsSold(Sale sale) implements Activity {
        public String action() {
            return "ПРОДАЖБА";
        }

        public String details() {
            return "№ %d, %d бр. за %s, %s €".formatted(sale.getId(), sale.getTickets().size(),
                    describe(sale.getEvent()), sale.getTotalAmount().toPlainString().replace('.', ','));
        }
    }

    record DistributorRated(Rating rating) implements Activity {
        public String action() {
            return "ОЦЕНКА";
        }

        public String details() {
            return "%d/5 за %s по %s".formatted(rating.getScore(), rating.getDistributor().getCompanyName(),
                    describe(rating.getEvent()));
        }
    }

    private static String describe(User user) {
        return "%s %s (%s)".formatted(user.getRole().getLabel(), user.getUsername(), user.getFullName());
    }

    private static String describe(Event event) {
        return "събитие № %d „%s“".formatted(event.getId(), event.getTitle());
    }

    private static String describe(DistributionRequest request) {
        return "%s за %s".formatted(request.getDistributor().getCompanyName(), describe(request.getEvent()));
    }
}
