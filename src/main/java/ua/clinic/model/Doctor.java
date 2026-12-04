package ua.clinic.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import ua.clinic.util.ClinicUtils;

public record Doctor(
        @NotBlank(message = "Номер ліцензії лікаря не може бути порожнім")
        @Pattern(regexp = "^DOC-\\d{1,6}$", message = "Номер ліцензії лікаря має відповідати формату DOC-XXX")
        String licenseNumber,

        @NotBlank(message = "ПІБ лікаря не може бути порожнім")
        @Size(min = 3, max = 100, message = "ПІБ лікаря має містити від 3 до 100 символів")
        String name,

        @NotNull(message = "Спеціалізація лікаря є обов'язковою")
        Specialization specialization
) {

    public Doctor {
        licenseNumber = ClinicUtils.cleanString(licenseNumber);
        name = ClinicUtils.cleanString(name);
    }

    public static Doctor of(String licenseNumber, String name, Specialization specialization) {
        return new Doctor(licenseNumber, name, specialization);
    }
}
