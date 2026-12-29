package bg.tu_varna.sit.ticket_center.model.validator;

import bg.tu_varna.sit.ticket_center.model.dto.request.SeatCategoryForm;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class SeatLayoutValidator implements ConstraintValidator<ValidSeatLayout, SeatCategoryForm> {

    static final int MAX_ROWS = 40;
    static final int MAX_SEATS_PER_ROW = 40;
    static final int MAX_CAPACITY = 100_000;

    @Override
    public boolean isValid(SeatCategoryForm form, ConstraintValidatorContext context) {
        context.disableDefaultConstraintViolation();
        if (form.isSeated()) {
            return check(form.getRowCount(), MAX_ROWS, "rowCount", context)
                    & check(form.getSeatsPerRow(), MAX_SEATS_PER_ROW, "seatsPerRow", context);
        }
        return check(form.getCapacity(), MAX_CAPACITY, "capacity", context);
    }

    private boolean check(Integer value, int max, String field, ConstraintValidatorContext context) {
        if (value != null && value >= 1 && value <= max) {
            return true;
        }
        context.buildConstraintViolationWithTemplate("Число от 1 до " + max)
                .addPropertyNode(field)
                .addConstraintViolation();
        return false;
    }
}
