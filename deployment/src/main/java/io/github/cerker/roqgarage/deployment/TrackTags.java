package io.github.cerker.roqgarage.deployment;

import java.nio.file.Path;

/**
 * What the tags of one MP3 file say, before any interpretation. Missing values are {@code null} (or 0 for numbers).
 *
 * @param file the MP3 file
 * @param relativePath the path of the file in the music directory, with {@code /} as separator
 */
public record TrackTags(
        Path file,
        String relativePath,
        String title,
        String artist,
        String album,
        String albumArtist,
        boolean compilation,
        String date,
        String genre,
        String lyrics,
        int disc,
        int number,
        int seconds,
        boolean hasArtwork) {

    /** The parent directory in the music directory, or an empty string. */
    public String directory() {
        final int slash = relativePath.lastIndexOf('/');
        return slash < 0 ? "" : relativePath.substring(0, slash);
    }

    public String fileName() {
        return relativePath.substring(relativePath.lastIndexOf('/') + 1);
    }
}
