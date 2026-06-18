package com.ehps.repository;

import com.ehps.model.Metrics;
import com.ehps.storage.JsonFileStore;
import org.springframework.stereotype.Repository;

/**
 * MetricsRepository - Handles persistence of Metrics to metrics.json
 */
@Repository
public class MetricsRepository {

    private static final String FILE_NAME = "metrics.json";
    private final JsonFileStore store;

    public MetricsRepository(JsonFileStore store) {
        this.store = store;
        if (store.readObject(FILE_NAME, Metrics.class) == null) {
            store.writeObject(FILE_NAME, new Metrics());
        }
    }

    public Metrics get() {
        Metrics m = store.readObject(FILE_NAME, Metrics.class);
        return m != null ? m : new Metrics();
    }

    public void save(Metrics metrics) {
        store.writeObject(FILE_NAME, metrics);
    }
}
