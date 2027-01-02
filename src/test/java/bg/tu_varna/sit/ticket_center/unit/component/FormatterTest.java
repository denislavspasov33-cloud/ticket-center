package bg.tu_varna.sit.ticket_center.unit.component;

import bg.tu_varna.sit.ticket_center.component.Formatter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Форматиране")
class FormatterTest {

    @Test
    @DisplayName("Числата и парите са в български формат")
    void formatsNumbers() {
        Formatter fmt = new Formatter();
        assertThat(fmt.money(new BigDecimal("12345.5"))).isEqualTo("12\u00a0345,50 €");
        assertThat(fmt.percent(new BigDecimal("7.50"))).isEqualTo("7,5 %");
        assertThat(fmt.tickets(1)).isEqualTo("1 билет");
        assertThat(fmt.tickets(21)).isEqualTo("21 билета");
        assertThat(fmt.date(null)).isEmpty();
    }
}
