package io.github.cerker.roqgarage.deployment;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;

import org.jaudiotagger.audio.AudioFile;
import org.jaudiotagger.audio.AudioFileIO;
import org.jaudiotagger.tag.FieldKey;
import org.jaudiotagger.tag.Tag;
import org.jaudiotagger.tag.id3.ID3v23Tag;
import org.jaudiotagger.tag.id3.ID3v24Tag;
import org.jaudiotagger.tag.images.Artwork;
import org.jaudiotagger.tag.images.ArtworkFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TagReaderTest {

    private static final byte[] JPEG = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2, 3 };

    @TempDir
    Path dir;
    Path mp3;

    @BeforeEach
    void copyUntaggedFile() throws Exception {
        mp3 = dir.resolve("silence.mp3");
        try (InputStream in = Objects.requireNonNull(getClass().getResourceAsStream("/silence.mp3"))) {
            Files.copy(in, mp3, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    @Test
    void readsId3v24() throws Exception {
        writeCommonTags(new ID3v24Tag());
        assertCommonTags(TagReader.read(mp3, "silence.mp3").orElseThrow());
    }

    @Test
    void readsId3v23() throws Exception {
        writeCommonTags(new ID3v23Tag());
        assertCommonTags(TagReader.read(mp3, "silence.mp3").orElseThrow());
    }

    @Test
    void readsTheCoverWhateverItsMimeTypeSays() throws Exception {
        final Tag tag = new ID3v24Tag();
        final Artwork artwork = ArtworkFactory.getNew();
        artwork.setBinaryData(JPEG);
        artwork.setMimeType("image/png");
        tag.setField(artwork);
        write(tag);

        final TrackTags tags = TagReader.read(mp3, "silence.mp3").orElseThrow();
        assertTrue(tags.hasArtwork());
        final TagReader.Cover cover = TagReader.readCover(tags).orElseThrow();
        assertEquals("jpg", cover.extension());
        assertArrayEquals(JPEG, cover.content());
    }

    @Test
    void acceptsFilesWithoutTags() {
        final TrackTags tags = TagReader.read(mp3, "silence.mp3").orElseThrow();
        assertNull(tags.title());
        assertEquals(2, tags.seconds());
    }

    @Test
    void ignoresFilesWhichAreNotAudio() throws Exception {
        Files.writeString(mp3, "not audio");
        assertTrue(TagReader.read(mp3, "silence.mp3").isEmpty());
    }

    @Test
    void readsChangedFilesAgain() throws Exception {
        assertNull(TagReader.read(mp3, "silence.mp3").orElseThrow().title());
        writeCommonTags(new ID3v24Tag());
        assertEquals("Größe & <Maß>", TagReader.read(mp3, "silence.mp3").orElseThrow().title());
    }

    private void writeCommonTags(Tag tag) throws Exception {
        tag.setField(FieldKey.TITLE, "Größe & <Maß>");
        tag.setField(FieldKey.ARTIST, "夜");
        tag.setField(FieldKey.ALBUM_ARTIST, "Foo");
        tag.setField(FieldKey.ALBUM, "Album");
        tag.setField(FieldKey.YEAR, "2024");
        tag.setField(FieldKey.GENRE, "Jazz");
        tag.setField(FieldKey.LYRICS, "one\ntwo");
        tag.setField(FieldKey.TRACK, "3");
        tag.setField(FieldKey.TRACK_TOTAL, "12");
        tag.setField(FieldKey.DISC_NO, "2");
        tag.setField(FieldKey.IS_COMPILATION, "1");
        write(tag);
    }

    private void write(Tag tag) throws Exception {
        final AudioFile file = AudioFileIO.read(mp3.toFile());
        file.setTag(tag);
        file.commit();
    }

    private static void assertCommonTags(TrackTags tags) {
        assertEquals("Größe & <Maß>", tags.title());
        assertEquals("夜", tags.artist());
        assertEquals("Foo", tags.albumArtist());
        assertEquals("Album", tags.album());
        assertEquals("2024", tags.date());
        assertEquals("Jazz", tags.genre());
        assertEquals("one\ntwo", tags.lyrics());
        assertEquals(3, tags.number());
        assertEquals(2, tags.disc());
        assertTrue(tags.compilation());
    }
}
