package lbdev.lbdailyrewards.reward;

public enum RewardType {

    NORMAL("normal"),
    VIP("vip");

    private final String configKey;

    RewardType(String configKey) {
        this.configKey = configKey;
    }

    public String getConfigKey() {
        return configKey;
    }

    public static RewardType fromString(String s) {
        if (s == null) return NORMAL;
        return switch (s.toLowerCase()) {
            case "vip" -> VIP;
            default -> NORMAL;
        };
    }
}
