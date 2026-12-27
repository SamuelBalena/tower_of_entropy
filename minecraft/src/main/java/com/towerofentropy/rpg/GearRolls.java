package com.towerofentropy.rpg;

import com.towerofentropy.combat.ClassArsenal;
import com.towerofentropy.combat.WeaponTags;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy")
public final class GearRolls {
    private static final String KEY = "TowerGear";
    public enum Rank {
        COMMON(0xa8a8a8,1,1), UNCOMMON(0x76a66c,1.10,2), RARE(0x679bd2,1.25,4),
        EPIC(0xad83cc,1.45,6), LEGENDARY(0xd5a348,1.75,6);
        final int color, count;
        final double multiplier;
        Rank(int color,double multiplier,int count) { this.color=color;this.multiplier=multiplier;this.count=count; }
        String key() { return name().toLowerCase(Locale.ROOT); }
    }
    enum Source {
        LEGACY(55,25,14,5,1), CRAFT(58,25,12,4,1), COMMON(55,25,14,5,1),
        UNCOMMON(47,26,18,7,2), ELITE(35,28,22,11,4), MINIBOSS(26,26,25,16,7),
        GUARDIAN(19,27,26,19,9), EASY(52,26,15,6,1), MEDIUM(42,27,19,9,3), HARD(30,27,24,14,5);
        final int[] weights;
        Source(int... weights) { this.weights=weights; }
    }
    enum Stat {
        PHYSICAL(true,.45), MAGIC(true,.45), FIRE(true,.26), ICE(true,.26), LIGHTNING(true,.26), NECROTIC(true,.26),
        VENOM(true,.10), BLEED(true,.10), ATTACK_SPEED(false,.025),
        CRIT(false,.008), CRIT_DAMAGE(false,.045), LIFESTEAL(false,.007), PROJECTILE(false,.025),
        HEALTH(true,1.2), ARMOR(true,.45), SHIELD(true,1.1), EVASION(true,.007),
        DAMAGE_REDUCTION(false,.008), MOVE(false,.005), CAPACITY(true,2), RECOVERY(false,.018),
        XP(false,.012), DURABILITY(false,.02), GATHER(true,.035), HEALTH_REGEN(false,.07),
        FIRE_RESIST(false,.018), ICE_RESIST(false,.018), LIGHTNING_RESIST(false,.018), NECROTIC_RESIST(false,.018),
        VENOM_RESIST(false,.018), BLEED_RESIST(false,.018);
        final boolean prefix;
        final double unit;
        Stat(boolean prefix,double unit) { this.prefix=prefix;this.unit=unit; }
        String key() { return name().toLowerCase(Locale.ROOT); }
    }
    private static final List<Stat> ARMOR = List.of(Stat.HEALTH,Stat.ARMOR,Stat.SHIELD,Stat.EVASION,Stat.CAPACITY,
            Stat.DAMAGE_REDUCTION,Stat.MOVE,Stat.RECOVERY,Stat.HEALTH_REGEN,Stat.XP,Stat.DURABILITY,
            Stat.FIRE_RESIST,Stat.ICE_RESIST,Stat.LIGHTNING_RESIST,Stat.NECROTIC_RESIST,Stat.VENOM_RESIST,Stat.BLEED_RESIST);
    private static final List<Stat> TOOL = List.of(Stat.GATHER,Stat.PHYSICAL,Stat.HEALTH,Stat.XP,Stat.DURABILITY,Stat.MOVE);
    private GearRolls() {}

