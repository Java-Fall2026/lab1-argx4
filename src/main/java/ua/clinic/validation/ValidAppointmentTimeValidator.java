package ua.clinic.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import ua.clinic.model.Appointment;

/**
 * Validates that {@code endTime} is strictly after {@code startTime} in an {@link Appointment}.
 */
public class ValidAppointmentTimeValidator implements ConstraintValidator<ValidAppointmentTime, Appointment> {

    @Override
    public boolean isValid(Appointment appointment, ConstraintValidatorContext context) {
        if (appointment == null || appointment.getStartTime() == null || appointment.getEndTime() == null) {
            return true;
        }
        if (!appointment.getEndTime().isAfter(appointment.getStartTime())) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("endTime")
                    .addConstraintViolation();
            return false;
        }
        return true;
    }
}
