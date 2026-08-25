package lbdev.lbdailyrewards;

import lbdev.lbdailyrewards.notification.NotificationManager;
import lbdev.lbdailyrewards.player.PlayerDataManager;
import lbdev.lbdailyrewards.player.PlayerRewardData;
import lbdev.lbdailyrewards.reward.RewardManager;
import lbdev.lbdailyrewards.reward.RewardStatus;
import lbdev.lbdailyrewards.util.MessageUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerJoinQuitListener implements Listener {

    private final LbDailyRewards plugin;
    private final PlayerDataManager playerDataManager;
    private final NotificationManager notificationManager;

    public PlayerJoinQuitListener(LbDailyRewards plugin, PlayerDataManager playerDataManager,
                                  NotificationManager notificationManager) {
        this.plugin = plugin;
        this.playerDataManager = playerDataManager;
        this.notificationManager = notificationManager;
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        playerDataManager.getOrCreateData(player.getUniqueId());

        RewardManager rewardManager = plugin.getRewardManager();
        RewardStatus status = rewardManager.getStatusForCurrentDay(player);

        if (status == RewardStatus.EXPIRED) {
            playerDataManager.resetStreak(player.getUniqueId());
            MessageUtil msg = plugin.getMessageUtil();
            player.sendMessage(msg.get("prefix") + msg.get("streak-reset"));
        }

        if (plugin.getConfig().getBoolean("notifications.login-reminder.enabled", true)) {
            notificationManager.scheduleLoginReminder(player);
        }

        if (plugin.getConfig().getBoolean("notifications.streak-warning.enabled", true)) {
            notificationManager.scheduleStreakWarnings(player);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        notificationManager.cancelPlayerTasks(player.getUniqueId());

        PlayerRewardData data = playerDataManager.getDataIfLoaded(player.getUniqueId());
        if (data != null) {
            plugin.getPlayerDataStorage().savePlayer(player.getUniqueId(), data);
        }
    }
}
