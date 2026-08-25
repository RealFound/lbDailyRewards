package lbdev.lbdailyrewards.gui;

import lbdev.lbdailyrewards.LbDailyRewards;
import lbdev.lbdailyrewards.player.PlayerDataManager;
import lbdev.lbdailyrewards.player.PlayerRewardData;
import lbdev.lbdailyrewards.reward.RewardManager;
import lbdev.lbdailyrewards.reward.RewardStatus;
import lbdev.lbdailyrewards.util.MessageUtil;
import lbdev.lbdailyrewards.util.SoundUtil;
import lbdev.lbdailyrewards.util.TimeUtil;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class GUIListener implements Listener {

    private final LbDailyRewards plugin;
    private final Set<UUID> claimCooldown = new HashSet<>();

    public GUIListener(LbDailyRewards plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!isOurGUI(event.getView())) return;

        event.setCancelled(true);

        Inventory clicked = event.getClickedInventory();
        if (clicked == null || !(clicked.getHolder() instanceof GUIHolder guiHolder)) return;

        handleClick(player, guiHolder, event.getSlot());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (isOurGUI(event.getView())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
    public void onInventoryMoveItem(InventoryMoveItemEvent event) {
        if (event.getDestination().getHolder() instanceof GUIHolder
                || event.getSource().getHolder() instanceof GUIHolder) {
            event.setCancelled(true);
        }
    }

    private void handleClick(Player player, GUIHolder holder, int slot) {
        int page = holder.getPage();
        MessageUtil msg = plugin.getMessageUtil();

        if (slot == DailyRewardsGUI.SLOT_CLOSE_BUTTON) {
            player.closeInventory();
            SoundUtil.playClickSound(player, plugin);
            return;
        }

        if (slot == DailyRewardsGUI.SLOT_PREV) {
            if (page > 0) {
                SoundUtil.playClickSound(player, plugin);
                new DailyRewardsGUI(plugin).open(player, page - 1);
            }
            return;
        }

        if (slot == DailyRewardsGUI.SLOT_NEXT) {
            SoundUtil.playClickSound(player, plugin);
            new DailyRewardsGUI(plugin).open(player, page + 1);
            return;
        }

        if (slot == DailyRewardsGUI.SLOT_STREAK_INFO_BTN) return;

        int rewardIndex = findRewardIndex(slot);
        if (rewardIndex == -1) return;

        int rewardsPerPage = DailyRewardsGUI.getRewardSlots().length;
        int day = page * rewardsPerPage + rewardIndex + 1;
        UUID uuid = player.getUniqueId();

        if (claimCooldown.contains(uuid)) return;

        RewardManager rewardManager = plugin.getRewardManager();
        PlayerDataManager pdm = plugin.getPlayerDataManager();
        PlayerRewardData data = pdm.getOrCreateData(uuid);

        if (day != data.getCurrentDay()) {
            RewardStatus status = rewardManager.getStatusForDay(player, day);
            if (status == RewardStatus.CLAIMED) {
                player.sendMessage(msg.get("prefix") + msg.get("reward-already-claimed"));
            } else {
                player.sendMessage(msg.get("prefix") + msg.get("reward-not-available"));
            }
            SoundUtil.playClickSound(player, plugin);
            return;
        }

        claimCooldown.add(uuid);

        RewardManager.ClaimResult result = rewardManager.claimReward(player);

        switch (result) {
            case SUCCESS -> {
                PlayerRewardData updated = pdm.getOrCreateData(uuid);
                int newStreak = updated.getStreak();
                int nextDay = updated.getCurrentDay();

                player.sendMessage(msg.get("prefix")
                        + msg.get("reward-claimed").replace("%streak%", String.valueOf(newStreak)));

                long remaining = rewardManager.getRemainingMillis(player);
                String timeLeft = (remaining == Long.MAX_VALUE) ? "∞" : TimeUtil.formatDuration(remaining);
                player.sendMessage(msg.get("prefix")
                        + msg.get("reward-next")
                        .replace("%next-day%", String.valueOf(nextDay))
                        .replace("%time-left%", timeLeft));

                SoundUtil.playClaimSound(player, plugin);
                spawnClaimParticles(player);
                new DailyRewardsGUI(plugin).open(player, page);
                plugin.getNotificationManager().sendMilestoneMessage(player, newStreak);
            }

            case ALREADY_CLAIMED -> {
                player.sendMessage(msg.get("prefix") + msg.get("reward-already-claimed"));
                SoundUtil.playClickSound(player, plugin);
            }

            case NOT_AVAILABLE -> {
                long cooldownLeft = rewardManager.getCooldownRemainingMillis(player);
                if (cooldownLeft > 0) {
                    player.sendMessage(msg.get("prefix") + "§cBu odul icin §e"
                            + TimeUtil.formatDuration(cooldownLeft) + " §cbeklemelisin.");
                } else {
                    player.sendMessage(msg.get("prefix") + msg.get("reward-not-available"));
                }
                SoundUtil.playClickSound(player, plugin);
            }

            case INVENTORY_FULL -> {
                player.sendMessage(msg.get("prefix") + msg.get("inventory-full"));
                SoundUtil.playClickSound(player, plugin);
            }

            case STREAK_EXPIRED -> {
                player.sendMessage(msg.get("prefix") + msg.get("streak-reset"));
                SoundUtil.playStreakResetSound(player, plugin);
                new DailyRewardsGUI(plugin).open(player, 0);
            }
        }

        plugin.getServer().getScheduler().runTaskLater(plugin, () -> claimCooldown.remove(uuid), 2L);
    }

    private void spawnClaimParticles(Player player) {
        if (!plugin.getConfig().getBoolean("effects.reward-claim.enabled", true)) return;
        String particleName = plugin.getConfig().getString("effects.reward-claim.particle", "VILLAGER_HAPPY");
        int count = plugin.getConfig().getInt("effects.reward-claim.count", 30);
        try {
            Particle particle = Particle.valueOf(particleName);
            player.getWorld().spawnParticle(particle, player.getLocation().add(0, 1, 0), count, 0.5, 0.5, 0.5, 0.0);
        } catch (IllegalArgumentException ignored) {}
    }

    private int findRewardIndex(int slot) {
        int[] slots = DailyRewardsGUI.getRewardSlots();
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == slot) return i;
        }
        return -1;
    }

    private boolean isOurGUI(InventoryView view) {
        if (view == null) return false;
        Inventory top = view.getTopInventory();
        return top != null && top.getHolder() instanceof GUIHolder;
    }
}
