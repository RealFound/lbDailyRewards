package lbdev.lbdailyrewards.reward;

import lbdev.lbdailyrewards.LbDailyRewards;
import lbdev.lbdailyrewards.player.PlayerDataManager;
import lbdev.lbdailyrewards.player.PlayerRewardData;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RewardManager {

    private final LbDailyRewards plugin;
    private final Map<RewardType, Map<Integer, Reward>> rewards = new HashMap<>();

    public RewardManager(LbDailyRewards plugin) {
        this.plugin = plugin;
        loadRewards();
    }

    public void reload() {
        rewards.clear();
        loadRewards();
    }

    private void loadRewards() {
        int globalCooldown = plugin.getConfig().getInt("settings.cooldown-hours", 20);
        int globalWindow = plugin.getConfig().getInt("settings.claim-window-hours", 24);

        for (RewardType type : RewardType.values()) {
            Map<Integer, Reward> dayMap = new HashMap<>();
            rewards.put(type, dayMap);

            ConfigurationSection section = plugin.getConfig()
                    .getConfigurationSection("rewards." + type.getConfigKey());
            if (section == null) continue;

            for (String key : section.getKeys(false)) {
                try {
                    int day = Integer.parseInt(key);
                    ConfigurationSection rs = section.getConfigurationSection(key);
                    if (rs == null) continue;

                    String displayName = rs.getString("display-name", "&e" + day + ". Gun Odulu");
                    int cooldown = rs.getInt("cooldown-hours", globalCooldown);
                    int window = rs.getInt("claim-window-hours", globalWindow);
                    List<String> lore = rs.getStringList("lore");
                    List<String> commands = rs.getStringList("commands");

                    dayMap.put(day, new Reward(day, type, displayName, lore, commands, cooldown, window));

                } catch (NumberFormatException e) {
                    plugin.getLogger().warning("Gecersiz odul gunu: " + key);
                }
            }
        }

        plugin.getLogger().info("Oduller yuklendi: Normal=" + getMaxDay(RewardType.NORMAL)
                + " gun, VIP=" + getMaxDay(RewardType.VIP) + " gun.");
    }

    public Reward getReward(RewardType type, int day) {
        Map<Integer, Reward> map = rewards.get(type);
        return map == null ? null : map.get(day);
    }

    public int getMaxDay(RewardType type) {
        Map<Integer, Reward> map = rewards.get(type);
        if (map == null || map.isEmpty()) return 0;
        return map.keySet().stream().mapToInt(Integer::intValue).max().orElse(0);
    }

    public RewardType getRewardType(Player player) {
        return player.hasPermission("dailyrewards.vip") ? RewardType.VIP : RewardType.NORMAL;
    }

    public RewardStatus getStatusForCurrentDay(Player player) {
        PlayerDataManager pdm = plugin.getPlayerDataManager();
        PlayerRewardData data = pdm.getOrCreateData(player.getUniqueId());
        RewardType type = getRewardType(player);
        int currentDay = data.getCurrentDay();

        if (data.getLastClaimTime() == 0L) {
            return RewardStatus.AVAILABLE;
        }

        if (data.getClaimedDay() >= currentDay) {
            return RewardStatus.CLAIMED;
        }

        long lastClaim = data.getLastClaimTime();
        Timing timing = getTiming(type, currentDay, lastClaim);
        long now = System.currentTimeMillis();

        if (now < timing.openMillis()) return RewardStatus.LOCKED;
        if (now >= timing.expiryMillis()) return RewardStatus.EXPIRED;

        return RewardStatus.AVAILABLE;
    }

    public RewardStatus getStatusForDay(Player player, int day) {
        PlayerDataManager pdm = plugin.getPlayerDataManager();
        PlayerRewardData data = pdm.getOrCreateData(player.getUniqueId());
        int currentDay = data.getCurrentDay();

        if (day < currentDay) {
            return data.getClaimedDay() > 0 ? RewardStatus.CLAIMED : RewardStatus.LOCKED;
        }
        if (day > currentDay) {
            return RewardStatus.LOCKED;
        }

        return getStatusForCurrentDay(player);
    }

    public long getRemainingMillis(Player player) {
        PlayerDataManager pdm = plugin.getPlayerDataManager();
        PlayerRewardData data = pdm.getOrCreateData(player.getUniqueId());

        if (data.getLastClaimTime() == 0L) return Long.MAX_VALUE;

        RewardType type = getRewardType(player);
        int currentDay = data.getCurrentDay();

        if (data.getClaimedDay() >= currentDay) return 0L;

        Timing timing = getTiming(type, currentDay, data.getLastClaimTime());
        return Math.max(0L, timing.expiryMillis() - System.currentTimeMillis());
    }

    public long getCooldownRemainingMillis(Player player) {
        PlayerDataManager pdm = plugin.getPlayerDataManager();
        PlayerRewardData data = pdm.getOrCreateData(player.getUniqueId());

        if (data.getLastClaimTime() == 0L) return 0L;

        RewardType type = getRewardType(player);
        int currentDay = data.getCurrentDay();

        Timing timing = getTiming(type, currentDay, data.getLastClaimTime());
        return Math.max(0L, timing.openMillis() - System.currentTimeMillis());
    }

    public ClaimResult claimReward(Player player) {
        PlayerDataManager pdm = plugin.getPlayerDataManager();
        PlayerRewardData data = pdm.getOrCreateData(player.getUniqueId());
        RewardType type = getRewardType(player);
        int currentDay = data.getCurrentDay();

        RewardStatus status = getStatusForCurrentDay(player);

        switch (status) {
            case CLAIMED -> { return ClaimResult.ALREADY_CLAIMED; }
            case LOCKED  -> { return ClaimResult.NOT_AVAILABLE; }
            case EXPIRED -> {
                pdm.resetStreak(player.getUniqueId());
                return ClaimResult.STREAK_EXPIRED;
            }
            default -> {}
        }

        Reward reward = getReward(type, currentDay);
        if (reward == null) {
            plugin.getLogger().warning("Odul bulunamadi: " + type + " gun " + currentDay);
            return ClaimResult.NOT_AVAILABLE;
        }

        for (String cmd : reward.getCommands()) {
            plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(),
                    cmd.replace("%player%", player.getName())
                       .replace("%uuid%", player.getUniqueId().toString()));
        }

        pdm.advanceDay(player.getUniqueId(), getMaxDay(type));

        return ClaimResult.SUCCESS;
    }

    private Timing getTiming(RewardType type, int currentDay, long lastClaimMillis) {
        int cooldownHours;
        int windowHours;

        if (currentDay > 1) {
            Reward prev = getReward(type, currentDay - 1);
            cooldownHours = prev != null ? prev.getCooldownHours()
                    : plugin.getConfig().getInt("settings.cooldown-hours", 20);
            windowHours = prev != null ? prev.getClaimWindowHours()
                    : plugin.getConfig().getInt("settings.claim-window-hours", 24);
        } else {
            int maxDay = getMaxDay(type);
            Reward last = maxDay > 0 ? getReward(type, maxDay) : null;
            cooldownHours = last != null ? last.getCooldownHours()
                    : plugin.getConfig().getInt("settings.cooldown-hours", 20);
            windowHours = last != null ? last.getClaimWindowHours()
                    : plugin.getConfig().getInt("settings.claim-window-hours", 24);
        }

        long openMillis = lastClaimMillis + (cooldownHours * 3600L * 1000L);
        long expiryMillis = openMillis + (windowHours * 3600L * 1000L);
        return new Timing(openMillis, expiryMillis);
    }

    private record Timing(long openMillis, long expiryMillis) {}

    private int countFreeSlots(Player player) {
        int free = 0;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (stack == null || stack.getType() == Material.AIR) free++;
        }
        return free;
    }

    public enum ClaimResult {
        SUCCESS,
        ALREADY_CLAIMED,
        NOT_AVAILABLE,
        INVENTORY_FULL,
        STREAK_EXPIRED
    }
}
