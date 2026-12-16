package pl.brutalbox.sety;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public final class SetyCommand implements CommandExecutor, TabCompleter {

    private final BrutalSetyPlugin plugin;
    private final SetManager manager;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public SetyCommand(BrutalSetyPlugin plugin, SetManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String prefix = plugin.getConfig().getString("messages.prefix", "");

        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Użyj: /" + label + " give <gracz> <id|poziom> [all|head|chestplate|leggings|boots|sword|pickaxe|elytra]");
                return true;
            }
            if (!player.hasPermission("brutalsety.use")) {
                player.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.no-permission", "")));
                return true;
            }
            SetyGuiListener.openMainMenu(plugin, manager, player);
            return true;
        }

        String sub = args[0].toLowerCase();

        if ("reload".equals(sub)) {
            if (!sender.hasPermission("brutalsety.admin")) {
                sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.no-permission", "")));
                return true;
            }
            plugin.reloadConfig();
            manager.loadSets();
            sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.reloaded", "")));
            return true;
        }

        if ("list".equals(sub)) {
            sender.sendMessage(mm.deserialize(prefix + "<#E0F2FE>Lista 12 Świątecznych Setów:"));
            for (HolidaySetTier set : manager.getSets()) {
                sender.sendMessage(mm.deserialize("<#94A3B8>Poz. <#38BDF8>" + set.level() + " <#475569>| <#E0F2FE>" + set.id()
                        + " <#94A3B8>(" + set.characterName() + ")"));
            }
            return true;
        }

        if ("give".equals(sub) && args.length >= 3) {
            if (!sender.hasPermission("brutalsety.admin")) {
                sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.no-permission", "")));
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                String msg = plugin.getConfig().getString("messages.player-offline", "").replace("%player%", args[1]);
                sender.sendMessage(mm.deserialize(prefix + msg));
                return true;
            }
            var optSet = manager.findSet(args[2]);
            if (optSet.isEmpty()) {
                String msg = plugin.getConfig().getString("messages.set-not-found", "").replace("%set%", args[2]);
                sender.sendMessage(mm.deserialize(prefix + msg));
                return true;
            }
            String part = args.length >= 4 ? args[3].toLowerCase() : "all";
            if (!"all".equals(part) && !SetManager.PIECE_KEYS.contains(part)) {
                part = "all";
            }
            HolidaySetTier set = optSet.get();
            manager.giveSetToPlayer(target, set, part);

            String setLabel = "<gradient:" + set.gradientStart() + ":" + set.gradientEnd() + "><bold>"
                    + set.characterName() + " [" + set.level() + "/12]</bold></gradient>";
            sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.given-sender", "")
                    .replace("%set%", setLabel)
                    .replace("%part%", part)
                    .replace("%player%", target.getName())));
            target.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.given-target", "")
                    .replace("%set%", setLabel)));
            return true;
        }

        sender.sendMessage(mm.deserialize(prefix + "<#94A3B8>Użycie: <#38BDF8>/" + label + " <give|list|reload>"));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("give", "list", "reload").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .toList();
        }
        if (args.length == 2 && "give".equalsIgnoreCase(args[0])) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase()))
                    .toList();
        }
        if (args.length == 3 && "give".equalsIgnoreCase(args[0])) {
            List<String> ids = new ArrayList<>();
            for (HolidaySetTier set : manager.getSets()) {
                ids.add(set.id());
            }
            return ids.stream().filter(s -> s.startsWith(args[2].toLowerCase())).toList();
        }
        if (args.length == 4 && "give".equalsIgnoreCase(args[0])) {
            List<String> parts = new ArrayList<>();
            parts.add("all");
            parts.addAll(SetManager.PIECE_KEYS);
            return parts.stream().filter(s -> s.startsWith(args[3].toLowerCase())).toList();
        }
        return List.of();
    }
}
