package net.kdt.pojavlaunch.wardrobe;

import android.graphics.Color;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * The emotes the wardrobe offers.
 *
 * <p>Each emote is a short pose (shoulders, head, torso, legs) played on the
 * shared 3D skin preview. The pose values are in radians, ready for
 * {@code SkinGLRenderer.mPose*}.
 */
public final class EmoteCatalog {
    public static final class Emote {
        public final String id;
        public final String label;
        public final long durationMs;
        public final boolean loop;
        public final float armLX, armLZ, armRX, armRZ;
        public final float headYaw, headPitch, torsoZ, torsoX;
        public final float legLX, legRX, bobY;

        Emote(String id, String label, long durationMs, boolean loop,
              float armLX, float armLZ, float armRX, float armRZ,
              float headYaw, float headPitch, float torsoZ, float torsoX,
              float legLX, float legRX, float bobY) {
            this.id = id;
            this.label = label;
            this.durationMs = durationMs;
            this.loop = loop;
            this.armLX = armLX;
            this.armLZ = armLZ;
            this.armRX = armRX;
            this.armRZ = armRZ;
            this.headYaw = headYaw;
            this.headPitch = headPitch;
            this.torsoZ = torsoZ;
            this.torsoX = torsoX;
            this.legLX = legLX;
            this.legRX = legRX;
            this.bobY = bobY;
        }
    }

    private static final List<Emote> EMOTES = new ArrayList<>();

    static {
        // label, duration ms, loop, then degrees:
        // armLX armLZ armRX armRZ headYaw headPitch torsoZ torsoX legLX legRX bobY
        add("Wave", 1200, true,      0, 0, 0, -72,  0, 0, 0, 0, 0, 0, 0);
        add("Clap", 700, true,      -62, 0, -62, 0,  0, 0, 0, 0, 0, 0, 0);
        add("Cheer", 1000, true,    -80, 20, -80, -20, 0, -10, 0, 0, 0, 0, 0.4f);
        add("Dance", 1400, true,    -30, 28, -30, -28, 18, 0, 12, 0, -22, 22, 0.5f);
        add("Groove", 1600, true,   -18, 22, -18, -22, -14, 0, -10, 0, 14, -14, 0.3f);
        add("Robot", 1500, true,    -70, 0, -70, 0,   26, 0, 0, 0, 0, 0, 0);
        add("Moonwalk", 1800, true, -14, 8, -14, -8,  -18, 0, 0, 6, -26, 26, 0.2f);
        add("Spin", 1600, true,     -42, 30, -42, -30, 0, 0, 0, 0, 8, -8, 0.3f);
        add("Bow", 1100, false,     0, 0, 0, 0,        0, 34, 0, 20, 0, 0, -0.3f);
        add("Salute", 900, false,   0, 0, 0, -58,      0, -6, 0, 0, 0, 0, 0);
        add("Flex", 1100, true,     0, -52, 0, 52,     -8, 0, 0, 0, 0, 0, 0);
        add("Point", 900, false,    0, 0, 0, -70,      -18, 0, 0, 0, 0, 0, 0);
        add("Shrug", 1000, false,   -34, 38, -34, -38, 0, 0, 0, 0, 0, 0, 0);
        add("Facepalm", 1100, false, 0, 0, 0, -96,     0, 12, 0, 0, 0, 0, 0);
        add("Laugh", 900, true,     -20, 16, -20, -16, 0, -14, -10, 0, 0, 0, 0.5f);
        add("Cry", 1300, true,      0, 0, 0, -88,      0, 8, 0, -8, 0, 0, -0.2f);
        add("Sleep", 1800, true,    0, 0, 0, 0,        -20, 26, 0, 8, 0, 0, -0.6f);
        add("Think", 1200, true,    0, 0, 0, -70,      14, -10, 0, 0, 0, 0, 0);
        add("Shy", 1200, true,      -24, 10, -24, -10, 22, 10, 6, 0, 0, 0, 0);
        add("Kiss", 1000, false,    0, 0, 0, -50,      0, -8, 0, 0, 0, 0, 0);
        add("Heart", 1200, true,    -38, 46, -38, -46, 0, 0, 0, 0, 0, 0, 0.2f);
        add("Thumbs Up", 900, false, 0, 0, 0, -30,     0, 0, 0, 0, 0, 0, 0);
        add("Peace", 900, false,    0, 0, 0, -46,      0, 0, 0, 0, 0, 0, 0);
        add("OK", 900, false,       0, 0, 0, -38,      0, 0, 0, 0, 0, 0, 0);
        add("Beckon", 1000, true,   0, 0, 0, -64,      0, 6, 0, 0, 0, 0, 0);
        add("Headbang", 700, true,  0, 0, 0, 0,        0, 30, 0, 10, 0, 0, 0.2f);
        add("Breakdance", 1600, true, -60, 40, -60, -40, 10, 0, 20, 0, -30, 30, 0.6f);
        add("Dab", 800, false,      -76, 26, -10, 0,   24, 0, 0, 0, 0, 0, 0);
        add("Backflip", 1300, false, -30, 20, -30, -20, 0, -20, 0, 0, 20, -20, 0.8f);
        add("Hug", 1100, false,     -46, 20, -46, -20, 0, 0, 0, 0, 0, 0, 0);
        add("High Five", 900, false, -80, 0, 0, 0,     0, 0, 0, 0, 0, 0, 0);
        add("Fist Pump", 800, true, 0, 0, -84, -10,    0, 0, 0, 0, 0, 0, 0.3f);
        add("Air Guitar", 1500, true, -60, 0, -60, 0,  0, 0, 0, 0, 0, 0, 0.2f);
        add("Drum", 700, true,      -66, 0, -66, 0,    0, -6, 0, 0, 0, 0, 0);
        add("Double Wave", 1200, true, 0, 64, 0, -64,  0, 0, 0, 0, 0, 0, 0);
        add("Nod", 800, true,       0, 0, 0, 0,        0, 22, 0, 0, 0, 0, 0);
        add("Shake Head", 800, true, 0, 0, 0, 0,       28, 0, 0, 0, 0, 0, 0);
        add("Jump", 700, true,      -20, 20, -20, -20, 0, 0, 0, 0, -18, 18, 0.9f);
        add("Squat", 900, true,      -30, 0, -30, 0,   0, 0, 0, 0, 26, -26, -0.5f);
        add("Tiptoe", 900, true,     0, 0, 0, 0,        0, 0, 0, 0, -8, -8, 0.4f);
        add("Lean", 1400, true,      0, 0, 0, 0,       0, 0, 10, 0, 0, 0, 0);
        add("Stretch", 1400, false,  -80, 20, -80, -20, 0, -16, 0, -8, 0, 0, 0.2f);
        add("Yawn", 1400, false,     0, 0, -70, -14,   0, -10, 0, 0, 0, 0, -0.2f);
        add("Sneeze", 700, false,    0, 0, -50, -30,   0, 18, 0, 12, 0, 0, -0.3f);
        add("Snap", 700, true,       -58, 0, 0, 0,      0, 0, 0, 0, 0, 0, 0);
        add("Finger Guns", 900, false, 0, 0, -58, -8,   0, 0, 0, 0, 0, 0, 0);
        add("Rock On", 900, false,   -46, 20, 0, 0,     0, 0, 0, 0, 0, 0, 0);
        add("Vogue", 1500, true,     -70, 30, -70, -30, 16, 0, 0, 0, 0, 0, 0.2f);
        add("Twirl", 1600, true,     -50, 50, -50, -50, 0, 0, 0, 0, 10, -10, 0.3f);
        add("Meditate", 2000, true,  -60, 30, -60, -30, 0, 12, 0, 0, 0, 0, -0.3f);
    }