    public static boolean eligible(ItemStack stack) {
        return !stack.isEmpty() && (WeaponTags.isEquippedWeapon(stack) || stack.getItem() instanceof ArmorItem
                || stack.getItem() instanceof TieredItem || stack.getItem() instanceof ShieldItem
                || stack.getItem() instanceof TridentItem || stack.getItem() instanceof CrossbowItem);
    }
    static Rank rank(ItemStack stack) {
        return Rank.values()[net.minecraft.util.Mth.clamp(read(stack).getInt("Rank"),0,4)];
    }
    private static CompoundTag read(ItemStack stack) {
        var tag=stack.getTag();
        return tag==null ? new CompoundTag() : tag.getCompound(KEY);
    }
    static double base(ItemStack stack) {
        var data=read(stack);
        return data.getInt("Version")==0 ? 1 : rank(stack).multiplier
                *(1+(net.minecraft.util.Mth.clamp(data.getInt("Quality"),0,100)-50)*.004);
    }
    static void generate(ItemStack stack, RandomSource random, Source source) {
        if (!eligible(stack) || read(stack).getInt("Version") != 0) return;
        Rank rank=Rank.COMMON;
        if (source!=Source.LEGACY) {
            int roll=random.nextInt(100);
            for (var candidate:Rank.values()) {
                roll-=source.weights[candidate.ordinal()];
                if (roll<0) { rank=candidate; break; }
            }
        }
        generate(stack,random,source,rank);
    }
    static void generate(ItemStack stack, RandomSource random, Source source, Rank rank) {
        if (!eligible(stack) || read(stack).getInt("Version") != 0) return;
        var data = new CompoundTag();
        data.putInt("Version",1);
        data.putInt("Rank",rank.ordinal());
        data.putInt("Quality",source==Source.LEGACY ? 50 : random.nextInt(101));
        data.putString("Origin",source.name());
        var rolls = new ListTag();
        List<Stat> prefixes = new ArrayList<>(), suffixes = new ArrayList<>();
        for (var stat:pool(stack)) (stat.prefix ? prefixes : suffixes).add(stat);
        for (int i=0;i<rank.count;i++) {
            var candidates=i%2==0 ? prefixes : suffixes;
            if (candidates.isEmpty()) continue;
            var stat=candidates.remove(random.nextInt(candidates.size()));
            int tier=rank==Rank.LEGENDARY?4+random.nextInt(2):1+random.nextInt(rank.ordinal()+1);
            var affix=new CompoundTag();
            affix.putString("Stat",stat.name());
            affix.putInt("Tier",tier);
            affix.putDouble("Value",stat.unit*tier*(.85+random.nextDouble()*.3));
            rolls.add(affix);
        }
        data.put("Affixes",rolls);
        stack.getOrCreateTag().put(KEY,data);
        if (rank==Rank.LEGENDARY) enchant(stack);
    }
    private static List<Stat> pool(ItemStack stack) {
        if (stack.getItem() instanceof ArmorItem || stack.getItem() instanceof ShieldItem) {
            var role = ClassEquipment.required(stack);
            return ARMOR.stream().filter(stat -> switch(stat) {
                case ARMOR -> role==null || role==RpgData.Role.WARRIOR;
                case SHIELD -> role==null || role==RpgData.Role.MAGE;
                case EVASION -> role==null || role==RpgData.Role.ARCHER;
                default -> true;
            }).toList();
        }
        if (stack.getItem() instanceof DiggerItem && !(stack.getItem() instanceof AxeItem && WeaponTags.isEquippedWeapon(stack))) return TOOL;
        boolean magic=stack.is(ClassArsenal.GRIMOIRE.get());
        boolean ranged=magic || stack.getItem() instanceof ProjectileWeaponItem || stack.getItem() instanceof TridentItem;
        var list=new ArrayList<>(List.of(magic?Stat.MAGIC:Stat.PHYSICAL,Stat.FIRE,Stat.ICE,Stat.LIGHTNING,Stat.NECROTIC,
                Stat.VENOM,Stat.BLEED,Stat.CRIT,Stat.CRIT_DAMAGE,Stat.LIFESTEAL,Stat.DURABILITY));
        if(ranged) {list.add(Stat.PROJECTILE);list.add(Stat.ATTACK_SPEED);}
        return list;
    }
    private static void enchant(ItemStack stack) {
        for (Enchantment option:List.of(Enchantments.UNBREAKING,Enchantments.ALL_DAMAGE_PROTECTION,
                Enchantments.SHARPNESS,Enchantments.POWER_ARROWS,Enchantments.BLOCK_EFFICIENCY)) {
            if (option.canEnchant(stack) && net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(stack)
                    .keySet().stream().allMatch(option::isCompatibleWith)) {
                stack.enchant(option,1);
                break;
            }
        }
    }
    static double value(ItemStack stack, Stat stat) {
        for (var tag : read(stack).getList("Affixes",10)) if (tag instanceof CompoundTag affix
                && affix.getString("Stat").equals(stat.name())) {
            double value=affix.getDouble("Value");
            return Double.isFinite(value) ? net.minecraft.util.Mth.clamp(value,0,stat.unit*6) : 0;
        }
        return 0;
    }
    static double total(ServerPlayer player, Stat stat) {
        double amount=value(player.getMainHandItem(),stat)+value(player.getOffhandItem(),stat);
        for (var stack:player.getArmorSlots()) amount+=value(stack,stat);
        return amount;
    }
    static double armor(ServerPlayer player) {
        double amount=total(player,Stat.ARMOR);
        for (var stack:player.getArmorSlots()) if (stack.getItem() instanceof ArmorItem item) {
            amount+=(base(stack)-1)*item.getDefense();
        }
        return net.minecraft.util.Mth.clamp(amount,-8,16);
    }
    public static int wear(ItemStack stack, int damage, RandomSource random) {
        double chance=Math.min(.35,value(stack,Stat.DURABILITY)+read(stack).getDouble("CraftDurability"));
        return chance > 0 && damage>0 && random.nextDouble()<chance ? damage-1 : damage;
    }
    @SubscribeEvent public static void craft(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !eligible(event.getCrafting())) return;
        var stack=event.getCrafting();
        int ingredients=0;
        ItemStack previous=ItemStack.EMPTY;
        for(int i=0;i<event.getInventory().getContainerSize();i++) {
            var ingredient=event.getInventory().getItem(i);
            if(ingredient.is(stack.getItem()) && read(ingredient).getInt("Version")>0) {
                if(previous.isEmpty() || ingredient.getDamageValue()<previous.getDamageValue()) previous=ingredient;
                ingredients++;
            }
        }
        if(ingredients==2 && stack.isDamageableItem() && previous.hasTag()) {
            int damage=stack.getDamageValue();
            stack.setTag(previous.getTag().copy());
            stack.setDamageValue(damage);
        }
        boolean newGear=read(stack).getInt("Version")==0;
        if(newGear && Titles.bonus(player,Titles.Title.LEGENDARY_ARTISAN)>0) {
            double roll=player.getRandom().nextDouble()* (Source.CRAFT.weights[0]+(100-Source.CRAFT.weights[0])*1.05);
            for(var option:Rank.values()) {
                roll-=Source.CRAFT.weights[option.ordinal()]*(option==Rank.COMMON?1:1.05);
                if(roll<0) {generate(stack,player.getRandom(),Source.CRAFT,option);break;}
            }
        } else generate(stack,player.getRandom(),Source.CRAFT);
        if(newGear) {
            read(stack).putDouble("CraftDurability",Titles.bonus(player,Titles.Title.SMITH)+Titles.bonus(player,Titles.Title.MASTER_SMITH));
            Titles.add(player,"craft",1);
            if(rank(stack)==Rank.LEGENDARY) Titles.add(player,"legendary",1);
        }
    }
    @SubscribeEvent public static void drops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        int id=MobRarity.id(event.getEntity());
        var source=event.getEntity().getPersistentData().getBoolean("TowerDungeonGuardian")?Source.GUARDIAN:
                switch (id) {case 1->Source.UNCOMMON;case 2->Source.ELITE;case 3->Source.MINIBOSS;default->Source.COMMON;};
        event.getDrops().forEach(drop -> generate(drop.getItem(),player.getRandom(),source));
        if (source==Source.COMMON && player.getRandom().nextDouble()<Titles.bonus(player,Titles.Title.COLLECTOR)) {
            var first=event.getDrops().stream().filter(drop->drop.getItem().isStackable() && !eligible(drop.getItem())).findFirst();
            first.ifPresent(drop->{if(drop.getItem().getCount()<drop.getItem().getMaxStackSize()) drop.getItem().grow(1);});
        }
    }
    @SubscribeEvent public static void migrate(TickEvent.PlayerTickEvent event) {
        if (event.phase!=TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount%40!=0) return;
        for (var stack:player.getInventory().items) generate(stack,player.getRandom(),Source.LEGACY);
        for (var stack:player.getInventory().armor) generate(stack,player.getRandom(),Source.LEGACY);
        for (var stack:player.getInventory().offhand) generate(stack,player.getRandom(),Source.LEGACY);
    }
    @SubscribeEvent public static void tooltip(ItemTooltipEvent event) {
        var stack=event.getItemStack();
        var data=read(stack);
        var lines=event.getToolTip();
        for (int i=0;i<lines.size();i++) {
            var line=lines.get(i);
            if (!(line.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents text)
                    || !text.getKey().startsWith("attribute.modifier.") || text.getArgs().length<2
                    || !(text.getArgs()[0] instanceof String amount) || !amount.matches("[0-9]+[.,][0-9]+")) continue;
            Object[] args=text.getArgs().clone();
            args[0]=com.towerofentropy.client.ui.AttributeDisplay.modifier(Double.parseDouble(amount.replace(',','.')));
            var replacement=Component.translatable(text.getKey(),args).withStyle(line.getStyle());
            line.getSiblings().forEach(replacement::append);
            lines.set(i,replacement);
        }
        if (data.getInt("Version")==0 || lines.isEmpty()) return;
        var rank=rank(stack);
        lines.set(0,lines.get(0).copy().withStyle(style -> style.withColor(rank.color).withItalic(false)));
        lines.add(Component.translatable("toe.gear.rank."+rank.key()).withStyle(style -> style.withColor(rank.color)));
        lines.add(Component.translatable("toe.gear.quality",data.getInt("Quality")));
        for (var tag:data.getList("Affixes",10)) if (tag instanceof CompoundTag affix) {
            String stat=affix.getString("Stat").toLowerCase(Locale.ROOT);
            boolean percent=switch(stat) {
                case "physical","magic","fire","ice","lightning","necrotic","venom","bleed",
                        "health","armor","shield","capacity","health_regen" -> false;
                default -> true;
            };
            String amount=com.towerofentropy.client.ui.AttributeDisplay.modifier(affix.getDouble("Value")*(percent?100:1));
            lines.add(Component.translatable("toe.gear.affix",affix.getInt("Tier"),
                    Component.translatable("toe.gear.stat."+stat),
                    amount+(percent?"%":"")));
        }
    }
}
