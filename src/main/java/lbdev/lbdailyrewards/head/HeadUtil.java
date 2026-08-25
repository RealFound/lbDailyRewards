package lbdev.lbdailyrewards.head;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import lbdev.lbdailyrewards.LbDailyRewards;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.UUID;

public class HeadUtil {

    private HeadUtil() {}

    public static ItemStack createHead(String base64Value) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD, 1);
        if (base64Value == null || base64Value.isBlank()) return head;

        SkullMeta meta = (SkullMeta) head.getItemMeta();
        if (meta == null) return head;

        PlayerProfile profile = Bukkit.createProfile(UUID.randomUUID(), "lbDailyRewards");
        profile.setProperty(new ProfileProperty("textures", base64Value));
        meta.setPlayerProfile(profile);

        head.setItemMeta(meta);
        return head;
    }

    public static ItemStack createHeadFromConfig(String configPath) {
        String value = LbDailyRewards.getInstance().getConfig().getString(configPath, "");
        return createHead(value);
    }

    public static ItemStack getAvailableHead()  { return createHeadFromConfig("heads.available"); }
    public static ItemStack getClaimedHead()    { return createHeadFromConfig("heads.claimed"); }
    public static ItemStack getLockedHead()     { return createHeadFromConfig("heads.locked"); }
    public static ItemStack getCloseHead()      { return createHeadFromConfig("heads.close"); }
    public static ItemStack getStreakInfoHead() { return createHeadFromConfig("heads.streak-info"); }
}
