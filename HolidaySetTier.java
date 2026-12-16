package pl.brutalbox.sety;

import org.bukkit.Material;

public record HolidaySetTier(
        String id,
        int level,
        int guiSlot,
        String characterName,
        String displayName,
        String gradientStart,
        String gradientEnd,
        String leatherColorHex,
        String headTexture,
        String headOwner,
        Material swordMaterial,
        Material pickaxeMaterial,
        double armorTotal,
        double armorToughness,
        double knockbackResistance,
        double bonusHealth,
        double swordDamage,
        int protectionLevel,
        int sharpnessLevel,
        int efficiencyLevel,
        int fortuneLevel,
        boolean unbreakable
) {
}
