package lbdev.lbdailyrewards.player;

import lbdev.lbdailyrewards.LbDailyRewards;
import lbdev.lbdailyrewards.storage.PlayerDataStorage;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerDataManager {

    private final LbDailyRewards plugin;
    private final PlayerDataStorage storage;
    private final Map<UUID, PlayerRewardData> dataMap = new ConcurrentHashMap<>();

    public PlayerDataManager(LbDailyRewards plugin, PlayerDataStorage storage) {
        this.plugin = plugin;
        this.storage = storage;
    }

    public PlayerRewardData getOrCreateData(UUID uuid) {
        return dataMap.computeIfAbsent(uuid, id -> {
            PlayerRewardData loaded = storage.loadPlayer(id);
            return loaded != null ? loaded : new PlayerRewardData(id);
        });
    }

    public PlayerRewardData getDataIfLoaded(UUID uuid) {
        return dataMap.get(uuid);
    }

    public void advanceDay(UUID uuid, int maxDay) {
        PlayerRewardData data = getOrCreateData(uuid);
        int claimedDay = data.getCurrentDay();

        data.setStreak(data.getStreak() + 1);
        data.setLastClaimTime(System.currentTimeMillis());
        data.clearWarnings();

        if (maxDay > 0 && claimedDay >= maxDay) {
            data.setCurrentDay(1);
            data.setClaimedDay(0);
            plugin.getLogger().info("Dongü tamamlandi, gun 1'e sarıldi: " + uuid + " (streak=" + data.getStreak() + ")");
        } else {
            data.setClaimedDay(claimedDay);
            data.setCurrentDay(claimedDay + 1);
        }

        storage.savePlayer(uuid, data);
    }

    public void resetStreak(UUID uuid) {
        PlayerRewardData data = getOrCreateData(uuid);
        data.setCurrentDay(1);
        data.setStreak(0);
        data.setLastClaimTime(System.currentTimeMillis());
        data.setClaimedDay(0);
        data.clearWarnings();
        storage.savePlayer(uuid, data);
        plugin.getLogger().info("Streak sifirlandi: " + uuid);
    }

    public void hardReset(UUID uuid) {
        PlayerRewardData data = getOrCreateData(uuid);
        data.setCurrentDay(1);
        data.setStreak(0);
        data.setLastClaimTime(0L);
        data.setClaimedDay(0);
        data.clearWarnings();
        storage.savePlayer(uuid, data);
        plugin.getLogger().info("Hard reset: " + uuid);
    }

    public Collection<PlayerRewardData> getAllData() {
        return Collections.unmodifiableCollection(dataMap.values());
    }

    public void unloadPlayer(UUID uuid) {
        dataMap.remove(uuid);
    }
}
