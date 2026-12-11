package dev.noloquideus.medialab;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class MediaCommands {
    private MediaCommands() {}

    static List<String> build(String operation, List<String> inputs, String output, String format, int start, int end, int width) {
        if (inputs.isEmpty()) throw new IllegalArgumentException("Choose a file");
        if (operation.equals("Merge") && inputs.size() < 2) throw new IllegalArgumentException("Choose at least two files");
        if (operation.equals("Trim") && end <= start) throw new IllegalArgumentException("End must be after start");
        if (operation.equals("Resize") && width < 16) throw new IllegalArgumentException("Width must be at least 16");
        if (operation.equals("Convert") || operation.equals("Batch")) {
            MediaFormats.Kind source = MediaFormats.classify(inputs.get(0), null);
            MediaFormats.Kind target = MediaFormats.classify(output, null);
            if (source != MediaFormats.Kind.UNKNOWN && target != source)
                throw new IllegalArgumentException("Output format must match input media type");
        }
        ArrayList<String> a = new ArrayList<>();
        a.add("-y");
        if (operation.equals("Trim")) { a.add("-ss"); a.add(String.valueOf(start)); }
        for (String input : inputs) { a.add("-i"); a.add(input); }
        if (operation.equals("Trim")) { a.add("-t"); a.add(String.valueOf(end - start)); }
        String ext = extension(output);
        switch (operation) {
            case "Compress":
                if (isImage(ext)) { a.add("-q:v"); a.add("8"); }
                else if (isAudio(ext)) { a.add("-b:a"); a.add("128k"); }
                else { a.add("-c:v"); a.add("libx264"); a.add("-crf"); a.add("30"); a.add("-preset"); a.add("ultrafast"); a.add("-c:a"); a.add("aac"); }
                break;
            case "Merge":
                StringBuilder filter = new StringBuilder();
                boolean audio = isAudio(ext);
                for (int i = 0; i < inputs.size(); i++) filter.append('[').append(i).append(audio ? ":a]" : ":v:0][" + i + ":a:0]");
                filter.append("concat=n=").append(inputs.size()).append(audio ? ":v=0:a=1[a]" : ":v=1:a=1[v][a]");
                a.add("-filter_complex"); a.add(filter.toString());
                if (!audio) { a.add("-map"); a.add("[v]"); }
                a.add("-map"); a.add("[a]");
                codecs(a, ext);
                break;
            case "Extract":
                a.add("-vn"); codecs(a, ext); break;
            case "Resize":
                a.add("-vf"); a.add("scale=" + width + ":-2"); break;
            case "Remove EXIF":
                a.add("-map_metadata"); a.add("-1");
                if (!isImage(ext)) { a.add("-c"); a.add("copy"); }
                break;
            case "Convert": case "Batch": case "Trim":
                codecs(a, ext);
                if (isImage(ext)) { a.add("-frames:v"); a.add("1"); }
                break;
            default: throw new IllegalArgumentException("Unsupported operation: " + operation);
        }
        a.add(output);
        return a;
    }

    static String extension(String path) {
        int dot = path.lastIndexOf('.');
        return dot < 0 ? "" : path.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
    static boolean isImage(String ext) { return MediaFormats.classify("file." + ext, null) == MediaFormats.Kind.IMAGE; }
    static boolean isAudio(String ext) { return MediaFormats.classify("file." + ext, null) == MediaFormats.Kind.AUDIO; }
    private static void codecs(List<String> a, String ext) {
        switch (ext) {
            case "mp4": case "mkv": case "mov": a.add("-c:v"); a.add("libx264"); a.add("-preset"); a.add("ultrafast"); a.add("-c:a"); a.add("aac"); break;
            case "webm": a.add("-c:v"); a.add("libvpx-vp9"); a.add("-c:a"); a.add("libopus"); break;
            case "avi": a.add("-c:v"); a.add("mpeg4"); a.add("-c:a"); a.add("libmp3lame"); break;
            case "mp3": a.add("-c:a"); a.add("libmp3lame"); break;
            case "m4a": a.add("-c:a"); a.add("aac"); break;
            case "ogg": a.add("-c:a"); a.add("libvorbis"); break;
            case "opus": a.add("-c:a"); a.add("libopus"); break;
            case "aac": a.add("-c:a"); a.add("aac"); break;
            default: break;
        }
    }
}
