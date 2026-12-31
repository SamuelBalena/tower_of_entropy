package com.towerofentropy.rpg;

import net.minecraftforge.common.ForgeConfigSpec;

public final class RpgConfig {
    /**
     * Future Passive Tree Lv 150 scaling budget contract (documentation-only until the tree is implemented;
     * active Guardian HP multiplier remains ArpgScale.MOB_RARITY_HP[4] = 18.0x so HP is NOT inflated prematurely).
     * Damage pipeline order: Flat Total summed BEFORE (1 + sum Increased) * product More * Crit.
     */
    public static final double PASSIVE_TREE_MAX_HIT_NORMAL_MIN = 25_000.0;
    public static final double PASSIVE_TREE_MAX_HIT_NORMAL_MAX = 40_000.0;
    public static final double PASSIVE_TREE_MAX_HIT_CRIT_MAX = 80_000.0;
    public static final double GUARDIAN_HP_MULTIPLIER_WITH_TREE = 160.0; // Target ~3.0M-3.5M HP at Lv 150 (40-60s top / 1-2m normal)

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue LEVEL_LIMIT, MOB_LIMIT, BAND, CAVE_DEPTH, SHOT_COST, RESOURCE_MAX;
    public static final ForgeConfigSpec.DoubleValue OFFENSE, EVASION_CAP, RESOURCE_REGEN, MOB_HEALTH, MOB_DAMAGE, MOB_ARMOR;
    static final ForgeConfigSpec.IntValue CAST_COST, QUICK_SHOT_COST;
    public static final ForgeConfigSpec.IntValue BOW_CHARGE_TICKS;
    static final ForgeConfigSpec.DoubleValue GATHERING_DURATION_SCALE;
    static final ForgeConfigSpec.DoubleValue HOSTILE_HEALTH_BONUS, HOSTILE_DAMAGE_BONUS;
    static final ForgeConfigSpec.DoubleValue MOB_XP_MULTIPLIER;
    static final java.util.Map<BuildAttribute, ForgeConfigSpec.IntValue> BUILD_CAPS = new java.util.EnumMap<>(BuildAttribute.class);
    static final java.util.Map<BuildAttribute, ForgeConfigSpec.DoubleValue> BUILD_EFFECTS = new java.util.EnumMap<>(BuildAttribute.class);
    public static final ForgeConfigSpec.DoubleValue ROLL_DISTANCE_MULTIPLIER;
    static final ForgeConfigSpec.IntValue POINTS, XP_BASE, XP_LINEAR, KILL_BASE, KILL_PER_LEVEL, CAVE_BONUS,
            LEVELS_PER_BAND, PICK_TICKS, TOOL_TICKS, SHIELD_DELAY, TREE_LIMIT, TREE_WIDTH, TREE_HEIGHT, VEIN_LIMIT;
    static final ForgeConfigSpec.IntValue CURVE_BASE, CURVE_LINEAR, REWARD_BASE, REWARD_PER_LEVEL;
    static final ForgeConfigSpec.DoubleValue CURVE_QUADRATIC;
    static final java.util.List<ForgeConfigSpec.DoubleValue> LEVEL_GAP_XP, RANK_XP;
    static final ForgeConfigSpec.DoubleValue XP_QUADRATIC, PASSIVE_XP, DEATH_XP, RAGE_HIT, WARRIOR_ARMOR,
            EVASION_PER_DEX, SHIELD_PER_INT, SHIELD_REGEN, GATHERING_WORK;
    static final java.util.List<ForgeConfigSpec.ConfigValue<java.util.List<? extends Integer>>> CLASS_ATTRIBUTES;
    static final ForgeConfigSpec.ConfigValue<java.util.List<? extends Integer>> RARITY_WEIGHTS;
    static final ForgeConfigSpec.IntValue RARITY_COOLDOWN, RARITY_DURATION;
    static final ForgeConfigSpec.DoubleValue RARITY_PROC;
    static final ForgeConfigSpec.DoubleValue EXPLOSIVE_RADIUS, EXPLOSIVE_DAMAGE;
    static final ForgeConfigSpec.IntValue EXPLOSIVE_FUSE;
    static {
        var b=new ForgeConfigSpec.Builder();
        LEVEL_LIMIT=b.defineInRange("levelLimit",150,1,1000);
        MOB_LIMIT=b.defineInRange("mobLevelLimit",150,1,1000);
        BAND=b.defineInRange("territoryBand",500,32,30000);
        CAVE_DEPTH=b.defineInRange("caveDepth",8,1,128);
        SHOT_COST=b.defineInRange("archerShotCost",5,1,100);
        CAST_COST=b.defineInRange("mageCastCost",10,1,100);
        QUICK_SHOT_COST=b.defineInRange("archerQuickShotCost",10,1,100);
        BOW_CHARGE_TICKS=b.defineInRange("archerChargeTicks",25,5,100);
        RESOURCE_MAX=b.defineInRange("resourceCapacity",100,1,1000);
        OFFENSE=b.defineInRange("damagePerAttribute",.005,0,.5);
        EVASION_CAP=b.defineInRange("evasionLimit",.75,0,.95);
        RESOURCE_REGEN=b.defineInRange("resourcePerSecond",5d,0,100);
        MOB_HEALTH=b.defineInRange("mobHealthPerLevel",.045,0,.5);
        MOB_DAMAGE=b.defineInRange("mobDamagePerLevel",.035,0,.5);
        MOB_ARMOR=b.defineInRange("mobArmorPerLevel",.15,0,2);
        HOSTILE_HEALTH_BONUS=b.defineInRange("hostileEquipmentHealthBonus",.20,0,1);
        HOSTILE_DAMAGE_BONUS=b.defineInRange("hostileEquipmentDamageBonus",.12,0,1);
        ROLL_DISTANCE_MULTIPLIER=b.defineInRange("rollDistanceMultiplier",com.towerofentropy.combat.RollRules.DEFAULT_MULTIPLIER,0.5,2.0);
        RARITY_WEIGHTS=b.comment("Weights for normal, uncommon, elite and miniboss hostiles.")
                .define("mobRarityWeights", java.util.List.of(75,18,6,1),
                        value -> value instanceof java.util.List<?> weights && weights.size() == 4
                                && weights.stream().allMatch(weight -> weight instanceof Integer n && n >= 0 && n <= 10000));
        RARITY_COOLDOWN=b.defineInRange("mobAffixCooldownTicks",100,20,1200);
        RARITY_DURATION=b.defineInRange("mobAffixDurationTicks",60,20,400);
        RARITY_PROC=b.defineInRange("mobAffixProcChance",.30,0,1);
        EXPLOSIVE_RADIUS=b.defineInRange("mobExplosiveRadius",4d,2,8);
        EXPLOSIVE_DAMAGE=b.defineInRange("mobExplosiveDamage",10d,1,40);
        EXPLOSIVE_FUSE=b.defineInRange("mobExplosiveFuseTicks",35,25,120);
        b.push("classes");
        java.util.function.Predicate<Object> stat = value -> value instanceof Integer n && n>=0 && n<=100;
        CLASS_ATTRIBUTES = java.util.List.of(
                b.defineList("warrior",java.util.List.of(9,4,2),stat),
                b.defineList("archer",java.util.List.of(2,9,4),stat),
                b.defineList("mage",java.util.List.of(2,4,9),stat));
        RAGE_HIT=b.defineInRange("ragePerHit",10d,0,100);
        WARRIOR_ARMOR=b.defineInRange("armorPerStrength",4d,0,50);
        EVASION_PER_DEX=b.defineInRange("evasionPerDexterity",6d,0,50);
        SHIELD_PER_INT=b.defineInRange("shieldPerIntelligence",10d,0,100);
        SHIELD_REGEN=b.defineInRange("shieldRecoveryPerSecond",.20,0,1);
        SHIELD_DELAY=b.defineInRange("shieldDelayTicks",100,0,1200);
        b.pop().push("progression");
        POINTS=b.defineInRange("pointsPerLevel",4,0,100);
        MOB_XP_MULTIPLIER=b.defineInRange("mobXpMultiplier",1.75,1,10);
        XP_BASE=b.defineInRange("xpBase",100,1,100_000);
        XP_LINEAR=b.defineInRange("xpLinear",30,0,1000);
        XP_QUADRATIC=b.defineInRange("xpQuadratic",.5,0,10);
        KILL_BASE=b.defineInRange("killXpBase",12,0,1000);
        KILL_PER_LEVEL=b.defineInRange("killXpPerLevel",4,0,1000);
        PASSIVE_XP=b.defineInRange("passiveKillMultiplier",.25,0,1);
        b.push("d008");
        CURVE_BASE=b.defineInRange("base",100,1,100_000);
        CURVE_LINEAR=b.defineInRange("linear",25,0,1000);
        CURVE_QUADRATIC=b.defineInRange("quadratic",.65,0,10);
        REWARD_BASE=b.defineInRange("killBase",8,0,1000);
        REWARD_PER_LEVEL=b.defineInRange("killPerLevel",2,0,1000);
        LEVEL_GAP_XP=java.util.List.of(b.defineInRange("gap4",.75,0,1), b.defineInRange("gap8",.4,0,1),
                b.defineInRange("gap13",.15,0,1), b.defineInRange("gap20",.05,0,1));
        RANK_XP=java.util.List.of(b.defineInRange("uncommon",1.25,0,20), b.defineInRange("elite",2.5,0,20),
                b.defineInRange("miniboss",5d,0,20), b.defineInRange("guardian",10d,0,20));
        b.pop();
        DEATH_XP=b.defineInRange("deathXpFraction",.10,0,1);
        LEVELS_PER_BAND=b.defineInRange("levelsPerTerritoryBand",5,1,25);
        CAVE_BONUS=b.defineInRange("caveLevels",5,0,25);
        b.pop().push("gathering");
        PICK_TICKS=b.defineInRange("pickaxeTicks",29,4,100);
        TOOL_TICKS=b.defineInRange("otherToolTicks",17,4,100);
        GATHERING_DURATION_SCALE=b.defineInRange("gatheringDurationScale",.8,.25,2);
        GATHERING_WORK=b.defineInRange("cycleWorkPerTick",1d,.01,2);
        TREE_LIMIT=b.defineInRange("treeLogLimit",256,1,512);
        TREE_WIDTH=b.defineInRange("treeHorizontalRadius",12,2,24);
        TREE_HEIGHT=b.defineInRange("treeVerticalRadius",48,4,64);
        VEIN_LIMIT=b.defineInRange("veinBlockLimit",128,1,256);
        b.pop();
        b.push("buildAttributes");
        for (BuildAttribute attribute : BuildAttribute.values()) {
            b.push(attribute.key());
            BUILD_CAPS.put(attribute, b.defineInRange("cap", attribute.defaultCap, 0, 200));
            BUILD_EFFECTS.put(attribute, b.defineInRange("perPoint", attribute.defaultEffect, 0, 100));
            b.pop();
        }
        b.pop();
        SPEC=b.build();
    }
    private RpgConfig() {}

    static int pointsPerLevel() {
        int configured=POINTS.get();
        return configured==3 ? 4 : configured;
    }
}
