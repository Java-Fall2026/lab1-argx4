package ua.clinic.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Cross-field constraint verifying that a medical record's treatment cost meets
 * the minimum tariff for the doctor's specialization in the associated appointment.
 */
@Documented
@Constraint(validatedBy = ValidTreatmentCostValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidTreatmentCost {

    String message() default "Вартість лікування нижча за мінімальний тариф обраної спеціалізації лікаря";

    double baseFee() default 100.0;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
