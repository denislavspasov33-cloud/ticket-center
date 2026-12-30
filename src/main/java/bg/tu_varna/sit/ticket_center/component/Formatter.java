package bg.tu_varna.sit.ticket_center.component;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Български формат на дати и числа за шаблоните: ${@fmt.money(x)}. */
@Component("fmt")
public class Formatter {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm");

    public String date(LocalDate date) {
        return date == null ? "" : DATE.format(date);
    }

    public String dateTime(LocalDateTime moment) {
        return moment == null ? "" : DATE_TIME.format(moment);
    }

    public String money(BigDecimal amount) {
        return format("#,##0.00", amount) + " €";
    }

    /** Прогнозна сума - без стотинки, защото е само очакване. */
    public String roughMoney(BigDecimal amount) {
        return format("#,##0", amount) + " €";
    }

    public String count(Number number) {
        return format("#,##0", number);
    }

    public String decimal(Number number) {
        return format("0.0", number);
    }

    public String percent(Number number) {
        return format("0.##", number) + " %";
    }

    /** „1 билет“, „5 билета“. */
    public String tickets(long count) {
        return count(count) + (count == 1 ? " билет" : " билета");
    }

    private String format(String pattern, Number number) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setDecimalSeparator(',');
        symbols.setGroupingSeparator('\u00a0');
        return new DecimalFormat(pattern, symbols).format(number == null ? 0 : number);
    }
}
