package pl.brutalbox.sety;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public final class BrutalSetyPlugin extends JavaPlugin {

    private SetManager setManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.setManager = new SetManager(this);
        this.setManager.loadSets();

        var cmd = getCommand("sety");
        if (cmd != null) {
            var executor = new SetyCommand(this, setManager);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        Bukkit.getPluginManager().registerEvents(new SetyGuiListener(this, setManager), this);
        getLogger().info("Uruchomiono " + getName() + " z " + setManager.getSets().size() + " świątecznymi setami (Paper 26.4)!");
    }

    public SetManager getSetManager() {
        return setManager;
    }
}
