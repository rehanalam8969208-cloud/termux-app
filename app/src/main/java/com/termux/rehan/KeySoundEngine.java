package com.termux.rehan;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.SystemClock;
import android.view.KeyEvent;

import com.termux.app.HubThemeHelper;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Random;

public class KeySoundEngine {
    private static final String KEY_SOUND_ENABLED = "rehan_typing_sound_enabled";
    private static final int SAMPLE_RATE = 44100;

    private static SoundPool sPool;
    private static int sSoundNormal = 0;
    private static int sSoundEnter = 0;
    private static int sSoundBack = 0;
    private static volatile boolean sInitialized = false;
    private static volatile boolean sInitializing = false;
    private static long sLastPlayMs = 0L;
    private static final Random sRandom = new Random();

    public static boolean isEnabled(Context ctx) {
        if (ctx == null) return true;
        return HubThemeHelper.prefs(ctx).getBoolean(KEY_SOUND_ENABLED, true);
    }

    public static void setEnabled(Context ctx, boolean enabled) {
        if (ctx == null) return;
        HubThemeHelper.prefs(ctx).edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply();
    }

    public static boolean toggle(Context ctx) {
        boolean next = !isEnabled(ctx);
        setEnabled(ctx, next);
        if (next) playEnter(ctx);
        return next;
    }

    public static void init(Context ctx) {
        if (ctx == null || sInitialized || sInitializing) return;
        sInitializing = true;
        final Context appCtx = ctx.getApplicationContext();

        new Thread(() -> {
            try {
                File dir = appCtx.getCacheDir();
                File fNormal = new File(dir, "rhn_thock_normal_v2.wav");
                File fEnter = new File(dir, "rhn_thock_enter_v2.wav");
                File fBack = new File(dir, "rhn_thock_back_v2.wav");

                if (!fNormal.exists()) {
                    writeWavFile(fNormal, synthesizeThock(36, 225.0, 125.0, 0.0095, 0.34, 11));
                }
                if (!fEnter.exists()) {
                    writeWavFile(fEnter, synthesizeThock(54, 165.0, 88.0, 0.0145, 0.28, 22));
                }
                if (!fBack.exists()) {
                    writeWavFile(fBack, synthesizeThock(28, 310.0, 175.0, 0.0070, 0.42, 33));
                }

                AudioAttributes attrs = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();

                SoundPool pool = new SoundPool.Builder()
                        .setMaxStreams(8)
                        .setAudioAttributes(attrs)
                        .build();

                int idNormal = pool.load(fNormal.getAbsolutePath(), 1);
                int idEnter = pool.load(fEnter.getAbsolutePath(), 1);
                int idBack = pool.load(fBack.getAbsolutePath(), 1);

                sPool = pool;
                sSoundNormal = idNormal;
                sSoundEnter = idEnter;
                sSoundBack = idBack;
                sInitialized = true;
            } catch (Exception ignored) {
            } finally {
                sInitializing = false;
            }
        }).start();
    }

    public static void playForCodePoint(Context ctx, int codePoint) {
        if (codePoint == '\n' || codePoint == '\r' || codePoint == ' ') {
            playEnter(ctx);
        } else if (codePoint == 8 || codePoint == 127) {
            playBack(ctx);
        } else {
            playNormal(ctx);
        }
    }

