package com.termux.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public final class CommandStore {

    private static final String KEY_CUSTOM_CMDS = "custom_commands_v3";

    public static class Item {
        public final String tag;
        public final String title;
        public final String desc;
        public final String cmd;
        public final boolean isCustom;
        public final int customIndex;

        public Item(String tag, String title, String desc, String cmd, boolean isCustom, int customIndex) {
            this.tag = tag;
            this.title = title;
            this.desc = desc;
            this.cmd = cmd;
            this.isCustom = isCustom;
            this.customIndex = customIndex;
        }
    }

    private CommandStore() {}

    public static List<Item> getAll(Context ctx) {
        List<Item> list = new ArrayList<>();
        list.add(new Item("NET", "Start Local Proxy", "Launch ~/proxy.py local HTTP proxy server", "python ~/proxy.py", false, -1));
        list.add(new Item("PKG", "Update Packages", "Update and upgrade all Termux packages", "pkg update -y && pkg upgrade -y", false, -1));
        list.add(new Item("FS", "Colored File List", "List all files & hidden dotfiles with colors", "ls -la --color=auto", false, -1));
        list.add(new Item("SYS", "Disk & Memory Report", "Show free storage and RAM usage", "df -h && echo '' && free -h", false, -1));
        list.add(new Item("FS", "Link Phone Storage", "Enable ~/storage access to Downloads & DCIM", "termux-setup-storage", false, -1));
        list.add(new Item("DEV", "Git Status Check", "Check modified files inside current directory", "git status", false, -1));
        list.add(new Item("NET", "Stop Python Servers", "Kill running background Python scripts", "pkill -f python", false, -1));

        JSONArray arr = loadCustom(ctx);
        for (int i = 0; i < arr.length(); i++) {
            JSONObject obj = arr.optJSONObject(i);
            if (obj != null) {
                list.add(new Item(
                    "CUSTOM",
                    obj.optString("title", "Custom Command"),
                    obj.optString("desc", ""),
                    obj.optString("cmd", ""),
                    true,
                    i
                ));
            }
        }
        return list;
    }

    public static List<Item> getQuickRunItems() {
        List<Item> quick = new ArrayList<>();
        quick.add(new Item("NET", "proxy.py", "", "python ~/proxy.py", false, -1));
        quick.add(new Item("FS", "ls -la", "", "ls -la --color=auto", false, -1));
        quick.add(new Item("PKG", "pkg update", "", "pkg update -y && pkg upgrade -y", false, -1));
        quick.add(new Item("SYS", "RAM / Disk", "", "df -h && free -h", false, -1));
        quick.add(new Item("DEV", "clear", "", "clear", false, -1));
        return quick;
    }

    private static JSONArray loadCustom(Context ctx) {
        String raw = HubThemeHelper.prefs(ctx).getString(KEY_CUSTOM_CMDS, "[]");
        try {
            return new JSONArray(raw);
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    public static void addCustom(Context ctx, String title, String desc, String cmd) {
        JSONArray arr = loadCustom(ctx);
        try {
            JSONObject obj = new JSONObject();
            obj.put("title", title);
            obj.put("desc", desc);
            obj.put("cmd", cmd);
            arr.put(obj);
            HubThemeHelper.prefs(ctx).edit().putString(KEY_CUSTOM_CMDS, arr.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    public static void updateCustom(Context ctx, int index, String title, String desc, String cmd) {
        JSONArray arr = loadCustom(ctx);
        if (index < 0 || index >= arr.length()) return;
        try {
            JSONObject obj = new JSONObject();
            obj.put("title", title);
            obj.put("desc", desc);
            obj.put("cmd", cmd);
            arr.put(index, obj);
            HubThemeHelper.prefs(ctx).edit().putString(KEY_CUSTOM_CMDS, arr.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    public static void deleteCustom(Context ctx, int index) {
        JSONArray arr = loadCustom(ctx);
        if (index < 0 || index >= arr.length()) return;
        arr.remove(index);
        HubThemeHelper.prefs(ctx).edit().putString(KEY_CUSTOM_CMDS, arr.toString()).apply();
    }
}
