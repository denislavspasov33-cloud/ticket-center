package bg.tu_varna.sit.ticket_center.model.validator;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Номерираните места искат редове и места на ред, останалите - общ брой. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = SeatLayoutValidator.class)
public @interface ValidSeatLayout {

    String message() default "Невалидно разпределение на местата";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
