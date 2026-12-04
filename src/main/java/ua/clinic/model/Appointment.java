package ua.clinic.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import ua.clinic.util.ClinicUtils;
import ua.clinic.validation.ValidAppointmentTime;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

@ValidAppointmentTime
public class Appointment {

    @NotNull(message = "Пацієнт у записі на прийом є обов'язковим")
    @Valid
    private final Patient patient;

    @NotNull(message = "Лікар у записі на прийом є обов'язковим")
    @Valid
    private final Doctor doctor;

    @NotNull(message = "Дата прийому є обов'язковою")
    private final LocalDate appointmentDate;

    @NotNull(message = "Час початку прийому є обов'язковим")
    private final LocalTime startTime;

    @NotNull(message = "Час завершення прийому є обов'язковим")
    private final LocalTime endTime;

    @NotNull(message = "Статус прийому є обов'язковим")
    private AppointmentStatus status;

    @JsonCreator
    public Appointment(
            @JsonProperty("patient") Patient patient,
            @JsonProperty("doctor") Doctor doctor,
            @JsonProperty("appointmentDate") LocalDate appointmentDate,
            @JsonProperty("startTime") LocalTime startTime,
            @JsonProperty("endTime") LocalTime endTime,
            @JsonProperty("status") AppointmentStatus status) {
        this.patient = patient;
        this.doctor = doctor;
        this.appointmentDate = appointmentDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
    }

    public final void setStatus(AppointmentStatus status) {
        ClinicUtils.validateNotNull(status, "status");
        this.status = status;
    }

    public Patient getPatient() {
        return patient;
    }

    public Doctor getDoctor() {
        return doctor;
    }

    public LocalDate getAppointmentDate() {
        return appointmentDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        Appointment that = (Appointment) o;
        return Objects.equals(doctor, that.doctor) &&
                Objects.equals(appointmentDate, that.appointmentDate) &&
                Objects.equals(startTime, that.startTime);
    }

    @Override
    public int hashCode() {
        return Objects.hash(doctor, appointmentDate, startTime);
    }

    @Override
    public String toString() {
        return "Appointment{" +
                "patient=" + patient +
                ", doctor=" + doctor +
                ", appointmentDate=" + appointmentDate +
                ", startTime=" + startTime +
                ", endTime=" + endTime +
                ", status=" + status +
                '}';
    }
}
