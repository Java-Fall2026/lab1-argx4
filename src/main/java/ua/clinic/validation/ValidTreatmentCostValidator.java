package ua.clinic.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import ua.clinic.model.MedicalRecord;
import ua.clinic.model.Specialization;

/**
 * Validates that {@code treatmentCost} is at least {@code baseFee * specialization.getFeeMultiplier()}.
 */
public class ValidTreatmentCostValidator implements ConstraintValidator<ValidTreatmentCost, MedicalRecord> {

    private double baseFee;

    @Override
    public void initialize(ValidTreatmentCost constraintAnnotation) {
        this.baseFee = constraintAnnotation.baseFee();
    }

    @Override
    public boolean isValid(MedicalRecord record, ConstraintValidatorContext context) {
        if (record == null
                || record.appointment() == null
                || record.appointment().getDoctor() == null
                || record.appointment().getDoctor().specialization() == null
                || Double.compare(record.treatmentCost(), 0.0) <= 0) {
            return true;
        }
        Specialization specialization = record.appointment().getDoctor().specialization();
        double minimumCost = baseFee * specialization.getFeeMultiplier();
        if (Double.compare(record.treatmentCost(), minimumCost) < 0) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("treatmentCost")
                    .addConstraintViolation();
            return false;
        }
        return true;
    }
}
