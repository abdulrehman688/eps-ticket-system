package com.ehps.repository;

import com.ehps.model.Settings;
import com.ehps.storage.JsonFileStore;
import org.springframework.stereotype.Repository;

/**
 * SettingsRepository - Handles persistence of algorithm Settings to settings.json
 */
@Repository
public class SettingsRepository {

    private static final String FILE_NAME = "settings.json";
    private final JsonFileStore store;

    public SettingsRepository(JsonFileStore store) {
        this.store = store;
        if (store.readObject(FILE_NAME, Settings.class) == null) {
            store.writeObject(FILE_NAME, new Settings());
        }
    }

    public Settings get() {
        Settings s = store.readObject(FILE_NAME, Settings.class);
        return s != null ? s : new Settings();
    }

    public void save(Settings settings) {
        store.writeObject(FILE_NAME, settings);
    }
}
