package lbdev.lbdailyrewards;

import lbdev.lbdailyrewards.command.DailyRewardsCommand;
import lbdev.lbdailyrewards.gui.GUIListener;
import lbdev.lbdailyrewards.notification.NotificationManager;
import lbdev.lbdailyrewards.player.PlayerDataManager;
import lbdev.lbdailyrewards.reward.RewardManager;
import lbdev.lbdailyrewards.storage.PlayerDataStorage;
import lbdev.lbdailyrewards.util.MessageUtil;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public final class LbDailyRewards extends JavaPlugin {

    private static LbDailyRewards instance;

    private PlayerDataStorage playerDataStorage;
    private PlayerDataManager playerDataManager;
    private RewardManager rewardManager;
    private NotificationManager notificationManager;
    private MessageUtil messageUtil;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();
        saveResource("messages.yml", false);

        messageUtil = new MessageUtil(this);

        playerDataStorage = new PlayerDataStorage(this);
        playerDataStorage.load();

        playerDataManager = new PlayerDataManager(this, playerDataStorage);
        rewardManager = new RewardManager(this);
        notificationManager = new NotificationManager(this, playerDataManager, rewardManager);

        getServer().getPluginManager().registerEvents(new GUIListener(this), this);
        getServer().getPluginManager().registerEvents(
                new PlayerJoinQuitListener(this, playerDataManager, notificationManager), this);

        DailyRewardsCommand cmd = new DailyRewardsCommand(this, playerDataManager, rewardManager, notificationManager);
        Objects.requireNonNull(getCommand("dailyrewards")).setExecutor(cmd);
        Objects.requireNonNull(getCommand("dailyrewards")).setTabCompleter(cmd);

        notificationManager.startWarningScheduler();

        getLogger().info("lbDailyRewards v" + getDescription().getVersion() + " aktif.");
    }

    @Override
    public void onDisable() {
        if (notificationManager != null) notificationManager.cancelAllTasks();
        if (playerDataStorage != null && playerDataManager != null) {
            playerDataStorage.saveAll(playerDataManager.getAllData());
        }
        getLogger().info("lbDailyRewards kapandi. Veriler kaydedildi.");
    }

    public void reload() {
        reloadConfig();
        messageUtil.reload();
        rewardManager.reload();
        getLogger().info("lbDailyRewards yeniden yuklendi.");
    }

    public static LbDailyRewards getInstance() { return instance; }
    public PlayerDataStorage getPlayerDataStorage() { return playerDataStorage; }
    public PlayerDataManager getPlayerDataManager() { return playerDataManager; }
    public RewardManager getRewardManager() { return rewardManager; }
    public NotificationManager getNotificationManager() { return notificationManager; }
    public MessageUtil getMessageUtil() { return messageUtil; }
}
