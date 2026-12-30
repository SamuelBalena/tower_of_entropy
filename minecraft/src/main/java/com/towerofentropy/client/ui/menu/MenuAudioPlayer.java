package com.towerofentropy.client.ui.menu;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import org.lwjgl.BufferUtils;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;

/**
 * Plays the real extracted menu video audio ({@code sounds/menu/menu_ambience.wav}) in a seamless
 * OpenAL loop inside Minecraft's active audio context:
 * - Continues seamlessly across TitleScreen <-> SelectWorld <-> Multiplayer <-> Options <-> ModList.
 * - Tracks MASTER * MUSIC volume in real time (silences immediately when muted).
 * - Suppresses vanilla MusicManager while active so vanilla menu music never overlaps.
 * - Smoothly fades out (~500 ms) and frees OpenAL source/buffer on entering a world or shutting down.
 */
public final class MenuAudioPlayer {
    public static final SoundSource VOLUME_CATEGORY = SoundSource.MUSIC;
    private static final ResourceLocation WAV_LOC =
            new ResourceLocation("towerofentropy", "sounds/menu/menu_ambience.wav");

    private static int bufferId = 0;
    private static int sourceId = 0;
    private static boolean loadAttempted = false;
    private static long fadeOutStartMs = -1L;

    private MenuAudioPlayer() {}

    public static void tick(Minecraft mc) {
        if (mc == null) return;
        boolean shouldPlay = mc.level == null && mc.screen != null;

        if (shouldPlay) {
            fadeOutStartMs = -1L;
            // Suppress vanilla title music while our video ambience plays
            mc.getMusicManager().stopPlaying();
            if (!ensureLoaded()) return;
            float gain = computeCurrentGain(mc, 1.0f);
            if (gain <= 0.0f) {
                if (sourceId != 0 && AL10.alGetSourcei(sourceId, AL10.AL_SOURCE_STATE) == AL10.AL_PLAYING) {
                    AL10.alSourcef(sourceId, AL10.AL_GAIN, 0.0f);
                }
                return;
            }
            if (sourceId != 0) {
                AL10.alSourcef(sourceId, AL10.AL_GAIN, gain);
                if (AL10.alGetSourcei(sourceId, AL10.AL_SOURCE_STATE) != AL10.AL_PLAYING) {
                    AL10.alSourcePlay(sourceId);
                }
            }
        } else if (sourceId != 0) {
            long now = Util.getMillis();
            if (fadeOutStartMs < 0L) fadeOutStartMs = now;
            float factor = MenuAudioRules.fadeOutFactor(now - fadeOutStartMs);
            if (factor <= 0.001f) {
                dispose();
            } else {
                float gain = computeCurrentGain(mc, factor);
                AL10.alSourcef(sourceId, AL10.AL_GAIN, gain);
            }
        }
    }

    private static float computeCurrentGain(Minecraft mc, float fade) {
        float master = mc.options.getSoundSourceVolume(SoundSource.MASTER);
        float cat = mc.options.getSoundSourceVolume(VOLUME_CATEGORY);
        return MenuAudioRules.effectiveGain(master, cat, fade);
    }

    private static boolean ensureLoaded() {
        if (sourceId != 0 && bufferId != 0) return true;
        if (loadAttempted) return false;
        // Wait until Minecraft has an active OpenAL context
        if (ALC10.alcGetCurrentContext() == 0L) return false;
        loadAttempted = true;
        try {
            var opt = Minecraft.getInstance().getResourceManager().getResource(WAV_LOC);
            if (opt.isEmpty()) return false;
            byte[] wavBytes;
            try (InputStream in = opt.get().open()) {
                wavBytes = in.readAllBytes();
            }
            if (wavBytes.length < 44) return false;
            ByteBuffer hdr = ByteBuffer.wrap(wavBytes).order(ByteOrder.LITTLE_ENDIAN);
            int channels = hdr.getShort(22) & 0xFFFF;
            int sampleRate = hdr.getInt(24);
            int bits = hdr.getShort(34) & 0xFFFF;
            int dataOffset = findDataChunk(wavBytes);
            if (dataOffset < 0 || dataOffset + 8 > wavBytes.length) return false;
            int dataSize = Math.min(wavBytes.length - (dataOffset + 8), hdr.getInt(dataOffset + 4));

            int alFormat;
            if (channels == 1 && bits == 16) alFormat = AL10.AL_FORMAT_MONO16;
            else if (channels == 2 && bits == 16) alFormat = AL10.AL_FORMAT_STEREO16;
            else return false;

            ByteBuffer pcm = BufferUtils.createByteBuffer(dataSize);
            pcm.put(wavBytes, dataOffset + 8, dataSize);
            pcm.flip();

            bufferId = AL10.alGenBuffers();
            AL10.alBufferData(bufferId, alFormat, pcm, sampleRate);
            sourceId = AL10.alGenSources();
            AL10.alSourcei(sourceId, AL10.AL_BUFFER, bufferId);
            AL10.alSourcei(sourceId, AL10.AL_LOOPING, AL10.AL_TRUE);
            AL10.alSourcei(sourceId, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
            AL10.alSource3f(sourceId, AL10.AL_POSITION, 0.0f, 0.0f, 0.0f);
            AL10.alSourcef(sourceId, AL10.AL_GAIN, 0.0f);
            return true;
        } catch (Throwable ignored) {
            dispose();
            return false;
        }
    }

    private static int findDataChunk(byte[] wav) {
        int pos = 12;
        while (pos + 8 <= wav.length) {
            if (wav[pos] == 'd' && wav[pos + 1] == 'a' && wav[pos + 2] == 't' && wav[pos + 3] == 'a') {
                return pos;
            }
            int size = (wav[pos + 4] & 0xFF) | ((wav[pos + 5] & 0xFF) << 8)
                    | ((wav[pos + 6] & 0xFF) << 16) | ((wav[pos + 7] & 0xFF) << 24);
            if (size < 0) return -1;
            pos += 8 + size + (size & 1);
        }
        return -1;
    }

    public static void dispose() {
        fadeOutStartMs = -1L;
        try {
            if (ALC10.alcGetCurrentContext() != 0L) {
                if (sourceId != 0) {
                    AL10.alSourceStop(sourceId);
                    AL10.alDeleteSources(sourceId);
                }
                if (bufferId != 0) {
                    AL10.alDeleteBuffers(bufferId);
                }
            }
        } catch (Throwable ignored) {
        } finally {
            sourceId = 0;
            bufferId = 0;
            loadAttempted = false;
        }
    }
}
