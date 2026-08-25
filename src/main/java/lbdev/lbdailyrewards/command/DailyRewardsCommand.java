package lbdev.lbdailyrewards.command;

import lbdev.lbdailyrewards.LbDailyRewards;
import lbdev.lbdailyrewards.gui.DailyRewardsGUI;
import lbdev.lbdailyrewards.notification.NotificationManager;
import lbdev.lbdailyrewards.player.PlayerDataManager;
import lbdev.lbdailyrewards.reward.Reward;
import lbdev.lbdailyrewards.reward.RewardManager;
import lbdev.lbdailyrewards.reward.RewardType;
import lbdev.lbdailyrewards.util.MessageUtil;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class DailyRewardsCommand implements CommandExecutor, TabCompleter {

    private final LbDailyRewards plugin;
    private final PlayerDataManager playerDataManager;
    private final RewardManager rewardManager;
    @SuppressWarnings("unused")
    private final NotificationManager notificationManager;

    public DailyRewardsCommand(LbDailyRewards plugin, PlayerDataManager playerDataManager,
                                RewardManager rewardManager, NotificationManager notificationManager) {
        this.plugin = plugin;
        this.playerDataManager = playerDataManager;
        this.rewardManager = rewardManager;
        this.notificationManager = notificationManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        MessageUtil msg = plugin.getMessageUtil();

        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(msg.get("prefix") + "§cSadece oyuncular bu komutu kullanabilir.");
                return true;
            }
            if (!player.hasPermission("dailyrewards.use")) {
                player.sendMessage(msg.get("prefix") + msg.get("no-permission"));
                return true;
            }
            new DailyRewardsGUI(plugin).open(player, 0);
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {

            case "reload" -> {
                if (!sender.hasPermission("dailyrewards.reload")) {
                    sender.sendMessage(msg.get("prefix") + msg.get("no-permission"));
                    return true;
                }
                plugin.reload();
                sender.sendMessage(msg.get("prefix") + msg.get("reloaded"));
            }

            case "reset" -> {
                if (!sender.hasPermission("dailyrewards.admin")) {
                    sender.sendMessage(msg.get("prefix") + msg.get("no-permission"));
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(msg.get("prefix") + "§cKullanim: /" + label + " reset <oyuncu>");
                    return true;
                }
                OfflinePlayer target = findOfflinePlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(msg.get("prefix") + msg.get("player-not-found").replace("%player%", args[1]));
                    return true;
                }
                playerDataManager.hardReset(target.getUniqueId());
                sender.sendMessage(msg.get("prefix") + msg.get("admin-reset-success").replace("%player%", args[1]));
                Player online = plugin.getServer().getPlayer(target.getUniqueId());
                if (online != null && online.isOnline()) {
                    online.sendMessage(msg.get("prefix") + msg.get("streak-reset"));
                }
                plugin.getLogger().info("[Reset] " + sender.getName() + " -> " + args[1] + " (" + target.getUniqueId() + ")");
            }

            case "give" -> {
                if (!sender.hasPermission("dailyrewards.admin")) {
                    sender.sendMessage(msg.get("prefix") + msg.get("no-permission"));
                    return true;
                }
                if (args.length < 3) {
                    sender.sendMessage(msg.get("prefix") + "§cKullanim: /" + label + " give <oyuncu> <gun>");
                    return true;
                }
                Player target = plugin.getServer().getPlayer(args[1]);
                if (target == null || !target.isOnline()) {
                    sender.sendMessage(msg.get("prefix") + msg.get("player-not-found").replace("%player%", args[1]));
                    return true;
                }
                int day;
                try {
                    day = Integer.parseInt(args[2]);
                } catch (NumberFormatException e) {
                    sender.sendMessage(msg.get("prefix") + msg.get("invalid-day").replace("%day%", args[2]));
                    return true;
                }
                RewardType type = rewardManager.getRewardType(target);
                int maxDay = rewardManager.getMaxDay(type);
                if (day < 1 || day > maxDay) {
                    sender.sendMessage(msg.get("prefix") + msg.get("invalid-day").replace("%day%", String.valueOf(day)));
                    return true;
                }
                Reward reward = rewardManager.getReward(type, day);
                if (reward == null) {
                    sender.sendMessage(msg.get("prefix") + msg.get("invalid-day").replace("%day%", String.valueOf(day)));
                    return true;
                }
                for (String cmdStr : reward.getCommands()) {
                    plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(),
                            cmdStr.replace("%player%", target.getName())
                                  .replace("%uuid%", target.getUniqueId().toString()));
                }
                sender.sendMessage(msg.get("prefix") + msg.get("admin-give-success")
                        .replace("%player%", target.getName())
                        .replace("%day%", String.valueOf(day)));
                sender.sendMessage(msg.get("prefix") + msg.get("admin-give-streak-note"));
                target.sendMessage(msg.get("prefix") + "§eYonetici tarafindan §aGun " + day + " §eodulun verildi.");
                plugin.getLogger().info("[Give] " + sender.getName() + " -> " + target.getName() + " gun=" + day);
            }

            default -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(msg.get("prefix") + "§cKullanim: /dailyrewards [reload|reset|give]");
                    return true;
                }
                if (!player.hasPermission("dailyrewards.use")) {
                    player.sendMessage(msg.get("prefix") + msg.get("no-permission"));
                    return true;
                }
                new DailyRewardsGUI(plugin).open(player, 0);
            }
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            List<String> subs = new ArrayList<>();
            subs.add("reload");
            if (sender.hasPermission("dailyrewards.admin")) {
                subs.add("reset");
                subs.add("give");
            }
            String partial = args[0].toLowerCase();
            for (String s : subs) {
                if (s.startsWith(partial)) completions.add(s);
            }
            return completions;
        }

        if (args.length == 2 && sender.hasPermission("dailyrewards.admin")) {
            String sub = args[0].toLowerCase();
            if (sub.equals("reset") || sub.equals("give")) {
                String partial = args[1].toLowerCase();
                for (Player p : plugin.getServer().getOnlinePlayers()) {
                    if (p.getName().toLowerCase().startsWith(partial)) completions.add(p.getName());
                }
            }
            return completions;
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("give") && sender.hasPermission("dailyrewards.admin")) {
            int max = rewardManager.getMaxDay(RewardType.NORMAL);
            for (int i = 1; i <= max; i++) completions.add(String.valueOf(i));
        }

        return completions;
    }

    @SuppressWarnings("deprecation")
    private OfflinePlayer findOfflinePlayer(String name) {
        Player online = plugin.getServer().getPlayer(name);
        if (online != null) return online;
        for (OfflinePlayer op : plugin.getServer().getOfflinePlayers()) {
            if (op.getName() != null && op.getName().equalsIgnoreCase(name)) return op;
        }
        return null;
    }
}
