package com.hbgadget.rfid.service;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;
import java.util.Set;

public class ReaderProfileStore {
    private static final String PROFILE_FILE = "reader_profiles.properties";
    private final Properties profiles = new Properties();

    public void load() {
        profiles.clear();
        try (FileInputStream input = new FileInputStream(PROFILE_FILE)) {
            profiles.load(input);
        } catch (IOException ignored) {
        }
    }

    public void save(String name, String address) throws IOException {
        profiles.setProperty(name, address);
        persist();
    }

    public void delete(String name) throws IOException {
        profiles.remove(name);
        persist();
    }

    public String get(String name) {
        return profiles.getProperty(name);
    }

    public Set<String> names() {
        return profiles.stringPropertyNames();
    }

    private void persist() throws IOException {
        try (FileOutputStream output = new FileOutputStream(PROFILE_FILE)) {
            profiles.store(output, "RFID reader profiles");
        }
    }
}
