package com.termux.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public final class CoderThemeInstaller {

    public static final String PALETTE_CYBER_CYAN = "cyber_cyan";
    public static final String PALETTE_DRACULA = "dracula";
    public static final String PALETTE_MATRIX = "matrix";
    public static final String PALETTE_MONOKAI = "monokai";

    private static final String KEY_INSTALL_VERSION = "coder_setup_version";
    private static final int SETUP_VERSION = 3;
    private static final String BASHRC_MARKER = "# >>> REHAN_HUB_CODER_PROMPT >>>";
    private static final String BASHRC_END_MARKER = "# <<< REHAN_HUB_CODER_PROMPT <<<";

    public static final String EXTRA_KEYS_CODER =
        "[['ESC','TAB','/','-','HOME','UP','END','PGUP'],['CTRL','ALT','{','}','|','LEFT','DOWN','RIGHT','PGDN']]";
    public static final String EXTRA_KEYS_CLASSIC =
        "[['ESC','/','-','HOME','UP','END','PGUP'],['CTRL','ALT','TAB','LEFT','DOWN','RIGHT','PGDN']]";

    private CoderThemeInstaller() {}

    public static File getHomeDir(Context ctx) {
        return new File(ctx.getFilesDir(), "home");
    }

    public static File getTermuxConfigDir(Context ctx) {
        return new File(getHomeDir(ctx), ".termux");
    }

    public static boolean isFishInstalled(Context ctx) {
        File fish = new File(ctx.getFilesDir(), "usr/bin/fish");
        return fish.exists();
    }

    public static void ensureInstalled(Context ctx) {
        try {
            File homeDir = getHomeDir(ctx);
            File cfgDir = getTermuxConfigDir(ctx);
            if (!cfgDir.exists()) {
                //noinspection ResultOfMethodCallIgnored
                cfgDir.mkdirs();
            }

            SharedPreferences p = HubThemeHelper.prefs(ctx);
            int savedVer = p.getInt(KEY_INSTALL_VERSION, 0);
            String palette = p.getString(HubThemeHelper.KEY_PALETTE_ID, PALETTE_CYBER_CYAN);
            boolean useCoderKeys = p.getBoolean(HubThemeHelper.KEY_CODER_KEYS, true);

            File fontFile = new File(cfgDir, "font.ttf");
            if (savedVer < SETUP_VERSION || !fontFile.exists()) {
                copyAsset(ctx, "fonts/coder_mono.ttf", fontFile);
            }

            File colorsFile = new File(cfgDir, "colors.properties");
            if (savedVer < SETUP_VERSION || !colorsFile.exists()) {
                writeColorsPreset(ctx, palette);
            }

            File propsFile = new File(cfgDir, "termux.properties");
            if (savedVer < SETUP_VERSION || !propsFile.exists()) {
                applyExtraKeys(ctx, useCoderKeys);
            }

            ensureBashrcCoderPrompt(ctx);

            if (savedVer < SETUP_VERSION) {
                p.edit().putInt(KEY_INSTALL_VERSION, SETUP_VERSION).apply();
            }
        } catch (Exception ignored) {
        }
    }

    private static void copyAsset(Context ctx, String assetPath, File dest) {
        InputStream in = null;
        OutputStream out = null;
        try {
            in = ctx.getAssets().open(assetPath);
            out = new FileOutputStream(dest);
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
            out.flush();
        } catch (Exception ignored) {
        } finally {
            try { if (in != null) in.close(); } catch (Exception ignored) {}
            try { if (out != null) out.close(); } catch (Exception ignored) {}
        }
    }

    /** Writes coder colors WITHOUT opaque background= so unified wallpaper + dark glass overlay stays visible. */
    public static boolean writeColorsPreset(Context ctx, String paletteId) {
        try {
            File cfgDir = getTermuxConfigDir(ctx);
            if (!cfgDir.exists()) cfgDir.mkdirs();

            String content;
            if (PALETTE_DRACULA.equals(paletteId)) {
                content =
                    "foreground=#F8F8F2\n" +
                    "cursor=#FF79C6\n" +
                    "color0=#1E1F29\n" +
                    "color1=#FF5555\n" +
                    "color2=#50FA7B\n" +
                    "color3=#F1FA8C\n" +
                    "color4=#BD93F9\n" +
                    "color5=#FF79C6\n" +
                    "color6=#8BE9FD\n" +
                    "color7=#F8F8F2\n" +
                    "color8=#6272A4\n" +
                    "color9=#FF6E6E\n" +
                    "color10=#69FF94\n" +
                    "color11=#FFFFA5\n" +
                    "color12=#D6ACFF\n" +
                    "color13=#FF92DF\n" +
                    "color14=#A4FFFF\n" +
                    "color15=#FFFFFF\n";
            } else if (PALETTE_MATRIX.equals(paletteId)) {
                content =
                    "foreground=#D6FFE9\n" +
                    "cursor=#00FF9C\n" +
                    "color0=#0B1A13\n" +
                    "color1=#FF5F56\n" +
                    "color2=#00FF9C\n" +
                    "color3=#D7FF5F\n" +
                    "color4=#2DD4BF\n" +
                    "color5=#34D399\n" +
                    "color6=#5EEAD4\n" +
                    "color7=#CCFBF1\n" +
                    "color8=#4B6B5C\n" +
                    "color9=#FF7B72\n" +
                    "color10=#4ADE80\n" +
                    "color11=#E9FF82\n" +
                    "color12=#56F0B8\n" +
                    "color13=#6EE7B7\n" +
                    "color14=#99F6E4\n" +
                    "color15=#FFFFFF\n";
            } else if (PALETTE_MONOKAI.equals(paletteId)) {
                content =
                    "foreground=#FCFCFA\n" +
                    "cursor=#FFD866\n" +
                    "color0=#1E1E1E\n" +
                    "color1=#FF6188\n" +
                    "color2=#A9DC76\n" +
                    "color3=#FFD866\n" +
                    "color4=#78DCE8\n" +
                    "color5=#AB9DF2\n" +
                    "color6=#78DCE8\n" +
                    "color7=#FCFCFA\n" +
                    "color8=#727072\n" +
                    "color9=#FF7597\n" +
                    "color10=#B9EA86\n" +
                    "color11=#FFE285\n" +
                    "color12=#94E6F0\n" +
                    "color13=#C2B6F5\n" +
                    "color14=#94E6F0\n" +
                    "color15=#FFFFFF\n";
            } else {
                // Default Cyber Cyan Coder Palette
                paletteId = PALETTE_CYBER_CYAN;
                content =
                    "foreground=#E6EDF3\n" +
                    "cursor=#00E5FF\n" +
                    "color0=#0D1117\n" +
                    "color1=#FF6B6B\n" +
                    "color2=#3FB950\n" +
                    "color3=#FBBF24\n" +
                    "color4=#38BDF8\n" +
                    "color5=#C084FC\n" +
                    "color6=#00E5FF\n" +
                    "color7=#CBD5E1\n" +
                    "color8=#64748B\n" +
                    "color9=#FF8787\n" +
                    "color10=#56D364\n" +
                    "color11=#FCD34D\n" +
                    "color12=#7DD3FC\n" +
                    "color13=#D8B4FE\n" +
                    "color14=#67E8F9\n" +
                    "color15=#FFFFFF\n";
            }

            writeString(new File(cfgDir, "colors.properties"), content);
            HubThemeHelper.prefs(ctx).edit().putString(HubThemeHelper.KEY_PALETTE_ID, paletteId).apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean applyExtraKeys(Context ctx, boolean useCoderKeys) {
        try {
            File cfgDir = getTermuxConfigDir(ctx);
            if (!cfgDir.exists()) cfgDir.mkdirs();
            File propsFile = new File(cfgDir, "termux.properties");

            StringBuilder sb = new StringBuilder();
            boolean replacedExtra = false;
            boolean hasBlackUi = false;
            String keysLine = "extra-keys = " + (useCoderKeys ? EXTRA_KEYS_CODER : EXTRA_KEYS_CLASSIC);

            if (propsFile.exists()) {
                BufferedReader br = null;
                try {
                    br = new BufferedReader(new InputStreamReader(new FileInputStream(propsFile), StandardCharsets.UTF_8));
                    String line;
                    while ((line = br.readLine()) != null) {
                        String trimmed = line.trim();
                        if (trimmed.startsWith("extra-keys =") || trimmed.startsWith("extra-keys=")) {
                            sb.append(keysLine).append('\n');
                            replacedExtra = true;
                        } else if (trimmed.startsWith("use-black-ui")) {
                            sb.append("use-black-ui = true\n");
                            hasBlackUi = true;
                        } else {
                            sb.append(line).append('\n');
                        }
                    }
                } finally {
                    if (br != null) try { br.close(); } catch (Exception ignored) {}
                }
            }

            if (!replacedExtra) {
                sb.append(keysLine).append('\n');
            }
            if (!hasBlackUi) {
                sb.append("use-black-ui = true\n");
            }
            writeString(propsFile, sb.toString());
            HubThemeHelper.prefs(ctx).edit().putBoolean(HubThemeHelper.KEY_CODER_KEYS, useCoderKeys).apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static void ensureBashrcCoderPrompt(Context ctx) {
        try {
            File homeDir = getHomeDir(ctx);
            if (!homeDir.exists()) homeDir.mkdirs();
            File bashrc = new File(homeDir, ".bashrc");
            String existing = readString(bashrc);

            String snippet =
                BASHRC_MARKER + "\n" +
                "export TERM=xterm-256color\n" +
                "export CLICOLOR=1\n" +
                "export LS_COLORS='di=1;36:ln=1;35:ex=1;32:*.py=1;32:*.sh=1;33:*.java=1;33:*.xml=0;35:*.json=0;36:*.zip=1;31:*.apk=1;32'\n" +
                "alias ls='ls --color=auto'\n" +
                "alias ll='ls -la --color=auto'\n" +
                "alias la='ls -A --color=auto'\n" +
                "alias grep='grep --color=auto'\n" +
                "alias diff='diff --color=auto'\n" +
                "alias cls='clear'\n" +
                "alias hub='clear && echo -e \"\\033[1;36mRehan Hub\\033[0m // \\033[1;32mTermux Ready\\033[0m\"'\n" +
                "_rh_prompt() {\n" +
                "  local _rh_code=$?\n" +
                "  if [ \"$_rh_code\" -eq 0 ]; then\n" +
                "    PS1='\\[\\e[1;36m\\]rehan\\[\\e[0m\\]@\\[\\e[1;35m\\]termux\\[\\e[0m\\]:\\[\\e[1;32m\\]\\w\\[\\e[0m\\]\\n\\[\\e[1;36m\\]>\\[\\e[0m\\] '\n" +
                "  else\n" +
                "    PS1='\\[\\e[1;36m\\]rehan\\[\\e[0m\\]@\\[\\e[1;35m\\]termux\\[\\e[0m\\]:\\[\\e[1;32m\\]\\w\\[\\e[0m\\] \\[\\e[1;31m\\][err:'\"${_rh_code}\"']\\[\\e[0m\\]\\n\\[\\e[1;31m\\]>\\[\\e[0m\\] '\n" +
                "  fi\n" +
                "}\n" +
                "PROMPT_COMMAND=_rh_prompt\n" +
                BASHRC_END_MARKER + "\n";

            if (existing.contains(BASHRC_MARKER)) {
                int start = existing.indexOf(BASHRC_MARKER);
                int end = existing.indexOf(BASHRC_END_MARKER, start);
                if (end != -1 && existing.substring(start, end).contains("local code=$?")) {
                    int afterEnd = end + BASHRC_END_MARKER.length();
                    if (afterEnd < existing.length() && existing.charAt(afterEnd) == '\n') {
                        afterEnd++;
                    }
                    writeString(bashrc, existing.substring(0, start) + snippet + existing.substring(afterEnd));
                }
                return;
            }

            writeString(bashrc, existing + "\n" + snippet);
        } catch (Exception ignored) {
        }
    }

    public static String getFishInstallCommand() {
        return "pkg update -y && pkg install -y fish && chsh -s fish && clear && echo 'Fish live syntax colors ready! Termux band karke dobara kholen.'";
    }

    private static void writeString(File file, String data) throws Exception {
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(file, false);
            fos.write(data.getBytes(StandardCharsets.UTF_8));
            fos.flush();
        } finally {
            if (fos != null) try { fos.close(); } catch (Exception ignored) {}
        }
    }

    private static String readString(File file) {
        if (!file.exists()) return "";
        BufferedReader br = null;
        try {
            br = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        } finally {
            if (br != null) try { br.close(); } catch (Exception ignored) {}
        }
    }
}
