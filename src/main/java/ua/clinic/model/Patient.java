package ua.clinic.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import ua.clinic.util.ClinicUtils;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.Objects;

public record Patient(
        @NotBlank(message = "Ідентифікатор пацієнта не може бути порожнім")
        @Pattern(regexp = "^ID-\\d{1,6}$", message = "Ідентифікатор пацієнта має відповідати формату ID-XXX")
        String nationalId,

        @NotBlank(message = "ПІБ пацієнта не може бути порожнім")
        @Size(min = 3, max = 100, message = "ПІБ пацієнта має містити від 3 до 100 символів")
        String fullName,

        @NotNull(message = "Дата народження пацієнта є обов'язковою")
        @Past(message = "Дата народження пацієнта має бути в минулому")
        LocalDate birthDate
) implements Comparable<Patient> {

    private static final Comparator<Patient> NATURAL_ORDER = Comparator
            .comparing(Patient::fullName)
            .thenComparing(Patient::birthDate)
            .thenComparing(Patient::nationalId);

    public Patient {
        nationalId = ClinicUtils.cleanString(nationalId);
        fullName = ClinicUtils.cleanString(fullName);
    }

    public static Patient of(String nationalId, String fullName, LocalDate birthDate) {
        return new Patient(nationalId, fullName, birthDate);
    }

    @Override
    public int compareTo(Patient other) {
        Objects.requireNonNull(other, "other patient must not be null");
        return NATURAL_ORDER.compare(this, other);
    }
}
