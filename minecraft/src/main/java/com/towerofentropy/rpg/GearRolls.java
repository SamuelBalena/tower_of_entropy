package com.towerofentropy.rpg;

import com.towerofentropy.combat.ClassArsenal;
import com.towerofentropy.combat.WeaponTags;
import com.towerofentropy.inventory.BackpackSlot;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy")
public final class GearRolls {
    public static final String KEY = "TowerGear";

    public enum Rank {
        COMMON(0xa8a8a8, 1.00, 1),
        UNCOMMON(0x76a66c, 1.10, 2),
        RARE(0x679bd2, 1.25, 4),
        EPIC(0xad83cc, 1.45, 6),
        LEGENDARY(0xd5a348, 1.75, 6);

        final int color, count;
        final double multiplier;

        Rank(int color, double multiplier, int count) {
            this.color = color;
            this.multiplier = multiplier;
            this.count = count;
        }

        String key() { return name().toLowerCase(Locale.ROOT); }
    }

    public enum Source {
        LEGACY(55, 25, 14, 5, 1),
        CRAFT(58, 25, 12, 4, 1),
        COMMON(55, 25, 14, 5, 1),
        UNCOMMON(47, 26, 18, 7, 2),
        ELITE(35, 28, 22, 11, 4),
        MINIBOSS(26, 26, 25, 16, 7),
        GUARDIAN(19, 27, 26, 19, 9),
        EASY(52, 26, 15, 6, 1),
        MEDIUM(42, 27, 19, 9, 3),
        HARD(30, 27, 24, 14, 5),
        CHEST_T0(65, 25, 8, 2, 0),
        CHEST_T1(55, 28, 13, 3, 1),
        CHEST_T2(42, 30, 19, 7, 2),
        CHEST_T3(28, 30, 24, 13, 5);

        final int[] weights;

        Source(int... weights) { this.weights = weights; }
    }

    /** 34 stats (31 original + PHYSICAL_PEN, ELEMENTAL_PEN, LUCK). CAPACITY & RECOVERY remain unified per class. */
    public enum Stat {
        PHYSICAL(true, .45, false, "Afiado", null),
        MAGIC(true, .45, false, "Arcano", null),
        PHYSICAL_PEN(true, .025, true, "Perfurante", null),
        ELEMENTAL_PEN(true, .025, true, "Ruptor", null),
        FIRE(true, .26, false, "Ígneo", null),
        ICE(true, .26, false, "Gélido", null),
        LIGHTNING(true, .26, false, "Voltaico", null),
        NECROTIC(true, .26, false, "Necrótico", null),
        VENOM(true, .10, false, "Peçonhento", null),
        BLEED(true, .10, false, "Serrilhado", null),
        ATTACK_SPEED(false, .025, true, null, "da Rapidez"),
        CRIT(false, .008, true, null, "da Precisão"),
        CRIT_DAMAGE(false, .045, true, null, "da Fúria"),
        LIFESTEAL(false, .007, true, null, "do Sifão"),
        PROJECTILE(false, .025, true, null, "do Alcance"),
        HEALTH(true, 1.2, false, "Vital", null),
        ARMOR(true, .45, false, "Blindado", null),
        SHIELD(true, 1.1, false, "Rúnico", null),
        EVASION(true, .007, true, "Ágil", null),
        DAMAGE_REDUCTION(false, .008, true, null, "da Guarda"),
        MOVE(false, .005, true, null, "do Vento"),
        CAPACITY(true, 2.0, false, "Transbordante", null),
        RECOVERY(false, .018, true, null, "do Fluxo"),
        XP(false, .012, true, null, "do Saber"),
        DURABILITY(false, .02, true, null, "da Têmpera"),
        GATHER(true, .035, true, "Eficiente", null),
        HEALTH_REGEN(false, .07, false, null, "da Renovação"),
        LUCK(false, .020, true, null, "da Sorte"),
        FIRE_RESIST(false, .066, true, null, "da Brasa"),
        ICE_RESIST(false, .066, true, null, "da Geada"),
        LIGHTNING_RESIST(false, .066, true, null, "da Tempestade"),
        NECROTIC_RESIST(false, .066, true, null, "da Luz"),
        VENOM_RESIST(false, .066, true, null, "do Antídoto"),
        BLEED_RESIST(false, .066, true, null, "da Cicatriz"),
        BLOCK_CHANCE(true, .035, true, "Bastião", null),
        STRENGTH(false, 10.0, false, null, "do Titã"),
        DEXTERITY(false, 10.0, false, null, "do Falcão"),
        INTELLIGENCE(false, 10.0, false, null, "do Sábio"),
        CHILL(true, .04, true, "Congelante", null),
        BURN(true, .04, true, "Incandescente", null),
        STUN(true, .03, true, "Esmagador", null),
        EXTRA_PROJECTILE(false, .05, true, null, "da Rajada"),
        PIERCE(false, .5, false, null, "da Transfixação"),
        ARMOR_PCT(true, .21, true, "Reforçado", null),
        EVASION_PCT(true, .21, true, "Furtivo", null),
        SHIELD_PCT(true, .21, true, "Aegis", null),
        DEFLECT_CHANCE(false, .030, true, null, "da Deflexão"),
        AILMENT_AVOID(false, .070, true, null, "da Imunidade");

