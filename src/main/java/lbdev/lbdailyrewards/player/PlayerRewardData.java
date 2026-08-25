package lbdev.lbdailyrewards.player;

import lbdev.lbdailyrewards.reward.RewardType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerRewardData {

    private final UUID uuid;
    private RewardType rewardType;
    private int currentDay;
    private int streak;
    private long lastClaimTime;
    private int claimedDay;
    private final Map<Integer, Boolean> warningSent = new HashMap<>();

    public PlayerRewardData(UUID uuid) {
        this.uuid = uuid;
        this.rewardType = RewardType.NORMAL;
        this.currentDay = 1;
        this.streak = 0;
        this.lastClaimTime = 0L;
        this.claimedDay = 0;
    }

    public UUID getUuid() { return uuid; }

    public RewardType getRewardType() { return rewardType; }
    public void setRewardType(RewardType rewardType) { this.rewardType = rewardType; }

    public int getCurrentDay() { return currentDay; }
    public void setCurrentDay(int currentDay) { this.currentDay = Math.max(1, currentDay); }

    public int getStreak() { return streak; }
    public void setStreak(int streak) { this.streak = Math.max(0, streak); }

    public long getLastClaimTime() { return lastClaimTime; }
    public void setLastClaimTime(long lastClaimTime) { this.lastClaimTime = lastClaimTime; }

    public int getClaimedDay() { return claimedDay; }
    public void setClaimedDay(int claimedDay) { this.claimedDay = claimedDay; }

    public Map<Integer, Boolean> getWarningSent() { return warningSent; }
    public boolean isWarningSent(int minutes) { return warningSent.getOrDefault(minutes, false); }
    public void setWarningSent(int minutes, boolean sent) { warningSent.put(minutes, sent); }
    public void clearWarnings() { warningSent.clear(); }
}
