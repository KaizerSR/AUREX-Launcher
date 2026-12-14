package net.kdt.pojavlaunch.capture;

import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.media.MediaFormat;
import android.util.DisplayMetrics;
import android.util.Range;

/**
 * Resolves the encoder, size, frame rate and bit rate for one recording.
 *
 * <p>Video is the only thing planned here: audio (when enabled) is captured
 * separately as AAC by {@link ScreenRecorder}.
 */
public final class RecordingPlan {
    public static final String PREFS_NAME = "zero_recorder_prefs";
    public static final String PREF_TARGET_LONG_EDGE = "target_long_edge";
    public static final String PREF_TARGET_FPS = "target_fps";
    public static final int DEFAULT_LONG_EDGE = 1280;
    public static final int DEFAULT_FPS = 30;

    private static final String MIME_AVC = "video/avc";
    private static final String MIME_HEVC = "video/hevc";

    /** Fallback resolution rungs used only when a higher requested size fails. */
    private static final int[] FALLBACK_LONG_EDGES = {1280, 854, 640};

    public final String mimeType;
    public final String encoderName;
    public final int width;
    public final int height;
    public final int frameRate;
    public final int bitRate;
    public final int densityDpi;
    public final boolean droppedTo30Fps;

    private RecordingPlan(String mimeType, String encoderName, int width, int height,
                          int frameRate, int bitRate, int densityDpi, boolean droppedTo30Fps) {
        this.mimeType = mimeType;
        this.encoderName = encoderName;
        this.width = width;
        this.height = height;
        this.frameRate = frameRate;
        this.bitRate = bitRate;
        this.densityDpi = densityDpi;
        this.droppedTo30Fps = droppedTo30Fps;
    }

    public static RecordingPlan create(DisplayMetrics metrics) {
        return create(metrics, DEFAULT_LONG_EDGE, DEFAULT_FPS);
    }

    /**
     * @param targetLongEdge Desired long edge in pixels (e.g., 854, 1280, 1920), or <= 0 for native.
     * @param targetFps      Desired frame rate (30 or 60). Falls back to 30fps if unsupported.
     */
    public static RecordingPlan create(DisplayMetrics metrics, int targetLongEdge, int targetFps) {
        if (metrics == null || metrics.widthPixels <= 0 || metrics.heightPixels <= 0) return null;

        final int screenWidth = metrics.widthPixels;
        final int screenHeight = metrics.heightPixels;
        final int dpi = metrics.densityDpi > 0 ? metrics.densityDpi : 320;
        final int nativeLongEdge = Math.max(screenWidth, screenHeight);
        final int requestedEdge = targetLongEdge > 0
                ? Math.min(targetLongEdge, nativeLongEdge)
                : nativeLongEdge;
        final int wantedFps = targetFps >= 60 ? 60 : DEFAULT_FPS;

        if (wantedFps > DEFAULT_FPS) {
            RecordingPlan highFps = findPlan(screenWidth, screenHeight, dpi, requestedEdge, wantedFps, false, false);
            if (highFps != null) return highFps;
            return findPlan(screenWidth, screenHeight, dpi, requestedEdge, DEFAULT_FPS, true, true);
        }
        return findPlan(screenWidth, screenHeight, dpi, requestedEdge, DEFAULT_FPS, true, false);
    }

    private static RecordingPlan findPlan(int screenWidth, int screenHeight, int dpi,
                                        int requestedEdge, int targetFps,
                                        boolean allowFallbackSizes, boolean droppedTo30Fps) {
        for (String mime : new String[]{MIME_AVC, MIME_HEVC}) {
            Encoder encoder = findEncoder(mime);
            if (encoder == null) continue;

            MediaCodecInfo.VideoCapabilities video = encoder.capabilities.getVideoCapabilities();
            if (video == null) continue;

            int[] size = pickSize(video, screenWidth, screenHeight, requestedEdge, targetFps, allowFallbackSizes);
            if (size == null) continue;

            Range<Integer> bitrates = video.getBitrateRange();
            long wanted = (long) (size[0] * (double) size[1] * targetFps * 0.08d);
            int bitrate = (int) Math.max(1_000_000L,
                    Math.min(wanted, bitrates.getUpper()));
            bitrate = Math.max(bitrate, bitrates.getLower());

            return new RecordingPlan(mime, encoder.name, size[0], size[1], targetFps, bitrate, dpi, droppedTo30Fps);
        }
        return null;
    }

