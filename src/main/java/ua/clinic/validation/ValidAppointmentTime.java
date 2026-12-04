package ua.clinic.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Cross-field constraint verifying that an appointment's end time is strictly after its start time.
 */
@Documented
@Constraint(validatedBy = ValidAppointmentTimeValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidAppointmentTime {

    String message() default "Час завершення прийому має бути пізніше за час початку";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
