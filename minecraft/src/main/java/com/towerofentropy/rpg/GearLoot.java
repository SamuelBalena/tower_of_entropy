package com.towerofentropy.rpg;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class GearLoot extends LootModifier {
    private static final Codec<GearLoot> CODEC =
            RecordCodecBuilder.create(instance -> codecStart(instance).apply(instance,GearLoot::new));
    private static final DeferredRegister<Codec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS,"towerofentropy");
    static { SERIALIZERS.register("equipment_roll",()->CODEC); }

    private GearLoot(LootItemCondition[] conditions) { super(conditions); }
    public static void register(IEventBus bus) { SERIALIZERS.register(bus); }
    @Override public Codec<? extends IGlobalLootModifier> codec() { return CODEC; }
    @Override protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> drops,LootContext context) {
        var id=context.getQueriedLootTableId();
        String path=id.getPath();
        if (!path.startsWith("chests/")) return drops;
        var source=GearRolls.Source.COMMON;
        if (id.getNamespace().equals("towerofentropy") && path.startsWith("chests/dungeon/")) {
            source=switch(path.substring("chests/dungeon/".length())) {
                case "easy" -> GearRolls.Source.EASY;
                case "hard" -> GearRolls.Source.HARD;
                default -> GearRolls.Source.MEDIUM;
            };
        }
        for (var stack:drops) GearRolls.generate(stack,context.getRandom(),source);
        return drops;
    }
}
