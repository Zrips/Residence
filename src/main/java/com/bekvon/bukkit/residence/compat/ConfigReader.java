package com.bekvon.bukkit.residence.compat;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

public class ConfigReader {

    private final Plugin plugin;
    private File file;
    private YamlConfiguration config;
    private String pathPrefix = "";
    private boolean recordContents = false;

    public ConfigReader(Plugin plugin, String fileName) throws Exception {
        this.plugin = plugin;
        File dataFolder = plugin != null ? plugin.getDataFolder() : new File(".");
        this.file = new File(dataFolder, fileName);
        loadStrict();
    }

    public ConfigReader(File file) throws Exception {
        this.plugin = null;
        this.file = file;
        loadStrict();
    }

    private void loadStrict() throws Exception {
        if (file == null) {
            this.config = new YamlConfiguration();
            return;
        }
        if (!file.exists()) {
            File parent = file.getParentFile();
            if (parent != null)
                parent.mkdirs();
            file.createNewFile();
            this.config = new YamlConfiguration();
            return;
        }
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.load(file);
        this.config = cfg;
    }

    public void load() {
        try {
            loadStrict();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load config file: " + (file != null ? file.getPath() : "<null>"), e);
        }
    }

    public void save() {
        if (file == null || config == null)
            return;
        try {
            File parent = file.getParentFile();
            if (parent != null)
                parent.mkdirs();
            config.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public YamlConfiguration getC() {
        return config;
    }

    public void copyDefaults(boolean copy) {
        if (config != null) {
            config.options().copyDefaults(copy);
        }
    }

    public void header(List<String> lines) {
        if (config != null && lines != null) {
            config.options().setHeader(lines);
        }
    }

    public void addComment(String path, String... comments) {
        if (config == null || path == null || comments == null || comments.length == 0)
            return;
        try {
            config.setComments(fullPath(path), Arrays.asList(comments));
        } catch (Throwable ignored) {
        }
    }

    public void resetP() {
        this.pathPrefix = "";
    }

    public void setFullPath(String path) {
        this.pathPrefix = path == null ? "" : path;
    }

    public String getPath() {
        return pathPrefix;
    }

    public void setRecordContents(boolean recordContents) {
        this.recordContents = recordContents;
    }

    public boolean isRecordContents() {
        return recordContents;
    }

    private String fullPath(String path) {
        if (pathPrefix == null || pathPrefix.isEmpty())
            return path;
        if (path == null || path.isEmpty())
            return pathPrefix;
        if (pathPrefix.endsWith(".") || path.startsWith("."))
            return pathPrefix + path;
        return pathPrefix + "." + path;
    }

    public void set(String path, Object value) {
        if (config != null) {
            config.set(fullPath(path), value);
        }
    }

    public void setP(String path, Object value) {
        set(path, value);
    }

    public boolean get(String path, boolean def) {
        String p = fullPath(path);
        if (!config.contains(p)) {
            config.set(p, def);
            return def;
        }
        return config.getBoolean(p, def);
    }

    public Boolean get(String path, Boolean def) {
        return get(path, def != null && def.booleanValue());
    }

    public int get(String path, int def) {
        String p = fullPath(path);
        if (!config.contains(p)) {
            config.set(p, def);
            return def;
        }
        return config.getInt(p, def);
    }

    public long get(String path, long def) {
        String p = fullPath(path);
        if (!config.contains(p)) {
            config.set(p, def);
            return def;
        }
        return config.getLong(p, def);
    }

    public double get(String path, double def) {
        String p = fullPath(path);
        if (!config.contains(p)) {
            config.set(p, def);
            return def;
        }
        return config.getDouble(p, def);
    }

    public String get(String path, String def) {
        String p = fullPath(path);
        if (!config.contains(p)) {
            config.set(p, def);
            return def;
        }
        return config.getString(p, def);
    }

    public String getString(String path, String def) {
        return get(path, def);
    }

    @SuppressWarnings("unchecked")
    public List<String> get(String path, List<String> def) {
        String p = fullPath(path);
        if (!config.contains(p)) {
            config.set(p, def);
            return def == null ? new ArrayList<>() : new ArrayList<>(def);
        }
        List<String> list = config.getStringList(p);
        return list != null ? list : new ArrayList<>();
    }

    public List<Integer> getIntList(String path, List<Integer> def) {
        String p = fullPath(path);
        if (!config.contains(p)) {
            config.set(p, def);
            return def == null ? new ArrayList<>() : new ArrayList<>(def);
        }
        return config.getIntegerList(p);
    }
}
