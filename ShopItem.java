package pl.brutalbox.sklep;

import org.bukkit.Material;

public record ShopItem(
        String id,
        int slot,
        String category,
        String name,
        String description,
        Material material,
        int amount,
        double price,
        String potionType,
        String enchants,
        String command
) {
}
