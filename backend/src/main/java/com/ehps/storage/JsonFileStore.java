package com.ehps.storage;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * JsonFileStore - Generic utility for reading/writing JSON flat files.
 *
 * This class acts as our "Storage" layer, replacing a traditional database.
 * It is thread-safe via ReentrantReadWriteLock to avoid corruption during
 * concurrent scheduler operations.
 */
@Component
public class JsonFileStore {

    private final ObjectMapper objectMapper;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    // Base directory where JSON data files live.
    // Defaults to ./data relative to the working directory so it's easy
    // to inspect/edit while running in VS Code.
    private final String dataDir = "data";

    public JsonFileStore() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
        ensureDataDirExists();
    }

    private void ensureDataDirExists() {
        try {
            Path path = Paths.get(dataDir);
            if (!Files.exists(path)) {
                Files.createDirectories(path);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to create data directory: " + e.getMessage(), e);
        }
    }

    private File fileFor(String fileName) {
        return new File(dataDir, fileName);
    }

    /**
     * Reads a JSON file as a list of objects of type T.
     * If the file doesn't exist, returns an empty list (does NOT create the file).
     */
    public <T> List<T> readList(String fileName, Class<T> clazz) {
        lock.readLock().lock();
        try {
            File file = fileFor(fileName);
            if (!file.exists() || file.length() == 0) {
                return new ArrayList<>();
            }
            TypeReference<List<T>> typeRef = new TypeReference<List<T>>() {};
            List<?> raw = objectMapper.readValue(file, typeRef);
            List<T> result = new ArrayList<>();
            for (Object o : raw) {
                result.add(objectMapper.convertValue(o, clazz));
            }
            return result;
        } catch (IOException e) {
            throw new RuntimeException("Failed to read " + fileName + ": " + e.getMessage(), e);
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Writes a list of objects to a JSON file (overwrites existing content).
     */
    public <T> void writeList(String fileName, List<T> data) {
        lock.writeLock().lock();
        try {
            File file = fileFor(fileName);
            objectMapper.writeValue(file, data);
        } catch (IOException e) {
            throw new RuntimeException("Failed to write " + fileName + ": " + e.getMessage(), e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Reads a single JSON object (e.g. metrics.json, settings.json).
     * If the file doesn't exist, returns null.
     */
    public <T> T readObject(String fileName, Class<T> clazz) {
        lock.readLock().lock();
        try {
            File file = fileFor(fileName);
            if (!file.exists() || file.length() == 0) {
                return null;
            }
            return objectMapper.readValue(file, clazz);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read " + fileName + ": " + e.getMessage(), e);
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Writes a single JSON object (overwrites existing content).
     */
    public <T> void writeObject(String fileName, T data) {
        lock.writeLock().lock();
        try {
            File file = fileFor(fileName);
            objectMapper.writeValue(file, data);
        } catch (IOException e) {
            throw new RuntimeException("Failed to write " + fileName + ": " + e.getMessage(), e);
        } finally {
            lock.writeLock().unlock();
        }
    }
}
