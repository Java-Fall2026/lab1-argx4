package ua.clinic.io;

/**
 * Represents a single Jakarta Validation constraint violation on an entity field.
 */
public record FieldViolation(String field, String message) {

    public FieldViolation {
        if (field == null || field.isBlank()) {
            field = "<object>";
        }
        if (message == null) {
            message = "";
        }
    }
}