        public final boolean prefix;
        public final double unit;
        public final boolean percent;
        final String prefixTitle;
        final String suffixTitle;

        Stat(boolean prefix, double unit, boolean percent, String prefixTitle, String suffixTitle) {
            this.prefix = prefix;
            this.unit = unit;
            this.percent = percent;
            this.prefixTitle = prefixTitle;
            this.suffixTitle = suffixTitle;
        }

        String key() { return name().toLowerCase(Locale.ROOT); }
    }

    private static final List<Stat> ARMOR = List.of(
            Stat.HEALTH, Stat.ARMOR, Stat.ARMOR_PCT, Stat.SHIELD, Stat.SHIELD_PCT, Stat.EVASION, Stat.EVASION_PCT, Stat.CAPACITY,
            Stat.DAMAGE_REDUCTION, Stat.MOVE, Stat.RECOVERY, Stat.HEALTH_REGEN, Stat.XP, Stat.DURABILITY, Stat.LUCK,
            Stat.STRENGTH, Stat.DEXTERITY, Stat.INTELLIGENCE, Stat.DEFLECT_CHANCE, Stat.AILMENT_AVOID,
            Stat.FIRE_RESIST, Stat.ICE_RESIST, Stat.LIGHTNING_RESIST, Stat.NECROTIC_RESIST, Stat.VENOM_RESIST, Stat.BLEED_RESIST
    );
    private static final List<Stat> SHIELD_POOL = List.of(
            Stat.ARMOR, Stat.EVASION, Stat.SHIELD, Stat.HEALTH, Stat.BLOCK_CHANCE,
            Stat.FIRE_RESIST, Stat.ICE_RESIST, Stat.LIGHTNING_RESIST, Stat.NECROTIC_RESIST,
            Stat.STRENGTH, Stat.DEXTERITY, Stat.INTELLIGENCE, Stat.HEALTH_REGEN, Stat.DAMAGE_REDUCTION, Stat.DURABILITY
    );
    private static final List<Stat> QUIVER_POOL = List.of(
            Stat.PHYSICAL, Stat.FIRE, Stat.ICE, Stat.LIGHTNING, Stat.NECROTIC, Stat.PROJECTILE, Stat.HEALTH,
            Stat.ATTACK_SPEED, Stat.CRIT, Stat.CRIT_DAMAGE, Stat.DEXTERITY, Stat.LIFESTEAL, Stat.VENOM, Stat.BLEED
    );
    private static final List<Stat> MAGE_SCROLL_POOL = List.of(
            Stat.SHIELD, Stat.MAGIC, Stat.FIRE, Stat.ICE, Stat.LIGHTNING, Stat.NECROTIC, Stat.CAPACITY,
            Stat.ATTACK_SPEED, Stat.CRIT, Stat.CRIT_DAMAGE, Stat.INTELLIGENCE, Stat.RECOVERY,
            Stat.FIRE_RESIST, Stat.ICE_RESIST, Stat.LIGHTNING_RESIST, Stat.NECROTIC_RESIST
    );
    private static final List<Stat> ACCESSORY_POOL = List.of(
            Stat.HEALTH, Stat.CAPACITY, Stat.PHYSICAL, Stat.MAGIC, Stat.ARMOR, Stat.EVASION, Stat.SHIELD,
            Stat.FIRE_RESIST, Stat.ICE_RESIST, Stat.LIGHTNING_RESIST, Stat.NECROTIC_RESIST, Stat.VENOM_RESIST, Stat.BLEED_RESIST,
            Stat.STRENGTH, Stat.DEXTERITY, Stat.INTELLIGENCE, Stat.HEALTH_REGEN, Stat.LUCK, Stat.CRIT, Stat.LIFESTEAL, Stat.ATTACK_SPEED
    );
    // D013 Step 2: TOOL pool focused strictly on utility (PHYSICAL and HEALTH removed; LUCK included for gathering/mining).
    private static final List<Stat> TOOL = List.of(
            Stat.GATHER, Stat.XP, Stat.DURABILITY, Stat.MOVE, Stat.LUCK
    );

