package com.towerofentropy.dimensions;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class DimensionPortals {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "towerofentropy");
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "towerofentropy");
    static final RegistryObject<Block> EXIT = BLOCKS.register("volcanic_exit", () -> new Portal(null));
    private static final java.util.Map<String, RegistryObject<Item>> ENTRIES = new java.util.LinkedHashMap<>();

    static {
        for (String theme : DimensionTheme.BUILT_INS) {
            String id = theme + "_portal";
            var block = BLOCKS.register(id, () -> new Portal(theme));
            ENTRIES.put(theme, ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties())));
        }
    }

    static Item entry(String theme) {
        var item = ENTRIES.get(theme);
        return item == null ? null : item.get();
    }

    private DimensionPortals() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }

    private static final class Portal extends Block {
        private final String theme;

        private Portal(String theme) {
            super(BlockBehaviour.Properties.copy(theme == null ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN)
                    .strength(theme == null ? -1 : 6, 1200).lightLevel(state -> theme == null ? 12 : 6));
            this.theme = theme;
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos position, Player player,
                InteractionHand hand, BlockHitResult hit) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (player instanceof ServerPlayer serverPlayer) {
                if (theme == null) TemporaryDimensions.leave(serverPlayer, false);
                else TemporaryDimensions.activateFromPortal(serverPlayer, position, theme);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}
