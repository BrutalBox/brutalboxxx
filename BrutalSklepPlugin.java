package pl.brutalbox.sklep;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public final class BrutalSklepPlugin extends JavaPlugin {

    private Economy economy;
    private ShopManager shopManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        setupEconomy();

        this.shopManager = new ShopManager(this);
        this.shopManager.loadItems();

        var cmd = getCommand("sklep");
        if (cmd != null) {
            var executor = new SklepCommand(this, shopManager);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        Bukkit.getPluginManager().registerEvents(new ShopGuiListener(this, shopManager), this);
        getLogger().info("Uruchomiono " + getName() + " z " + shopManager.getItems().size() + " przedmiotami PvP (Paper 26.4)!");
    }

    public boolean setupEconomy() {
        if (Bukkit.getPluginManager().getPlugin("Vault") == null) {
            getLogger().warning("Brak pluginu Vault — zakupy nie będą działać!");
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            getLogger().warning("Brak dostawcy ekonomii (np. EssentialsX) w Vault!");
            return false;
        }
        this.economy = rsp.getProvider();
        return this.economy != null;
    }

    public Economy getEconomy() {
        if (economy == null) {
            setupEconomy();
        }
        return economy;
    }

    public ShopManager getShopManager() {
        return shopManager;
    }
}
