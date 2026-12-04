package ua.clinic;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.clinic.config.AppConfig;
import ua.clinic.io.DataLoader;
import ua.clinic.io.FileStorage;
import ua.clinic.io.LoadResult;
import ua.clinic.io.RejectedItem;
import ua.clinic.model.Appointment;
import ua.clinic.model.AppointmentStatus;
import ua.clinic.model.Doctor;
import ua.clinic.model.MedicalRecord;
import ua.clinic.model.Patient;
import ua.clinic.model.Specialization;
import ua.clinic.repository.GenericRepository;
import ua.clinic.repository.MedicalRecordRepository;
import ua.clinic.repository.PatientRepository;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        log.info("Lab 6 application started");

        System.out.println("=== 1. Читання конфігурації з app.properties ===");
        AppConfig config = AppConfig.loadDefault();
        Path patientsFile = config.getRequiredPath(AppConfig.PATIENTS_FILE_KEY);
        Path medicalRecordsFile = config.getRequiredPath(AppConfig.MEDICAL_RECORDS_FILE_KEY);
        Path brokenFile = config.getRequiredPath(AppConfig.BROKEN_FILE_KEY);
        Path savedPatientsFile = config.getRequiredPath(AppConfig.PATIENTS_SAVED_FILE_KEY);
        Path savedRecordsFile = config.getRequiredPath(AppConfig.MEDICAL_RECORDS_SAVED_FILE_KEY);

        System.out.println("Файл пацієнтів (JSON): " + patientsFile);
        System.out.println("Файл медичних записів (YAML): " + medicalRecordsFile);
        System.out.println("Пошкоджений файл: " + brokenFile);
        System.out.println("Файл для збереження пацієнтів: " + savedPatientsFile);
        System.out.println("Файл для збереження медичних записів: " + savedRecordsFile);

        PatientRepository patientRepo = new PatientRepository();
        MedicalRecordRepository recordRepo = new MedicalRecordRepository();
        FileStorage<Patient> patientStorage = new FileStorage<>(Patient.class);
        FileStorage<MedicalRecord> recordStorage = new FileStorage<>(MedicalRecord.class);

        try (ValidatorFactory validatorFactory = Validation.buildDefaultValidatorFactory()) {
            DataLoader dataLoader = new DataLoader(validatorFactory.getValidator());

            System.out.println("\n=== 2. Завантаження обох файлів даних із підсумком ===");
            LoadResult patientLoadResult = dataLoader.load(patientsFile, patientStorage, patientRepo);
            printSummary("Пацієнти (JSON)", patientLoadResult);

            LoadResult recordLoadResult = dataLoader.load(medicalRecordsFile, recordStorage, recordRepo);
            printSummary("Медичні записи (YAML)", recordLoadResult);

            System.out.println("\n=== 3. Відкинуті записи (по рядку на кожен) ===");
            System.out.println("Відкинуті записи з файлу пацієнтів:");
            printRejectedItems(patientLoadResult.rejected());

            System.out.println("Відкинуті записи з файлу медичних записів:");
            printRejectedItems(recordLoadResult.rejected());

            System.out.println("\n=== 4. Спроба завантажити пошкоджений файл broken.json ===");
            PatientRepository brokenTargetRepo = new PatientRepository();
            LoadResult brokenResult = dataLoader.load(brokenFile, patientStorage, brokenTargetRepo);
            printSummary("Пошкоджений файл", brokenResult);
            printRejectedItems(brokenResult.rejected());
            System.out.println("Програма продовжує роботу після спроби завантаження пошкодженого файлу.");

            System.out.println("\n=== 5. Зміна вмісту репозиторіїв і збереження в нові файли ===");
            patientRepo.removeByIdentity("ID-003");
            Patient newPatient = Patient.of("ID-099", "Галина Степаненко", LocalDate.of(1997, 8, 19));
            patientRepo.add(newPatient);

            Doctor neuroDoctor = Doctor.of("DOC-102", "Михайло Ковальчук", Specialization.NEUROLOGY);
            Appointment followUp = new Appointment(
                    newPatient,
                    neuroDoctor,
                    LocalDate.of(2026, 11, 25),
                    LocalTime.of(10, 0),
                    LocalTime.of(10, 35),
                    AppointmentStatus.COMPLETED
            );
            recordRepo.add(new MedicalRecord("REC-199", followUp, "Контрольний неврологічний огляд", 640.00));

            List<Patient> updatedPatients = patientRepo.findAll();
            List<MedicalRecord> updatedRecords = recordRepo.findAll();

            saveItems(patientStorage, savedPatientsFile, updatedPatients, "Пацієнти (JSON)");
            saveItems(recordStorage, savedRecordsFile, updatedRecords, "Медичні записи (YAML)");

            System.out.println("\n=== 6. Повторне завантаження збережених файлів ===");
            reloadAndVerify(patientStorage, savedPatientsFile, updatedPatients,
                    dataLoader, new PatientRepository(), "Пацієнти (JSON)");
            reloadAndVerify(recordStorage, savedRecordsFile, updatedRecords,
                    dataLoader, new MedicalRecordRepository(), "Медичні записи (YAML)");
        }

        System.out.println("\nУсі етапи демонстрації ЛР6 успішно виконано.");
        log.info("Lab 6 application finished successfully");
    }

    private static void printSummary(String label, LoadResult result) {
        System.out.printf("%s -> прочитано: %d, додано: %d, відкинуто: %d%n",
                label, result.readCount(), result.addedCount(), result.rejectedCount());
    }

    private static void printRejectedItems(List<RejectedItem> rejectedItems) {
        for (RejectedItem item : rejectedItems) {
            System.out.println("  " + formatRejectedItem(item));
        }
    }

    private static String formatRejectedItem(RejectedItem item) {
        return switch (item.type()) {
            case VALIDATION_ERROR -> {
                String violationsText = item.violations().stream()
                        .map(v -> v.field() + " — " + v.message())
                        .collect(Collectors.joining("; "));
                yield "Запис #" + item.recordNumber() + " [помилка валідації]: " + violationsText;
            }
            case DUPLICATE_IDENTITY -> "Запис #" + item.recordNumber()
                    + " [дублікат ідентичності]: об'єкт з ідентифікатором '" + item.details() + "' уже є в репозиторії";
            case FILE_READ_ERROR -> "Файл не вдалося прочитати: " + item.details();
        };
    }

    private static <T> void saveItems(FileStorage<T> storage, Path targetFile, List<T> items, String label) {
        try {
            storage.save(targetFile, items);
            System.out.printf("Збережено %d елемент(ів) [%s] у файл: %s%n",
                    items.size(), label, targetFile);
        } catch (IOException e) {
            log.error("Failed to save file '{}': {}", targetFile, e.getMessage());
            System.out.println("Помилка під час збереження файлу: " + e.getMessage());
        }
    }

    private static <T> void reloadAndVerify(
            FileStorage<T> storage,
            Path targetFile,
            List<T> expectedItems,
            DataLoader dataLoader,
            GenericRepository<T> reloadedRepository,
            String label) {
        LoadResult reloadResult = dataLoader.load(targetFile, storage, reloadedRepository);
        printSummary("Повторне завантаження — " + label, reloadResult);
        List<T> reloadedItems = reloadedRepository.findAll();
        boolean matches = expectedItems.equals(reloadedItems);
        System.out.println("Вміст [" + label + "] збігається з оригіналом: " + matches);
    }
}