    private GearRolls() {}

    public static boolean eligible(ItemStack stack) {
        return !stack.isEmpty() && (WeaponTags.isEquippedWeapon(stack) || stack.getItem() instanceof ArmorItem
                || stack.getItem() instanceof TieredItem || stack.getItem() instanceof ShieldItem
                || stack.getItem() instanceof TridentItem || stack.getItem() instanceof CrossbowItem
                || stack.is(ClassArsenal.QUIVER.get()) || stack.is(ClassArsenal.MAGE_SCROLL.get())
                || stack.is(com.towerofentropy.inventory.AccessoryStorage.RING_TAG)
                || stack.is(com.towerofentropy.inventory.AccessoryStorage.AMULET_TAG)
                || stack.is(com.towerofentropy.inventory.AccessoryStorage.BELT_TAG));
    }

    public static Rank rank(ItemStack stack) {
        return Rank.values()[Mth.clamp(read(stack).getInt("Rank"), 0, 4)];
    }

    public static CompoundTag read(ItemStack stack) {
        var tag = stack.getTag();
        return tag == null ? new CompoundTag() : tag.getCompound(KEY);
    }

    public static double base(ItemStack stack) {
        var data = read(stack);
        return data.getInt("Version") == 0 ? 1 : rank(stack).multiplier
                * (1 + (Mth.clamp(data.getInt("Quality"), 0, 100) - 50) * .004);
    }

    public static void generate(ItemStack stack, RandomSource random, Source source) {
        generate(stack, random, source, 0.0);
    }

    public static void generate(ItemStack stack, RandomSource random, Source source, double luckBonus) {
        if (!eligible(stack) || read(stack).getInt("Version") != 0) return;
        Rank rank = Rank.COMMON;
        if (source != Source.LEGACY) {
            double luck = GearRules.clampLuck(luckBonus);
            double total = source.weights[0];
            for (int i = 1; i < source.weights.length; i++) total += source.weights[i] * (1.0 + luck);
            double roll = random.nextDouble() * total;
            for (var candidate : Rank.values()) {
                double w = source.weights[candidate.ordinal()] * (candidate == Rank.COMMON ? 1.0 : (1.0 + luck));
                roll -= w;
                if (roll < 0) { rank = candidate; break; }
            }
        }
        var range = GearRules.rangeForRank(rank.ordinal());
        generate(stack, random, source, rank, range.strongestTier(), range.weakestTier());
    }

    public static void generate(ItemStack stack, RandomSource random, Source source, Rank rank) {
        var range = GearRules.rangeForRank(rank.ordinal());
        generate(stack, random, source, rank, range.strongestTier(), range.weakestTier());
    }

    /** Modular generator accepting explicit PoE tier bounds [strongestTier..weakestTier] (1 <= best <= worst <= 7). */
    public static void generate(ItemStack stack, RandomSource random, Source source, Rank rank, int strongestTier, int weakestTier) {
        if (!eligible(stack) || read(stack).getInt("Version") != 0) return;
        var data = new CompoundTag();
        data.putInt("Version", GearRules.CURRENT_VERSION);
        data.putInt("Rank", rank.ordinal());
        data.putInt("Quality", source == Source.LEGACY ? 50 : random.nextInt(101));
        data.putString("Origin", source.name());
        int itemLevel = stack.getItem() instanceof JewelryItems.JewelryItem ji ? ji.tier.minILvl : 1;
        data.putInt("ItemLevel", itemLevel);
        var rolls = new ListTag();
        List<Stat> prefixes = new ArrayList<>(), suffixes = new ArrayList<>();
        for (var stat : pool(stack)) (stat.prefix ? prefixes : suffixes).add(stat);
        Random javaRng = new Random(random.nextLong());
        var range = new GearRules.TierRange(strongestTier, weakestTier);

        for (int i = 0; i < rank.count; i++) {
            boolean wantPrefix = (i % 2 == 0);
            List<Stat> candidates = wantPrefix ? prefixes : suffixes;
            // Fallback for legitimately small prefix pools (e.g. TOOL has 1 prefix GATHER) so slots are filled cleanly
            if (candidates.isEmpty()) candidates = wantPrefix ? suffixes : prefixes;
            if (candidates.isEmpty()) break;

            Stat stat;
            if (candidates == prefixes) {
                List<String> names = candidates.stream().map(Enum::name).toList();
                stat = candidates.remove(GearRules.pickPrefixIndex(names, javaRng));
            } else {
                stat = candidates.remove(random.nextInt(candidates.size()));
            }
            int tier = GearRules.rollTierInRange(range, javaRng);
            var affix = new CompoundTag();
            affix.putString("Stat", stat.name());
            affix.putInt("Tier", tier);
            double rolled = GearRules.isElementalResistStat(stat.name())
                    ? GearRules.rollElementalResist(tier, random.nextDouble())
                    : stat.unit * GearRules.tierMultiplier(tier)
                    * ArpgScale.flatAffixScale(stat.name(), itemLevel) * (.85 + random.nextDouble() * .3);
            affix.putDouble("Value", rolled);
            rolls.add(affix);
        }
        data.put("Affixes", rolls);
        stack.getOrCreateTag().put(KEY, data);
        if (rank == Rank.LEGENDARY) enchant(stack);
    }