    public MediaFormat toMediaFormat() {
        MediaFormat format = MediaFormat.createVideoFormat(mimeType, width, height);
        format.setInteger(MediaFormat.KEY_COLOR_FORMAT,
                MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
        format.setInteger(MediaFormat.KEY_BIT_RATE, bitRate);
        format.setInteger(MediaFormat.KEY_FRAME_RATE, frameRate);
        format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2);
        return format;
    }

    private static int[] pickSize(MediaCodecInfo.VideoCapabilities video,
                                  int screenWidth, int screenHeight,
                                  int requestedEdge, int targetFps,
                                  boolean allowFallbackSizes) {
        final int longest = Math.max(screenWidth, screenHeight);
        int[] candidates = allowFallbackSizes
                ? buildCandidateEdges(requestedEdge)
                : new int[]{requestedEdge};
        for (int edge : candidates) {
            double scale = Math.min(1d, edge / (double) longest);
            int width = align((int) (screenWidth * scale), video.getWidthAlignment());
            int height = align((int) (screenHeight * scale), video.getHeightAlignment());
            try {
                if (video.areSizeAndRateSupported(width, height, targetFps)) {
                    return new int[]{width, height};
                }
            } catch (Throwable ignored) {
                // Encoder rejects this pair; try a smaller rung.
            }
        }
        if (!allowFallbackSizes) {
            return null;
        }
        try {
            Range<Integer> widths = video.getSupportedWidths();
            Range<Integer> heights = video.getSupportedHeights();
            int width = align(clamp(screenWidth, widths.getLower(), widths.getUpper()),
                    video.getWidthAlignment());
            int height = align(clamp(screenHeight, heights.getLower(), heights.getUpper()),
                    video.getHeightAlignment());
            if (video.areSizeAndRateSupported(width, height, targetFps)) {
                return new int[]{width, height};
            }
        } catch (Throwable ignored) {
            return null;
        }
        return null;
    }

    private static int[] buildCandidateEdges(int requestedEdge) {
        int[] result = new int[1 + FALLBACK_LONG_EDGES.length];
        int count = 0;
        result[count++] = requestedEdge;
        for (int rung : FALLBACK_LONG_EDGES) {
            if (rung < requestedEdge) {
                result[count++] = rung;
            }
        }
        int[] trimmed = new int[count];
        System.arraycopy(result, 0, trimmed, 0, count);
        return trimmed;
    }

    private static Encoder findEncoder(String mime) {
        MediaCodecList list = new MediaCodecList(MediaCodecList.REGULAR_CODECS);
        for (MediaCodecInfo info : list.getCodecInfos()) {
            if (info == null || !info.isEncoder()) continue;
            try {
                MediaCodecInfo.CodecCapabilities caps = info.getCapabilitiesForType(mime);
                if (caps == null || !supportsSurfaceInput(caps)) continue;
                return new Encoder(info.getName(), caps);
            } catch (Throwable ignored) {
                // Codec does not implement this MIME type.
            }
        }
        return null;
    }

    private static boolean supportsSurfaceInput(MediaCodecInfo.CodecCapabilities caps) {
        int[] colors = caps.colorFormats;
        if (colors == null) return false;
        for (int color : colors) {
            if (color == MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface) return true;
        }
        return false;
    }

    private static int align(int value, int alignment) {
        if (alignment <= 1) return Math.max(2, value);
        int aligned = (value / alignment) * alignment;
        return Math.max(alignment, aligned);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(value, max));
    }

    private static final class Encoder {
        final String name;
        final MediaCodecInfo.CodecCapabilities capabilities;

        Encoder(String name, MediaCodecInfo.CodecCapabilities capabilities) {
            this.name = name;
            this.capabilities = capabilities;
        }
    }
}
