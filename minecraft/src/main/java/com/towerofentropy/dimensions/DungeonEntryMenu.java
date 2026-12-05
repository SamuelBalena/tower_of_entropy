package com.towerofentropy.dimensions;

import com.towerofentropy.rpg.RpgConfig;
import com.towerofentropy.rpg.RpgData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = "towerofentropy")
public final class DungeonEntryMenu extends AbstractContainerMenu {
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, "towerofentropy");
    public static final RegistryObject<MenuType<DungeonEntryMenu>> TYPE = MENUS.register("dungeon_entry",
            () -> IForgeMenuType.create((id, inventory, data) ->
                    new DungeonEntryMenu(id, inventory, data.readBlockPos(), data.readBoolean(),
                            data.readUtf(), data.readVarInt(), data.readVarInt())));

    private final BlockPos portal;
    private final boolean physicalPortal;
    private final String theme;
    private final int reference;
    private final int levelCap;
    private final net.minecraft.world.level.Level level;

    private DungeonEntryMenu(int id, Inventory inventory, BlockPos portal, boolean physicalPortal,
                             String theme, int reference, int levelCap) {
        super(TYPE.get(), id);
        this.portal = portal.immutable();
        this.physicalPortal = physicalPortal;
        this.theme = theme;
        this.reference = reference;
        this.levelCap = levelCap;
        this.level = inventory.player.level();
    }

    public static void register(IEventBus bus) {
        MENUS.register(bus);
    }

    static void open(ServerPlayer player, BlockPos portal, String theme) {
        open(player, portal, theme, true);
    }

    static boolean openCommand(ServerPlayer player, String theme) {
        return open(player, player.blockPosition(), theme, false);
    }

    private static boolean open(ServerPlayer player, BlockPos portal, String theme, boolean physicalPortal) {
        if (player.level().dimension() != net.minecraft.world.level.Level.OVERWORLD) return false;
        int reference = RpgData.level(RpgData.data(player));
        int levelCap = Math.min(150, RpgConfig.MOB_LIMIT.get());
        NetworkHooks.openScreen(player, new SimpleMenuProvider(
                (id, inventory, owner) -> new DungeonEntryMenu(id, inventory, portal, physicalPortal, theme, reference, levelCap),
                Component.translatable("gui.towerofentropy.dungeon.difficulty")), data -> {
                    data.writeBlockPos(portal);
                    data.writeBoolean(physicalPortal);
                    data.writeUtf(theme);
                    data.writeVarInt(reference);
                    data.writeVarInt(levelCap);
                });
        return true;
    }

    public int level(DungeonDifficulty difficulty, int variation) {
        return difficulty.level(reference, variation, levelCap);
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive() && player.level() == level && level.hasChunkAt(portal)
                && player.distanceToSqr(portal.getX() + .5, portal.getY() + .5, portal.getZ() + .5) <= 64
                && (!physicalPortal || level.getBlockState(portal).getBlock().asItem() == DimensionPortals.entry(theme));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        var choices = DungeonDifficulty.values();
        if (!(player instanceof ServerPlayer serverPlayer) || !stillValid(player) || id < 0 || id >= choices.length) return false;
        if (!physicalPortal && !serverPlayer.hasPermissions(2)) return false;
        serverPlayer.closeContainer();
        boolean tower=false;
        if(physicalPortal) {
            var key=net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE,
                    new net.minecraft.resources.ResourceLocation("towerofentropy","dungeon_tower_"+theme));
            tower=serverPlayer.serverLevel().structureManager().getStructureWithPieceAt(portal,key).isValid();
        }
        boolean entered=TemporaryDimensions.activate(serverPlayer,theme,choices[id],reference);
        if(entered && tower) com.towerofentropy.rpg.Titles.distinct(serverPlayer,"towers",theme);
        return entered;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void abortOnDamage(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.containerMenu instanceof DungeonEntryMenu)
            player.closeContainer();
    }

    @SubscribeEvent
    public static void blockAttack(net.minecraftforge.event.entity.player.AttackEntityEvent event) {
        if (event.getEntity().containerMenu instanceof DungeonEntryMenu) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void blockMining(net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity().containerMenu instanceof DungeonEntryMenu) event.setCanceled(true);
    }
}
