package com.termux.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import com.termux.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public final class HubThemeHelper {

    public static final String PREFS_NAME = "rehan_hub_v3_prefs";
    public static final String KEY_OVERLAY_MODE = "overlay_mode";
    public static final String KEY_PALETTE_ID = "palette_id";
    public static final String KEY_CODER_KEYS = "use_coder_keys";
    public static final String KEY_WALLPAPER_TS = "wallpaper_ts";
    public static final String KEY_WALLPAPER_LUM = "wallpaper_lum";
    public static final String WALLPAPER_FILE = "custom_bg.img";

    public static final int OVERLAY_AUTO = 0;
    public static final int OVERLAY_SUBTLE = 1;
    public static final int OVERLAY_BALANCED = 2;
    public static final int OVERLAY_DEEP = 3;
    public static final int OVERLAY_SOLID = 4;

    private static Typeface sMono;
    private static Typeface sMonoBold;
    private static Typeface sSans;
    private static Typeface sSansMedium;
    private static Typeface sSansBold;

    private HubThemeHelper() {}

    public static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static Typeface getMono(Context ctx) {
        if (sMono == null) {
            try {
                sMono = Typeface.createFromAsset(ctx.getAssets(), "fonts/coder_mono.ttf");
            } catch (Exception e) {
                sMono = Typeface.MONOSPACE;
            }
        }
        return sMono;
    }

    public static Typeface getMonoBold(Context ctx) {
        if (sMonoBold == null) {
            try {
                sMonoBold = Typeface.createFromAsset(ctx.getAssets(), "fonts/coder_mono_bold.ttf");
            } catch (Exception e) {
                sMonoBold = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);
            }
        }
        return sMonoBold;
    }

    public static Typeface getSans(Context ctx) {
        if (sSans == null) {
            try {
                sSans = Typeface.createFromAsset(ctx.getAssets(), "fonts/coder_sans.ttf");
            } catch (Exception e) {
                sSans = Typeface.SANS_SERIF;
            }
        }
        return sSans;
    }

    public static Typeface getSansMedium(Context ctx) {
        if (sSansMedium == null) {
            try {
                sSansMedium = Typeface.createFromAsset(ctx.getAssets(), "fonts/coder_sans_medium.ttf");
            } catch (Exception e) {
                sSansMedium = getSans(ctx);
            }
        }
        return sSansMedium;
    }

    public static Typeface getSansBold(Context ctx) {
        if (sSansBold == null) {
            try {
                sSansBold = Typeface.createFromAsset(ctx.getAssets(), "fonts/coder_sans_bold.ttf");
            } catch (Exception e) {
                sSansBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
            }
        }
        return sSansBold;
    }

    /** Recursively applies bundled coder fonts to override phone OEM Serif theme fonts. */
    public static void applyFontTree(View root, Context ctx) {
        if (root == null) return;
        if (root instanceof TextView) {
            TextView tv = (TextView) root;
            Object tagObj = tv.getTag();
            String tag = tagObj instanceof String ? (String) tagObj : "";
            if ("font_mono".equals(tag)) {
                tv.setTypeface(getMono(ctx));
            } else if ("font_mono_bold".equals(tag)) {
                tv.setTypeface(getMonoBold(ctx));
            } else if ("font_sans_bold".equals(tag)) {
                tv.setTypeface(getSansBold(ctx));
            } else if ("font_sans_medium".equals(tag)) {
                tv.setTypeface(getSansMedium(ctx));
            } else {
                tv.setTypeface(getSans(ctx));
            }
        } else if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                applyFontTree(vg.getChildAt(i), ctx);
            }
        }
    }

    public static void applyDarkSystemBars(Activity activity) {
        try {
            Window window = activity.getWindow();
            if (window == null) return;
            int bg = Color.parseColor("#05080F");
            window.setStatusBarColor(bg);
            window.setNavigationBarColor(bg);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                View decor = window.getDecorView();
                int flags = decor.getSystemUiVisibility();
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                decor.setSystemUiVisibility(flags);
            }
        } catch (Exception ignored) {
        }
    }

    public static int dp(Context ctx, int value) {
        return Math.round(TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, value, ctx.getResources().getDisplayMetrics()
        ));
    }

    public static File getWallpaperFile(Context ctx) {
        return new File(ctx.getFilesDir(), WALLPAPER_FILE);
    }

    public static boolean saveWallpaperFromUri(Context ctx, Uri uri) {
        File dest = getWallpaperFile(ctx);
        InputStream in = null;
        OutputStream out = null;
        try {
            in = ctx.getContentResolver().openInputStream(uri);
            if (in == null) return false;
            out = new FileOutputStream(dest);
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
            out.flush();
            Bitmap sample = decodeSampledBitmap(dest, 240, 240);
            float lum = sample != null ? computeLuminance(sample) : 0.5f;
            if (sample != null) sample.recycle();
            prefs(ctx).edit()
                .putFloat(KEY_WALLPAPER_LUM, lum)
                .putLong(KEY_WALLPAPER_TS, System.currentTimeMillis())
                .apply();
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            try { if (in != null) in.close(); } catch (Exception ignored) {}
            try { if (out != null) out.close(); } catch (Exception ignored) {}
        }
    }

    public static void resetWallpaper(Context ctx) {
        File f = getWallpaperFile(ctx);
        if (f.exists()) {
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }
        prefs(ctx).edit()
            .remove(KEY_WALLPAPER_LUM)
            .putLong(KEY_WALLPAPER_TS, System.currentTimeMillis())
            .apply();
    }

    /** Computes perceived photo brightness in [0..1] safely across all Android versions (API 21+). */
    public static float computeLuminance(Bitmap bmp) {
        try {
            Bitmap small = Bitmap.createScaledBitmap(bmp, 24, 24, true);
            int w = small.getWidth();
            int h = small.getHeight();
            int[] pixels = new int[w * h];
            small.getPixels(pixels, 0, w, 0, 0, w, h);
            double total = 0.0;
            for (int px : pixels) {
                int r = Color.red(px);
                int g = Color.green(px);
                int b = Color.blue(px);
                total += (0.299 * r + 0.587 * g + 0.114 * b) / 255.0;
            }
            if (small != bmp) small.recycle();
            return (float) (total / pixels.length);
        } catch (Exception e) {
            return 0.5f;
        }
    }

    public static Bitmap decodeSampledBitmap(File file, int reqW, int reqH) {
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getAbsolutePath(), opts);
            int sample = 1;
            if (opts.outHeight > reqH || opts.outWidth > reqW) {
                int halfH = opts.outHeight / 2;
                int halfW = opts.outWidth / 2;
                while ((halfH / sample) >= reqH && (halfW / sample) >= reqW) {
                    sample *= 2;
                }
            }
            opts.inJustDecodeBounds = false;
            opts.inSampleSize = sample;
            return BitmapFactory.decodeFile(file.getAbsolutePath(), opts);
        } catch (Exception e) {
            return null;
        }
    }

    public static int getOverlayColor(Context ctx, float lum, boolean isTerminal) {
        int mode = prefs(ctx).getInt(KEY_OVERLAY_MODE, OVERLAY_AUTO);
        int alpha;
        if (mode == OVERLAY_SUBTLE) {
            alpha = isTerminal ? 0x85 : 0x62;
        } else if (mode == OVERLAY_BALANCED) {
            alpha = isTerminal ? 0xAE : 0x8C;
        } else if (mode == OVERLAY_DEEP) {
            alpha = isTerminal ? 0xD4 : 0xBD;
        } else if (mode == OVERLAY_SOLID) {
            alpha = isTerminal ? 0xF5 : 0xE6;
        } else {
            // Auto-adaptive based on actual photo brightness
            if (lum >= 0.62f) {
                alpha = isTerminal ? 0xCC : 0xB8;
            } else if (lum >= 0.42f) {
                alpha = isTerminal ? 0xAE : 0x92;
            } else {
                alpha = isTerminal ? 0x8E : 0x6E;
            }
        }
        return Color.argb(alpha, 5, 9, 18);
    }

    public static float applyWallpaper(Context ctx, ImageView bgImage, View bgOverlay, boolean isTerminal) {
        if (bgImage == null || bgOverlay == null) return 0.5f;
        SharedPreferences p = prefs(ctx);
        File custom = getWallpaperFile(ctx);
        float lum;
        if (custom.exists() && custom.length() > 0) {
            Bitmap bmp = decodeSampledBitmap(custom, 1080, 2400);
            if (bmp != null) {
                bgImage.setImageBitmap(bmp);
                if (p.contains(KEY_WALLPAPER_LUM)) {
                    lum = p.getFloat(KEY_WALLPAPER_LUM, 0.5f);
                } else {
                    lum = computeLuminance(bmp);
                    p.edit().putFloat(KEY_WALLPAPER_LUM, lum).apply();
                }
                bgOverlay.setBackgroundColor(getOverlayColor(ctx, lum, isTerminal));
                return lum;
            }
        }
        bgImage.setImageResource(R.drawable.rehan);
        if (p.contains(KEY_WALLPAPER_LUM)) {
            lum = p.getFloat(KEY_WALLPAPER_LUM, 0.58f);
        } else {
            try {
                Bitmap def = BitmapFactory.decodeResource(ctx.getResources(), R.drawable.rehan);
                lum = def != null ? computeLuminance(def) : 0.58f;
                if (def != null) def.recycle();
                p.edit().putFloat(KEY_WALLPAPER_LUM, lum).apply();
            } catch (Exception e) {
                lum = 0.58f;
            }
        }
        bgOverlay.setBackgroundColor(getOverlayColor(ctx, lum, isTerminal));
        return lum;
    }

    public static String getOverlayModeLabel(int mode) {
        switch (mode) {
            case OVERLAY_SUBTLE: return "SUBTLE";
            case OVERLAY_BALANCED: return "BALANCED";
            case OVERLAY_DEEP: return "DEEP";
            case OVERLAY_SOLID: return "SOLID";
            default: return "AUTO";
        }
    }

    public static void attachPressAnim(final View view) {
        if (view == null) return;
        view.setOnTouchListener((v, event) -> {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90)
                    .setInterpolator(new DecelerateInterpolator()).start();
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(180)
                    .setInterpolator(new OvershootInterpolator(1.6f)).start();
            }
            return false;
        });
    }

    public static void animateStaggeredChildren(ViewGroup container, Context ctx) {
        if (container == null) return;
        float offset = dp(ctx, 18);
        int delay = 0;
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) continue;
            child.setAlpha(0f);
            child.setTranslationY(offset);
            child.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delay)
                .setDuration(260)
                .setInterpolator(new DecelerateInterpolator())
                .start();
            delay += 38;
            if (delay > 300) delay = 300;
        }
    }

    public static void openSubActivity(Activity from, Class<?> target) {
        Intent intent = new Intent(from, target);
        from.startActivity(intent);
        from.overridePendingTransition(R.anim.hub_slide_in_right, R.anim.hub_fade_out);
    }

    public static void finishWithSlide(Activity activity) {
        activity.finish();
        activity.overridePendingTransition(R.anim.hub_fade_in, R.anim.hub_slide_out_right);
    }

    public static void openTerminal(Activity from, String command) {
        Intent intent = new Intent(from, TermuxActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        if (command != null && !command.trim().isEmpty()) {
            intent.putExtra(TermuxActivity.EXTRA_RUN_COMMAND, command.trim());
        }
        from.startActivity(intent);
        from.overridePendingTransition(R.anim.hub_slide_up, R.anim.hub_fade_out);
    }
}