    public static void playForKeyCode(Context ctx, int keyCode) {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP
                || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
                || keyCode == KeyEvent.KEYCODE_BACK
                || keyCode == KeyEvent.KEYCODE_HOME
                || keyCode == KeyEvent.KEYCODE_POWER) {
            return;
        }
        if (keyCode == KeyEvent.KEYCODE_ENTER
                || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
                || keyCode == KeyEvent.KEYCODE_SPACE) {
            playEnter(ctx);
        } else if (keyCode == KeyEvent.KEYCODE_DEL
                || keyCode == KeyEvent.KEYCODE_FORWARD_DEL
                || keyCode == KeyEvent.KEYCODE_ESCAPE
                || keyCode == KeyEvent.KEYCODE_TAB) {
            playBack(ctx);
        } else {
            playNormal(ctx);
        }
    }

    public static void playNormal(Context ctx) {
        playInternal(ctx, sSoundNormal, 0.72f, 0.94f + sRandom.nextFloat() * 0.13f);
    }

    public static void playEnter(Context ctx) {
        playInternal(ctx, sSoundEnter, 0.85f, 0.96f + sRandom.nextFloat() * 0.08f);
    }

    public static void playBack(Context ctx) {
        playInternal(ctx, sSoundBack, 0.68f, 0.96f + sRandom.nextFloat() * 0.09f);
    }

    private static void playInternal(Context ctx, int soundId, float vol, float rate) {
        if (ctx == null || !isEnabled(ctx)) return;
        if (!sInitialized) {
            init(ctx);
            return;
        }
        long now = SystemClock.uptimeMillis();
        if (now - sLastPlayMs < 18L) return;
        sLastPlayMs = now;

        SoundPool pool = sPool;
        if (pool != null && soundId > 0) {
            try {
                pool.play(soundId, vol, vol, 1, 0, rate);
            } catch (Exception ignored) {
            }
        }
    }

    // Creamy PBT mechanical keyboard "thock" synthesizer
    private static short[] synthesizeThock(int durationMs, double fStart, double fEnd,
                                           double decaySec, double clickMix, long seed) {
        int count = (SAMPLE_RATE * durationMs) / 1000;
        short[] samples = new short[count];
        Random rnd = new Random(seed);
        double phase = 0.0;
        double prevNoise = 0.0;

        for (int i = 0; i < count; i++) {
            double t = (double) i / SAMPLE_RATE;

            // Smooth attack (0.8ms) to avoid harsh digital pops
            double attack = Math.min(1.0, t / 0.0008);

            // Pitch sweep for authentic keycap bottom-out resonance
            double freq = fEnd + (fStart - fEnd) * Math.exp(-t / 0.0055);
            phase += 2.0 * Math.PI * freq / SAMPLE_RATE;

            double bodyEnv = Math.exp(-t / decaySec);
            double body = (Math.sin(phase) + 0.26 * Math.sin(phase * 2.03) + 0.10 * Math.sin(phase * 3.1)) * bodyEnv;

            // Crisp tactile switch transient in first 2.5ms
            double rawNoise = rnd.nextDouble() * 2.0 - 1.0;
            double filteredNoise = 0.65 * rawNoise + 0.35 * prevNoise;
            prevNoise = filteredNoise;
            double clickEnv = Math.exp(-t / 0.0014);
            double click = filteredNoise * clickEnv * clickMix;

            // End fade-out (last 4ms)
            double fadeOut = 1.0;
            int tail = (SAMPLE_RATE * 4) / 1000;
            if (i > count - tail) {
                fadeOut = Math.max(0.0, (double) (count - i) / tail);
            }

            double mixed = (body * 0.85 + click) * attack * fadeOut;
            // Warm soft-clipping
            mixed = Math.tanh(mixed * 1.25);
            samples[i] = (short) Math.max(-32767, Math.min(32767, (int) (mixed * 30000.0)));
        }
        return samples;
    }

    private static void writeWavFile(File outFile, short[] samples) throws Exception {
        int dataSize = samples.length * 2;
        int chunkSize = 36 + dataSize;
        int byteRate = SAMPLE_RATE * 2;

        byte[] header = new byte[44];
        header[0] = 'R'; header[1] = 'I'; header[2] = 'F'; header[3] = 'F';
        putIntLE(header, 4, chunkSize);
        header[8] = 'W'; header[9] = 'A'; header[10] = 'V'; header[11] = 'E';
        header[12] = 'f'; header[13] = 'm'; header[14] = 't'; header[15] = ' ';
        putIntLE(header, 16, 16);
        putShortLE(header, 20, (short) 1);
        putShortLE(header, 22, (short) 1);
        putIntLE(header, 24, SAMPLE_RATE);
        putIntLE(header, 28, byteRate);
        putShortLE(header, 32, (short) 2);
        putShortLE(header, 34, (short) 16);
        header[36] = 'd'; header[37] = 'a'; header[38] = 't'; header[39] = 'a';
        putIntLE(header, 40, dataSize);

        byte[] pcm = new byte[dataSize];
        for (int i = 0; i < samples.length; i++) {
            pcm[i * 2] = (byte) (samples[i] & 0xFF);
            pcm[i * 2 + 1] = (byte) ((samples[i] >> 8) & 0xFF);
        }

        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            fos.write(header);
            fos.write(pcm);
        }
    }

    private static void putIntLE(byte[] buf, int off, int val) {
        buf[off] = (byte) (val & 0xFF);
        buf[off + 1] = (byte) ((val >> 8) & 0xFF);
        buf[off + 2] = (byte) ((val >> 16) & 0xFF);
        buf[off + 3] = (byte) ((val >> 24) & 0xFF);
    }

    private static void putShortLE(byte[] buf, int off, short val) {
        buf[off] = (byte) (val & 0xFF);
        buf[off + 1] = (byte) ((val >> 8) & 0xFF);
    }
}
