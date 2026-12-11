package dev.noloquideus.medialab;

import static org.junit.Assert.*;
import org.junit.Test;
import java.util.List;

public class MediaCommandsTest {
    @Test public void trimRejectsReversedRange() {
        try { MediaCommands.build("Trim", List.of("in.mp4"), "out.mp4", "", 12, 4, 0); fail("Expected error"); }
        catch (IllegalArgumentException expected) { assertTrue(expected.getMessage().contains("End")); }
    }
    @Test public void removeExifStripsMetadata() {
        List<String> args = MediaCommands.build("Remove EXIF", List.of("in.jpg"), "out.jpg", "", 0, 0, 0);
        assertTrue(args.contains("-map_metadata"));
        assertTrue(args.contains("-1"));
    }
    @Test public void convertSelectsWebmCodecs() {
        List<String> args = MediaCommands.build("Convert", List.of("in.mp4"), "out.webm", "webm", 0, 0, 0);
        assertTrue(args.contains("libvpx-vp9"));
        assertTrue(args.contains("libopus"));
    }
    @Test public void mergeRequiresTwoInputs() {
        try { MediaCommands.build("Merge", List.of("in.mp3"), "out.mp3", "", 0, 0, 0); fail("Expected error"); }
        catch (IllegalArgumentException expected) { assertTrue(expected.getMessage().contains("two")); }
    }
    @Test public void resizePreservesAspectRatio() {
        List<String> args = MediaCommands.build("Resize", List.of("in.png"), "out.png", "", 0, 0, 900);
        assertTrue(args.contains("scale=900:-2"));
    }
    @Test public void conversionRejectsCrossMediaOutput() {
        try { MediaCommands.build("Convert", List.of("song.flac"), "out.mp4", "mp4", 0, 0, 0); fail("Expected error"); }
        catch (IllegalArgumentException expected) { assertTrue(expected.getMessage().contains("media type")); }
    }
    @Test public void opusAndAviUseCompatibleCodecs() {
        assertTrue(MediaCommands.build("Convert", List.of("in.wav"), "out.opus", "opus", 0, 0, 0).contains("libopus"));
        assertTrue(MediaCommands.build("Convert", List.of("in.mp4"), "out.avi", "avi", 0, 0, 0).contains("mpeg4"));
    }
}
