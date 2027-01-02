package bg.tu_varna.sit.ticket_center.unit.component;

import bg.tu_varna.sit.ticket_center.model.dto.request.*;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;
import java.util.TreeSet;

import static bg.tu_varna.sit.ticket_center.support.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Проверки на формулярите")
class FormValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    @DisplayName("Номерираните места искат редове и места, а останалите - общ брой")
    void seatLayout() {
        assertThat(invalidFields(seated("Партер", "10", 40, 40))).isEmpty();
        assertThat(invalidFields(seated("Партер", "10", 41, 0))).containsExactly("rowCount", "seatsPerRow");
        assertThat(invalidFields(standing("Зала", "10", 100_000))).isEmpty();
        assertThat(invalidFields(SeatCategoryForm.builder().name("Зала").price(BigDecimal.ONE).build()))
                .containsExactly("capacity");
    }

    @Test
    @DisplayName("Празно събитие показва всички липсващи полета")
    void emptyEvent() {
        assertThat(invalidFields(new EventForm())).containsExactly("categories", "city", "distributorIds",
                "maxTicketsPerPerson", "startsAt", "title", "type", "venue");
        assertThat(invalidFields(eventForm(1L))).isEmpty();
    }

    @Test
    @DisplayName("Купувачът иска име и валиден имейл")
    void buyer() {
        SaleForm form = sale("не-е-имейл");
        form.setBuyerName(" ");
        form.setBuyerPhone("абв");
        assertThat(invalidFields(form)).containsExactly("buyerEmail", "buyerName", "buyerPhone");
    }

    @Test
    @DisplayName("Хонорарът е между 0 и 100 %, а ЕИК - 9 или 13 цифри")
    void profile() {
        ProfileForm form = new ProfileForm();
        form.setFullName("Мария");
        form.setEmail("m@example.com");
        form.setCompanyName("Фирма");
        form.setCity("Варна");
        form.setHonorariumPercent(new BigDecimal("100.5"));
        form.setEik("12345");
        assertThat(invalidFields(form)).containsExactly("eik", "honorariumPercent");
    }

    private Set<String> invalidFields(Object form) {
        Set<String> fields = new TreeSet<>();
        validator.validate(form).forEach(v -> fields.add(v.getPropertyPath().toString()));
        return fields;
    }
}
