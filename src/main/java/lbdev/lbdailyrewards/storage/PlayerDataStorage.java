package lbdev.lbdailyrewards.storage;

import lbdev.lbdailyrewards.LbDailyRewards;
import lbdev.lbdailyrewards.player.PlayerRewardData;
import lbdev.lbdailyrewards.reward.RewardType;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public class PlayerDataStorage {

    private final LbDailyRewards plugin;
    private final File dataFile;
    private final File tempFile;
    private final File backupFile;
    private YamlConfiguration yaml;

    public PlayerDataStorage(LbDailyRewards plugin) {
        this.plugin = plugin;
        File folder = plugin.getDataFolder();
        this.dataFile   = new File(folder, "players.yml");
        this.tempFile   = new File(folder, "players.tmp");
        this.backupFile = new File(folder, "players.bak");
    }

    public void load() {
        plugin.getDataFolder().mkdirs();

        if (!dataFile.exists()) {
            if (backupFile.exists()) {
                plugin.getLogger().warning("players.yml bulunamadi, yedekten geri yukleniyor.");
                try {
                    Files.copy(backupFile.toPath(), dataFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException e) {
                    plugin.getLogger().log(Level.SEVERE, "Yedek geri yuklenemedi!", e);
                }
            } else {
                try {
                    dataFile.createNewFile();
                } catch (IOException e) {
                    plugin.getLogger().log(Level.SEVERE, "players.yml olusturulamadi!", e);
                }
            }
        }

        yaml = YamlConfiguration.loadConfiguration(dataFile);
    }

    public PlayerRewardData loadPlayer(UUID uuid) {
        if (yaml == null) return null;

        String path = "players." + uuid;
        if (!yaml.contains(path)) return null;

        ConfigurationSection sec = yaml.getConfigurationSection(path);
        if (sec == null) return null;

        PlayerRewardData data = new PlayerRewardData(uuid);
        try {
            data.setRewardType(RewardType.fromString(sec.getString("reward-type", "normal")));

            int currentDay = sec.getInt("current-day", 1);
            data.setCurrentDay(currentDay < 1 ? 1 : currentDay);

            int streak = sec.getInt("streak", 0);
            data.setStreak(streak < 0 ? 0 : streak);

            data.setLastClaimTime(sec.getLong("last-claim", 0L));

            data.setClaimedDay(sec.getInt("claimed-day", 0));

            ConfigurationSection warnings = sec.getConfigurationSection("warning-sent");
            if (warnings != null) {
                for (String key : warnings.getKeys(false)) {
                    try {
                        data.setWarningSent(Integer.parseInt(key), warnings.getBoolean(key, false));
                    } catch (NumberFormatException ignored) {}
                }
            }
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "Oyuncu verisi bozuk, sifirlaniyor: " + uuid, e);
            return new PlayerRewardData(uuid);
        }

        return data;
    }

    public void savePlayer(UUID uuid, PlayerRewardData data) {
        if (yaml == null) return;
        writeToYaml(uuid, data);
        flushToDisk();
    }

    public void saveAll(Collection<PlayerRewardData> allData) {
        if (yaml == null) return;
        for (PlayerRewardData data : allData) {
            writeToYaml(data.getUuid(), data);
        }
        flushToDisk();
    }

    private void writeToYaml(UUID uuid, PlayerRewardData data) {
        String path = "players." + uuid;
        yaml.set(path + ".reward-type", data.getRewardType().getConfigKey());
        yaml.set(path + ".current-day",  data.getCurrentDay());
        yaml.set(path + ".streak",        data.getStreak());
        yaml.set(path + ".last-claim",    data.getLastClaimTime());
        yaml.set(path + ".claimed-day",   data.getClaimedDay());
        for (Map.Entry<Integer, Boolean> e : data.getWarningSent().entrySet()) {
            yaml.set(path + ".warning-sent." + e.getKey(), e.getValue());
        }
    }

    private void flushToDisk() {
        try {
            yaml.save(tempFile);

            if (dataFile.exists()) {
                Files.copy(dataFile.toPath(), backupFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }

            Files.move(tempFile.toPath(), dataFile.toPath(), StandardCopyOption.REPLACE_EXISTING);

        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Oyuncu verisi kaydedilemedi!", e);
        }
    }
}
