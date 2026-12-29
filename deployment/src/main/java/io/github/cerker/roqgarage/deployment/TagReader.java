package io.github.cerker.roqgarage.deployment;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jaudiotagger.audio.AudioFile;
import org.jaudiotagger.audio.AudioFileIO;
import org.jaudiotagger.tag.FieldKey;
import org.jaudiotagger.tag.Tag;
import org.jaudiotagger.tag.images.Artwork;
import org.jboss.logging.Logger;

/**
 * Reads the tags of MP3 files. This is the only class which knows about the tagging library.
 */
final class TagReader {

    private static final Logger LOG = Logger.getLogger(TagReader.class);

    // The library logs each frame it reads. The reference is kept because JUL only holds loggers weakly.
    private static final java.util.logging.Logger LIBRARY_LOG = java.util.logging.Logger.getLogger("org.jaudiotagger");

    private static final Pattern LEADING_NUMBER = Pattern.compile("^\\s*(\\d{1,6})");

    // Reading tags is the slow part, so dev mode reloads only read the files that changed.
    private static final Map<Path, Cached> CACHE = new ConcurrentHashMap<>();

    static {
        LIBRARY_LOG.setLevel(Level.OFF);
    }

    private record Cached(FileTime modified, long size, TrackTags tags) {
    }

    record Cover(String extension, byte[] content) {
    }

    private TagReader() {
    }

    /**
     * @return the tags, or empty if the file is not a readable MP3 file
     */
    static Optional<TrackTags> read(Path file, String relativePath) {
        try {
            final FileTime modified = Files.getLastModifiedTime(file);
            final long size = Files.size(file);
            final Cached cached = CACHE.get(file);
            if (cached != null && cached.modified().equals(modified) && cached.size() == size
                    && cached.tags().relativePath().equals(relativePath)) {
                return Optional.of(cached.tags());
            }
            final TrackTags tags = doRead(file, relativePath);
            CACHE.put(file, new Cached(modified, size, tags));
            return Optional.of(tags);
        } catch (Exception e) {
            LOG.warnf("Ignoring '%s' because it can't be read as an MP3 file: %s", relativePath, e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Artwork is read on demand rather than kept with the tags, because it is often embedded in every single track.
     */
    static Optional<Cover> readCover(TrackTags track) {
        try {
            final Tag tag = AudioFileIO.read(track.file().toFile()).getTag();
            final Artwork artwork = tag == null ? null : tag.getFirstArtwork();
            if (artwork == null || artwork.getBinaryData() == null) {
                return Optional.empty();
            }
            return imageExtension(artwork.getBinaryData()).map(ext -> new Cover(ext, artwork.getBinaryData()));
        } catch (Exception e) {
            LOG.warnf("Can't read the cover of '%s': %s", track.relativePath(), e.getMessage());
            return Optional.empty();
        }
    }

    private static TrackTags doRead(Path file, String relativePath) throws Exception {
        final AudioFile audio = AudioFileIO.read(file.toFile());
        final Tag tag = audio.getTag();
        final int seconds = audio.getAudioHeader().getTrackLength();
        if (tag == null) {
            return new TrackTags(file, relativePath, null, null, null, null, false, null, null, null, 0, 0, seconds, false);
        }
        return new TrackTags(file, relativePath,
                text(tag, FieldKey.TITLE),
                text(tag, FieldKey.ARTIST),
                text(tag, FieldKey.ALBUM),
                text(tag, FieldKey.ALBUM_ARTIST),
                isTrue(text(tag, FieldKey.IS_COMPILATION)),
                text(tag, FieldKey.YEAR),
                text(tag, FieldKey.GENRE),
                text(tag, FieldKey.LYRICS),
                number(text(tag, FieldKey.DISC_NO)),
                number(text(tag, FieldKey.TRACK)),
                seconds,
                tag.getFirstArtwork() != null);
    }

    private static String text(Tag tag, FieldKey key) {
        try {
            final String value = tag.getFirst(key);
            if (value == null) {
                return null;
            }
            // Some taggers pad values with NUL characters
            final String cleaned = value.replace("\0", "").strip();
            return cleaned.isEmpty() ? null : cleaned;
        } catch (UnsupportedOperationException e) {
            // ID3v1 has only a few fields
            return null;
        }
    }

    private static boolean isTrue(String value) {
        return "1".equals(value) || "true".equalsIgnoreCase(value);
    }

    /** Reads "3" as well as "3/12". */
    static int number(String value) {
        if (value == null) {
            return 0;
        }
        final Matcher matcher = LEADING_NUMBER.matcher(value);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : 0;
    }

    /** The MIME type of the tag is often wrong, so look at the content. */
    static Optional<String> imageExtension(byte[] bytes) {
        if (startsWith(bytes, 0, 0xFF, 0xD8, 0xFF)) {
            return Optional.of("jpg");
        }
        if (startsWith(bytes, 0, 0x89, 'P', 'N', 'G')) {
            return Optional.of("png");
        }
        if (startsWith(bytes, 0, 'G', 'I', 'F', '8')) {
            return Optional.of("gif");
        }
        if (startsWith(bytes, 0, 'R', 'I', 'F', 'F') && startsWith(bytes, 8, 'W', 'E', 'B', 'P')) {
            return Optional.of("webp");
        }
        return Optional.empty();
    }

    private static boolean startsWith(byte[] bytes, int offset, int... prefix) {
        if (bytes.length < offset + prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if ((bytes[offset + i] & 0xFF) != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}
