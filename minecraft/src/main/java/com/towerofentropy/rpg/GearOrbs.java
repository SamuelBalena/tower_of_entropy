package com.towerofentropy.rpg;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.towerofentropy.TowerOfEntropy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

/**
 * Registers the 21 core PoE-style crafting orbs (7 types x 3 levels I/II/III),
 * handles right-click inventory application via {@link Item#overrideStackedOnOther},
 * creative tab, and the QA command {@code /toe orb give <type> <1|2|3> [qty]}.
 */
@Mod.EventBusSubscriber(modid = TowerOfEntropy.MOD_ID)
public final class GearOrbs {
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, TowerOfEntropy.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TowerOfEntropy.MOD_ID);

    private static final Map<String, RegistryObject<Item>> REGISTRY = new LinkedHashMap<>();

    static {
        for (var type : GearOrbsRules.OrbType.values()) {
            for (var level : GearOrbsRules.OrbLevel.values()) {
                String id = itemId(type, level);
                REGISTRY.put(id, ITEMS.register(id, () -> new OrbItem(type, level)));
            }
        }
    }

    public static final RegistryObject<CreativeModeTab> ORBS_TAB = TABS.register("crafting_orbs",
            () -> CreativeModeTab.builder()
                    .title(Component.literal("Tower of Entropy — Orbes"))
                    .icon(() -> new ItemStack(get(GearOrbsRules.OrbType.EXALTED, GearOrbsRules.OrbLevel.III)))
                    .displayItems((params, out) -> REGISTRY.values().forEach(ro -> out.accept(ro.get())))
                    .build());

    private GearOrbs() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        TABS.register(bus);
    }

    public static String itemId(GearOrbsRules.OrbType type, GearOrbsRules.OrbLevel level) {
        return "orb_" + type.id() + "_" + level.romanLower;
    }

    public static Item get(GearOrbsRules.OrbType type, GearOrbsRules.OrbLevel level) {
        var ro = REGISTRY.get(itemId(type, level));
        return ro == null ? null : ro.get();
    }

    public static final class OrbItem extends Item {
        public final GearOrbsRules.OrbType orbType;
        public final GearOrbsRules.OrbLevel orbLevel;

        public OrbItem(GearOrbsRules.OrbType orbType, GearOrbsRules.OrbLevel orbLevel) {
            super(new Item.Properties().stacksTo(64));
            this.orbType = orbType;
            this.orbLevel = orbLevel;
        }

        @Override
        public Component getName(ItemStack stack) {
            int color = switch (orbLevel) {
                case I -> 0xFFB8C2CC;
                case II -> 0xFF7FD4FF;
                case III -> 0xFFFFD866;
            };
            return Component.literal("Orbe de " + orbType.ptName + " " + orbLevel.name())
                    .withStyle(s -> s.withColor(color).withItalic(false));
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            String target = switch (orbType) {
                case TRANSMUTATION, ALCHEMY -> "Alvo: Equipamento sem afixos (Branco)";
                case AUGMENTATION -> "Alvo: Comum ou Incomum (1 afixo)";
                case REGAL -> "Alvo: Incomum (1–2 afixos)";
                case EXALTED, CHAOS -> "Alvo: Raro ou Épico";
                case ANNULMENT -> "Alvo: Incomum, Raro ou Épico";
            };
            String effect = switch (orbType) {
                case TRANSMUTATION -> "Promove para Incomum e adiciona 1 afixo (" + orbLevel.rangeLabel + ")";
                case AUGMENTATION -> "Adiciona +1 afixo complementar (" + orbLevel.rangeLabel + ")";
                case REGAL -> "Promove para Raro e adiciona +1 afixo (" + orbLevel.rangeLabel + ")";
                case ALCHEMY -> "Transforma em Raro com 4 afixos 2P+2S (" + orbLevel.rangeLabel + ")";
                case EXALTED -> "Adiciona +1 afixo (" + orbLevel.rangeLabel + "); 5+ promove a Épico";
                case CHAOS -> "Rerolla afixos destravados (" + orbLevel.rangeLabel + "); preserva [Fixo]";
                case ANNULMENT -> switch (orbLevel) {
                    case I -> "Remove 1 afixo destravado aleatório (T7–T1)";
                    case II -> "Remove 1 afixo destravado em T7–T4 (protege T3–T1)";
                    case III -> "Remove 1 afixo do pior tier destravado";
                };
            };
            lines.add(Component.literal(target).withStyle(s -> s.withColor(0xFFAAB4C4)));
            lines.add(Component.literal(effect).withStyle(s -> s.withColor(0xFFDCE6F2)));
            lines.add(Component.literal("Botão direito seleciona · Botão esquerdo aplica").withStyle(s -> s.withColor(0xFF7D899B)));
        }
    }

    /** Client/server shared eligibility check for hover preview and server validation. */
    public static GearOrbsRules.CheckResult checkEligibility(OrbItem orb, ItemStack target) {
        if (target.isEmpty() || !GearRolls.eligible(target)) {
            return new GearOrbsRules.CheckResult(false, GearOrbsRules.FAIL_INELIGIBLE);
        }
        CompoundTag data = GearRolls.read(target);
        int currentRank = data.getInt("Version") == 0 ? GearOrbsRules.RANK_COMMON : GearRolls.rank(target).ordinal();
        List<GearOrbsRules.AffixData> currentAffixes = readAffixes(data);
        List<GearOrbsRules.PoolStat> pool = GearRolls.pool(target).stream()
                .map(st -> new GearOrbsRules.PoolStat(st.name(), st.prefix, st.unit))
                .toList();
        return GearOrbsRules.canApply(orb.orbType, orb.orbLevel, currentRank, currentAffixes, pool);
    }

    /** Server-authoritative handler for {@link GearOrbsNetwork.ApplyOrbRequest}. */
    public static void handleApplyRequest(ServerPlayer player, int containerId, int orbSlotIndex, int targetSlotIndex) {
        var menu = player.containerMenu;
        if (menu == null || menu.containerId != containerId) {
            GearOrbsNetwork.sendFeedback(player, false, GearOrbsRules.FAIL_SLOT, "", false);
            return;
        }
        if (orbSlotIndex < 0 || orbSlotIndex >= menu.slots.size()
                || targetSlotIndex < 0 || targetSlotIndex >= menu.slots.size()
                || orbSlotIndex == targetSlotIndex) {
            GearOrbsNetwork.sendFeedback(player, false, GearOrbsRules.FAIL_SLOT, "", false);
            return;
        }
        Slot orbSlot = menu.slots.get(orbSlotIndex);
        Slot targetSlot = menu.slots.get(targetSlotIndex);
        ItemStack orbStack = orbSlot.getItem();
        if (orbStack.isEmpty() || !(orbStack.getItem() instanceof OrbItem orb)) {
            GearOrbsNetwork.sendFeedback(player, false, GearOrbsRules.FAIL_SLOT, "", false);
            return;
        }
        boolean keepIfFail = orbStack.getCount() >= 1;
        if (targetSlot instanceof ResultSlot || !targetSlot.mayPickup(player) || !targetSlot.allowModification(player)
                || !orbSlot.mayPickup(player) || !orbSlot.allowModification(player)) {
            playFailSound(player);
            GearOrbsNetwork.sendFeedback(player, false, GearOrbsRules.FAIL_SLOT, "", keepIfFail);
            return;
        }
        ItemStack target = targetSlot.getItem();
        if (target.isEmpty() || !GearRolls.eligible(target)) {
            playFailSound(player);
            GearOrbsNetwork.sendFeedback(player, false, GearOrbsRules.FAIL_INELIGIBLE, "", keepIfFail);
            return;
        }

        GearRolls.migrateVersion(target);
        CompoundTag data = GearRolls.read(target);
        int currentRank = data.getInt("Version") == 0 ? GearOrbsRules.RANK_COMMON : GearRolls.rank(target).ordinal();
        List<GearOrbsRules.AffixData> currentAffixes = readAffixes(data);
        List<GearOrbsRules.PoolStat> pool = GearRolls.pool(target).stream()
                .map(st -> new GearOrbsRules.PoolStat(st.name(), st.prefix, st.unit))
                .toList();

        var result = GearOrbsRules.apply(
                orb.orbType, orb.orbLevel, currentRank, currentAffixes, pool,
                new Random(player.getRandom().nextLong()));

        if (!result.applied()) {
            playFailSound(player);
            GearOrbsNetwork.sendFeedback(player, false, result.messageKey(), "",
                    GearOrbsRules.shouldKeepArmed(false, orbStack.getCount()));
            return;
        }

        // Apply mutated TowerGear while preserving Quality, Origin, Damage, Enchants, CustomName, and Locked affixes
        CompoundTag updated = data.copy();
        updated.putInt("Version", GearRules.CURRENT_VERSION);
        updated.putInt("Rank", result.newRankOrdinal());
        if (!updated.contains("Quality")) updated.putInt("Quality", 50);
        if (!updated.contains("Origin")) updated.putString("Origin", GearRolls.Source.CRAFT.name());

        ListTag affixList = new ListTag();
        for (var a : result.newAffixes()) {
            CompoundTag tag = new CompoundTag();
            tag.putString("Stat", a.stat());
            tag.putInt("Tier", a.tier());
            tag.putDouble("Value", a.value());
            if (a.locked()) tag.putBoolean("Locked", true);
            affixList.add(tag);
        }
        updated.put("Affixes", affixList);
        target.getOrCreateTag().put(GearRolls.KEY, updated);

        orbStack.shrink(1);
        orbSlot.setChanged();
        targetSlot.setChanged();
        menu.broadcastChanges();

        player.level().playSound(null, player.blockPosition(),
                SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.65f, 1.15f);
        boolean keepArmed = GearOrbsRules.shouldKeepArmed(true, orbStack.getCount());
        GearOrbsNetwork.sendFeedback(player, true, result.messageKey(), "", keepArmed);
    }

    private static void playFailSound(ServerPlayer player) {
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.5f, 1.1f);
    }

    private static List<GearOrbsRules.AffixData> readAffixes(CompoundTag data) {
        List<GearOrbsRules.AffixData> out = new ArrayList<>();
        if (data.getInt("Version") == 0) return out;
        for (var tag : data.getList("Affixes", 10)) {
            if (!(tag instanceof CompoundTag a)) continue;
            String statName = a.getString("Stat");
            boolean prefix = true;
            try {
                prefix = GearRolls.Stat.valueOf(statName).prefix;
            } catch (IllegalArgumentException ignored) {}
            out.add(new GearOrbsRules.AffixData(statName, prefix, a.getInt("Tier"), a.getDouble("Value"), a.getBoolean("Locked")));
        }
        return out;
    }

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("toe").then(Commands.literal("orb")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("give")
                        .then(Commands.argument("type", StringArgumentType.word())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                                        Arrays.stream(GearOrbsRules.OrbType.values()).map(GearOrbsRules.OrbType::id), b))
                                .then(Commands.argument("level", IntegerArgumentType.integer(1, 3))
                                        .executes(ctx -> giveOrb(ctx.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(ctx, "type"),
                                                IntegerArgumentType.getInteger(ctx, "level"), 1))
                                        .then(Commands.argument("qty", IntegerArgumentType.integer(1, 64))
                                                .executes(ctx -> giveOrb(ctx.getSource().getPlayerOrException(),
                                                        StringArgumentType.getString(ctx, "type"),
                                                        IntegerArgumentType.getInteger(ctx, "level"),
                                                        IntegerArgumentType.getInteger(ctx, "qty")))))))));
    }

    private static int giveOrb(ServerPlayer player, String typeStr, int levelNum, int qty) {
        GearOrbsRules.OrbType matched = null;
        for (var t : GearOrbsRules.OrbType.values()) {
            if (t.id().equalsIgnoreCase(typeStr)) { matched = t; break; }
        }
        if (matched == null) return 0;
        var level = GearOrbsRules.OrbLevel.values()[Math.max(0, Math.min(2, levelNum - 1))];
        Item item = get(matched, level);
        if (item == null) return 0;
        ItemStack stack = new ItemStack(item, qty);
        if (!player.addItem(stack)) player.drop(stack, false);
        return qty;
    }
}
