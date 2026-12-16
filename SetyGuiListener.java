package pl.brutalbox.sety;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public final class SetyGuiListener implements Listener {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final BrutalSetyPlugin plugin;
    private final SetManager manager;

    public SetyGuiListener(BrutalSetyPlugin plugin, SetManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    public static void openMainMenu(BrutalSetyPlugin plugin, SetManager manager, Player player) {
        String titleRaw = plugin.getConfig().getString("gui.title", "Świąteczne Sety");
        MainMenuHolder holder = new MainMenuHolder();
        Inventory inv = Bukkit.createInventory(holder, 54, MM.deserialize(titleRaw));
        holder.setInventory(inv);

        ItemStack blueGlass = makePane(Material.BLUE_STAINED_GLASS_PANE, " ");
        ItemStack iceGlass = makePane(Material.LIGHT_BLUE_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 54; i++) {
            int row = i / 9;
            int col = i % 9;
            boolean border = row == 0 || row == 5 || col == 0 || col == 8;
            inv.setItem(i, border ? blueGlass : iceGlass);
        }

        boolean admin = player.hasPermission("brutalsety.admin");
        for (HolidaySetTier set : manager.getSets()) {
            if (set.guiSlot() >= 0 && set.guiSlot() < 54) {
                inv.setItem(set.guiSlot(), manager.createMenuIcon(set, admin));
            }
        }

        ItemStack info = new ItemStack(Material.NETHER_STAR);
        ItemMeta infoMeta = info.getItemMeta();
        if (infoMeta != null) {
            infoMeta.displayName(MM.deserialize("<gradient:#38BDF8:#1D4ED8><bold>❄ Kolekcja Świąteczna BrutalBox</bold></gradient>")
                    .decoration(TextDecoration.ITALIC, false));
            infoMeta.lore(List.of(
                    MM.deserialize("<#94A3B8>▸ 12 poziomów unikalnych zestawów świątecznych").decoration(TextDecoration.ITALIC, false),
                    MM.deserialize("<#94A3B8>▸ Główki postaci + Skórzana Zbroja + Miecz + Kilof + Elytra").decoration(TextDecoration.ITALIC, false),
                    MM.deserialize("<#34D399>▸ Każdy element jest w 100% niezniszczalny").decoration(TextDecoration.ITALIC, false)
            ));
            info.setItemMeta(infoMeta);
        }
        inv.setItem(49, info);

        player.openInventory(inv);
    }

    public static void openDetailMenu(BrutalSetyPlugin plugin, SetManager manager, Player player, HolidaySetTier set) {
        DetailMenuHolder holder = new DetailMenuHolder(set.id());
        Component title = MM.deserialize("<gradient:" + set.gradientStart() + ":" + set.gradientEnd() + "><bold>Set "
                + set.characterName() + " [" + set.level() + "/12]</bold></gradient>");
        Inventory inv = Bukkit.createInventory(holder, 27, title);
        holder.setInventory(inv);

        ItemStack glass = makePane(Material.BLUE_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 27; i++) {
            inv.setItem(i, glass);
        }

        List<ItemStack> pieces = manager.createFullSet(set);
        int[] slots = {10, 11, 12, 13, 14, 15, 16};
        for (int i = 0; i < pieces.size() && i < slots.length; i++) {
            inv.setItem(slots[i], pieces.get(i));
        }

        inv.setItem(22, makeAction(Material.ARROW, "<#94A3B8>← Powrót do 12 Zestawów"));
        if (player.hasPermission("brutalsety.admin")) {
            inv.setItem(26, makeAction(Material.EMERALD_BLOCK, "<#34D399>✔ Odbierz cały zestaw (" + set.characterName() + ")"));
        }

        player.openInventory(inv);
    }

    @EventHandler(ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        InventoryHolder holder = top.getHolder();
        if (!(holder instanceof MainMenuHolder) && !(holder instanceof DetailMenuHolder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() != top) return;

        int slot = event.getRawSlot();
        if (holder instanceof MainMenuHolder) {
            var opt = manager.findByGuiSlot(slot);
            if (opt.isEmpty()) return;
            HolidaySetTier set = opt.get();
            if (event.isLeftClick() && player.hasPermission("brutalsety.admin")) {
                manager.giveSetToPlayer(player, set, "all");
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.2f);
                String prefix = plugin.getConfig().getString("messages.prefix", "");
                String label = "<gradient:" + set.gradientStart() + ":" + set.gradientEnd() + "><bold>" + set.characterName() + "</bold></gradient>";
                player.sendMessage(MM.deserialize(prefix + plugin.getConfig().getString("messages.given-target", "").replace("%set%", label)));
            } else {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.1f);
                openDetailMenu(plugin, manager, player, set);
            }
            return;
        }

        if (holder instanceof DetailMenuHolder detail) {
            var opt = manager.findSet(detail.setId);
            if (opt.isEmpty()) return;
            HolidaySetTier set = opt.get();
            if (slot == 22) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.0f);
                openMainMenu(plugin, manager, player);
                return;
            }
            if (slot == 26 && player.hasPermission("brutalsety.admin")) {
                manager.giveSetToPlayer(player, set, "all");
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.2f);
                return;
            }
            if (slot >= 10 && slot <= 16 && player.hasPermission("brutalsety.admin")) {
                String part = SetManager.PIECE_KEYS.get(slot - 10);
                manager.giveSetToPlayer(player, set, part);
                player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.8f, 1.2f);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onItemDamage(PlayerItemDamageEvent event) {
        if (manager.isSetyItem(event.getItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onHeadPlace(BlockPlaceEvent event) {
        if (manager.isSetyHead(event.getItemInHand())) {
            event.setCancelled(true);
            String prefix = plugin.getConfig().getString("messages.prefix", "");
            String msg = plugin.getConfig().getString("messages.head-cannot-place", "");
            event.getPlayer().sendMessage(MM.deserialize(prefix + msg));
        }
    }

    @EventHandler
    public void onHeadRightClick(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack inHand = player.getInventory().getItemInMainHand();
        if (!manager.isSetyHead(inHand)) return;

        event.setCancelled(true);
        ItemStack helmet = player.getInventory().getHelmet();
        if (helmet == null || helmet.getType().isAir()) {
            ItemStack single = inHand.clone();
            single.setAmount(1);
            player.getInventory().setHelmet(single);
            if (inHand.getAmount() > 1) {
                inHand.setAmount(inHand.getAmount() - 1);
            } else {
                player.getInventory().setItemInMainHand(null);
            }
            player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_LEATHER, 1.0f, 1.1f);
            String id = manager.getSetIdFromHead(single);
            var opt = manager.findSet(id);
            String prefix = plugin.getConfig().getString("messages.prefix", "");
            String setName = opt.map(s -> "<gradient:" + s.gradientStart() + ":" + s.gradientEnd() + "><bold>" + s.characterName() + "</bold></gradient>").orElse("Świąteczną");
            player.sendMessage(MM.deserialize(prefix + plugin.getConfig().getString("messages.head-equipped", "").replace("%set%", setName)));
        }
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

    private static ItemStack makeAction(Material mat, String name) {
        ItemStack item = new ItemStack(mat, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(MM.deserialize(name).decoration(TextDecoration.ITALIC, false));
            item.setItemMeta(meta);
        }
        return item;
    }

    private static final class MainMenuHolder implements InventoryHolder {
        private Inventory inventory;

        void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private static final class DetailMenuHolder implements InventoryHolder {
        private final String setId;
        private Inventory inventory;

        DetailMenuHolder(String setId) {
            this.setId = setId;
        }

        void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
