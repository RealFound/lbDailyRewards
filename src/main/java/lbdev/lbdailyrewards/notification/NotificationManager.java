package lbdev.lbdailyrewards.notification;

import lbdev.lbdailyrewards.LbDailyRewards;
import lbdev.lbdailyrewards.player.PlayerDataManager;
import lbdev.lbdailyrewards.player.PlayerRewardData;
import lbdev.lbdailyrewards.reward.RewardManager;
import lbdev.lbdailyrewards.reward.RewardStatus;
import lbdev.lbdailyrewards.util.MessageUtil;
import lbdev.lbdailyrewards.util.TimeUtil;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class NotificationManager {

    private final LbDailyRewards plugin;
    private final PlayerDataManager playerDataManager;
    private final RewardManager rewardManager;
    private final Map<UUID, BukkitTask> reminderTasks = new HashMap<>();
    private BukkitTask warningSchedulerTask;

    public NotificationManager(LbDailyRewards plugin, PlayerDataManager playerDataManager,
                                RewardManager rewardManager) {
        this.plugin = plugin;
        this.playerDataManager = playerDataManager;
        this.rewardManager = rewardManager;
    }

    public void scheduleLoginReminder(Player player) {
        int delaySeconds = plugin.getConfig().getInt("notifications.login-reminder.delay-seconds", 20);

        BukkitTask existing = reminderTasks.remove(player.getUniqueId());
        if (existing != null) existing.cancel();

        BukkitTask task = new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline()) {
                    reminderTasks.remove(player.getUniqueId());
                    return;
                }
                RewardStatus status = rewardManager.getStatusForCurrentDay(player);
                if (status == RewardStatus.AVAILABLE) {
                    MessageUtil msg = plugin.getMessageUtil();
                    player.sendMessage(msg.get("prefix") + msg.get("login-reminder"));
                }
                reminderTasks.remove(player.getUniqueId());
            }
        }.runTaskLater(plugin, delaySeconds * 20L);

        reminderTasks.put(player.getUniqueId(), task);
    }

    public void scheduleStreakWarnings(Player player) {}

    public void startWarningScheduler() {
        if (warningSchedulerTask != null) warningSchedulerTask.cancel();

        warningSchedulerTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (!plugin.getConfig().getBoolean("notifications.streak-warning.enabled", true)) return;
                List<Integer> thresholds = plugin.getConfig()
                        .getIntegerList("notifications.streak-warning.warning-times");
                for (Player player : plugin.getServer().getOnlinePlayers()) {
                    checkAndSendWarning(player, thresholds);
                }
            }
        }.runTaskTimer(plugin, 20L * 60, 20L * 60);
    }

    private void checkAndSendWarning(Player player, List<Integer> thresholds) {
        RewardStatus status = rewardManager.getStatusForCurrentDay(player);
        if (status != RewardStatus.AVAILABLE) return;

        long remainingMillis = rewardManager.getRemainingMillis(player);
        if (remainingMillis == Long.MAX_VALUE) return;

        long remainingMinutes = remainingMillis / 60000L;
        PlayerRewardData data = playerDataManager.getOrCreateData(player.getUniqueId());
        MessageUtil msg = plugin.getMessageUtil();

        for (int threshold : thresholds) {
            if (remainingMinutes <= threshold && !data.isWarningSent(threshold)) {
                data.setWarningSent(threshold, true);

                String formattedTime = TimeUtil.formatDuration(remainingMillis);
                String message = threshold <= 10
                        ? msg.get("prefix") + msg.get("streak-warning-critical").replace("%time%", formattedTime)
                        : msg.get("prefix") + msg.get("streak-warning").replace("%time%", formattedTime);

                player.sendMessage(message);
                plugin.getPlayerDataStorage().savePlayer(player.getUniqueId(), data);
                break;
            }
        }
    }

    public void cancelPlayerTasks(UUID uuid) {
        BukkitTask task = reminderTasks.remove(uuid);
        if (task != null) task.cancel();
    }

    public void cancelAllTasks() {
        reminderTasks.values().forEach(BukkitTask::cancel);
        reminderTasks.clear();
        if (warningSchedulerTask != null) {
            warningSchedulerTask.cancel();
            warningSchedulerTask = null;
        }
    }

    public void sendStreakResetMessage(Player player) {
        MessageUtil msg = plugin.getMessageUtil();
        player.sendMessage(msg.get("prefix") + msg.get("streak-reset"));
    }

    public void sendMilestoneMessage(Player player, int streak) {
        if (!plugin.getConfig().getBoolean("milestones.enabled", true)) return;

        List<Integer> milestoneDays = plugin.getConfig().getIntegerList("milestones.days");
        if (!milestoneDays.contains(streak)) return;

        MessageUtil msg = plugin.getMessageUtil();
        player.sendMessage(msg.get("prefix") + msg.get("milestone-reached")
                .replace("%streak%", String.valueOf(streak))
                .replace("%player%", player.getName()));

        List<String> commands = plugin.getConfig().getStringList("milestones.rewards." + streak + ".commands");
        for (String cmd : commands) {
            plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(),
                    cmd.replace("%player%", player.getName())
                       .replace("%uuid%", player.getUniqueId().toString()));
        }
    }
}
