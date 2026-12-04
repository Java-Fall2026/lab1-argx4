package ua.clinic.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import ua.clinic.util.ClinicUtils;
import ua.clinic.validation.ValidTreatmentCost;

import java.util.Comparator;
import java.util.Objects;

@ValidTreatmentCost
public record MedicalRecord(
        @NotBlank(message = "Ідентифікатор медичного запису не може бути порожнім")
        @Pattern(regexp = "^REC-\\d{1,6}$", message = "Ідентифікатор медичного запису має відповідати формату REC-XXX")
        String recordId,

        @NotNull(message = "Запис на прийом у медичній картці є обов'язковим")
        @Valid
        Appointment appointment,

        @NotBlank(message = "Діагноз не може бути порожнім")
        @Size(min = 3, max = 200, message = "Діагноз має містити від 3 до 200 символів")
        String diagnosis,

        @Positive(message = "Вартість лікування має бути додатною")
        @DecimalMax(value = "100000.00", message = "Вартість лікування не може перевищувати 100000 грн")
        double treatmentCost
) implements Comparable<MedicalRecord> {

    private static final Comparator<MedicalRecord> NATURAL_ORDER = Comparator
            .comparingDouble(MedicalRecord::treatmentCost)
            .thenComparing(MedicalRecord::recordId)
            .thenComparing(MedicalRecord::diagnosis)
            .thenComparing(r -> r.appointment().getDoctor().licenseNumber())
            .thenComparing(r -> r.appointment().getDoctor().name())
            .thenComparing(r -> r.appointment().getDoctor().specialization())
            .thenComparing(r -> r.appointment().getAppointmentDate())
            .thenComparing(r -> r.appointment().getStartTime());

    public MedicalRecord {
        recordId = ClinicUtils.cleanString(recordId);
        diagnosis = ClinicUtils.cleanString(diagnosis);
    }

    @Override
    public int compareTo(MedicalRecord other) {
        Objects.requireNonNull(other, "other medical record must not be null");
        return NATURAL_ORDER.compare(this, other);
    }
}
