package ua.clinic.io;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import ua.clinic.config.AppConfig;
import ua.clinic.model.Appointment;
import ua.clinic.model.AppointmentStatus;
import ua.clinic.model.Doctor;
import ua.clinic.model.MedicalRecord;
import ua.clinic.model.Patient;
import ua.clinic.model.Specialization;
import ua.clinic.repository.MedicalRecordRepository;
import ua.clinic.repository.PatientRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Lab 6 — Serialization, Jakarta Validation, and DataLoader Tests")
class Lab6SerializationAndValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @TempDir
    Path tempDir;

    @BeforeAll
    static void initValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        if (validatorFactory != null) {
            validatorFactory.close();
        }
    }

    @Test
    @DisplayName("1. JSON save followed by load returns an equal list for domain entities")
    void jsonSaveAndLoadRoundTripReturnsEqualList() throws IOException {
        FileStorage<Patient> patientStorage = new FileStorage<>(Patient.class);
        List<Patient> patients = List.of(
                Patient.of("ID-001", "Іван Коваленко", LocalDate.of(1995, 5, 14)),
                Patient.of("ID-002", "Олена Сидоренко", LocalDate.of(1988, 11, 23))
        );
        Path patientsJson = tempDir.resolve("patients.json");

        patientStorage.save(patientsJson, patients);
        List<Patient> loadedPatients = patientStorage.load(patientsJson);
        assertEquals(patients, loadedPatients);

        FileStorage<MedicalRecord> recordStorage = new FileStorage<>(MedicalRecord.class);
        List<MedicalRecord> records = List.of(sampleMedicalRecord("REC-101", Specialization.CARDIOLOGY, 450.50));
        Path recordsJson = tempDir.resolve("records.json");

        recordStorage.save(recordsJson, records);
        List<MedicalRecord> loadedRecords = recordStorage.load(recordsJson);
        assertEquals(records, loadedRecords);
    }

    @Test
    @DisplayName("2. YAML save followed by load returns an equal list for .yaml and .yml extensions")
    void yamlSaveAndLoadRoundTripReturnsEqualList() throws IOException {
        FileStorage<MedicalRecord> recordStorage = new FileStorage<>(MedicalRecord.class);
        List<MedicalRecord> records = List.of(
                sampleMedicalRecord("REC-201", Specialization.CARDIOLOGY, 520.75),
                sampleMedicalRecord("REC-202", Specialization.DENTISTRY, 680.00)
        );
        Path recordsYaml = tempDir.resolve("medical-records.yaml");

        recordStorage.save(recordsYaml, records);
        List<MedicalRecord> loadedYaml = recordStorage.load(recordsYaml);
        assertEquals(records, loadedYaml);

        FileStorage<Patient> patientStorage = new FileStorage<>(Patient.class);
        List<Patient> patients = List.of(
                Patient.of("ID-010", "Петро Мельник", LocalDate.of(2001, 3, 10))
        );
        Path patientsYml = tempDir.resolve("patients.yml");

        patientStorage.save(patientsYml, patients);
        List<Patient> loadedYml = patientStorage.load(patientsYml);
        assertEquals(patients, loadedYml);
    }

    @Test
    @DisplayName("3. Saved JSON and YAML files write LocalDate as ISO string rather than numeric array")
    void savedFileWritesDatesAsIsoStrings() throws IOException {
        FileStorage<Patient> patientStorage = new FileStorage<>(Patient.class);
        Patient patient = Patient.of("ID-005", "Дмитро Кравченко", LocalDate.of(1982, 9, 4));

        Path jsonFile = tempDir.resolve("iso-check.json");
        Path yamlFile = tempDir.resolve("iso-check.yaml");

        patientStorage.save(jsonFile, List.of(patient));
        patientStorage.save(yamlFile, List.of(patient));

        String jsonContent = Files.readString(jsonFile);
        String yamlContent = Files.readString(yamlFile);

        assertTrue(jsonContent.contains("\"1982-09-04\""), "JSON must contain ISO date string");
        assertFalse(jsonContent.contains("[ 1982") || jsonContent.contains("[1982"),
                "JSON must not serialize date as array of numbers");

        assertTrue(yamlContent.contains("1982-09-04"), "YAML must contain ISO date string");
        assertFalse(yamlContent.contains("- 1982"), "YAML must not serialize date as numeric sequence");
    }

    @Test
    @DisplayName("4. Unknown file extension throws IllegalArgumentException on save, load, and format lookup")
    void unknownFileExtensionThrowsException() {
        FileStorage<Patient> storage = new FileStorage<>(Patient.class);
        Path txtFile = tempDir.resolve("patients.txt");
        Path xmlFile = tempDir.resolve("patients.xml");

        assertThrows(IllegalArgumentException.class, () -> DataFormat.fromPath(txtFile));
        assertThrows(IllegalArgumentException.class,
                () -> storage.save(txtFile, List.of(validPatient())));
        assertThrows(IllegalArgumentException.class, () -> storage.load(xmlFile));
    }

    @ParameterizedTest(name = "{0} -> expected violation on field ''{2}''")
    @MethodSource("standardAnnotationInvalidCases")
    @DisplayName("5. Each standard Jakarta Validation annotation catches invalid field values")
    <T> void eachStandardAnnotationReportsExpectedFieldViolation(
            String description, T invalidEntity, String expectedField) {
        Set<ConstraintViolation<T>> violations = validator.validate(invalidEntity);

        assertFalse(violations.isEmpty(), "Expected validation failure for case: " + description);
        assertTrue(
                violations.stream().anyMatch(v -> expectedField.equals(v.getPropertyPath().toString())),
                () -> "Expected violation on field '" + expectedField + "' but got: " + violations
        );
        violations.forEach(v -> assertFalse(v.getMessage().isBlank(), "Violation message must not be blank"));
    }

    static Stream<Arguments> standardAnnotationInvalidCases() {
        Appointment validAppointment = validAppointment(Specialization.CARDIOLOGY);
        return Stream.of(
                Arguments.of("@NotBlank on Patient.fullName",
                        new Patient("ID-001", null, LocalDate.of(1995, 5, 14)),
                        "fullName"),
                Arguments.of("@Pattern on Patient.nationalId",
                        new Patient("WRONG-ID", "Іван Коваленко", LocalDate.of(1995, 5, 14)),
                        "nationalId"),
                Arguments.of("@Size on Patient.fullName",
                        new Patient("ID-001", "Ів", LocalDate.of(1995, 5, 14)),
                        "fullName"),
                Arguments.of("@NotNull on Patient.birthDate",
                        new Patient("ID-001", "Іван Коваленко", null),
                        "birthDate"),
                Arguments.of("@Past on Patient.birthDate",
                        new Patient("ID-001", "Іван Коваленко", LocalDate.of(2099, 12, 31)),
                        "birthDate"),
                Arguments.of("@NotBlank on MedicalRecord.diagnosis",
                        new MedicalRecord("REC-101", validAppointment, null, 450.00),
                        "diagnosis"),
                Arguments.of("@Pattern on MedicalRecord.recordId",
                        new MedicalRecord("BAD-REC", validAppointment, "Профілактичний огляд", 450.00),
                        "recordId"),
                Arguments.of("@NotNull on MedicalRecord.appointment",
                        new MedicalRecord("REC-101", null, "Профілактичний огляд", 450.00),
                        "appointment"),
                Arguments.of("@Size on MedicalRecord.diagnosis",
                        new MedicalRecord("REC-101", validAppointment, "ГР", 450.00),
                        "diagnosis"),
                Arguments.of("@Positive on MedicalRecord.treatmentCost",
                        new MedicalRecord("REC-101", validAppointment, "Профілактичний огляд", -20.00),
                        "treatmentCost"),
                Arguments.of("@DecimalMax on MedicalRecord.treatmentCost",
                        new MedicalRecord("REC-101", validAppointment, "Складне лікування", 150000.00),
                        "treatmentCost")
        );
    }

    @Test
    @DisplayName("6. Custom cross-field annotations accept valid objects and reject invalid combinations")
    void customCrossFieldAnnotationsValidateCorrectly() {
        MedicalRecord validPediatricsRecord = sampleMedicalRecord("REC-301", Specialization.PEDIATRICS, 120.00);
        MedicalRecord invalidDentistryRecord = sampleMedicalRecord("REC-302", Specialization.DENTISTRY, 120.00);

        assertTrue(validator.validate(validPediatricsRecord).isEmpty(),
                "120.00 UAH meets PEDIATRICS minimum tariff (110.00)");

        Set<ConstraintViolation<MedicalRecord>> costViolations = validator.validate(invalidDentistryRecord);
        assertFalse(costViolations.isEmpty(),
                "120.00 UAH is below DENTISTRY minimum tariff (180.00)");
        assertTrue(costViolations.stream()
                .anyMatch(v -> "treatmentCost".equals(v.getPropertyPath().toString())));

        Appointment validTimeAppt = new Appointment(
                validPatient(),
                Doctor.of("DOC-101", "Олена Петрівна", Specialization.CARDIOLOGY),
                LocalDate.of(2026, 11, 2),
                LocalTime.of(9, 0),
                LocalTime.of(9, 30),
                AppointmentStatus.COMPLETED
        );
        Appointment invalidTimeAppt = new Appointment(
                validPatient(),
                Doctor.of("DOC-101", "Олена Петрівна", Specialization.CARDIOLOGY),
                LocalDate.of(2026, 11, 2),
                LocalTime.of(10, 30),
                LocalTime.of(10, 0),
                AppointmentStatus.COMPLETED
        );

        assertTrue(validator.validate(validTimeAppt).isEmpty());
        Set<ConstraintViolation<Appointment>> timeViolations = validator.validate(invalidTimeAppt);
        assertFalse(timeViolations.isEmpty());
        assertTrue(timeViolations.stream()
                .anyMatch(v -> "endTime".equals(v.getPropertyPath().toString())));
    }

    @Test
    @DisplayName("7. DataLoader adds only valid items and collects all violations for invalid items in LoadResult")
    void dataLoaderLoadsOnlyValidItemsAndReportsAllViolations() throws IOException {
        FileStorage<Patient> storage = new FileStorage<>(Patient.class);
        DataLoader dataLoader = new DataLoader(validator);
        PatientRepository repository = new PatientRepository();

        Patient valid1 = Patient.of("ID-001", "Іван Коваленко", LocalDate.of(1995, 5, 14));
        Patient invalidSingle = Patient.of("ID-002", "Ів", LocalDate.of(1990, 6, 10));
        Patient valid2 = Patient.of("ID-003", "Олена Сидоренко", LocalDate.of(1988, 11, 23));
        Patient invalidMultiple = Patient.of("BAD", "А", LocalDate.of(2099, 1, 1));

        Path file = tempDir.resolve("mixed-patients.json");
        storage.save(file, List.of(valid1, invalidSingle, valid2, invalidMultiple));

        LoadResult result = dataLoader.load(file, storage, repository);

        assertEquals(4, result.readCount());
        assertEquals(2, result.addedCount());
        assertEquals(2, result.rejectedCount());
        assertEquals(List.of(valid1, valid2), repository.findAll());

        RejectedItem firstRejected = result.rejected().get(0);
        assertEquals(2, firstRejected.recordNumber());
        assertEquals(RejectionType.VALIDATION_ERROR, firstRejected.type());
        assertEquals(1, firstRejected.violations().size());

        RejectedItem secondRejected = result.rejected().get(1);
        assertEquals(4, secondRejected.recordNumber());
        assertEquals(RejectionType.VALIDATION_ERROR, secondRejected.type());
        assertEquals(3, secondRejected.violations().size(),
                "All 3 field violations on record #4 must be collected");
    }

    @Test
    @DisplayName("8. Duplicate identity is recorded in LoadResult.rejected without throwing an exception")
    void duplicateIdentityIsRejectedWithoutThrowing() throws IOException {
        FileStorage<Patient> storage = new FileStorage<>(Patient.class);
        DataLoader dataLoader = new DataLoader(validator);
        PatientRepository repository = new PatientRepository();

        Patient first = Patient.of("ID-100", "Іван Коваленко", LocalDate.of(1995, 5, 14));
        Patient duplicate = Patient.of("ID-100", "Іван Коваленко Копія", LocalDate.of(1995, 5, 14));
        Patient second = Patient.of("ID-101", "Петро Мельник", LocalDate.of(2001, 3, 10));

        Path file = tempDir.resolve("duplicates.yaml");
        storage.save(file, List.of(first, duplicate, second));

        LoadResult result = assertDoesNotThrow(() -> dataLoader.load(file, storage, repository));

        assertEquals(3, result.readCount());
        assertEquals(2, result.addedCount());
        assertEquals(1, result.rejectedCount());
        assertEquals(2, repository.size());

        RejectedItem rejectedDuplicate = result.rejected().get(0);
        assertEquals(2, rejectedDuplicate.recordNumber());
        assertEquals(RejectionType.DUPLICATE_IDENTITY, rejectedDuplicate.type());
        assertEquals("ID-100", rejectedDuplicate.details());
    }

    @Test
    @DisplayName("9. Syntactically broken file and missing file do not abort DataLoader or subsequent loads")
    void brokenAndMissingFilesDoNotCrashLoading() throws IOException {
        FileStorage<Patient> storage = new FileStorage<>(Patient.class);
        DataLoader dataLoader = new DataLoader(validator);
        PatientRepository repository = new PatientRepository();

        Path brokenJson = tempDir.resolve("broken.json");
        Files.writeString(brokenJson, "[ { \"nationalId\": \"ID-001\", broken_syntax ]");
        Path missingYaml = tempDir.resolve("does-not-exist.yaml");
        Path validJson = tempDir.resolve("valid.json");
        Patient valid = validPatient();
        storage.save(validJson, List.of(valid));

        LoadResult brokenResult = assertDoesNotThrow(() -> dataLoader.load(brokenJson, storage, repository));
        assertEquals(0, brokenResult.readCount());
        assertEquals(0, brokenResult.addedCount());
        assertEquals(1, brokenResult.rejectedCount());
        assertEquals(RejectionType.FILE_READ_ERROR, brokenResult.rejected().get(0).type());

        LoadResult missingResult = assertDoesNotThrow(() -> dataLoader.load(missingYaml, storage, repository));
        assertEquals(0, missingResult.readCount());
        assertEquals(0, missingResult.addedCount());
        assertEquals(1, missingResult.rejectedCount());
        assertEquals(RejectionType.FILE_READ_ERROR, missingResult.rejected().get(0).type());

        LoadResult validResult = dataLoader.load(validJson, storage, repository);
        assertEquals(1, validResult.addedCount());
        assertEquals(1, repository.size());
    }

    @Test
    @DisplayName("10. Missing or blank property key in AppConfig throws exception containing the key name")
    void missingPropertyKeyThrowsExceptionWithKeyName() throws IOException {
        Path expectedPatientsPath = tempDir.resolve("patients.json");
        Path propsFile = tempDir.resolve("custom.properties");
        Files.writeString(propsFile,
                "data.patients.file=" + expectedPatientsPath.toString().replace("\\", "/") + "\nblank.key=   \n");

        AppConfig config = AppConfig.fromFile(propsFile);
        assertEquals(expectedPatientsPath, config.getRequiredPath("data.patients.file"));

        String missingKey = "data.medicalRecords.missingKey";
        IllegalStateException missingEx = assertThrows(
                IllegalStateException.class,
                () -> config.getRequiredPath(missingKey)
        );
        assertTrue(missingEx.getMessage().contains(missingKey),
                "Exception message must include missing key name");

        IllegalStateException blankEx = assertThrows(
                IllegalStateException.class,
                () -> config.getRequiredProperty("blank.key")
        );
        assertTrue(blankEx.getMessage().contains("blank.key"),
                "Exception message must include blank key name");

        AppConfig emptyConfig = new AppConfig(new Properties());
        IllegalStateException emptyEx = assertThrows(
                IllegalStateException.class,
                () -> emptyConfig.getRequiredProperty("expected.custom.key")
        );
        assertTrue(emptyEx.getMessage().contains("expected.custom.key"));
    }

    @Test
    @DisplayName("11. DataLoader loads YAML MedicalRecords and rejects cross-field tariff violations")
    void dataLoaderHandlesYamlMedicalRecordsEndToEnd() throws IOException {
        FileStorage<MedicalRecord> storage = new FileStorage<>(MedicalRecord.class);
        DataLoader dataLoader = new DataLoader(validator);
        MedicalRecordRepository repository = new MedicalRecordRepository();

        MedicalRecord validCardio = sampleMedicalRecord("REC-501", Specialization.CARDIOLOGY, 400.00);
        MedicalRecord underpricedCardio = sampleMedicalRecord("REC-502", Specialization.CARDIOLOGY, 100.00);
        MedicalRecord duplicateCardio = sampleMedicalRecord("REC-501", Specialization.CARDIOLOGY, 500.00);

        Path yamlFile = tempDir.resolve("records-check.yaml");
        storage.save(yamlFile, List.of(validCardio, underpricedCardio, duplicateCardio));

        LoadResult result = dataLoader.load(yamlFile, storage, repository);

        assertEquals(3, result.readCount());
        assertEquals(1, result.addedCount());
        assertEquals(2, result.rejectedCount());
        assertEquals(RejectionType.VALIDATION_ERROR, result.rejected().get(0).type());
        assertEquals(RejectionType.DUPLICATE_IDENTITY, result.rejected().get(1).type());
        assertEquals(List.of(validCardio), repository.findAll());
    }

    private static Patient validPatient() {
        return Patient.of("ID-001", "Іван Коваленко", LocalDate.of(1995, 5, 14));
    }

    private static Appointment validAppointment(Specialization specialization) {
        Doctor doctor = Doctor.of("DOC-101", "Олена Петрівна", specialization);
        return new Appointment(
                validPatient(),
                doctor,
                LocalDate.of(2026, 11, 2),
                LocalTime.of(9, 0),
                LocalTime.of(9, 30),
                AppointmentStatus.COMPLETED
        );
    }

    private static MedicalRecord sampleMedicalRecord(
            String recordId, Specialization specialization, double treatmentCost) {
        return new MedicalRecord(
                recordId,
                validAppointment(specialization),
                "Консультація та обстеження",
                treatmentCost
        );
    }
}
