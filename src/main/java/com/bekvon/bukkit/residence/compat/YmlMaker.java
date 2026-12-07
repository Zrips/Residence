package com.bekvon.bukkit.residence.compat;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

public class YmlMaker {

    private final Plugin plugin;
    private final String fileName;
    public File ConfigFile;
    private FileConfiguration config;

    public YmlMaker(Plugin plugin, String fileName) {
        this.plugin = plugin;
        this.fileName = fileName;
        if (plugin != null && fileName != null) {
            this.ConfigFile = new File(plugin.getDataFolder(), fileName);
        }
    }

    public void saveDefaultConfig() {
        if (ConfigFile == null || plugin == null)
            return;
        if (!ConfigFile.exists()) {
            File parent = ConfigFile.getParentFile();
            if (parent != null)
                parent.mkdirs();
            String resourcePath = fileName.replace('\\', '/');
            try (InputStream in = plugin.getResource(resourcePath)) {
                if (in != null) {
                    Files.copy(in, ConfigFile.toPath());
                } else {
                    ConfigFile.createNewFile();
                }
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    public FileConfiguration getConfig() {
        if (config == null) {
            reloadConfig();
        }
        return config;
    }

    public void reloadConfig() {
        if (ConfigFile == null) {
            config = new YamlConfiguration();
            return;
        }
        config = YamlConfiguration.loadConfiguration(ConfigFile);
        if (plugin != null && fileName != null) {
            String resourcePath = fileName.replace('\\', '/');
            try (InputStream defStream = plugin.getResource(resourcePath)) {
                if (defStream != null) {
                    YamlConfiguration defConfig = YamlConfiguration.loadConfiguration(
                            new InputStreamReader(defStream, StandardCharsets.UTF_8));
                    config.setDefaults(defConfig);
                }
            } catch (IOException ignored) {
            }
        }
    }
}
