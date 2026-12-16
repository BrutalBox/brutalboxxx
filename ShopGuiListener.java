package pl.brutalbox.sklep;

import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public final class ShopGuiListener implements Listener {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final BrutalSklepPlugin plugin;
    private final ShopManager manager;

    public ShopGuiListener(BrutalSklepPlugin plugin, ShopManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    public static void openShopMenu(BrutalSklepPlugin plugin, ShopManager manager, Player player) {
        String titleRaw = plugin.getConfig().getString("gui.title", "Sklep PvP");
        ShopHolder holder = new ShopHolder();
        Inventory inv = Bukkit.createInventory(holder, 54, MM.deserialize(titleRaw));
        holder.setInventory(inv);

        populateInventory(plugin, manager, player, inv);
        player.openInventory(inv);
    }

    private static void populateInventory(BrutalSklepPlugin plugin, ShopManager manager, Player player, Inventory inv) {
        ItemStack blueGlass = makePane(Material.BLUE_STAINED_GLASS_PANE, " ");
        ItemStack iceGlass = makePane(Material.LIGHT_BLUE_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 54; i++) {
            int row = i / 9;
            int col = i % 9;
            boolean border = row == 0 || row == 5 || col == 0 || col == 8;
            inv.setItem(i, border ? blueGlass : iceGlass);
        }

        Economy econ = plugin.getEconomy();
        double balance = econ != null ? econ.getBalance(player) : 0.0;

        for (ShopItem item : manager.getItems()) {
            if (item.slot() >= 0 && item.slot() < 54) {
                inv.setItem(item.slot(), manager.createShopDisplayIcon(item, balance));
            }
        }

        ItemStack wallet = new ItemStack(Material.EMERALD, 1);
        ItemMeta wMeta = wallet.getItemMeta();
        if (wMeta != null) {
            wMeta.displayName(MM.deserialize("<gradient:#38BDF8:#1D4ED8><bold>Twoje Pieniądze</bold></gradient>")
                    .decoration(TextDecoration.ITALIC, false));
            wMeta.lore(List.of(
                    MM.deserialize("<#94A3B8>▸ Stan konta: <#34D399>" + manager.formatPrice(balance)).decoration(TextDecoration.ITALIC, false),
                    MM.deserialize("<#94A3B8>▸ Kliknij przedmiot powyżej, aby kupić!").decoration(TextDecoration.ITALIC, false)
            ));
            wallet.setItemMeta(wMeta);
        }
        inv.setItem(49, wallet);
    }

    @EventHandler(ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof ShopHolder)) return;
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() != top) return;

        var opt = manager.findBySlot(event.getRawSlot());
        if (opt.isEmpty()) return;

        ShopItem item = opt.get();
        String prefix = plugin.getConfig().getString("messages.prefix", "");
        Economy econ = plugin.getEconomy();

        if (econ == null) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(MM.deserialize(prefix + plugin.getConfig().getString("messages.no-economy", "")));
            return;
        }

        double balance = econ.getBalance(player);
        if (balance < item.price()) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            String msg = plugin.getConfig().getString("messages.not-enough-money", "")
                    .replace("%price%", manager.formatPrice(item.price()))
                    .replace("%balance%", manager.formatPrice(balance));
            player.sendMessage(MM.deserialize(prefix + msg));
            return;
        }

        var response = econ.withdrawPlayer(player, item.price());
        if (!response.transactionSuccess()) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        manager.givePurchasedItem(player, item);
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.25f);
        String boughtMsg = plugin.getConfig().getString("messages.bought", "")
                .replace("%amount%", String.valueOf(item.amount()))
                .replace("%item%", item.name())
                .replace("%price%", manager.formatPrice(item.price()));
        player.sendMessage(MM.deserialize(prefix + boughtMsg));

        populateInventory(plugin, manager, player, top);
    }

    private static ItemStack makePane(Material mat, String name) {
        ItemStack pane = new ItemStack(mat, 1);
        ItemMeta meta = pane.getItemMeta();
        if (meta != null) {
            meta.displayName(MM.deserialize(name).decoration(TextDecoration.ITALIC, false));
            pane.setItemMeta(meta);
        }
        return pane;
    }

    private static final class ShopHolder implements InventoryHolder {
        private Inventory inventory;

        void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
