package ua.clinic.io;

/**
 * Categorizes why a record or file was rejected during loading.
 */
public enum RejectionType {
    VALIDATION_ERROR,
    DUPLICATE_IDENTITY,
    FILE_READ_ERROR
}
