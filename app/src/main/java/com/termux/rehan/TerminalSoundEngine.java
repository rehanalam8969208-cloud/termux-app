package com.termux.rehan;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Build;
import android.os.SystemClock;
import android.view.KeyEvent;

import com.termux.R;

import java.util.Random;

public class TerminalSoundEngine {

    private static final String PREFS = "rehan_hub_sound_prefs";
    private static final String KEY_ENABLED = "typing_sound_enabled";

    private final Context appCtx;
    private SoundPool soundPool;
    private int sndKey = 0;
    private int sndSpace = 0;
    private int sndEnter = 0;
    private int sndBackspace = 0;
    private boolean loaded = false;
    private long lastPlayMs = 0L;
    private final Random random = new Random();

    public TerminalSoundEngine(Context context) {
        this.appCtx = context.getApplicationContext();
        initPool();
    }

    private void initPool() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                AudioAttributes attrs = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();
                soundPool = new SoundPool.Builder()
                        .setMaxStreams(8)
                        .setAudioAttributes(attrs)
                        .build();
            } else {
                //noinspection deprecation
                soundPool = new SoundPool(8, android.media.AudioManager.STREAM_SYSTEM, 0);
            }
            sndKey = soundPool.load(appCtx, R.raw.key_thock, 1);
            sndSpace = soundPool.load(appCtx, R.raw.key_space, 1);
            sndEnter = soundPool.load(appCtx, R.raw.key_enter, 1);
            sndBackspace = soundPool.load(appCtx, R.raw.key_backspace, 1);
            loaded = true;
        } catch (Throwable ignored) {
            loaded = false;
        }
    }

    public static boolean isEnabled(Context ctx) {
        return ctx.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_ENABLED, true);
    }

    public static void setEnabled(Context ctx, boolean enabled) {
        ctx.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_ENABLED, enabled)
                .apply();
    }

    public static boolean toggle(Context ctx) {
        boolean next = !isEnabled(ctx);
        setEnabled(ctx, next);
        return next;
    }

    private boolean canPlayNow() {
        if (!loaded || soundPool == null || !isEnabled(appCtx)) return false;
        long now = SystemClock.uptimeMillis();
        if (now - lastPlayMs < 20L) return false;
        lastPlayMs = now;
        return true;
    }

    public void playKey() {
        if (!canPlayNow() || sndKey == 0) return;
        float pitch = 0.95f + random.nextFloat() * 0.11f;
        soundPool.play(sndKey, 0.72f, 0.72f, 1, 0, pitch);
    }

    public void playSpace() {
        if (!canPlayNow() || sndSpace == 0) return;
        float pitch = 0.96f + random.nextFloat() * 0.06f;
        soundPool.play(sndSpace, 0.80f, 0.80f, 1, 0, pitch);
    }

    public void playEnter() {
        if (!canPlayNow() || sndEnter == 0) return;
        float pitch = 0.98f + random.nextFloat() * 0.05f;
        soundPool.play(sndEnter, 0.85f, 0.85f, 1, 0, pitch);
    }

    public void playBackspace() {
        if (!canPlayNow() || sndBackspace == 0) return;
        float pitch = 0.95f + random.nextFloat() * 0.08f;
        soundPool.play(sndBackspace, 0.70f, 0.70f, 1, 0, pitch);
    }

    public void playForKeyCode(int keyCode) {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP
                || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
                || keyCode == KeyEvent.KEYCODE_BACK
                || keyCode == KeyEvent.KEYCODE_HOME
                || keyCode == KeyEvent.KEYCODE_POWER) {
            return;
        }
        if (keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER) {
            playEnter();
        } else if (keyCode == KeyEvent.KEYCODE_DEL || keyCode == KeyEvent.KEYCODE_FORWARD_DEL) {
            playBackspace();
        } else if (keyCode == KeyEvent.KEYCODE_SPACE) {
            playSpace();
        } else {
            playKey();
        }
    }

    public void playForCodePoint(int codePoint) {
        if (codePoint == '\n' || codePoint == '\r') {
            playEnter();
        } else if (codePoint == ' ') {
            playSpace();
        } else if (codePoint == 127 || codePoint == 8) {
            playBackspace();
        } else if (codePoint > 0) {
            playKey();
        }
    }

    public void release() {
        if (soundPool != null) {
            try {
                soundPool.release();
            } catch (Throwable ignored) {
            }
            soundPool = null;
            loaded = false;
        }
    }
}
