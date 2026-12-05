package com.towerofentropy.inventory;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Method;
import java.util.Optional;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.IItemHandlerModifiable;

/** Equipment remains owned by the Curios belt capability. */
public final class BeltLantern {
    public enum Result { EQUIPPED, OCCUPIED, UNAVAILABLE }
    public record Equipped(ItemStack stack,int slot,boolean visible) {}
    private record Api(Method inventory,Method belt,Method stacks,Method renders,Method equip) {}
    private record Belt(Object inventory,IItemHandlerModifiable stacks,java.util.List<?> renders) {}
    private static Api api;
    private static boolean failed;

    private BeltLantern() {}

    public static Equipped equipped(Player player) {
        var belt=belt(player);
        if(belt!=null) for(int i=0;i<belt.stacks.getSlots();i++) {
            var stack=belt.stacks.getStackInSlot(i);
            if(stack.is(Items.LANTERN)) return new Equipped(stack,i,
                    i>=belt.renders.size() || Boolean.TRUE.equals(belt.renders.get(i)));
        }
        return null;
    }

    public static Result equip(Player player,ItemStack lantern) {
        var belt=belt(player);
        if(belt==null || belt.stacks.getSlots()==0 || !lantern.is(Items.LANTERN)) return Result.UNAVAILABLE;
        for(int i=0;i<belt.stacks.getSlots();i++) {
            if(!belt.stacks.getStackInSlot(i).isEmpty() || !belt.stacks.isItemValid(i,lantern)) continue;
            try {
                api.equip.invoke(belt.inventory,"belt",i,lantern.copyWithCount(1));
                return ItemStack.isSameItemSameTags(belt.stacks.getStackInSlot(i),lantern)
                        ? Result.EQUIPPED : Result.UNAVAILABLE;
            } catch (ReflectiveOperationException | LinkageError error) {
                LogUtils.getLogger().warn("Could not equip the Curios belt lantern",error);
                return Result.UNAVAILABLE;
            }
        }
        return Result.OCCUPIED;
    }

    private static Belt belt(Player player) {
        if(failed || !ModList.get().isLoaded("curios")) return null;
        try {
            if(api==null) {
                var curios=Class.forName("top.theillusivec4.curios.api.CuriosApi");
                var inventory=Class.forName("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
                var handler=Class.forName("top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler");
                api=new Api(curios.getMethod("getCuriosInventory",LivingEntity.class),
                        inventory.getMethod("getStacksHandler",String.class),handler.getMethod("getStacks"),handler.getMethod("getRenders"),
                        inventory.getMethod("setEquippedCurio",String.class,int.class,ItemStack.class));
            }
            var capability=((LazyOptional<?>)api.inventory.invoke(null,player)).resolve();
            if(capability.isEmpty()) return null;
            var handler=(Optional<?>)api.belt.invoke(capability.get(),"belt");
            return handler.isEmpty()?null:new Belt(capability.get(),(IItemHandlerModifiable)api.stacks.invoke(handler.get()),
                    (java.util.List<?>)api.renders.invoke(handler.get()));
        } catch(ReflectiveOperationException | LinkageError error) {
            failed=true;
            LogUtils.getLogger().warn("Curios belt integration is unavailable",error);
            return null;
        }
    }
}
