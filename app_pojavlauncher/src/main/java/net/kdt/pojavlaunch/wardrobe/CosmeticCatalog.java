package net.kdt.pojavlaunch.wardrobe;

import android.graphics.Color;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The cosmetic items the wardrobe offers: wings (plain and animated), capes,
 * hats and auras. Purely a catalogue – where an item is drawn is decided by
 * the preview/companion layer.
 */
public final class CosmeticCatalog {
    public static final int CAT_WINGS = 0;
    public static final int CAT_CAPES = 1;
    public static final int CAT_HATS = 2;
    public static final int CAT_AURAS = 3;
    public static final int CATEGORY_COUNT = 4;

    public static final class Cosmetic {
        public final String id;
        public final String label;
        public final int category;
        public final int color;
        public final boolean animated;

        Cosmetic(String id, String label, int category, int color, boolean animated) {
            this.id = id;
            this.label = label;
            this.category = category;
            this.color = color;
            this.animated = animated;
        }
    }

    private static final List<List<Cosmetic>> BY_CATEGORY = new ArrayList<>(CATEGORY_COUNT);

    static {
        for (int i = 0; i < CATEGORY_COUNT; i++) BY_CATEGORY.add(new ArrayList<>());

        // 40 wings: 20 plain, then 20 animated.
        String[] plainWings = {
                "Angel", "Fallen", "Frost", "Ember", "Jade", "Amethyst", "Ocean",
                "Storm", "Rose", "Ivory", "Onyx", "Sand", "Copper", "Mint",
                "Lavender", "Crimson", "Azure", "Pearl", "Bone", "Shadow"
        };
        String[] animatedWings = {
                "Flame Wing", "Galaxy", "Aurora", "Neon Pulse", "Blood Moon",
                "Frostbite", "Void", "Solar Flare", "Rainbow", "Spirit",
                "Phoenix", "Cyber", "Heartbeat", "Electric", "Mystic",
                "Inferno", "Glacier", "Toxic", "Divine", "Nightfall"
        };
        for (int i = 0; i < plainWings.length; i++) {
            add(plainWings[i], CAT_WINGS, hue((i * 360f) / plainWings.length, 0.55f), false);
        }
        for (int i = 0; i < animatedWings.length; i++) {
            add(animatedWings[i], CAT_WINGS,
                    hue((i * 360f) / animatedWings.length + 25f, 0.78f), true);
        }

        String[] capes = {
                "Zero", "Crimson", "Galaxy", "Emerald", "Obsidian",
                "Sunset", "Ocean", "Frost", "Ember", "Void"
        };
        for (int i = 0; i < capes.length; i++) add(capes[i], CAT_CAPES, hue(i * 36f, 0.6f), false);

        String[] hats = {
                "Crown", "Top Hat", "Cap", "Beanie", "Halo",
                "Wizard", "Headphones", "Horns", "Flower", "Bandana"
        };
        for (int i = 0; i < hats.length; i++) add(hats[i], CAT_HATS, hue(i * 36f + 15f, 0.65f), false);

        String[] auras = {
                "Golden", "Demonic", "Angelic", "Frost", "Flame",
                "Void", "Nature", "Electric", "Royal", "Rainbow"
        };
        for (int i = 0; i < auras.length; i++) add(auras[i], CAT_AURAS, hue(i * 36f + 30f, 0.8f), true);
    }

    private static int hue(float degrees, float saturation) {
        return Color.HSVToColor(new float[]{degrees % 360f, saturation, 1f});
    }

    private static void add(String label, int category, int color, boolean animated) {
        String id = category + "-" + label.toLowerCase(java.util.Locale.ROOT).replace(' ', '-');
        BY_CATEGORY.get(category).add(new Cosmetic(id, label, category, color, animated));
    }

    public static List<Cosmetic> byCategory(int category) {
        if (category < 0 || category >= CATEGORY_COUNT) return Collections.emptyList();
        return Collections.unmodifiableList(BY_CATEGORY.get(category));
    }

    public static Cosmetic byId(String id) {
        if (id == null) return null;
        for (List<Cosmetic> group : BY_CATEGORY) {
            for (Cosmetic cosmetic : group) if (cosmetic.id.equals(id)) return cosmetic;
        }
        return null;
    }

    public static String categoryName(int category) {
        switch (category) {
            case CAT_WINGS: return "Wings";
            case CAT_CAPES: return "Capes";
            case CAT_HATS: return "Hats";
            case CAT_AURAS: return "Auras";
            default: return "?";
        }
    }

    private CosmeticCatalog() {}
}
