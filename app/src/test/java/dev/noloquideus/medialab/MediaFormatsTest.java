package dev.noloquideus.medialab;

import static org.junit.Assert.*;
import org.junit.Test;
import java.util.List;

public class MediaFormatsTest {
    @Test public void audioInputsOnlyOfferAudioOutputs() {
        assertEquals(MediaFormats.Kind.AUDIO, MediaFormats.classify("song.flac", "audio/flac"));
        assertEquals(List.of("mp3", "flac", "wav", "m4a", "ogg", "opus", "aac"), MediaFormats.outputs(MediaFormats.Kind.AUDIO));
        assertFalse(MediaFormats.outputs(MediaFormats.Kind.AUDIO).contains("txt"));
        assertFalse(MediaFormats.outputs(MediaFormats.Kind.AUDIO).contains("mp4"));
    }
    @Test public void imageInputsOnlyOfferImageOutputs() {
        assertEquals(MediaFormats.Kind.IMAGE, MediaFormats.classify("photo.tiff", "image/tiff"));
        assertEquals(List.of("png", "jpg", "webp", "bmp", "tiff", "gif"), MediaFormats.outputs(MediaFormats.Kind.IMAGE));
    }
    @Test public void videoInputsOnlyOfferVideoOutputs() {
        assertEquals(MediaFormats.Kind.VIDEO, MediaFormats.classify("clip.mkv", "video/x-matroska"));
        assertEquals(List.of("mp4", "webm", "mkv", "mov", "avi"), MediaFormats.outputs(MediaFormats.Kind.VIDEO));
    }
    @Test public void mimeFallbackHandlesUnknownExtension() {
        assertEquals(MediaFormats.Kind.AUDIO, MediaFormats.classify("download", "audio/mpeg"));
        assertEquals(MediaFormats.Kind.UNKNOWN, MediaFormats.classify("notes.txt", "text/plain"));
        assertTrue(MediaFormats.outputs(MediaFormats.Kind.UNKNOWN).isEmpty());
    }
    @Test public void batchRejectsMixedKinds() {
        assertFalse(MediaFormats.sameKind(List.of(MediaFormats.Kind.IMAGE, MediaFormats.Kind.AUDIO)));
        assertTrue(MediaFormats.sameKind(List.of(MediaFormats.Kind.IMAGE, MediaFormats.Kind.IMAGE)));
    }
}
