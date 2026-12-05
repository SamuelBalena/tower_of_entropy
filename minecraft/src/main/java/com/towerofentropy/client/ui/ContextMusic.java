package com.towerofentropy.client.ui;

import com.mojang.logging.LogUtils;
import com.towerofentropy.client.ClientCombatState;
import com.towerofentropy.dimensions.InfiniverseBackend;
import java.lang.reflect.Field;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/** Uses the vanilla MusicManager so only one music stream owns the music channel. */
public final class ContextMusic {
    private static final Field BOSS_EVENTS = ObfuscationReflectionHelper.findField(BossHealthOverlay.class, "f_93699_");
    private static ClientLevel level;
    private static Profile current, candidate;
    private static long candidateSince, sampledAt, encounterUntil;

    private enum Profile {
        MENU("menu", true), OVERWORLD("overworld", false), CAVES("caves", false),
        DUNGEON("dungeon", false), COMBAT("combat", false), ELITE("elite", false),
        GUARDIAN("guardian", true), VILLAGE("village", false);

        final ResourceLocation sound;
        final Music music;

        Profile(String name, boolean replace) {
            sound = new ResourceLocation("towerofentropy", "music." + name);
            music = new Music(Holder.direct(SoundEvent.createVariableRangeEvent(sound)), 120, 440, replace);
        }
    }

    private ContextMusic() {}

    public static Music select() {
        var mc = Minecraft.getInstance();
        if (!HudConfig.SPEC.isLoaded() || !HudConfig.CONTEXT_MUSIC.get()) return null;
        if (mc.level == null || mc.player == null) {
            level = null;
            current = candidate = null;
            return available(mc, Profile.MENU);
        }
        if (level != mc.level) {
            level = mc.level;
            candidateSince = sampledAt = encounterUntil = 0;
            current = candidate = null;
        }
        boolean dungeon = InfiniverseBackend.instanceId(level.dimension()) != null;
        if (!dungeon && level.dimension() != Level.OVERWORLD) return null;
        long now = level.getGameTime();
        if (!ClientCombatState.clip().isEmpty() || mc.player.hurtTime > 0) encounterUntil = now + 240;
        if (current == null || now < sampledAt || now - sampledAt >= 20) {
            sampledAt = now;
            Profile next = sample(mc, dungeon, now < encounterUntil);
            if (candidate != next) {
                candidate = next;
                candidateSince = now;
            }
            if (current == null || current != next && now - candidateSince >= 60) {
                current = next;
                LogUtils.getLogger().debug("Tower music profile {}", current);
            }
        }
        return available(mc, current);
    }

    private static Music available(Minecraft mc, Profile profile) {
        return mc.getSoundManager().getSoundEvent(profile.sound) == null ? null : profile.music;
    }

    private static Profile sample(Minecraft mc, boolean dungeon, boolean fighting) {
        if (dungeon && guardianVisible(mc)) return Profile.GUARDIAN;
        var player = mc.player;
        if (fighting) {
            boolean elite = !level.getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(18),
                    mob -> mob.isAlive() && ClientRpg.mobInfo(mob.getId()).rarity() >= 2).isEmpty();
            return elite ? Profile.ELITE : Profile.COMBAT;
        }
        if (dungeon) return Profile.DUNGEON;
        if (player.getY() < level.getSeaLevel() && level.getBrightness(LightLayer.SKY, player.blockPosition()) == 0) {
            return Profile.CAVES;
        }
        if (!level.getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(24), Villager::isAlive).isEmpty()) {
            return Profile.VILLAGE;
        }
        return Profile.OVERWORLD;
    }

    private static boolean guardianVisible(Minecraft mc) {
        try {
            var events = (Map<?, ?>)BOSS_EVENTS.get(mc.gui.getBossOverlay());
            return events.values().stream().anyMatch(value -> value instanceof BossEvent event
                    && event.getName().getContents() instanceof TranslatableContents name
                    && name.getKey().startsWith("entity.towerofentropy.guardian."));
        } catch (IllegalAccessException failure) {
            return false;
        }
    }
}
