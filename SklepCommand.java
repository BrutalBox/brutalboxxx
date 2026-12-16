package pl.brutalbox.sklep;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

public final class SklepCommand implements CommandExecutor, TabCompleter {

    private final BrutalSklepPlugin plugin;
    private final ShopManager manager;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public SklepCommand(BrutalSklepPlugin plugin, ShopManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String prefix = plugin.getConfig().getString("messages.prefix", "");

        if (args.length > 0 && "reload".equalsIgnoreCase(args[0])) {
            if (!sender.hasPermission("brutalsklep.admin")) {
                sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.no-permission", "")));
                return true;
            }
            plugin.reloadConfig();
            manager.loadItems();
            sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.reloaded", "")));
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage("Ta komenda jest tylko dla graczy! Użyj /" + label + " reload w konsoli.");
            return true;
        }

        if (!player.hasPermission("brutalsklep.use")) {
            player.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.no-permission", "")));
            return true;
        }

        ShopGuiListener.openShopMenu(plugin, manager, player);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && sender.hasPermission("brutalsklep.admin")) {
            return List.of("reload");
        }
        return List.of();
    }
}
