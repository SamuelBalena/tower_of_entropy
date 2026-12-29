package com.towerofentropy.rpg;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.towerofentropy.inventory.QuickSlots;
import com.towerofentropy.inventory.ExtraStorage;
import com.towerofentropy.inventory.EquipmentSlots;

public final class RpgData {
    public enum Role {
        WARRIOR(9,4,2,Items.STONE_SWORD,Items.LEATHER_CHESTPLATE,EquipmentSlot.CHEST),
        ARCHER(2,9,4,Items.BOW,Items.LEATHER_BOOTS,EquipmentSlot.FEET),
        MAGE(2,4,9,Items.BOOK,Items.LEATHER_HELMET,EquipmentSlot.HEAD);
        final int str,dex,intel;
        final Item weapon,armor;
        final EquipmentSlot slot;
        Role(int str,int dex,int intel,Item weapon,Item armor,EquipmentSlot slot) {
            this.str=str;this.dex=dex;this.intel=intel;this.weapon=weapon;this.armor=armor;this.slot=slot;
        }
    }
    public static final String KEY="TowerOfEntropyRpg";
    public static final String[] ATTRIBUTES={"str","dex","int"};
    private RpgData() {}

    public static CompoundTag data(ServerPlayer p) {
        var source=p.getPersistentData();
        if(!source.contains(KEY,10)) source.put(KEY,new CompoundTag());
        return source.getCompound(KEY);
    }
    public static Role role(CompoundTag data) {
        int value=data.getInt("class");
        return value>=1 && value<=Role.values().length ? Role.values()[value-1]:null;
    }
    public static int level(CompoundTag data) { return Math.max(1,data.getInt("level")); }
    public static int required(int level) {
        return curve(level, RpgConfig.CURVE_BASE.get(), RpgConfig.CURVE_LINEAR.get(), RpgConfig.CURVE_QUADRATIC.get());
    }
    private static int curve(int level, int base, int linear, double quadratic) {
        int n = Math.max(0, level - 1);
        return base + linear * n + (int)Math.floor((double)n * n * quadratic);
    }
    static void migrateProgress(CompoundTag data) {
        if (role(data) == null || data.getBoolean("d008Progression")) return;
        int level = level(data);
        int previous = curve(level, RpgConfig.XP_BASE.get(), RpgConfig.XP_LINEAR.get(), RpgConfig.XP_QUADRATIC.get());
        int next = required(level);
        int xp = Math.max(0, data.getInt("xp"));
        data.putInt("xp", level >= levelCap() ? 0 : (int)Math.min(next - 1L, (long)xp * next / previous));
        data.putBoolean("d008Progression", true);
    }
    static int levelCap() {
        return Math.min(150, RpgConfig.LEVEL_LIMIT.get());
    }
    public static int capacity() { return RpgConfig.RESOURCE_MAX.get(); }
    static int capacity(CompoundTag data) {
        return capacity() + (int)BuildAttribute.CAPACITY.effect(data) + data.getInt("gearCapacity");
    }