    /** Idempotently migrates V1 (1..5 ascending) TowerGear items to V2 (T7..T1 descending) preserving rolled Values. */
    public static boolean migrateVersion(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTag()) return false;
        CompoundTag data = read(stack);
        int ver = data.getInt("Version");
        if (ver == 0 || ver >= GearRules.CURRENT_VERSION) return false;
        if (ver == 1) {
            for (var tag : data.getList("Affixes", 10)) {
                if (tag instanceof CompoundTag affix) {
                    affix.putInt("Tier", GearRules.migrateLegacyTierV1ToV2(affix.getInt("Tier")));
                }
            }
            data.putInt("Version", GearRules.CURRENT_VERSION);
            stack.getOrCreateTag().put(KEY, data);
            return true;
        }
        return false;
    }

    static List<Stat> pool(ItemStack stack) {
        if (stack.is(com.towerofentropy.inventory.AccessoryStorage.RING_TAG)
                || stack.is(com.towerofentropy.inventory.AccessoryStorage.AMULET_TAG)
                || stack.is(com.towerofentropy.inventory.AccessoryStorage.BELT_TAG)) {
            return ACCESSORY_POOL;
        }
        if (stack.is(ClassArsenal.QUIVER.get())) return QUIVER_POOL;
        if (stack.is(ClassArsenal.MAGE_SCROLL.get())) return MAGE_SCROLL_POOL;
        if (stack.getItem() instanceof ShieldItem) return SHIELD_POOL;
        if (stack.getItem() instanceof ArmorItem) {
            var family = ClassEquipment.familyOf(stack);
            return ARMOR.stream().filter(stat -> switch (stat) {
                case ARMOR -> family == AttributeRequirements.ItemFamily.ARMOR_HEAVY
                        || family == AttributeRequirements.ItemFamily.ARMOR_HYBRID_STR_DEX
                        || family == AttributeRequirements.ItemFamily.ARMOR_HYBRID_STR_INT;
                case SHIELD -> family == AttributeRequirements.ItemFamily.ARMOR_MYSTIC
                        || family == AttributeRequirements.ItemFamily.ARMOR_HYBRID_STR_INT
                        || family == AttributeRequirements.ItemFamily.ARMOR_HYBRID_DEX_INT;
                case EVASION -> family == AttributeRequirements.ItemFamily.ARMOR_LIGHT
                        || family == AttributeRequirements.ItemFamily.ARMOR_HYBRID_STR_DEX
                        || family == AttributeRequirements.ItemFamily.ARMOR_HYBRID_DEX_INT;
                default -> true;
            }).toList();
        }
        if (stack.getItem() instanceof DiggerItem && !(stack.getItem() instanceof AxeItem && WeaponTags.isEquippedWeapon(stack))) {
            return TOOL;
        }
        boolean magic = stack.is(ClassArsenal.GRIMOIRE.get());
        boolean bow = stack.getItem() instanceof ProjectileWeaponItem;
        boolean ranged = magic || bow || stack.getItem() instanceof TridentItem;
        var list = new ArrayList<>(List.of(
                magic ? Stat.MAGIC : Stat.PHYSICAL,
                magic ? Stat.ELEMENTAL_PEN : Stat.PHYSICAL_PEN,
                Stat.ELEMENTAL_PEN,
                Stat.FIRE, Stat.ICE, Stat.LIGHTNING, Stat.NECROTIC,
                Stat.VENOM, Stat.BLEED,
                Stat.ATTACK_SPEED, Stat.CRIT, Stat.CRIT_DAMAGE, Stat.LIFESTEAL, Stat.DURABILITY, Stat.LUCK
        ));
        if (magic) {
            list.remove(Stat.ELEMENTAL_PEN); // avoid duplicate ELEMENTAL_PEN in grimoire pool
            list.add(Stat.CAPACITY);
            list.add(Stat.RECOVERY);
            list.add(Stat.INTELLIGENCE);
        } else if (bow) {
            list.add(Stat.DEXTERITY);
        } else {
            list.add(Stat.STRENGTH);
            list.add(Stat.DEXTERITY);
        }
        if (ranged) list.add(Stat.PROJECTILE);
        return list;
    }

    private static void enchant(ItemStack stack) {
        if (!stack.getEnchantmentTags().isEmpty()) return; // never duplicate legendary enchant
        for (Enchantment option : List.of(Enchantments.UNBREAKING, Enchantments.ALL_DAMAGE_PROTECTION,
                Enchantments.SHARPNESS, Enchantments.POWER_ARROWS, Enchantments.BLOCK_EFFICIENCY)) {
            if (option.canEnchant(stack) && net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(stack)
                    .keySet().stream().allMatch(option::isCompatibleWith)) {
                stack.enchant(option, 1);
                break;
            }
        }
    }

    public static List<ItemImplicitRules.Implicit> implicitsOf(ItemStack stack) {
        if (stack.isEmpty()) return List.of();
        if (stack.getItem() instanceof JewelryItems.JewelryItem ji) {
            var core = JewelryItems.readCore(stack);
            int iLvl = JewelryItems.readItemLevel(stack, ji.tier);
            List<ItemImplicitRules.Implicit> out = new ArrayList<>();
            for (var b : JewelryRules.implicits(ji.kind, ji.tier, core, iLvl)) {
                out.add(new ItemImplicitRules.Implicit(b.statName(), b.value(), b.percent()));
            }
            return out;
        }
        var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == null) return List.of();
        int iLvl = Math.max(1, read(stack).getInt("ItemLevel"));
        return ItemImplicitRules.forBaseItem(key.getPath(), iLvl);
    }

    public static List<CompoundTag> prefixes(ItemStack stack) {
        return filterAffixes(stack, true);
    }

    public static List<CompoundTag> suffixes(ItemStack stack) {
        return filterAffixes(stack, false);
    }

    private static List<CompoundTag> filterAffixes(ItemStack stack, boolean wantPrefix) {
        List<CompoundTag> out = new ArrayList<>();
        for (var tag : read(stack).getList("Affixes", 10)) {
            if (!(tag instanceof CompoundTag affix)) continue;
            try {
                if (Stat.valueOf(affix.getString("Stat")).prefix == wantPrefix) out.add(affix);
            } catch (IllegalArgumentException ignored) {}
        }
        return out;
    }

    /** Single source of truth for ARPG-scaled base weapon damage (shared by tooltip and server combat). */
    public static double weaponBaseDamage(ItemStack stack) {
        if (stack.isEmpty()) return 0.0;
        int iLvl = Math.max(1, read(stack).getInt("ItemLevel"));
        double mult = base(stack) * ItemDurability.stackEfficiency(stack);
        var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
        double mat = ArpgScale.materialMultiplier(key == null ? "" : key.getPath());
        if (stack.is(ClassArsenal.GRIMOIRE.get())) {
            return ArpgScale.weaponDamage(iLvl, ArpgScale.WeaponFamily.GRIMOIRE, mat, mult);
        }
        if (stack.getItem() instanceof CrossbowItem) {
            return ArpgScale.weaponDamage(iLvl, ArpgScale.WeaponFamily.CROSSBOW, mat, mult);
        }
        if (stack.getItem() instanceof ProjectileWeaponItem) {
            return ArpgScale.weaponDamage(iLvl, ArpgScale.WeaponFamily.BOW_QUICK, mat, mult);
        }
        if (stack.getItem() instanceof TridentItem) {
            return ArpgScale.weaponDamage(iLvl, ArpgScale.WeaponFamily.TRIDENT, mat, mult);
        }
        if (stack.getItem() instanceof AxeItem) {
            return ArpgScale.weaponDamage(iLvl, ArpgScale.WeaponFamily.AXE, mat, mult);
        }
        if (stack.getItem() instanceof SwordItem || WeaponTags.isEquippedWeapon(stack)) {
            return ArpgScale.weaponDamage(iLvl, ArpgScale.WeaponFamily.SWORD, mat, mult);
        }
        return 0.0;
    }

    /** Total flat damage (base + flat physical/magic + all flat elemental), excluding crit/speed/pen/status. */
    public static double totalFlatDamage(ItemStack stack) {
        double baseDmg = weaponBaseDamage(stack);
        if (baseDmg <= 0.0) return 0.0;
        boolean magic = stack.is(ClassArsenal.GRIMOIRE.get());
        return ArpgScale.totalFlatDamage(
                baseDmg,
                value(stack, magic ? Stat.MAGIC : Stat.PHYSICAL),
                value(stack, Stat.FIRE),
                value(stack, Stat.ICE),
                value(stack, Stat.LIGHTNING),
                value(stack, Stat.NECROTIC)
        );
    }

    public static double value(ItemStack stack, Stat stat) {
        double total = 0;
        for (var imp : implicitsOf(stack)) {
            if (imp.statName().equals(stat.name())) total += imp.value();
        }
        for (var tag : read(stack).getList("Affixes", 10)) {
            if (tag instanceof CompoundTag affix && affix.getString("Stat").equals(stat.name())) {
                double value = affix.getDouble("Value");
                if (Double.isFinite(value)) total += Mth.clamp(value, 0, stat.unit * 250);
            }
        }
        return total;
    }

    public static double total(ServerPlayer player, Stat stat) {
        double amount = 0;
        var main = player.getMainHandItem();
        if (ClassEquipment.permits(player, main)) amount += value(main, stat);
        var off = player.getOffhandItem();
        if (ClassEquipment.permits(player, off)) amount += value(off, stat);
        for (var stack : player.getArmorSlots()) {
            if (ClassEquipment.permits(player, stack)) amount += value(stack, stat);
        }
        for (var stack : com.towerofentropy.inventory.AccessoryStorage.load(player)) {
            if (ClassEquipment.permits(player, stack)) amount += value(stack, stat);
        }
        return amount;
    }

    static double armor(ServerPlayer player) {
        double flat = total(player, Stat.ARMOR);
        for (var stack : player.getArmorSlots()) {
            if (stack.getItem() instanceof ArmorItem item) {
                flat += (base(stack) - 1) * item.getDefense();
            }
        }
        return CombatDefenseRules.localDefense(flat, total(player, Stat.ARMOR_PCT));
    }

    static double shield(ServerPlayer player) {
        return CombatDefenseRules.localDefense(total(player, Stat.SHIELD), total(player, Stat.SHIELD_PCT));
    }

    static double evasionBonus(ServerPlayer player) {
        return CombatDefenseRules.localDefense(total(player, Stat.EVASION), total(player, Stat.EVASION_PCT));
    }

    public static int wear(ItemStack stack, int damage, RandomSource random) {
        double chance = Math.min(.35, value(stack, Stat.DURABILITY) + read(stack).getDouble("CraftDurability"));
        return chance > 0 && damage > 0 && random.nextDouble() < chance ? damage - 1 : damage;
    }

    /** Preserves TowerGear intact during anvil repair/rename without rerolling or duplicating enchants. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void anvilPreserve(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack out = event.getOutput();
        if (left.isEmpty() || out.isEmpty() || read(left).getInt("Version") == 0) return;
        if (read(out).getInt("Version") == 0) {
            out.getOrCreateTag().put(KEY, read(left).copy());
        }
    }

    @SubscribeEvent
    public static void craft(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !eligible(event.getCrafting())) return;
        var stack = event.getCrafting();
        int sameItemCount = 0;
        ItemStack previous = ItemStack.EMPTY;
        for (int i = 0; i < event.getInventory().getContainerSize(); i++) {
            var ingredient = event.getInventory().getItem(i);
            if (read(ingredient).getInt("Version") > 0) {
                if (ingredient.is(stack.getItem())) {
                    if (previous.isEmpty() || ingredient.getDamageValue() < previous.getDamageValue()) previous = ingredient;
                    sameItemCount++;
                } else if (previous.isEmpty() && eligible(ingredient)) {
                    // Preserve TowerGear across material upgrades (e.g. diamond -> netherite smithing/crafting)
                    previous = ingredient;
                }
            }
        }
        if ((sameItemCount == 2 || !previous.isEmpty()) && previous.hasTag() && read(stack).getInt("Version") == 0) {
            int damage = stack.getDamageValue();
            stack.getOrCreateTag().put(KEY, read(previous).copy());
            if (sameItemCount == 2 && stack.isDamageableItem()) stack.setDamageValue(damage);
        }
        boolean newGear = read(stack).getInt("Version") == 0;
        if (newGear && Titles.bonus(player, Titles.Title.LEGENDARY_ARTISAN) > 0) {
            double luck = GearRules.clampLuck(total(player, Stat.LUCK) + 0.05);
            generate(stack, player.getRandom(), Source.CRAFT, luck);
        } else {
            generate(stack, player.getRandom(), Source.CRAFT, total(player, Stat.LUCK));
        }
        if (newGear) {
            if (stack.getItem() instanceof JewelryItems.JewelryItem ji) {
                var core = JewelryRules.Core.PURE;
                var inv = event.getInventory();
                int coreSlot = ji.kind == JewelryRules.Kind.RING ? 1 : 7;
                if (inv != null && inv.getContainerSize() > coreSlot) {
                    var coreStack = inv.getItem(coreSlot);
                    var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(coreStack.getItem());
                    if (key != null) {
                        core = JewelryRules.Core.fromIngredientId(key.getPath());
                    }
                }
                int playerLv = RpgData.level(RpgData.data(player));
                var tag = read(stack);
                tag.putString("Core", core.key);
                tag.putInt("ItemLevel", ji.tier.craftingItemLevel(playerLv));
            }
            read(stack).putDouble("CraftDurability", Titles.bonus(player, Titles.Title.SMITH) + Titles.bonus(player, Titles.Title.MASTER_SMITH));
            Titles.add(player, "craft", 1);
            if (rank(stack) == Rank.LEGENDARY) Titles.add(player, "legendary", 1);
        }
    }

    @SubscribeEvent
    public static void drops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        int id = MobRarity.id(event.getEntity());
        var source = event.getEntity().getPersistentData().getBoolean("TowerDungeonGuardian") ? Source.GUARDIAN
                : switch (id) { case 1 -> Source.UNCOMMON; case 2 -> Source.ELITE; case 3 -> Source.MINIBOSS; default -> Source.COMMON; };
        double luck = total(player, Stat.LUCK);
        event.getDrops().forEach(drop -> generate(drop.getItem(), player.getRandom(), source, luck));
        double bonusDropChance = Titles.bonus(player, Titles.Title.COLLECTOR) + GearRules.clampLuck(luck) * 0.25;
        if (source == Source.COMMON && player.getRandom().nextDouble() < bonusDropChance) {
            var first = event.getDrops().stream().filter(drop -> drop.getItem().isStackable() && !eligible(drop.getItem())).findFirst();
            first.ifPresent(drop -> { if (drop.getItem().getCount() < drop.getItem().getMaxStackSize()) drop.getItem().grow(1); });
        }
    }

    @SubscribeEvent
    public static void migrate(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 80 != 0) return;
        for (var stack : player.getInventory().items) { migrateVersion(stack); generate(stack, player.getRandom(), Source.LEGACY); }
        for (var stack : player.getInventory().armor) { migrateVersion(stack); generate(stack, player.getRandom(), Source.LEGACY); }
        for (var stack : player.getInventory().offhand) { migrateVersion(stack); generate(stack, player.getRandom(), Source.LEGACY); }
        if (BackpackSlot.INDEX < player.getInventory().getContainerSize()) {
            var bp = player.getInventory().getItem(BackpackSlot.INDEX);
            migrateVersion(bp);
            generate(bp, player.getRandom(), Source.LEGACY);
        }
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        var stack = event.getItemStack();
        var data = read(stack);
        var lines = event.getToolTip();
        for (int i = 0; i < lines.size(); i++) {
            var line = lines.get(i);
            if (!(line.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents text)
                    || !text.getKey().startsWith("attribute.modifier.") || text.getArgs().length < 2
                    || !(text.getArgs()[0] instanceof String amount) || !amount.matches("[0-9]+[.,][0-9]+")) continue;
            Object[] args = text.getArgs().clone();
            args[0] = com.towerofentropy.client.ui.AttributeDisplay.modifier(Double.parseDouble(amount.replace(',', '.')));
            var replacement = Component.translatable(text.getKey(), args).withStyle(line.getStyle());
            line.getSiblings().forEach(replacement::append);
            lines.set(i, replacement);
        }
        if (data.getInt("Version") == 0 || lines.isEmpty()) return;

        var rank = rank(stack);
        String prefixWord = null, suffixWord = null;
        var affixes = data.getList("Affixes", 10);
        for (var tag : affixes) {
            if (!(tag instanceof CompoundTag affix)) continue;
            try {
                Stat st = Stat.valueOf(affix.getString("Stat"));
                if (st.prefix && prefixWord == null && st.prefixTitle != null) prefixWord = st.prefixTitle;
                if (!st.prefix && suffixWord == null && st.suffixTitle != null) suffixWord = st.suffixTitle;
            } catch (IllegalArgumentException ignored) {}
        }

        // Descriptive prefix/suffix title while preserving custom anvil names and localized item names
        if (!stack.hasCustomHoverName() && (prefixWord != null || suffixWord != null)) {
            String baseName = stack.getItem().getDescription().getString();
            StringBuilder full = new StringBuilder();
            if (prefixWord != null) full.append(prefixWord).append(' ');
            full.append(baseName);
            if (suffixWord != null) full.append(' ').append(suffixWord);
            lines.set(0, Component.literal(full.toString()).withStyle(style -> style.withColor(rank.color).withItalic(false)));
        } else {
            lines.set(0, lines.get(0).copy().withStyle(style -> style.withColor(rank.color).withItalic(false)));
        }

        lines.add(Component.translatable("toe.gear.rank." + rank.key()).withStyle(style -> style.withColor(rank.color)));
        lines.add(Component.translatable("toe.gear.quality", data.getInt("Quality")));

        // Implicit section (unified for jewelry + weapons/armor/shields/off-hands/belts)
        var imps = implicitsOf(stack);
        if (!imps.isEmpty()) {
            if (stack.getItem() instanceof JewelryItems.JewelryItem ji) {
                var core = JewelryItems.readCore(stack);
                int iLvl = JewelryItems.readItemLevel(stack, ji.tier);
                lines.add(Component.literal("iLvl " + iLvl + " — ")
                        .append(Component.translatable("toe.jewelry.core." + core.key))
                        .withStyle(style -> style.withColor(core.color)));
            }
            lines.add(Component.translatable("toe.gear.section.implicit").withStyle(style -> style.withColor(0xFF9C8B70)));
            for (var imp : imps) {
                String amt = GearRules.formatAffixAmount(imp.value() * (imp.percent() ? 100.0 : 1.0));
                String statKey = imp.statName().toLowerCase(Locale.ROOT);
                lines.add(Component.literal(" +" + amt + (imp.percent() ? "%" : "") + " ")
                        .append(Component.translatable("toe.gear.stat." + statKey))
                        .withStyle(style -> style.withColor(0xFFD8C89E)));
            }
        }

        // Unified ARPG Total Flat Damage line (base + flat physical/magic + all flat elemental)
        double totalDmg = totalFlatDamage(stack);
        if (totalDmg > 0.0) {
            int col = stack.is(ClassArsenal.GRIMOIRE.get()) ? 0xFFB388FF : 0xFFEAD9B7;
            lines.add(Component.translatable("toe.gear.total_damage", ArpgScale.formatBigInt(totalDmg))
                    .withStyle(style -> style.withColor(col)));
        }

        var prefList = prefixes(stack);
        var suffList = suffixes(stack);
        if (!prefList.isEmpty()) {
            lines.add(Component.translatable("toe.gear.section.prefixes").withStyle(style -> style.withColor(0xFF8A98A8)));
            for (var affix : prefList) lines.add(formatAffixLine(affix));
        }
        if (!suffList.isEmpty()) {
            lines.add(Component.translatable("toe.gear.section.suffixes").withStyle(style -> style.withColor(0xFF8A98A8)));
            for (var affix : suffList) lines.add(formatAffixLine(affix));
        }
    }

    private static Component formatAffixLine(CompoundTag affix) {
        String statName = affix.getString("Stat");
        String statKey = statName.toLowerCase(Locale.ROOT);
        boolean percent = true;
        try {
            percent = Stat.valueOf(statName).percent;
        } catch (IllegalArgumentException ignored) {}
        int tier = affix.getInt("Tier");
        boolean locked = affix.getBoolean("Locked");
        String amount = GearRules.formatAffixAmount(affix.getDouble("Value") * (percent ? 100 : 1));
        int tierColor = tier == 1 ? 0xFFFFD866 : tier == 2 ? 0xFF9AD8FF : 0xFFAAB4C4;
        var line = Component.literal(" +" + amount);
        if (statKey.equals("durability")) {
            line.append(Component.translatable("toe.gear.stat.durability_suffix"));
        } else if (percent) {
            line.append(Component.literal("%"));
        }
        line.append(Component.literal(" "))
                .append(Component.translatable("toe.gear.stat." + statKey))
                .append(Component.literal(" [T" + tier + "]").withStyle(style -> style.withColor(tierColor)));
        if (locked) {
            line.append(Component.literal(" [Fixo]").withStyle(style -> style.withColor(0xFF7CE8E8)));
        }
        return line;
    }
}
