package club.netsafe.hybrid.core.manager;

import club.netsafe.hybrid.core.util.MessageUtils;
import net.md_5.bungee.config.Configuration;
import net.md_5.bungee.config.ConfigurationProvider;
import net.md_5.bungee.config.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public final class ConfigManager {

    private final File configFile;
    private final File languageFile;
    private Configuration config;
    private Configuration language;

    public ConfigManager(File dataFolder) {
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
        this.configFile = new File(dataFolder, "config.yml");
        this.languageFile = new File(dataFolder, "language.yml");
    }

    public void load() {
        saveDefaultConfig(configFile, "config.yml");
        saveDefaultConfig(languageFile, "language.yml");

        try {
            this.config = ConfigurationProvider.getProvider(YamlConfiguration.class).load(configFile);
            this.language = ConfigurationProvider.getProvider(YamlConfiguration.class).load(languageFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void reload() {
        try {
            Configuration newConfig = ConfigurationProvider.getProvider(YamlConfiguration.class).load(configFile);
            Configuration newLanguage = ConfigurationProvider.getProvider(YamlConfiguration.class).load(languageFile);
            this.config = newConfig;
            this.language = newLanguage;
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void saveDefaultConfig(File file, String resourceName) {
        if (!file.exists()) {
            try (InputStream in = getClass().getClassLoader().getResourceAsStream(resourceName)) {
                if (in != null) {
                    Files.copy(in, file.toPath());
                } else {
                    file.createNewFile();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public void saveConfig() {
        try {
            ConfigurationProvider.getProvider(YamlConfiguration.class).save(config, configFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public Configuration getConfig() {
        return config;
    }

    public String getMessage(String path) {
        String message = language.getString(path, path);
        return MessageUtils.color(message);
    }

    public List<String> getMessageList(String path) {
        return language.getStringList(path).stream()
                .map(MessageUtils::color)
                .collect(Collectors.toList());
    }
}