    private static void add(String label, long durationMs, boolean loop,
                            float armLX, float armLZ, float armRX, float armRZ,
                            float headYaw, float headPitch, float torsoZ, float torsoX,
                            float legLX, float legRX, float bobY) {
        String id = label.toLowerCase(Locale.ROOT).replace(' ', '-');
        EMOTES.add(new Emote(id, label, durationMs, loop,
                (float) Math.toRadians(armLX), (float) Math.toRadians(armLZ),
                (float) Math.toRadians(armRX), (float) Math.toRadians(armRZ),
                (float) Math.toRadians(headYaw), (float) Math.toRadians(headPitch),
                (float) Math.toRadians(torsoZ), (float) Math.toRadians(torsoX),
                (float) Math.toRadians(legLX), (float) Math.toRadians(legRX), bobY));
    }

    public static List<Emote> all() {
        return Collections.unmodifiableList(EMOTES);
    }

    public static Emote byId(String id) {
        if (id == null) return null;
        for (Emote emote : EMOTES) if (emote.id.equals(id)) return emote;
        return null;
    }

    /** Stable, distinct accent colour for an emote, derived from its index. */
    public static int colorFor(Emote emote) {
        int index = emote == null ? 0 : EMOTES.indexOf(emote);
        float hue = (index * 137.508f) % 360f;
        return Color.HSVToColor(new float[]{hue, 0.52f, 0.96f});
    }

    private EmoteCatalog() {}
}
