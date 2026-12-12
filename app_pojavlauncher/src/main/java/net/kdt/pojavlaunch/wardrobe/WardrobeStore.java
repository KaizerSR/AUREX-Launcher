package net.kdt.pojavlaunch.wardrobe;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.KeyEvent;

/**
 * Persisted wardrobe choices: the eight emote slots, the equipped cosmetic per
 * category, and the two in-game keybinds.
 */
public final class WardrobeStore {
    public static final int EMOTE_SLOTS = 8;
    private static final String PREFS = "zero_wardrobe";
    private static final String KEY_SLOTS = "emote_slots";
    private static final String KEY_COSMETIC_PREFIX = "cosmetic_";
    private static final String KEY_BIND_PREFIX = "bind_";
    public static final String BIND_EMOTES = "emotes";
    public static final String BIND_COSMETICS = "cosmetics";

    private WardrobeStore() {}

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** The eight equipped emote ids; empty entries are {@code null}. */
    public static String[] getEmoteSlots(Context context) {
        String[] slots = new String[EMOTE_SLOTS];
        String raw = prefs(context).getString(KEY_SLOTS, "");
        if (raw == null || raw.isEmpty()) return slots;
        String[] parts = raw.split(",", -1);
        for (int i = 0; i < EMOTE_SLOTS && i < parts.length; i++) {
            slots[i] = parts[i].isEmpty() ? null : parts[i];
        }
        return slots;
    }

    public static void setEmoteSlot(Context context, int slot, String emoteId) {
        if (slot < 0 || slot >= EMOTE_SLOTS) return;
        String[] slots = getEmoteSlots(context);
        slots[slot] = emoteId;
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < EMOTE_SLOTS; i++) {
            if (i > 0) out.append(',');
            if (slots[i] != null) out.append(slots[i]);
        }
        prefs(context).edit().putString(KEY_SLOTS, out.toString()).apply();
    }

    /** Equipped cosmetic id for a category, or null. */
    public static String getCosmetic(Context context, int category) {
        return prefs(context).getString(KEY_COSMETIC_PREFIX + category, null);
    }

    public static void setCosmetic(Context context, int category, String cosmeticId) {
        prefs(context).edit().putString(KEY_COSMETIC_PREFIX + category, cosmeticId).apply();
    }

    public static int getBind(Context context, String name) {
        int fallback = BIND_EMOTES.equals(name) ? KeyEvent.KEYCODE_M : KeyEvent.KEYCODE_L;
        return prefs(context).getInt(KEY_BIND_PREFIX + name, fallback);
    }

    public static void setBind(Context context, String name, int keyCode) {
        prefs(context).edit().putInt(KEY_BIND_PREFIX + name, keyCode).apply();
    }

    public static String keyLabel(int keyCode) {
        String name = KeyEvent.keyCodeToString(keyCode);
        return name.startsWith("KEYCODE_") ? name.substring("KEYCODE_".length()) : name;
    }
}
