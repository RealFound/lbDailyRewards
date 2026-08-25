package lbdev.lbdailyrewards.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class ItemBuilder {

    private final ItemStack item;
    private final ItemMeta meta;

    public ItemBuilder(Material material, int amount) {
        this.item = new ItemStack(material, Math.max(1, amount));
        this.meta = item.getItemMeta();
    }

    public ItemBuilder(ItemStack base) {
        this.item = base.clone();
        this.meta = this.item.getItemMeta();
    }

    public ItemBuilder displayName(String ampersandText) {
        if (meta != null && ampersandText != null) {
            meta.displayName(noItalic(ampersandText));
        }
        return this;
    }

    public ItemBuilder lore(List<String> lines) {
        if (meta != null && lines != null) {
            List<Component> components = new ArrayList<>();
            for (String line : lines) {
                components.add(noItalic(line));
            }
            meta.lore(components);
        }
        return this;
    }

    public ItemBuilder loreLine(String line) {
        if (meta != null && line != null) {
            List<Component> current = meta.lore();
            List<Component> updated = current != null ? new ArrayList<>(current) : new ArrayList<>();
            updated.add(noItalic(line));
            meta.lore(updated);
        }
        return this;
    }

    public ItemBuilder customModelData(int data) {
        if (meta != null) meta.setCustomModelData(data);
        return this;
    }

    public ItemStack build() {
        if (meta != null) item.setItemMeta(meta);
        return item;
    }

    public static Component noItalic(String ampersandText) {
        return LegacyComponentSerializer.legacyAmpersand()
                .deserialize(ampersandText)
                .decoration(TextDecoration.ITALIC, false);
    }

    public static Component noItalicSection(String sectionText) {
        return LegacyComponentSerializer.legacySection()
                .deserialize(sectionText)
                .decoration(TextDecoration.ITALIC, false);
    }
}
