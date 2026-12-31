package com.towerofentropy.rpg;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.towerofentropy.TowerOfEntropy;
import com.towerofentropy.combat.ClassArmor;
import com.towerofentropy.combat.ClassArsenal;
import com.towerofentropy.inventory.CoinPouchItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Developer/QA command {@code /toe kit starter <warrior|archer|mage>}:
 * grants clean (common, 0-affix) class armor, main weapon + offhand, lantern, coin pouch,
 * and 20 of each of the 21 crafting orbs.
 */
@Mod.EventBusSubscriber(modid = TowerOfEntropy.MOD_ID)
public final class StarterKitCommand {
    public static final int ORBS_PER_TYPE = 20;

    private StarterKitCommand() {}

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("toe").then(Commands.literal("kit")
                .requires(source -> source.hasPermission(2) || source.getServer().isSingleplayer())
                .then(Commands.literal("starter")
                        .executes(ctx -> {
                            var player = ctx.getSource().getPlayerOrException();
                            var role = RpgData.role(RpgData.data(player));
                            String cls = role != null ? role.name().toLowerCase(Locale.ROOT) : "warrior";
                            return giveStarterKit(player, cls);
                        })
                        .then(Commands.argument("class", StringArgumentType.word())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(List.of("warrior", "archer", "mage"), b))
                                .executes(ctx -> giveStarterKit(
                                        ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, "class")))))));

        event.getDispatcher().register(Commands.literal("toe").then(Commands.literal("class")
                .requires(source -> source.hasPermission(2) || source.getServer().isSingleplayer())
                .then(Commands.argument("class", StringArgumentType.word())
                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(List.of("warrior", "archer", "mage"), b))
                        .executes(ctx -> switchClass(
                                ctx.getSource().getPlayerOrException(),
                                StringArgumentType.getString(ctx, "class"), false))
                        .then(Commands.literal("equip")
                                .executes(ctx -> switchClass(
                                        ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, "class"), true))))));
    }

    private static int switchClass(ServerPlayer player, String classArg, boolean equipArmor) {
        String key = classArg.toLowerCase(Locale.ROOT);
        RpgData.Role target = switch (key) {
            case "warrior" -> RpgData.Role.WARRIOR;
            case "archer" -> RpgData.Role.ARCHER;
            case "mage" -> RpgData.Role.MAGE;
            default -> null;
        };
        if (target == null) {
            player.sendSystemMessage(Component.literal("§cClasse inválida. Use: /toe class <warrior|archer|mage> [equip]"));
            return 0;
        }
        var data = RpgData.data(player);
        data.putInt("class", target.ordinal() + 1);
        data.putString("role", target.name());
        RpgData.updateNatural(data);
        RpgData.resetResources(data);
        PassiveTreeData.migrateIfNeeded(data);
        RpgEvents.refreshBuild(player, data);
        RpgNetwork.sync(player);
        CharacterUiNetwork.syncStatus(player);

        if (equipArmor) {
            Item[] armorSet = switch (target) {
                case WARRIOR -> new Item[]{ClassArmor.WARRIOR_HELMET.get(), ClassArmor.WARRIOR_CHESTPLATE.get(),
                        ClassArmor.WARRIOR_LEGGINGS.get(), ClassArmor.WARRIOR_BOOTS.get()};
                case ARCHER -> new Item[]{ClassArmor.ARCHER_HOOD.get(), ClassArmor.ARCHER_CHESTPLATE.get(),
                        ClassArmor.ARCHER_LEGGINGS.get(), ClassArmor.ARCHER_BOOTS.get()};
                case MAGE -> new Item[]{ClassArmor.MAGE_HAT.get(), ClassArmor.MAGE_CHESTPLATE.get(),
                        ClassArmor.MAGE_LEGGINGS.get(), ClassArmor.MAGE_BOOTS.get()};
            };
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int i = 0; i < slots.length; i++) {
                ItemStack prev = player.getItemBySlot(slots[i]).copy();
                player.setItemSlot(slots[i], cleanGear(armorSet[i]));
                if (!prev.isEmpty() && !player.getInventory().add(prev)) {
                    var drop = player.drop(prev, false);
                    if (drop != null) drop.setNoPickUpDelay();
                }
            }
            player.inventoryMenu.broadcastChanges();
            player.sendSystemMessage(Component.literal("§aClasse alterada para §e" + key + "§a e armadura equipada (itens anteriores preservados no inventário)."));
        } else {
            player.sendSystemMessage(Component.literal("§aClasse alterada para §e" + key + "§a. Use §e/toe class " + key + " equip§a para vestir a armadura da classe."));
        }
        return 1;
    }

    private static int giveStarterKit(ServerPlayer player, String classArg) {
        String key = classArg.toLowerCase(Locale.ROOT);
        List<ItemStack> kit = new ArrayList<>();
        switch (key) {
            case "warrior" -> {
                kit.add(cleanGear(ClassArmor.WARRIOR_HELMET.get()));
                kit.add(cleanGear(ClassArmor.WARRIOR_CHESTPLATE.get()));
                kit.add(cleanGear(ClassArmor.WARRIOR_LEGGINGS.get()));
                kit.add(cleanGear(ClassArmor.WARRIOR_BOOTS.get()));
                kit.add(cleanGear(Items.IRON_SWORD));
                kit.add(cleanGear(Items.SHIELD));
            }
            case "archer" -> {
                kit.add(cleanGear(ClassArmor.ARCHER_HOOD.get()));
                kit.add(cleanGear(ClassArmor.ARCHER_CHESTPLATE.get()));
                kit.add(cleanGear(ClassArmor.ARCHER_LEGGINGS.get()));
                kit.add(cleanGear(ClassArmor.ARCHER_BOOTS.get()));
                kit.add(cleanGear(Items.BOW));
                kit.add(cleanGear(ClassArsenal.QUIVER.get()));
                kit.add(new ItemStack(Items.ARROW, 64));
            }
            case "mage" -> {
                kit.add(cleanGear(ClassArmor.MAGE_HAT.get()));
                kit.add(cleanGear(ClassArmor.MAGE_CHESTPLATE.get()));
                kit.add(cleanGear(ClassArmor.MAGE_LEGGINGS.get()));
                kit.add(cleanGear(ClassArmor.MAGE_BOOTS.get()));
                kit.add(cleanGear(ClassArsenal.GRIMOIRE.get()));
                kit.add(cleanGear(ClassArsenal.MAGE_SCROLL.get()));
            }
            default -> {
                player.sendSystemMessage(Component.literal("§cClasse inválida. Use: warrior, archer ou mage."));
                return 0;
            }
        }

        // Common utility items + Accessories (2 Rings, 1 Amulet with +FOR/+DES/+INT, 1 Belt)
        kit.add(new ItemStack(Items.LANTERN, 1));
        kit.add(new ItemStack(CoinPouchItem.ITEM.get(), 1));
        kit.add(starterJewelry(JewelryItems.IRON_RING.get(), "redstone", 20));
        kit.add(starterJewelry(JewelryItems.IRON_RING.get(), "emerald", 20));
        kit.add(starterJewelry(JewelryItems.IRON_AMULET.get(), "pure", 30));
        kit.add(cleanGear(JewelryItems.LEATHER_BELT.get()));

        // 20 of each of the 21 crafting orbs
        for (var type : GearOrbsRules.OrbType.values()) {
            for (var level : GearOrbsRules.OrbLevel.values()) {
                Item orb = GearOrbs.get(type, level);
                if (orb != null) {
                    kit.add(new ItemStack(orb, ORBS_PER_TYPE));
                }
            }
        }

        int dropped = 0;
        for (ItemStack stack : kit) {
            if (!player.getInventory().add(stack)) {
                var entity = player.drop(stack, false);
                if (entity != null) entity.setNoPickUpDelay();
                dropped++;
            }
        }
        player.inventoryMenu.broadcastChanges();

        String msg = "§aKit starter (" + key + ") entregue (armadura, armas, lanterna, bolsinha e 21×20 orbes).";
        if (dropped > 0) {
            msg += " §e" + dropped + " pilhas extras foram dropadas aos seus pés.";
        }
        player.sendSystemMessage(Component.literal(msg));
        return kit.size();
    }

    /**
     * Creates a clean Common (0-affix) item ready for crafting orbs (Transmutation/Alchemy)
     * and marked with CURRENT_VERSION so GearRolls.migrate does not auto-roll random rarity on it.
     */
    private static ItemStack starterJewelry(Item item, String core, int iLvl) {
        ItemStack stack = cleanGear(item);
        CompoundTag gear = stack.getOrCreateTag().getCompound(GearRolls.KEY);
        gear.putString("Core", core);
        gear.putInt("ItemLevel", iLvl);
        stack.getOrCreateTag().put(GearRolls.KEY, gear);
        return stack;
    }

    private static ItemStack cleanGear(Item item) {
        ItemStack stack = new ItemStack(item, 1);
        if (GearRolls.eligible(stack)) {
            CompoundTag gear = new CompoundTag();
            gear.putInt("Version", GearRules.CURRENT_VERSION);
            gear.putInt("Rank", GearOrbsRules.RANK_COMMON);
            gear.putInt("Quality", 50);
            gear.putString("Origin", GearRolls.Source.CRAFT.name());
            gear.put("Affixes", new ListTag());
            stack.getOrCreateTag().put(GearRolls.KEY, gear);
        }
        return stack;
    }
}
