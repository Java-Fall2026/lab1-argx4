package ua.clinic.io;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.type.CollectionType;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.fasterxml.jackson.dataformat.yaml.YAMLGenerator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Generic file storage supporting JSON and YAML serialization for a domain entity type.
 *
 * @param <T> target entity type
 */
public class FileStorage<T> {

    private static final Logger log = LoggerFactory.getLogger(FileStorage.class);

    private final Class<T> type;
    private final ObjectMapper jsonMapper;
    private final ObjectMapper yamlMapper;

    public FileStorage(Class<T> type) {
        if (type == null) {
            throw new IllegalArgumentException("Entity type must not be null");
        }
        this.type = type;
        this.jsonMapper = configureMapper(new ObjectMapper());
        YAMLFactory yamlFactory = YAMLFactory.builder()
                .disable(YAMLGenerator.Feature.WRITE_DOC_START_MARKER)
                .build();
        this.yamlMapper = configureMapper(new ObjectMapper(yamlFactory));
    }

    public List<T> load(Path file) throws IOException {
        DataFormat format = DataFormat.fromPath(file);
        ObjectMapper mapper = mapperFor(format);
        CollectionType listType = mapper.getTypeFactory().constructCollectionType(List.class, type);

        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            List<T> loaded = mapper.readValue(reader, listType);
            List<T> result = loaded == null
                    ? List.of()
                    : Collections.unmodifiableList(new ArrayList<>(loaded));
            log.info("Read {} {} item(s) from '{}' ({})", result.size(), type.getSimpleName(), file, format);
            return result;
        }
    }

    public void save(Path file, List<T> items) throws IOException {
        DataFormat format = DataFormat.fromPath(file);
        if (items == null) {
            throw new IllegalArgumentException("Items list must not be null");
        }
        ObjectMapper mapper = mapperFor(format);

        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            mapper.writeValue(writer, items);
            log.info("Saved {} {} item(s) to '{}' ({})", items.size(), type.getSimpleName(), file, format);
        }
    }

    public Class<T> getType() {
        return type;
    }

    private ObjectMapper mapperFor(DataFormat format) {
        return switch (format) {
            case JSON -> jsonMapper;
            case YAML -> yamlMapper;
        };
    }

    private static ObjectMapper configureMapper(ObjectMapper mapper) {
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
        return mapper;
    }
}
