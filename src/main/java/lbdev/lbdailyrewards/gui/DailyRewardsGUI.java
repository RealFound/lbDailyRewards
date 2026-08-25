package lbdev.lbdailyrewards.gui;

import lbdev.lbdailyrewards.LbDailyRewards;
import lbdev.lbdailyrewards.head.HeadUtil;
import lbdev.lbdailyrewards.player.PlayerDataManager;
import lbdev.lbdailyrewards.player.PlayerRewardData;
import lbdev.lbdailyrewards.reward.Reward;
import lbdev.lbdailyrewards.reward.RewardManager;
import lbdev.lbdailyrewards.reward.RewardStatus;
import lbdev.lbdailyrewards.reward.RewardType;
import lbdev.lbdailyrewards.util.ItemBuilder;
import lbdev.lbdailyrewards.util.TimeUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class DailyRewardsGUI {

    static final int SLOT_CLOSE_BUTTON    = 4;
    static final int SLOT_STREAK_INFO_BTN = 49;
    static final int SLOT_PREV            = 45;
    static final int SLOT_NEXT            = 53;

    private static final int[] REWARD_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private static final int SIZE = 54;

    private final LbDailyRewards plugin;
    private final RewardManager rewardManager;
    private final PlayerDataManager playerDataManager;

    public DailyRewardsGUI(LbDailyRewards plugin) {
        this.plugin = plugin;
        this.rewardManager = plugin.getRewardManager();
        this.playerDataManager = plugin.getPlayerDataManager();
    }

    public void open(Player player, int page) {
        RewardType type = rewardManager.getRewardType(player);
        int maxDay = rewardManager.getMaxDay(type);

        String rawTitle = (type == RewardType.VIP)
                ? plugin.getConfig().getString("gui.vip-title", "&6VIP Gunluk Seri")
                : plugin.getConfig().getString("gui.title", "&8Gunluk Seri Menusu");

        Component title = LegacyComponentSerializer.legacyAmpersand().deserialize(rawTitle);

        GUIHolder holder = new GUIHolder(GUIHolder.GUIType.MAIN_REWARDS, page);
        Inventory inv = Bukkit.createInventory(holder, SIZE, title);
        holder.setInventory(inv);

        populateGUI(inv, player, type, maxDay, page);
        player.openInventory(inv);
    }

    private void populateGUI(Inventory inv, Player player, RewardType type, int maxDay, int page) {
        int rewardsPerPage = REWARD_SLOTS.length;
        int totalPages = Math.max(1, (maxDay + rewardsPerPage - 1) / rewardsPerPage);
        page = Math.max(0, Math.min(page, totalPages - 1));

        ItemStack border = new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE, 1).displayName("&r").build();
        for (int i = 0; i < SIZE; i++) inv.setItem(i, border);

        int startDay = page * rewardsPerPage + 1;
        for (int i = 0; i < REWARD_SLOTS.length; i++) {
            int day = startDay + i;
            if (day > maxDay) break;
            inv.setItem(REWARD_SLOTS[i], buildRewardItem(player, type, day));
        }

        inv.setItem(SLOT_CLOSE_BUTTON, buildCloseItem());
        inv.setItem(SLOT_STREAK_INFO_BTN, buildStreakInfoItem(player));

        if (page > 0) {
            inv.setItem(SLOT_PREV, buildNavItem("&eOnceki Sayfa", "&7Sayfa " + page + " / " + totalPages));
        }
        if (page < totalPages - 1) {
            inv.setItem(SLOT_NEXT, buildNavItem("&eSonraki Sayfa", "&7Sayfa " + (page + 2) + " / " + totalPages));
        }
    }

    private ItemStack buildRewardItem(Player player, RewardType type, int day) {
        RewardStatus status = rewardManager.getStatusForDay(player, day);
        Reward reward = rewardManager.getReward(type, day);
        PlayerRewardData data = playerDataManager.getOrCreateData(player.getUniqueId());

        String displayName = (reward != null) ? reward.getDisplayName() : "&e" + day + ". Gunun Odulu";

        ItemStack head;
        List<String> lore = new ArrayList<>();

        switch (status) {
            case AVAILABLE -> {
                head = HeadUtil.getAvailableHead();
                if (reward != null && !reward.getLore().isEmpty()) {
                    lore.addAll(reward.getLore());
                    lore.add("&r");
                }
                long remaining = rewardManager.getRemainingMillis(player);
                if (remaining != Long.MAX_VALUE && remaining > 0) {
                    lore.add("&7Kalan Sure : &e" + TimeUtil.formatDuration(remaining));
                }
                lore.add("&fDurum : &aAlinabilir");
            }

            case CLAIMED -> {
                head = HeadUtil.getClaimedHead();
                if (reward != null && !reward.getLore().isEmpty()) {
                    lore.addAll(reward.getLore());
                    lore.add("&r");
                }
                lore.add("&fAlinma : &7" + TimeUtil.formatTimestamp(data.getLastClaimTime()));
                lore.add("&fDurum : &aAlindi");
            }

            default -> {
                head = HeadUtil.getLockedHead();
                if (reward != null && !reward.getLore().isEmpty()) {
                    for (String line : reward.getLore()) {
                        String stripped = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
                                .plainText().serialize(
                                        LegacyComponentSerializer.legacyAmpersand().deserialize(line));
                        lore.add("&8" + stripped);
                    }
                    lore.add("&r");
                }
                if (day == data.getCurrentDay()) {
                    long cooldownLeft = rewardManager.getCooldownRemainingMillis(player);
                    if (cooldownLeft > 0) {
                        lore.add("&7Acilacak : &e" + TimeUtil.formatDuration(cooldownLeft) + " &7sonra");
                    }
                }
                lore.add("&7Mevcut Serin : &e" + data.getStreak() + " Gun");
                lore.add("&fDurum : &cKilitli");
            }
        }

        return applyNameAndLore(head, displayName, lore);
    }

    private ItemStack buildStreakInfoItem(Player player) {
        ItemStack head = HeadUtil.getStreakInfoHead();
        PlayerRewardData data = playerDataManager.getOrCreateData(player.getUniqueId());
        RewardType type = rewardManager.getRewardType(player);
        RewardStatus status = rewardManager.getStatusForCurrentDay(player);

        List<String> lore = new ArrayList<>();
        lore.add("&r");
        lore.add("&7Mevcut Seri : &e" + data.getStreak() + " Gun");
        lore.add("&7Mevcut Gun  : &eGun " + data.getCurrentDay());

        int nextDay = data.getCurrentDay();
        if (data.getClaimedDay() >= data.getCurrentDay() && data.getCurrentDay() != 1) {
            nextDay = data.getCurrentDay() + 1;
        } else if (data.getClaimedDay() == 0 && data.getCurrentDay() == 1 && data.getLastClaimTime() != 0L) {
            nextDay = 1;
        }
        lore.add("&7Siradaki    : &eGun " + nextDay);

        String statusStr = switch (status) {
            case AVAILABLE -> "&aAlinabilir";
            case CLAIMED   -> "&7Alindi";
            default        -> "&cSuresi Doldu";
        };
        lore.add("&fDurum : " + statusStr);

        long remaining = rewardManager.getRemainingMillis(player);
        if (remaining != Long.MAX_VALUE && remaining > 0) {
            lore.add("&7Kalan Sure : &e" + TimeUtil.formatDuration(remaining));
        } else if (remaining == 0 && status == RewardStatus.CLAIMED) {
            long cooldown = rewardManager.getCooldownRemainingMillis(player);
            if (cooldown > 0) {
                lore.add("&7Sonraki Acilis : &e" + TimeUtil.formatDuration(cooldown));
            } else {
                lore.add("&7Kalan Sure : &8-");
            }
        }

        String typeStr = (type == RewardType.VIP) ? "&6VIP" : "&7Normal";
        lore.add("&7Odul Tipi  : " + typeStr);
        lore.add("&r");

        return applyNameAndLore(head, "&6&lGunluk Seri Bilgisi", lore);
    }

    private ItemStack buildCloseItem() {
        ItemStack head = HeadUtil.getCloseHead();
        List<String> lore = new ArrayList<>();
        lore.add("&r");
        lore.add("&7Menuyu kapatir.");
        return applyNameAndLore(head, "&cKapat", lore);
    }

    private ItemStack buildNavItem(String name, String loreText) {
        return new ItemBuilder(Material.ARROW, 1)
                .displayName(name)
                .lore(List.of(loreText))
                .build();
    }

    private ItemStack applyNameAndLore(ItemStack item, String ampName, List<String> ampLore) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        meta.displayName(ItemBuilder.noItalic(ampName));

        List<Component> components = new ArrayList<>();
        for (String line : ampLore) {
            components.add(ItemBuilder.noItalic(line));
        }
        meta.lore(components);

        item.setItemMeta(meta);
        return item;
    }

    public static int[] getRewardSlots() {
        return REWARD_SLOTS;
    }
}
