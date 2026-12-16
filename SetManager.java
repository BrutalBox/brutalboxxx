package pl.brutalbox.sety;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class SetManager {

    public static final List<String> PIECE_KEYS = List.of(
            "head", "chestplate", "leggings", "boots", "sword", "pickaxe", "elytra"
    );

    private final BrutalSetyPlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final NamespacedKey itemTagKey;
    private final NamespacedKey headFlagKey;
    private final Map<String, HolidaySetTier> sets = new LinkedHashMap<>();

    public SetManager(BrutalSetyPlugin plugin) {
        this.plugin = plugin;
        this.itemTagKey = new NamespacedKey(plugin, "brutalsety_item");
        this.headFlagKey = new NamespacedKey(plugin, "brutalsety_head");
    }

    public void loadSets() {
        sets.clear();
        var section = plugin.getConfig().getConfigurationSection("sets");
        if (section == null) return;

        for (String id : section.getKeys(false)) {
            var sec = section.getConfigurationSection(id);
            if (sec == null) continue;

            Material swordMat = Material.matchMaterial(sec.getString("sword-material", "DIAMOND_SWORD"));
            Material pickMat = Material.matchMaterial(sec.getString("pickaxe-material", "DIAMOND_PICKAXE"));
            if (swordMat == null) swordMat = Material.DIAMOND_SWORD;
            if (pickMat == null) pickMat = Material.DIAMOND_PICKAXE;

            sets.put(id.toLowerCase(), new HolidaySetTier(
                    id.toLowerCase(),
                    sec.getInt("level", 1),
                    sec.getInt("gui-slot", 10),
                    sec.getString("character-name", id),
                    sec.getString("display-name", id),
                    sec.getString("gradient-start", "#38BDF8"),
                    sec.getString("gradient-end", "#1D4ED8"),
                    sec.getString("leather-color", "#38BDF8"),
                    sec.getString("head-texture", ""),
                    sec.getString("head-owner", ""),
                    swordMat,
                    pickMat,
                    sec.getDouble("armor-total", 20.0),
                    sec.getDouble("armor-toughness", 8.0),
                    sec.getDouble("knockback-resistance", 0.0),
                    sec.getDouble("bonus-health", 0.0),
                    sec.getDouble("sword-damage", 10.0),
                    sec.getInt("protection-level", 4),
                    sec.getInt("sharpness-level", 5),
                    sec.getInt("efficiency-level", 5),
                    sec.getInt("fortune-level", 3),
                    sec.getBoolean("unbreakable", true)
            ));
        }
    }

    public List<HolidaySetTier> getSets() {
        return List.copyOf(sets.values());
    }

    public Optional<HolidaySetTier> findSet(String query) {
        if (query == null) return Optional.empty();
        String key = query.trim().toLowerCase();
        if (sets.containsKey(key)) {
            return Optional.of(sets.get(key));
        }
        try {
            int lvl = Integer.parseInt(key);
            return sets.values().stream().filter(s -> s.level() == lvl).findFirst();
        } catch (NumberFormatException ignored) {
            return Optional.empty();
        }
    }

    public Optional<HolidaySetTier> findByGuiSlot(int slot) {
        return sets.values().stream().filter(s -> s.guiSlot() == slot).findFirst();
    }

    public boolean isSetyItem(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(itemTagKey, PersistentDataType.STRING);
    }

    public boolean isSetyHead(ItemStack item) {
        if (item == null || item.getType() != Material.PLAYER_HEAD || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(headFlagKey, PersistentDataType.BYTE);
    }

    public String getSetIdFromHead(ItemStack item) {
        if (!isSetyItem(item)) return null;
        String val = item.getItemMeta().getPersistentDataContainer().get(itemTagKey, PersistentDataType.STRING);
        if (val == null) return null;
        int colon = val.indexOf(':');
        return colon > 0 ? val.substring(0, colon) : val;
    }

    public Component formatGradientName(HolidaySetTier set) {
        return mm.deserialize("<gradient:" + set.gradientStart() + ":" + set.gradientEnd() + "><bold>"
                + set.displayName() + "</bold></gradient>").decoration(TextDecoration.ITALIC, false);
    }

    public ItemStack createMenuIcon(HolidaySetTier set, boolean admin) {
        ItemStack head = createHeadBase(set);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize(
                    "<#7DD3FC>❄ <gradient:" + set.gradientStart() + ":" + set.gradientEnd() + "><bold>Set "
                            + set.characterName() + "</bold></gradient> <#94A3B8>[Poz. " + set.level() + "/12]"
            ).decoration(TextDecoration.ITALIC, false));

            List<Component> lore = new ArrayList<>();
            lore.add(mm.deserialize("<#64748B>Świąteczna Kolekcja BoxPvP BrutalBox").decoration(TextDecoration.ITALIC, false));
            lore.add(Component.empty());
            lore.add(mm.deserialize("<#94A3B8>▸ Skład: <#E0F2FE>Główka, Skórzana Zbroja (x3), Miecz, Kilof, Elytra").decoration(TextDecoration.ITALIC, false));
            lore.add(mm.deserialize("<#94A3B8>▸ Pancerz łącznie: <#38BDF8>+" + formatNum(set.armorTotal()) + " Ochrony").decoration(TextDecoration.ITALIC, false));
            lore.add(mm.deserialize("<#94A3B8>▸ Wytrzymałość Pancerza: <#38BDF8>+" + formatNum(set.armorToughness())).decoration(TextDecoration.ITALIC, false));
            if (set.bonusHealth() > 0) {
                lore.add(mm.deserialize("<#94A3B8>▸ Dodatkowe HP: <#F472B6>+" + formatNum(set.bonusHealth()) + " ❤").decoration(TextDecoration.ITALIC, false));
            }
            lore.add(mm.deserialize("<#94A3B8>▸ Obrażenia Miecza: <#38BDF8>" + formatNum(set.swordDamage()) + " DMG <#94A3B8>(Ostrość " + set.sharpnessLevel() + ")").decoration(TextDecoration.ITALIC, false));
            lore.add(mm.deserialize("<#94A3B8>▸ Ochrona / Wydajność: <#7DD3FC>Prot " + set.protectionLevel() + " <#94A3B8>| <#7DD3FC>Eff " + set.efficiencyLevel()).decoration(TextDecoration.ITALIC, false));
            lore.add(mm.deserialize("<#94A3B8>▸ Wytrzymałość: <#34D399>Niezniszczalny (∞)").decoration(TextDecoration.ITALIC, false));
            lore.add(Component.empty());
            if (admin) {
                lore.add(mm.deserialize("<#38BDF8>▶ Lewy klik: <#E0F2FE>Odbierz cały zestaw (7 itemów)").decoration(TextDecoration.ITALIC, false));
                lore.add(mm.deserialize("<#7DD3FC>▶ Prawy klik: <#94A3B8>Podgląd elementów zestawu").decoration(TextDecoration.ITALIC, false));
            } else {
                lore.add(mm.deserialize("<#38BDF8>▶ Kliknij: <#E0F2FE>Zobacz wszystkie 7 elementów").decoration(TextDecoration.ITALIC, false));
            }
            meta.lore(lore);
            head.setItemMeta(meta);
        }
        return head;
    }

    public List<ItemStack> createFullSet(HolidaySetTier set) {
        List<ItemStack> list = new ArrayList<>(7);
        for (String key : PIECE_KEYS) {
            list.add(createPiece(set, key));
        }
        return list;
    }

    public void giveSetToPlayer(Player target, HolidaySetTier set, String part) {
        if ("all".equalsIgnoreCase(part)) {
            for (ItemStack item : createFullSet(set)) {
                giveOrDrop(target, item);
            }
            return;
        }
        ItemStack single = createPiece(set, part);
        if (single != null) {
            giveOrDrop(target, single);
        }
    }

    private void giveOrDrop(Player player, ItemStack item) {
        var leftover = player.getInventory().addItem(item);
        for (ItemStack extra : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), extra);
        }
    }

    public ItemStack createPiece(HolidaySetTier set, String partRaw) {
        String part = partRaw == null ? "head" : partRaw.toLowerCase();
        var enchantRegistry = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT);
        var attrRegistry = RegistryAccess.registryAccess().getRegistry(RegistryKey.ATTRIBUTE);

        Enchantment prot = enchantRegistry.get(NamespacedKey.minecraft("protection"));
        Enchantment thorns = enchantRegistry.get(NamespacedKey.minecraft("thorns"));
        Enchantment resp = enchantRegistry.get(NamespacedKey.minecraft("respiration"));
        Enchantment aqua = enchantRegistry.get(NamespacedKey.minecraft("aqua_affinity"));
        Enchantment feather = enchantRegistry.get(NamespacedKey.minecraft("feather_falling"));
        Enchantment depth = enchantRegistry.get(NamespacedKey.minecraft("depth_strider"));
        Enchantment sharp = enchantRegistry.get(NamespacedKey.minecraft("sharpness"));
        Enchantment fire = enchantRegistry.get(NamespacedKey.minecraft("fire_aspect"));
        Enchantment sweeping = enchantRegistry.get(NamespacedKey.minecraft("sweeping_edge"));
        Enchantment looting = enchantRegistry.get(NamespacedKey.minecraft("looting"));
        Enchantment eff = enchantRegistry.get(NamespacedKey.minecraft("efficiency"));
        Enchantment fortune = enchantRegistry.get(NamespacedKey.minecraft("fortune"));

        Attribute armorAttr = attrRegistry.get(NamespacedKey.minecraft("armor"));
        Attribute toughnessAttr = attrRegistry.get(NamespacedKey.minecraft("armor_toughness"));
        Attribute kbAttr = attrRegistry.get(NamespacedKey.minecraft("knockback_resistance"));
        Attribute healthAttr = attrRegistry.get(NamespacedKey.minecraft("max_health"));
        Attribute dmgAttr = attrRegistry.get(NamespacedKey.minecraft("attack_damage"));
        Attribute spdAttr = attrRegistry.get(NamespacedKey.minecraft("attack_speed"));

        ItemStack stack;
        String pieceTitle;
        switch (part) {
            case "head" -> {
                stack = createHeadBase(set);
                pieceTitle = "❄ Główka " + set.displayName();
            }
            case "chestplate" -> {
                stack = createDyedLeather(Material.LEATHER_CHESTPLATE, set.leatherColorHex());
                pieceTitle = "❄ Zbroja " + set.displayName();
            }
            case "leggings" -> {
                stack = createDyedLeather(Material.LEATHER_LEGGINGS, set.leatherColorHex());
                pieceTitle = "❄ Spodnie " + set.displayName();
            }
            case "boots" -> {
                stack = createDyedLeather(Material.LEATHER_BOOTS, set.leatherColorHex());
                pieceTitle = "❄ Buty " + set.displayName();
            }
            case "sword" -> {
                stack = new ItemStack(set.swordMaterial(), 1);
                pieceTitle = "⚔ Miecz " + set.displayName();
            }
            case "pickaxe" -> {
                stack = new ItemStack(set.pickaxeMaterial(), 1);
                pieceTitle = "⛏ Kilof " + set.displayName();
            }
            case "elytra" -> {
                stack = new ItemStack(Material.ELYTRA, 1);
                pieceTitle = "✦ Elytra " + set.displayName();
            }
            default -> {
                return null;
            }
        }

        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return stack;

        meta.displayName(mm.deserialize(
                "<gradient:" + set.gradientStart() + ":" + set.gradientEnd() + "><bold>"
                        + pieceTitle + "</bold></gradient> <#94A3B8>[Poz. " + set.level() + "/12]"
        ).decoration(TextDecoration.ITALIC, false));

        if (set.unbreakable()) {
            meta.setUnbreakable(true);
        }

        List<Component> lore = new ArrayList<>();
        lore.add(mm.deserialize("<#64748B>Świąteczny Zestaw BoxPvP · BrutalBox").decoration(TextDecoration.ITALIC, false));
        lore.add(mm.deserialize("<#94A3B8>▸ Postać: <#E0F2FE>" + set.characterName() + " <#94A3B8>(Poziom <#38BDF8>" + set.level() + "/12<#94A3B8>)").decoration(TextDecoration.ITALIC, false));
        lore.add(mm.deserialize("<#94A3B8>▸ Wytrzymałość: <#34D399>Niezniszczalny (∞)").decoration(TextDecoration.ITALIC, false));

        if ("head".equals(part) || "chestplate".equals(part) || "leggings".equals(part) || "boots".equals(part) || "elytra".equals(part)) {
            if (prot != null) meta.addEnchant(prot, set.protectionLevel(), true);
            if (set.level() >= 6 && thorns != null && !"elytra".equals(part)) {
                meta.addEnchant(thorns, Math.min(3, 1 + (set.level() - 6) / 3), true);
            }

            EquipmentSlotGroup slotGroup = switch (part) {
                case "head" -> EquipmentSlotGroup.HEAD;
                case "chestplate", "elytra" -> EquipmentSlotGroup.CHEST;
                case "leggings" -> EquipmentSlotGroup.LEGS;
                default -> EquipmentSlotGroup.FEET;
            };

            double weight = switch (part) {
                case "head" -> 0.18;
                case "chestplate" -> 0.34;
                case "elytra" -> 0.30;
                case "leggings" -> 0.28;
                default -> 0.20;
            };

            double pieceArmor = Math.round(set.armorTotal() * weight * 10.0) / 10.0;
            double pieceTough = Math.round(set.armorToughness() * weight * 10.0) / 10.0;
            double pieceKb = Math.round(set.knockbackResistance() * 0.25 * 100.0) / 100.0;

            if (armorAttr != null && pieceArmor > 0) {
                meta.addAttributeModifier(armorAttr, new AttributeModifier(
                        new NamespacedKey(plugin, set.id() + "_" + part + "_armor"),
                        pieceArmor, AttributeModifier.Operation.ADD_NUMBER, slotGroup));
            }
            if (toughnessAttr != null && pieceTough > 0) {
                meta.addAttributeModifier(toughnessAttr, new AttributeModifier(
                        new NamespacedKey(plugin, set.id() + "_" + part + "_tough"),
                        pieceTough, AttributeModifier.Operation.ADD_NUMBER, slotGroup));
            }
            if (kbAttr != null && pieceKb > 0 && !"elytra".equals(part)) {
                meta.addAttributeModifier(kbAttr, new AttributeModifier(
                        new NamespacedKey(plugin, set.id() + "_" + part + "_kb"),
                        pieceKb, AttributeModifier.Operation.ADD_NUMBER, slotGroup));
            }
            if ("head".equals(part)) {
                if (resp != null) meta.addEnchant(resp, 3, true);
                if (aqua != null) meta.addEnchant(aqua, 1, true);
                if (healthAttr != null && set.bonusHealth() > 0) {
                    meta.addAttributeModifier(healthAttr, new AttributeModifier(
                            new NamespacedKey(plugin, set.id() + "_head_hp"),
                            set.bonusHealth(), AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.HEAD));
                    lore.add(mm.deserialize("<#94A3B8>▸ Bonus życia: <#F472B6>+" + formatNum(set.bonusHealth()) + " HP").decoration(TextDecoration.ITALIC, false));
                }
                meta.getPersistentDataContainer().set(headFlagKey, PersistentDataType.BYTE, (byte) 1);
            }
            if ("boots".equals(part)) {
                if (feather != null) meta.addEnchant(feather, Math.min(6, 3 + set.level() / 4), true);
                if (depth != null) meta.addEnchant(depth, 3, true);
            }
            if ("chestplate".equals(part) || "leggings".equals(part) || "boots".equals(part)) {
                meta.addItemFlags(ItemFlag.HIDE_DYE);
                lore.add(mm.deserialize("<#94A3B8>▸ Typ pancerza: <#7DD3FC>Skórzana Edycja Świąteczna").decoration(TextDecoration.ITALIC, false));
            }
            if ("elytra".equals(part)) {
                lore.add(mm.deserialize("<#94A3B8>▸ Specjalne: <#7DD3FC>Skrzydła PvP + Ochrona " + set.protectionLevel()).decoration(TextDecoration.ITALIC, false));
            }
        } else if ("sword".equals(part)) {
            if (sharp != null) meta.addEnchant(sharp, set.sharpnessLevel(), true);
            if (fire != null) meta.addEnchant(fire, 2, true);
            if (sweeping != null) meta.addEnchant(sweeping, 3, true);
            if (looting != null) meta.addEnchant(looting, Math.min(5, 2 + set.level() / 4), true);
            if (dmgAttr != null) {
                meta.addAttributeModifier(dmgAttr, new AttributeModifier(
                        new NamespacedKey(plugin, set.id() + "_sword_dmg"),
                        Math.max(1.0, set.swordDamage() - 1.0), AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
            }
            if (spdAttr != null) {
                meta.addAttributeModifier(spdAttr, new AttributeModifier(
                        new NamespacedKey(plugin, set.id() + "_sword_spd"),
                        -2.4, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
            }
            lore.add(mm.deserialize("<#94A3B8>▸ Bazowe obrażenia: <#38BDF8>" + formatNum(set.swordDamage()) + " DMG").decoration(TextDecoration.ITALIC, false));
        } else if ("pickaxe".equals(part)) {
            if (eff != null) meta.addEnchant(eff, set.efficiencyLevel(), true);
            if (fortune != null) meta.addEnchant(fortune, set.fortuneLevel(), true);
            lore.add(mm.deserialize("<#94A3B8>▸ Kopalnia BoxPvP: <#38BDF8>Wydajność " + set.efficiencyLevel() + " / Szczęście " + set.fortuneLevel()).decoration(TextDecoration.ITALIC, false));
        }

        meta.lore(lore);
        meta.getPersistentDataContainer().set(itemTagKey, PersistentDataType.STRING, set.id() + ":" + part);
        stack.setItemMeta(meta);
        return stack;
    }

    private ItemStack createHeadBase(HolidaySetTier set) {
        ItemStack skull = new ItemStack(Material.PLAYER_HEAD, 1);
        SkullMeta meta = (SkullMeta) skull.getItemMeta();
        if (meta != null) {
            UUID uuid = UUID.nameUUIDFromBytes(("brutalsety-" + set.id()).getBytes(StandardCharsets.UTF_8));
            if (set.headTexture() != null && !set.headTexture().isBlank()) {
                PlayerProfile profile = Bukkit.createProfile(uuid, set.id());
                profile.setProperty(new ProfileProperty("textures", set.headTexture().trim()));
                meta.setPlayerProfile(profile);
            } else if (set.headOwner() != null && !set.headOwner().isBlank()) {
                PlayerProfile profile = Bukkit.createProfile(set.headOwner().trim());
                meta.setPlayerProfile(profile);
            }
            skull.setItemMeta(meta);
        }
        return skull;
    }

    private ItemStack createDyedLeather(Material mat, String hex) {
        ItemStack armor = new ItemStack(mat, 1);
        ItemMeta raw = armor.getItemMeta();
        if (raw instanceof LeatherArmorMeta leather) {
            leather.setColor(parseHexColor(hex));
            armor.setItemMeta(leather);
        }
        return armor;
    }

    private Color parseHexColor(String hex) {
        try {
            String clean = hex.replace("#", "").trim();
            int rgb = Integer.parseInt(clean, 16);
            return Color.fromRGB((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
        } catch (Exception ignored) {
            return Color.fromRGB(56, 189, 248);
        }
    }

    private String formatNum(double value) {
        if (Math.abs(value - Math.round(value)) < 0.05) {
            return String.valueOf(Math.round(value));
        }
        return String.format("%.1f", value);
    }
}
