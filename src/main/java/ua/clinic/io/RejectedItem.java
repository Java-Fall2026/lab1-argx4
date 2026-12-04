package ua.clinic.io;

import java.util.List;

/**
 * Describes a rejected record (1-based index in file) or a file-level read failure.
 */
public record RejectedItem(
        int recordNumber,
        RejectionType type,
        List<FieldViolation> violations,
        String details
) {

    public RejectedItem {
        if (recordNumber < 0) {
            throw new IllegalArgumentException("Record number must be non-negative");
        }
        if (type == null) {
            throw new IllegalArgumentException("Rejection type must not be null");
        }
        violations = violations == null ? List.of() : List.copyOf(violations);
        details = details == null ? "" : details;
    }

    public static RejectedItem validationFailure(int recordNumber, List<FieldViolation> violations) {
        return new RejectedItem(recordNumber, RejectionType.VALIDATION_ERROR, violations, "");
    }

    public static RejectedItem duplicateIdentity(int recordNumber, String details) {
        return new RejectedItem(recordNumber, RejectionType.DUPLICATE_IDENTITY, List.of(), details);
    }

    public static RejectedItem fileReadError(String details) {
        return new RejectedItem(0, RejectionType.FILE_READ_ERROR, List.of(), details);
    }
}