    static void updateNatural(CompoundTag data) {
        var role = role(data);
        if (role == null) return;
        int[] base = startingAttributes(role);
        int levels = Math.min(150, level(data)) - 1;
        if (!data.getBoolean("d009Attributes")) {
            int refund = 0;
            for (int index = 0; index < ATTRIBUTES.length; index++) {
                refund += Math.max(0, Math.min(500, data.getInt(ATTRIBUTES[index]) - base[index]));
            }
            data.putInt("points", Math.max(0, data.getInt("points")) + refund);
            data.putBoolean("d009Attributes", true);
        }
        for (int index = 0; index < ATTRIBUTES.length; index++) {
            data.putInt(ATTRIBUTES[index], base[index] + (index == role.ordinal() ? levels : levels / 3));
        }
    }
    static double evasion(CompoundTag data) {
        return Math.min(RpgConfig.EVASION_CAP.get(), data.getInt("dex") * RpgConfig.EVASION_PER_DEX.get());
    }
    static float maxShield(CompoundTag data) {
        return data.getInt("int") * RpgConfig.SHIELD_PER_INT.get().floatValue() + data.getFloat("gearShield");
    }
    static int[] startingAttributes(Role role) {
        var values = RpgConfig.CLASS_ATTRIBUTES.get(role.ordinal()).get();
        return values.size()==3 ? new int[]{values.get(0),values.get(1),values.get(2)} : new int[]{role.str,role.dex,role.intel};
    }
    public static void select(ServerPlayer p,int choice) {
        var data=data(p);
        if(role(data)!=null || choice<0 || choice>=Role.values().length) return;
        var role=Role.values()[choice];
        data.putInt("version",1);
        data.putBoolean("d008Progression", true);
        data.putInt("class",choice+1);
        data.putInt("level",1);
        int[] stats=startingAttributes(role);
        for (int i=0;i<ATTRIBUTES.length;i++) data.putInt(ATTRIBUTES[i],stats[i]);
        resetResources(data);
        var weapon=new ItemStack(role == Role.MAGE ? com.towerofentropy.combat.ClassArsenal.GRIMOIRE.get() : role.weapon);
        if (role == Role.MAGE) data.putBoolean("fireGrimoireGranted", true);
        var armor=ClassEquipment.bind(new ItemStack(role.armor),role);
        ItemStack offhandKit=ItemStack.EMPTY;
        if (role == Role.ARCHER) {
            offhandKit=new ItemStack(com.towerofentropy.combat.ClassArsenal.QUIVER.get());
            data.putBoolean("quiverGranted", true);
            if (p.getInventory().getItem(QuickSlots.OFFHAND).isEmpty()) {
                p.getInventory().setItem(QuickSlots.OFFHAND, offhandKit);
                offhandKit=ItemStack.EMPTY;
            }
        } else if (role == Role.MAGE) {
            offhandKit=new ItemStack(com.towerofentropy.combat.ClassArsenal.MAGE_SCROLL.get());
            data.putBoolean("mageScrollGranted", true);
            if (p.getInventory().getItem(QuickSlots.OFFHAND).isEmpty()) {
                p.getInventory().setItem(QuickSlots.OFFHAND, offhandKit);
                offhandKit=ItemStack.EMPTY;
            }
        }
        if(p.getInventory().getItem(QuickSlots.WEAPON).isEmpty()) {
            p.getInventory().setItem(QuickSlots.WEAPON,weapon);
            weapon=ItemStack.EMPTY;
        }
        if(p.getItemBySlot(role.slot).isEmpty()) {
            p.setItemSlot(role.slot,armor);
            armor=ItemStack.EMPTY;
        }
        var pending=new net.minecraft.nbt.ListTag();
        for(var stack:new ItemStack[]{weapon,armor,offhandKit,new ItemStack(Items.COOKED_BEEF,5)}) {
            if(!stack.isEmpty()) pending.add(stack.save(new CompoundTag()));
        }
        data.put("pendingKit",pending);
        grantBackpack(p,data);
        var lantern=new ItemStack(Items.LANTERN);
        if(com.towerofentropy.inventory.BeltLantern.equip(p,lantern)!=com.towerofentropy.inventory.BeltLantern.Result.EQUIPPED)
            pending.add(lantern.save(new CompoundTag()));
        data.putBoolean("kitGranted",true);
        deliver(p,data);
        RpgNetwork.sync(p);
    }
    static void deliver(ServerPlayer p,CompoundTag data) {
        grantBackpack(p,data);
        var pending=data.getList("pendingKit",10);
        if (role(data) == Role.MAGE && !data.getBoolean("fireGrimoireGranted")) {
            var item = com.towerofentropy.combat.ClassArsenal.GRIMOIRE.get();
            var weapon = p.getInventory().getItem(QuickSlots.WEAPON);
            boolean owned = p.getInventory().contains(new ItemStack(item)) || pending.stream()
                    .anyMatch(tag -> ItemStack.of((CompoundTag) tag).is(item));
            if (!owned && (weapon.isEmpty() || weapon.is(Items.BOOK))) {
                p.getInventory().setItem(QuickSlots.WEAPON, new ItemStack(item));
                if (!weapon.isEmpty()) pending.add(weapon.save(new CompoundTag()));
            } else if (!owned) pending.add(new ItemStack(item).save(new CompoundTag()));
            data.put("pendingKit", pending);
            data.putBoolean("fireGrimoireGranted", true);
        }
        if (role(data) == Role.ARCHER && !data.getBoolean("quiverGranted")) {
            var item = com.towerofentropy.combat.ClassArsenal.QUIVER.get();
            var offhand = p.getInventory().getItem(QuickSlots.OFFHAND);
            boolean owned = p.getInventory().contains(new ItemStack(item)) || pending.stream()
                    .anyMatch(tag -> ItemStack.of((CompoundTag) tag).is(item));
            if (!owned && offhand.isEmpty()) {
                p.getInventory().setItem(QuickSlots.OFFHAND, new ItemStack(item));
            } else if (!owned) {
                pending.add(new ItemStack(item).save(new CompoundTag()));
            }
            data.put("pendingKit", pending);
            data.putBoolean("quiverGranted", true);
        }
        if (role(data) == Role.MAGE && !data.getBoolean("mageScrollGranted")) {
            var item = com.towerofentropy.combat.ClassArsenal.MAGE_SCROLL.get();
            var offhand = p.getInventory().getItem(QuickSlots.OFFHAND);
            boolean owned = p.getInventory().contains(new ItemStack(item)) || pending.stream()
                    .anyMatch(tag -> ItemStack.of((CompoundTag) tag).is(item));
            if (!owned && offhand.isEmpty()) {
                p.getInventory().setItem(QuickSlots.OFFHAND, new ItemStack(item));
            } else if (!owned) {
                pending.add(new ItemStack(item).save(new CompoundTag()));
            }
            data.put("pendingKit", pending);
            data.putBoolean("mageScrollGranted", true);
        }
        var pack=p.getInventory().getItem(com.towerofentropy.inventory.BackpackSlot.INDEX);
        var legacy=com.towerofentropy.inventory.BackpackSlot.lantern(pack);
        if(!legacy.isEmpty()) {
            var result=com.towerofentropy.inventory.BeltLantern.equip(p,legacy);
            if(result!=com.towerofentropy.inventory.BeltLantern.Result.UNAVAILABLE) {
                if(result==com.towerofentropy.inventory.BeltLantern.Result.OCCUPIED)
                    pending.add(legacy.save(new CompoundTag()));
                com.towerofentropy.inventory.BackpackSlot.clearLegacyLantern(pack);
                data.put("pendingKit",pending);
                p.inventoryMenu.broadcastChanges();
            }
        }
        if(pending.isEmpty()) return;
        var left=new net.minecraft.nbt.ListTag();
        for(int i=0;i<pending.size();i++) {
            var stack=ItemStack.of(pending.getCompound(i));
            deposit(p,stack,false);
            deposit(p,stack,true);
            if(!stack.isEmpty()) left.add(stack.save(new CompoundTag()));
        }
        data.put("pendingKit",left);
        p.inventoryMenu.broadcastChanges();
    }

