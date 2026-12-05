package com.towerofentropy.rpg;

import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="towerofentropy")
public final class Titles {
    public enum Title {
        FIRST_BLOOD("combat", "kills",1,"kills",.01), HUNTER("combat","kills",100,"kills",.03),
        EXTERMINATOR("combat","kills",1000,"kills",.07), BUTCHER("combat","kills",5000,"kills",.10),
        BONE_BREAKER("combat","skeleton",250,"",.08), PURIFIER("combat","zombie",250,"",.08),
        ARACHNOPHOBIA("combat","spider",150,"",.10), VOID_HUNTER("combat","enderman",100,"",.05),
        ELITE_HUNTER("combat","elite",50,"",.05), GIANT_SLAYER("combat","miniboss",25,"",.08),
        EXPLORER("exploration","biomes",5,"explore",.02), CARTOGRAPHER("exploration","biomes",20,"explore",.04),
        WANDERER("exploration","walk",25000,"explore",.05), TRAILBLAZER("exploration","towers",5,"",.05),
        CONQUEROR("dungeons","complete",10,"dungeon_damage",.05),
        DEEP_VETERAN("dungeons","complete",25,"",.05),
        FEARLESS("dungeons","hard",10,"dungeon_damage",.08),
        FALLEN_GUARDIAN("dungeons","guardian",50,"",.10),
        REALM_MASTER("dungeons","themes",15,"",.05),
        UNBREAKABLE("dungeons","streak",5,"",.05),
        NOVICE_MINER("gathering","ore",100,"mine",.03), MASTER_MINER("gathering","ore",2500,"mine",.10),
        WOODCUTTER("gathering","wood",500,"",.08),
        SMITH("crafting","craft",50,"smith",.05), MASTER_SMITH("crafting","craft",500,"smith",.10),
        LAPIDARY("gathering","diamond",100,"",.05), FARMER("gathering","crop",500,"",.05),
        SURVIVOR("gathering","food",250,"",.05), COLLECTOR("exploration","items",200,"",.05),
        LEGENDARY_ARTISAN("crafting","legendary",25,"",.05),
        APPRENTICE("progression","level",10,"level",4), VETERAN("progression","level",25,"level",8),
        CHAMPION("progression","level",50,"level",.05), FORGOTTEN_HERO("progression","level",100,"level",.08),
        ASCENDANT("progression","level",150,"level",.10),
        SWORDSMAN("combat","sword",500,"",.05), MARKSMAN("combat","bow",500,"",.05),
        PYROMANCER("combat","fire",500,"",.05), UNTOUCHABLE("combat","dodge",500,"",.03),
        DEVASTATOR("combat","crits",1000,"",.10);
        public final String category, counter, group;
        public final int target;
        final double bonus;
        Title(String category,String counter,int target,String group,double bonus) {
            this.category=category;this.counter=counter;this.target=target;this.group=group;this.bonus=bonus;
        }
        public String key(){return name().toLowerCase(Locale.ROOT);}
        public long bit(){return 1L<<ordinal();}
    }
    private static final Title[] CATALOG=Title.values();
    private static final java.util.Map<ServerPlayer,net.minecraft.world.phys.Vec3> WALK = new java.util.WeakHashMap<>();
    private Titles() {}
    public static void teleport(ServerPlayer player){WALK.remove(player);}
    private static CompoundTag state(ServerPlayer player) {
        var data=RpgData.data(player);
        if(!data.contains("titles",10)) data.put("titles",new CompoundTag());
        return data.getCompound("titles");
    }
    public static double bonus(ServerPlayer player,Title title) {
        return (RpgData.data(player).getCompound("titles").getLong("equipped")&title.bit())==0 ? 0 : title.bonus;
    }
    static boolean inDungeon(ServerPlayer player) {
        return com.towerofentropy.dimensions.InfiniverseBackend.instanceId(player.level().dimension())!=null;
    }
    static double damageBonus(ServerPlayer player,LivingEntity victim,DamageSource source) {
        double result=0;
        for(var title:java.util.List.of(Title.FIRST_BLOOD,Title.HUNTER,Title.EXTERMINATOR,Title.BUTCHER,
                Title.CHAMPION,Title.FORGOTTEN_HERO,Title.ASCENDANT,Title.REALM_MASTER)) result+=bonus(player,title);
        if(inDungeon(player)) result+=bonus(player,Title.CONQUEROR)+bonus(player,Title.FEARLESS);
        if(victim instanceof AbstractSkeleton) result+=bonus(player,Title.BONE_BREAKER);
        if(victim instanceof Zombie) result+=bonus(player,Title.PURIFIER);
        if(MobRarity.id(victim)==2) result+=bonus(player,Title.ELITE_HUNTER);
        if(MobRarity.id(victim)==3) result+=bonus(player,Title.GIANT_SLAYER);
        if(victim.getPersistentData().getBoolean("TowerDungeonGuardian")) result+=bonus(player,Title.FALLEN_GUARDIAN);
        if(source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.AbstractArrow) result+=bonus(player,Title.MARKSMAN);
        else if(source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Snowball) result+=bonus(player,Title.PYROMANCER);
        else if(source.getDirectEntity()==player && player.getMainHandItem().getItem() instanceof net.minecraft.world.item.SwordItem) result+=bonus(player,Title.SWORDSMAN);
        return Math.min(.30,result);
    }
    static void toggle(ServerPlayer player,int index) {
        if(index==-1) { check(player,false);RpgNetwork.sync(player);return; }
        if(index<0 || index>=CATALOG.length || RpgData.role(RpgData.data(player))==null) return;
        var title=CATALOG[index];
        var data=state(player);
        long equipped=data.getLong("equipped");
        if((data.getLong("unlocked")&title.bit())==0) return;
        if((equipped&title.bit())!=0) equipped&=~title.bit();
        else {
            if(!title.group.isEmpty()) for(var other:CATALOG) if(other.group.equals(title.group)) equipped&=~other.bit();
            if(Long.bitCount(equipped)>=5) return;
            equipped|=title.bit();
        }
        data.putLong("equipped",equipped);
        RpgNetwork.sync(player);
    }
    private static void check(ServerPlayer player,boolean notify) {
        var data=state(player);
        long current=data.getLong("unlocked"), next=current;
        for (var title:CATALOG) if ((next&title.bit())==0 && data.getInt(title.counter)>=title.target) {
            next|=title.bit();
            if(notify) RpgNetwork.titleNotice(player,title.ordinal());
        }
        data.putLong("unlocked",next);
        if (notify && current!=next) RpgNetwork.sync(player);
    }
    public static void add(ServerPlayer player,String counter,int count) {
        if(player.isCreative() || player.isSpectator() || RpgData.role(RpgData.data(player))==null) return;
        var data=state(player);
        data.putInt(counter,(int)Math.min(Integer.MAX_VALUE,(long)data.getInt(counter)+count));
        check(player,true);
    }
    public static void distinct(ServerPlayer player,String counter,String id) {
        if(player.isCreative() || player.isSpectator() || RpgData.role(RpgData.data(player))==null) return;
        var data=state(player);
        var seen=data.getCompound(counter+"Seen");
        if(seen.contains(id) || seen.size()>=4096) return;
        seen.putBoolean(id,true);
        data.put(counter+"Seen",seen);
        add(player,counter,1);
    }
    static void level(ServerPlayer player,boolean notify) {
        state(player).putInt("level",RpgData.level(RpgData.data(player)));
        check(player,notify);
    }
    public static void complete(ServerPlayer player,String theme,boolean hard) {
        add(player,"complete",1);
        distinct(player,"themes",theme);
        if(hard) { add(player,"hard",1); add(player,"streak",1); }
    }
    static void kill(ServerPlayer player,LivingEntity victim,DamageSource source) {
        if(victim.getPersistentData().getBoolean("TowerDungeonGuardian")) add(player,"guardian",1);
        if(!(victim instanceof Enemy)) return;
        add(player,"kills",1);
        if(victim instanceof AbstractSkeleton) add(player,"skeleton",1);
        if(victim instanceof Zombie) add(player,"zombie",1);
        if(victim instanceof Spider) add(player,"spider",1);
        if(victim instanceof EnderMan) add(player,"enderman",1);
        if(MobRarity.id(victim)==2) add(player,"elite",1);
        if(MobRarity.id(victim)==3) add(player,"miniboss",1);
        if(source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.AbstractArrow) add(player,"bow",1);
        else if(source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Snowball) add(player,"fire",1);
        else if(source.getDirectEntity()==player && player.getMainHandItem().getItem() instanceof net.minecraft.world.item.SwordItem) add(player,"sword",1);
    }
    @SubscribeEvent public static void walk(TickEvent.PlayerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount%40!=0
                || RpgData.role(RpgData.data(player))==null) return;
        player.level().getBiome(player.blockPosition()).unwrapKey().ifPresent(key -> distinct(player,"biomes",key.location().toString()));
        for(var stack:player.getInventory().items) if(!stack.isEmpty()) {
            distinct(player,"items",net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        }
        var previous=WALK.put(player,player.position());
        if(previous==null || player.isPassenger() || player.isFallFlying() || !player.onGround()) return;
        double amount=previous.distanceTo(player.position());
        if(amount>=1 && amount<=20) add(player,"walk",(int)amount);
    }
    @SubscribeEvent public static void reset(net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent e) {
        if(e.getEntity() instanceof ServerPlayer player) WALK.remove(player);
    }
    @SubscribeEvent public static void death(net.minecraftforge.event.entity.living.LivingDeathEvent e) {
        if(e.getEntity() instanceof ServerPlayer player) state(player).putInt("streak",0);
    }
    @SubscribeEvent public static void food(LivingEntityUseItemEvent.Finish event) {
        if(event.getEntity() instanceof ServerPlayer player && event.getItem().isEdible()) {
            add(player,"food",1);
            if(bonus(player,Title.SURVIVOR)>0 && player.getRandom().nextDouble()<.25) player.getFoodData().eat(1,.1f);
        }
    }

