package lbdev.lbdailyrewards.reward;

import java.util.List;

public class Reward {

    private final int day;
    private final RewardType type;
    private final String displayName;
    private final List<String> lore;
    private final List<String> commands;
    private final int cooldownHours;
    private final int claimWindowHours;

    public Reward(int day, RewardType type, String displayName,
                  List<String> lore, List<String> commands,
                  int cooldownHours, int claimWindowHours) {
        this.day = day;
        this.type = type;
        this.displayName = displayName;
        this.lore = lore;
        this.commands = commands;
        this.cooldownHours = cooldownHours;
        this.claimWindowHours = claimWindowHours;
    }

    public int getDay() { return day; }
    public RewardType getType() { return type; }
    public String getDisplayName() { return displayName; }
    public List<String> getLore() { return lore; }
    public List<String> getCommands() { return commands; }
    public int getCooldownHours() { return cooldownHours; }
    public int getClaimWindowHours() { return claimWindowHours; }
}
