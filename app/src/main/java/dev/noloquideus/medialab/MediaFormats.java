package dev.noloquideus.medialab;

import java.util.List;
import java.util.Locale;

public final class MediaFormats {
    public enum Kind { AUDIO, VIDEO, IMAGE, UNKNOWN }
    private static final List<String> AUDIO_INPUTS = List.of("mp3", "flac", "wav", "m4a", "aac", "ogg", "opus", "wma", "aiff", "aif", "alac", "amr");
    private static final List<String> VIDEO_INPUTS = List.of("mp4", "webm", "mkv", "mov", "avi", "m4v", "3gp", "flv", "wmv", "ts", "mpeg", "mpg");
    private static final List<String> IMAGE_INPUTS = List.of("png", "jpg", "jpeg", "webp", "bmp", "tif", "tiff", "gif");
    private static final List<String> AUDIO_OUTPUTS = List.of("mp3", "flac", "wav", "m4a", "ogg", "opus", "aac");
    private static final List<String> VIDEO_OUTPUTS = List.of("mp4", "webm", "mkv", "mov", "avi");
    private static final List<String> IMAGE_OUTPUTS = List.of("png", "jpg", "webp", "bmp", "tiff", "gif");
    private MediaFormats() {}

    public static Kind classify(String name, String mime) {
        String ext = MediaCommands.extension(name == null ? "" : name);
        if (AUDIO_INPUTS.contains(ext)) return Kind.AUDIO;
        if (VIDEO_INPUTS.contains(ext)) return Kind.VIDEO;
        if (IMAGE_INPUTS.contains(ext)) return Kind.IMAGE;
        if (!ext.isEmpty() || mime == null) return Kind.UNKNOWN;
        String type = mime.toLowerCase(Locale.ROOT);
        if (type.startsWith("audio/")) return Kind.AUDIO;
        if (type.startsWith("video/")) return Kind.VIDEO;
        if (type.startsWith("image/")) return Kind.IMAGE;
        return Kind.UNKNOWN;
    }
    public static List<String> outputs(Kind kind) {
        switch (kind) {
            case AUDIO: return AUDIO_OUTPUTS;
            case VIDEO: return VIDEO_OUTPUTS;
            case IMAGE: return IMAGE_OUTPUTS;
            default: return List.of();
        }
    }
    public static boolean sameKind(List<Kind> kinds) {
        if (kinds.isEmpty() || kinds.get(0) == Kind.UNKNOWN) return false;
        for (Kind kind : kinds) if (kind != kinds.get(0)) return false;
        return true;
    }
}