    static String placedKey(ServerPlayer player,net.minecraft.core.BlockPos pos) {
        return player.level().dimension().location()+"@"+pos.asLong();
    }
    @SubscribeEvent public static void placed(net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent event) {
        if(!(event.getEntity() instanceof ServerPlayer player)
                || !(event.getPlacedBlock().is(net.minecraftforge.common.Tags.Blocks.ORES)
                ||event.getPlacedBlock().is(net.minecraft.tags.BlockTags.LOGS))) return;
        var data=state(player);
        var placed=data.getCompound("placed");
        placed.putBoolean(placedKey(player,event.getPos()),true);
        data.put("placed",placed);
    }
    static void gathered(ServerPlayer player,net.minecraft.core.BlockPos pos,net.minecraft.world.level.block.state.BlockState block,
                         net.minecraft.world.item.ItemStack tool) {
        var placed=state(player).getCompound("placed");
        String key=placedKey(player,pos);
        if(placed.contains(key)) {placed.remove(key);return;}
        if(block.is(net.minecraftforge.common.Tags.Blocks.ORES)) add(player,"ore",1);
        if(block.is(net.minecraft.tags.BlockTags.LOGS)) add(player,"wood",1);
        if(block.is(net.minecraft.world.level.block.Blocks.DIAMOND_ORE)
                ||block.is(net.minecraft.world.level.block.Blocks.DEEPSLATE_DIAMOND_ORE)) {
            add(player,"diamond",1);
            if(net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(
                    net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH,tool)==0
                    && player.getRandom().nextDouble()<bonus(player,Title.LAPIDARY)) {
                net.minecraft.world.level.block.Block.popResource(player.serverLevel(),pos,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND));
            }
        }
    }
    @SubscribeEvent public static void crop(net.minecraftforge.event.level.BlockEvent.BreakEvent event) {
        if(event.getPlayer() instanceof ServerPlayer player && !player.isCreative()
                && event.getState().getBlock() instanceof net.minecraft.world.level.block.CropBlock crop
                && crop.isMaxAge(event.getState())) {
            add(player,"crop",1);
            if(player.getRandom().nextDouble()<bonus(player,Title.FARMER)) {
                net.minecraft.world.level.block.Block.popResource(player.serverLevel(),event.getPos(),crop.getCloneItemStack(
                        player.level(),event.getPos(),event.getState()));
            }
        }
    }
}
