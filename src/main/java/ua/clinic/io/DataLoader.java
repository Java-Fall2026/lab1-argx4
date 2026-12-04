package ua.clinic.io;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.clinic.repository.GenericRepository;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Loads entities from files via {@link FileStorage}, validates each item with Jakarta {@link Validator},
 * adds valid unique entities into a {@link GenericRepository}, and collects rejected items.
 */
public class DataLoader {

    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

    private final Validator validator;

    public DataLoader(Validator validator) {
        if (validator == null) {
            throw new IllegalArgumentException("Validator must not be null");
        }
        this.validator = validator;
    }

    public <T> LoadResult load(Path file, FileStorage<T> storage, GenericRepository<T> repository) {
        if (file == null) {
            throw new IllegalArgumentException("File path must not be null");
        }
        if (storage == null) {
            throw new IllegalArgumentException("FileStorage must not be null");
        }
        if (repository == null) {
            throw new IllegalArgumentException("Repository must not be null");
        }

        List<T> items;
        try {
            items = storage.load(file);
        } catch (IOException | IllegalArgumentException e) {
            String errorDetails = sanitizeSingleLine(e.getMessage(), e.getClass().getSimpleName());
            log.error("Failed to read file '{}': {}", file, errorDetails);
            List<RejectedItem> rejected = List.of(RejectedItem.fileReadError(errorDetails));
            log.info("Load summary for '{}': read=0, added=0, rejected={}", file, rejected.size());
            return new LoadResult(0, 0, rejected);
        }

        int addedCount = 0;
        List<RejectedItem> rejected = new ArrayList<>();

        for (int i = 0; i < items.size(); i++) {
            int recordNumber = i + 1;
            T item = items.get(i);

            if (item == null) {
                FieldViolation nullViolation = new FieldViolation("<object>", "Об'єкт запису не може бути null");
                rejected.add(RejectedItem.validationFailure(recordNumber, List.of(nullViolation)));
                log.warn("File '{}', record #{}: rejected null element", file, recordNumber);
                continue;
            }

            Set<ConstraintViolation<T>> constraintViolations = validator.validate(item);
            if (!constraintViolations.isEmpty()) {
                List<FieldViolation> violations = constraintViolations.stream()
                        .map(v -> new FieldViolation(v.getPropertyPath().toString(), v.getMessage()))
                        .sorted(Comparator.comparing(FieldViolation::field).thenComparing(FieldViolation::message))
                        .toList();
                rejected.add(RejectedItem.validationFailure(recordNumber, violations));
                String formattedViolations = violations.stream()
                        .map(v -> v.field() + " -> " + v.message())
                        .collect(Collectors.joining("; "));
                log.warn("File '{}', record #{}: rejected due to {} validation violation(s) [{}]",
                        file, recordNumber, violations.size(), formattedViolations);
                continue;
            }

            String identity;
            try {
                identity = repository.extractIdentity(item);
            } catch (IllegalArgumentException e) {
                FieldViolation idViolation = new FieldViolation("<identity>", e.getMessage());
                rejected.add(RejectedItem.validationFailure(recordNumber, List.of(idViolation)));
                log.warn("File '{}', record #{}: rejected due to invalid identity — {}",
                        file, recordNumber, e.getMessage());
                continue;
            }

            if (repository.containsIdentity(identity)) {
                rejected.add(RejectedItem.duplicateIdentity(recordNumber, identity));
                log.warn("File '{}', record #{}: rejected duplicate identity '{}'",
                        file, recordNumber, identity);
            } else {
                repository.add(item);
                addedCount++;
            }
        }

        log.info("Load summary for '{}': read={}, added={}, rejected={}",
                file, items.size(), addedCount, rejected.size());
        return new LoadResult(items.size(), addedCount, rejected);
    }

    private static String sanitizeSingleLine(String message, String fallback) {
        if (message == null || message.isBlank()) {
            return fallback;
        }
        return message.replaceAll("\\s*\\R\\s*", " ").trim();
    }
}