    private static void grantBackpack(ServerPlayer player,CompoundTag data) {
        if(data.getBoolean("backpackGrantV1")) return;
        var basic=com.towerofentropy.inventory.BackpackSlot.basic();
        if(basic.isEmpty()) return;
        var equipped=player.inventoryMenu.getSlot(com.towerofentropy.inventory.BackpackSlot.INDEX);
        boolean hasPack=false;
        for(var slot:player.inventoryMenu.slots) {
            if(slot.index<9) continue;
            var stack=slot.getItem();
            if(stack.is(com.towerofentropy.inventory.BackpackSlot.item())) {
                var converted=basic.copy();
                if(stack.hasTag()) converted.setTag(stack.getTag().copy());
                slot.set(converted);
                stack=converted;
            }
            hasPack |= com.towerofentropy.inventory.BackpackSlot.functional(stack);
        }
        if(!hasPack) {
            if(!equipped.hasItem()) equipped.set(basic);
            else {
                var pending=data.getList("pendingKit",10);
                pending.add(basic.save(new CompoundTag()));
                data.put("pendingKit",pending);
            }
        }
        data.putBoolean("backpackGrantV1",true);
        player.inventoryMenu.broadcastChanges();
    }

    private static void deposit(ServerPlayer player, ItemStack stack, boolean empty) {
        for (int id=10; id<EquipmentSlots.WINGS && !stack.isEmpty(); id++) {
            // Ordinary storage, visible hotbar, and the three appended storage slots.
            if ((id>=35 && id<36) || (id>=36+QuickSlots.COUNT && id<ExtraStorage.FIRST_MENU_SLOT)) continue;
            var slot = player.inventoryMenu.getSlot(id);
            if (slot.getItem().isEmpty() == empty) slot.safeInsert(stack);
        }
    }
    static void resetResources(CompoundTag data) {
        var role=role(data);
        data.putFloat("resource",role==Role.WARRIOR?0:capacity(data));
        data.putFloat("shield",role==Role.MAGE?maxShield(data):0);
        data.putLong("shieldDelay",0);
    }
    public static void allocate(ServerPlayer p,int index) {
        var data=data(p);
        updateNatural(data);
        if(role(data)==null||index<0||index>=BuildAttribute.values().length||data.getInt("points")<=0) return;
        var attribute = BuildAttribute.values()[index];
        String key=attribute.key();
        if (data.getInt(key) >= attribute.cap()) return;
        data.putInt(key,data.getInt(key)+1);
        data.putInt("points",data.getInt("points")-1);
        RpgNetwork.sync(p);
    }
    static void grantXp(ServerPlayer p,int amount) {
        var data=data(p);
        if(role(data)==null||amount<=0) return;
        migrateProgress(data);
        int level=level(data),cap=levelCap();
        if(level>=cap) return;
        int xp=data.getInt("xp")+Math.min(amount, required(level));
        boolean advanced = xp >= required(level);
        if(advanced) {
            xp-=required(level++);
            data.putInt("points",data.getInt("points")+RpgConfig.pointsPerLevel());
        }
        data.putInt("level",level);
        data.putInt("xp",level>=cap?0:Math.min(required(level)-1,xp));
        RpgNetwork.sync(p);
        if (advanced) {
            RpgNetwork.levelUp(p, level, RpgConfig.pointsPerLevel());
            if (!data.getBoolean("adminLevel")) Titles.level(p,true);
        }
    }
}
