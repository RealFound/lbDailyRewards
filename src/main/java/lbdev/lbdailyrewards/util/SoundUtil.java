package lbdev.lbdailyrewards.util;

import lbdev.lbdailyrewards.LbDailyRewards;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

public class SoundUtil {

    private SoundUtil() {}

    public static void playClaimSound(Player player, LbDailyRewards plugin) {
        if (!plugin.getConfig().getBoolean("sounds.reward-claim.enabled", true)) return;
        playSound(player,
                plugin.getConfig().getString("sounds.reward-claim.sound", "ENTITY_PLAYER_LEVELUP"),
                (float) plugin.getConfig().getDouble("sounds.reward-claim.volume", 1.0),
                (float) plugin.getConfig().getDouble("sounds.reward-claim.pitch", 1.2));
    }

    public static void playClickSound(Player player, LbDailyRewards plugin) {
        if (!plugin.getConfig().getBoolean("sounds.gui-click.enabled", true)) return;
        playSound(player,
                plugin.getConfig().getString("sounds.gui-click.sound", "UI_BUTTON_CLICK"),
                (float) plugin.getConfig().getDouble("sounds.gui-click.volume", 0.5),
                (float) plugin.getConfig().getDouble("sounds.gui-click.pitch", 1.0));
    }

    public static void playStreakResetSound(Player player, LbDailyRewards plugin) {
        if (!plugin.getConfig().getBoolean("sounds.streak-reset.enabled", true)) return;
        playSound(player,
                plugin.getConfig().getString("sounds.streak-reset.sound", "ENTITY_VILLAGER_NO"),
                (float) plugin.getConfig().getDouble("sounds.streak-reset.volume", 1.0),
                (float) plugin.getConfig().getDouble("sounds.streak-reset.pitch", 0.8));
    }

    private static void playSound(Player player, String soundName, float volume, float pitch) {
        try {
            Sound sound = Sound.valueOf(soundName);
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (IllegalArgumentException e) {
            LbDailyRewards.getInstance().getLogger().warning("Gecersiz ses: " + soundName);
        }
    }
}
