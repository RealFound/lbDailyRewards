package lbdev.lbdailyrewards.util;

import lbdev.lbdailyrewards.LbDailyRewards;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class MessageUtil {

    private final LbDailyRewards plugin;
    private YamlConfiguration messages;

    public MessageUtil(LbDailyRewards plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) plugin.saveResource("messages.yml", false);
        messages = YamlConfiguration.loadConfiguration(file);
    }

    public String getColored(String key) {
        return color(messages.getString(key, key));
    }

    public String get(String key) {
        return getColored(key);
    }

    public String getColoredWithReplace(String coloredMsg, String placeholder, String value) {
        return coloredMsg.replace(placeholder, value);
    }

    public List<String> getList(String key) {
        List<String> raw = messages.getStringList(key);
        List<String> result = new ArrayList<>();
        for (String s : raw) result.add(color(s));
        return result;
    }

    public static String color(String text) {
        if (text == null) return "";
        return text.replace("&", "§");
    }
}
