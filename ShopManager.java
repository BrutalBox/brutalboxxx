package pl.brutalbox.sklep;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ShopManager {

    private final BrutalSklepPlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<Integer, ShopItem> itemsBySlot = new LinkedHashMap<>();

    public ShopManager(BrutalSklepPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadItems() {
        itemsBySlot.clear();
        var section = plugin.getConfig().getConfigurationSection("items");
        if (section == null) return;

        for (String id : section.getKeys(false)) {
            var sec = section.getConfigurationSection(id);
            if (sec == null) continue;

            Material mat = Material.matchMaterial(sec.getString("material", "GOLDEN_APPLE"));
            if (mat == null) mat = Material.GOLDEN_APPLE;

            int slot = sec.getInt("slot", 11);
            ShopItem item = new ShopItem(
                    id,
                    slot,
                    sec.getString("category", "walka"),
                    sec.getString("name", id),
                    sec.getString("description", ""),
                    mat,
                    Math.max(1, sec.getInt("amount", 1)),
                    Math.max(0.0, sec.getDouble("price", 100.0)),
                    sec.getString("potion-type", ""),
                    sec.getString("enchants", ""),
                    sec.getString("command", "")
            );
            itemsBySlot.put(slot, item);
        }
    }

    public List<ShopItem> getItems() {
        return List.copyOf(itemsBySlot.values());
    }

    public Optional<ShopItem> findBySlot(int slot) {
        return Optional.ofNullable(itemsBySlot.get(slot));
    }

    public String formatPrice(double amount) {
        String sym = plugin.getConfig().getString("gui.currency-symbol", "$");
        if (Math.abs(amount - Math.round(amount)) < 0.01) {
            return sym + String.format("%,d", Math.round(amount)).replace(',', ' ');
        }
        return sym + String.format("%.2f", amount);
    }

    public ItemStack createShopDisplayIcon(ShopItem item, double playerBalance) {
        ItemStack stack = createBaseStack(item);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<gradient:#38BDF8:#1D4ED8><bold>" + item.name()
                    + "</bold></gradient> <#94A3B8>(x" + item.amount() + ")").decoration(TextDecoration.ITALIC, false));

            boolean canAfford = playerBalance >= item.price();
            List<Component> lore = new ArrayList<>();
            if (!item.description().isBlank()) {
                lore.add(mm.deserialize("<#94A3B8>" + item.description()).decoration(TextDecoration.ITALIC, false));
            }
            lore.add(Component.empty());
            lore.add(mm.deserialize("<#94A3B8>▸ Ilość: <#E0F2FE>" + item.amount() + " szt.").decoration(TextDecoration.ITALIC, false));
            lore.add(mm.deserialize("<#94A3B8>▸ Cena: <#38BDF8>" + formatPrice(item.price())).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.empty());
            if (canAfford) {
                lore.add(mm.deserialize("<#34D399>▶ Kliknij, aby kupić teraz!").decoration(TextDecoration.ITALIC, false));
            } else {
                lore.add(mm.deserialize("<#EF4444>✖ Za mało pieniędzy (" + formatPrice(playerBalance) + ")").decoration(TextDecoration.ITALIC, false));
            }
            meta.lore(lore);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public void givePurchasedItem(Player player, ShopItem item) {
        if (item.command() != null && !item.command().isBlank()) {
            String cmd = item.command()
                    .replace("%player%", player.getName())
                    .replace("%amount%", String.valueOf(item.amount()));
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
            return;
        }
        ItemStack reward = createBaseStack(item);
        var leftover = player.getInventory().addItem(reward);
        for (ItemStack extra : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), extra);
        }
    }

    private ItemStack createBaseStack(ShopItem item) {
        ItemStack stack = new ItemStack(item.material(), item.amount());
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return stack;

        if (meta instanceof PotionMeta potionMeta && item.potionType() != null && !item.potionType().isBlank()) {
            try {
                PotionType pType = PotionType.valueOf(item.potionType().trim().toUpperCase());
                potionMeta.setBasePotionType(pType);
            } catch (IllegalArgumentException ignored) {
            }
        }

        if (item.material() == Material.FIREWORK_ROCKET && meta instanceof FireworkMeta fwMeta) {
            fwMeta.setPower(2);
        }

        if (item.enchants() != null && !item.enchants().isBlank()) {
            var registry = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT);
            for (String entry : item.enchants().split(",")) {
                String[] parts = entry.trim().split(":");
                if (parts.length == 2) {
                    try {
                        Enchantment ench = registry.get(NamespacedKey.minecraft(parts[0].trim().toLowerCase()));
                        int lvl = Integer.parseInt(parts[1].trim());
                        if (ench != null && lvl > 0) {
                            meta.addEnchant(ench, lvl, true);
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }

        stack.setItemMeta(meta);
        return stack;
    }
}
