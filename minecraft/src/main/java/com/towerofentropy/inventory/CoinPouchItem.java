package com.towerofentropy.inventory;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Persistent tiered Coin Pouch stored directly on ItemStack NBT (18 -> 54 slots). */
public final class CoinPouchItem extends Item {
    public static final int MAX_TIER = 4;
    public static final int MAX_SLOTS = 54;
    public static final String TAG_TIER = "Tier";
    public static final String TAG_ITEMS = "Items";

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "towerofentropy");
    public static final RegistryObject<Item> ITEM = ITEMS.register("coin_pouch", () -> new CoinPouchItem(new Properties().stacksTo(1)));

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }

    private CoinPouchItem(Properties props) {
        super(props);
    }

    public static int tier(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTag()) return 0;
        return Math.max(0, Math.min(MAX_TIER, stack.getTag().getInt(TAG_TIER)));
    }

    public static void setTier(ItemStack stack, int next) {
        stack.getOrCreateTag().putInt(TAG_TIER, Math.max(0, Math.min(MAX_TIER, next)));
    }

    public static int rowsForTier(int tier) {
        return Math.max(2, Math.min(6, 2 + tier));
    }

    public static int slotsForTier(int tier) {
        return rowsForTier(tier) * 9;
    }

    public static String tierName(int tier) {
        return switch (Math.max(0, Math.min(MAX_TIER, tier))) {
            case 0 -> "Couro";
            case 1 -> "Ferro";
            case 2 -> "Ouro";
            case 3 -> "Diamante";
            default -> "Netherite";
        };
    }

    public static Item upgradeMaterial(int currentTier) {
        return switch (currentTier) {
            case 0 -> Items.IRON_INGOT;
            case 1 -> Items.GOLD_INGOT;
            case 2 -> Items.DIAMOND;
            case 3 -> Items.NETHERITE_INGOT;
            default -> null;
        };
    }

    public static ItemStack[] loadItems(ItemStack pouch) {
        ItemStack[] items = new ItemStack[MAX_SLOTS];
        for (int i = 0; i < MAX_SLOTS; i++) items[i] = ItemStack.EMPTY;
        if (!pouch.hasTag()) return items;
        ListTag list = pouch.getTag().getList(TAG_ITEMS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("Slot") & 255;
            if (slot >= 0 && slot < MAX_SLOTS) {
                items[slot] = ItemStack.of(entry);
            }
        }
        return items;
    }

    public static void saveItems(ItemStack pouch, ItemStack[] items) {
        ListTag list = new ListTag();
        for (int i = 0; i < Math.min(MAX_SLOTS, items.length); i++) {
            ItemStack st = items[i];
            if (st != null && !st.isEmpty()) {
                CompoundTag entry = new CompoundTag();
                entry.putByte("Slot", (byte) i);
                st.save(entry);
                list.add(entry);
            }
        }
        pouch.getOrCreateTag().put(TAG_ITEMS, list);
    }

    public static int usedSlots(ItemStack pouch) {
        int count = 0;
        for (ItemStack st : loadItems(pouch)) {
            if (!st.isEmpty()) count++;
        }
        return count;
    }

    public static ItemStack findFirst(Player player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.getItem() instanceof CoinPouchItem) return st;
        }
        return ItemStack.EMPTY;
    }

    public static int findFirstSlot(Player player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() instanceof CoinPouchItem) return i;
        }
        return -1;
    }

    public static void open(ServerPlayer player, int invSlot) {
        if (invSlot < 0 || invSlot >= player.getInventory().getContainerSize()) return;
        ItemStack pouch = player.getInventory().getItem(invSlot);
        if (!(pouch.getItem() instanceof CoinPouchItem)) return;
        int currentTier = tier(pouch);
        NetworkHooks.openScreen(player, new SimpleMenuProvider(
                (id, inv, p) -> new CoinPouchMenu(id, inv, invSlot, currentTier),
                Component.literal("Bolsinha de Moedas (" + tierName(currentTier) + ")")),
                buf -> {
                    buf.writeVarInt(invSlot);
                    buf.writeVarInt(currentTier);
                });
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : QuickSlots.OFFHAND;
            open(sp, slot);
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        int t = tier(stack);
        int total = slotsForTier(t);
        int used = usedSlots(stack);
        tooltip.add(Component.literal("Tier " + t + " · " + tierName(t)).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Slots: " + used + " / " + total).withStyle(ChatFormatting.GRAY));
        Item next = upgradeMaterial(t);
        if (next != null) {
            tooltip.add(Component.literal("Upgrade: " + next.getDescription().getString()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
