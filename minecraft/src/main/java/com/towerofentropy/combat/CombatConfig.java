package com.towerofentropy.combat;

import net.minecraftforge.common.ForgeConfigSpec;

/** Server-owned prototype settings, snapshotted when an attack is accepted. */
public final class CombatConfig {
    public static final double DEFAULT_ADVANCE_A=.40,DEFAULT_ADVANCE_B=.50,DEFAULT_ADVANCE_C=.60,DEFAULT_ADVANCE_HEAVY=.70;
    public static final int DURATION_TICKS = 9; // ceil(433 ms / 50 ms)
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue REACH, ARC, DAMAGE;
    public static final ForgeConfigSpec.IntValue IMPACT, THREAT_GRACE;
    public static final ForgeConfigSpec.IntValue COMBO_WINDOW;
    public static final ForgeConfigSpec.DoubleValue HEAVY_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue ADVANCE_SCALE, HOSTILE_HIT_WIDTH, HOSTILE_HIT_HEIGHT, MELEE_KNOCKBACK_SCALE, PLAYER_COMBAT_KNOCKBACK;
    public static final ForgeConfigSpec.IntValue ENEMY_HITSTUN_TICKS;
    public static final ForgeConfigSpec.DoubleValue ADVANCE_A,ADVANCE_B,ADVANCE_C,ADVANCE_HEAVY;
    private static final ForgeConfigSpec.DoubleValue RPG_ADVANCE_SCALE;
    public static final ForgeConfigSpec.IntValue MOVEMENT_DEFAULTS_REVISION;
    private static final ForgeConfigSpec.DoubleValue[] LUNGE;
    private static final double[] LUNGE_DEFAULTS={.9,1,1.2,1.4,1.6};
    public static final ForgeConfigSpec.DoubleValue BLADE_REACH, BLADE_MARGIN;
    static {
        var b = new ForgeConfigSpec.Builder();
        b.push("basicIronSword");
        REACH = b.comment("Distance from player feet to target bounding-box center, blocks.").defineInRange("reach", 3.0, 0.25, 6.0);
        ARC = b.comment("Full horizontal arc in degrees; no targets behind the player.").defineInRange("arcDegrees", 90.0, 1.0, 180.0);
        DAMAGE = b.comment("Raw health points before vanilla armor, resistance and invulnerability.").defineInRange("damage", 4.0, 0.1, 40.0);
        IMPACT = b.comment("Legacy M002.0 setting retained for migration; A1 uses individual windows from CombatMove.")
            .defineInRange("impactTicks", 4, 1, DURATION_TICKS - 1);
        b.pop();
        COMBO_WINDOW=b.comment("Light combo continuation window after recovery, server ticks.").defineInRange("comboWindowTicks",24,1,100);
        HEAVY_DAMAGE=b.comment("Provisional heavy raw damage before vanilla mitigation.").defineInRange("heavyDamage",6.0,0.1,40.0);
        THREAT_GRACE=b.defineInRange("combatGraceTicks",60,5,600);
        HOSTILE_HIT_WIDTH=b.defineInRange("hostileHitWidthMultiplier",1.15,1.0,1.5);
        HOSTILE_HIT_HEIGHT=b.defineInRange("hostileHitHeightMultiplier",1.05,1.0,1.25);
        MELEE_KNOCKBACK_SCALE=b.defineInRange("normal_mob_melee_knockback_multiplier",0.0,0,1);
        PLAYER_COMBAT_KNOCKBACK=b.defineInRange("player_combat_knockback_multiplier",0.0,0,1);
        ENEMY_HITSTUN_TICKS=b.defineInRange("enemy_hitstun_ticks",9,0,100);
        b.push("attackMovement");
        ADVANCE_A=b.defineInRange("lightABlocks",DEFAULT_ADVANCE_A,0,.75);
        ADVANCE_B=b.defineInRange("lightBBlocks",DEFAULT_ADVANCE_B,0,.75);
        ADVANCE_C=b.defineInRange("lightCBlocks",DEFAULT_ADVANCE_C,0,.75);
        ADVANCE_HEAVY=b.defineInRange("heavyBlocks",DEFAULT_ADVANCE_HEAVY,0,.75);
        ADVANCE_SCALE=b.defineInRange("advanceMultiplier",1.2,0,1.5);
        RPG_ADVANCE_SCALE=b.defineInRange("rpgAdvanceMultiplier",1.35,0,2);
        MOVEMENT_DEFAULTS_REVISION=b.comment("Internal one-time migration marker; custom distances are preserved.").defineInRange("defaultsRevision",0,0,2);
        b.pop();
        b.push("swordSweep");
        BLADE_REACH=b.defineInRange("maxReach",3.5,1,5);
        BLADE_MARGIN=b.defineInRange("bladeMargin",.28,.05,.5);
        LUNGE=new ForgeConfigSpec.DoubleValue[]{
            b.defineInRange("light1",.9,0,3), b.defineInRange("light2",1.0,0,3),
            b.defineInRange("light3",1.2,0,3), b.defineInRange("light4",1.4,0,3),
            b.defineInRange("heavy",1.6,0,3)
        };
        b.pop();SPEC = b.build();
    }
    public record Settings(double reach, double arc, float damage, int impactTicks) { }
    public static double advance(CombatMove m){
        return LUNGE[m.ordinal()].get();
    }
    static void migrateCustomLunges(){
        double[] old={ADVANCE_A.get(),ADVANCE_B.get(),ADVANCE_C.get(),ADVANCE_HEAVY.get()};
        double[] defaults={DEFAULT_ADVANCE_A,DEFAULT_ADVANCE_B,DEFAULT_ADVANCE_C,DEFAULT_ADVANCE_HEAVY};
        int[] index={0,1,2,4};
        boolean customScale=ADVANCE_SCALE.get()!=1.2 || RPG_ADVANCE_SCALE.get()!=1.35;
        for(int i=0;i<old.length;i++){
            int at=index[i];
            if((customScale||old[i]!=defaults[i])&&LUNGE[at].get()==LUNGE_DEFAULTS[at])
                LUNGE[at].set(Math.min(1.215,old[i]*ADVANCE_SCALE.get()*RPG_ADVANCE_SCALE.get()));
        }
    }
    public static Settings snapshot() { return new Settings(REACH.get(), ARC.get(), DAMAGE.get().floatValue(), IMPACT.get()); }
}
