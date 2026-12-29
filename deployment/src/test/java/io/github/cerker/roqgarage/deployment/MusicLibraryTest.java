package io.github.cerker.roqgarage.deployment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import io.github.cerker.roqgarage.deployment.MusicLibrary.Album;
import io.github.cerker.roqgarage.deployment.MusicLibrary.Artist;
import io.github.cerker.roqgarage.deployment.MusicLibrary.Track;

class MusicLibraryTest {

    @Test
    void tracksAreSortedByDiscThenNumberAndUnnumberedOnesComeLast() {
        final Album album = onlyAlbum(
                file("a/4.mp3").title("Bonus").build(),
                file("a/1.mp3").title("Second disc").disc(2).number(1).build(),
                file("a/2.mp3").title("Two").number(2).build(),
                file("a/3.mp3").title("One").disc(1).number(1).build());

        assertEquals(List.of("One", "Two", "Bonus", "Second disc"), album.tracks().stream().map(Track::title).toList());
        assertTrue(album.multiDisc());
    }

    @Test
    void guestsDontSplitAnAlbum() {
        final MusicLibrary library = MusicLibrary.of(List.of(
                file("a/1.mp3").artist("Foo").build(),
                file("a/2.mp3").artist("Foo feat. Bar").build()));

        assertEquals(List.of("Foo"), names(library));
        assertEquals("Foo feat. Bar", library.artists().getFirst().albums().getFirst().tracks().get(1).artist());
    }

    @Test
    void unrelatedArtistsMakeACompilation() {
        final MusicLibrary library = MusicLibrary.of(List.of(
                file("a/1.mp3").artist("Foo").build(),
                file("a/2.mp3").artist("Food").build()));

        assertEquals(List.of(MusicLibrary.VARIOUS_ARTISTS), names(library));
    }

    @Test
    void sameAlbumTitleOfDifferentArtistsStaysSeparate() {
        final MusicLibrary library = MusicLibrary.of(List.of(
                file("foo/1.mp3").artist("Foo").album("Greatest Hits").build(),
                file("bar/1.mp3").artist("Bar").album("Greatest Hits").build()));

        assertEquals(List.of("Bar", "Foo"), names(library));
    }

    @Test
    void discsInDifferentDirectoriesAreOneAlbum() {
        final Album album = onlyAlbum(
                file("a/cd1/1.mp3").albumArtist("Foo").disc(1).build(),
                file("a/cd2/1.mp3").albumArtist("foo ").disc(2).build());

        assertEquals(2, album.tracks().size());
    }

    @Test
    void untaggedFilesUseTheirNames() {
        final MusicLibrary library = MusicLibrary.of(List.of(
                file("Demo Tape/Rough mix.mp3").artist(null).album(null).title(null).build()));

        final Artist artist = library.artists().getFirst();
        assertEquals(MusicLibrary.UNKNOWN_ARTIST, artist.name());
        assertEquals("Demo Tape", artist.albums().getFirst().title());
        assertEquals("Rough mix", artist.albums().getFirst().tracks().getFirst().title());
    }

    @Test
    void slugsAreUniqueAndNeverEmpty() {
        final Album album = onlyAlbum(
                file("a/1.mp3").title("Intro").number(1).build(),
                file("a/2.mp3").title("Intro!").number(2).build(),
                file("a/3.mp3").title("???").number(3).build(),
                file("a/4.mp3").title("夜").number(4).build());

        final List<String> slugs = album.tracks().stream().map(Track::slug).toList();
        assertEquals(4, slugs.stream().distinct().count(), slugs.toString());
        assertTrue(slugs.stream().allMatch(s -> s.matches("[\\p{L}\\p{N}-]*[\\p{L}\\p{N}][\\p{L}\\p{N}-]*")), slugs.toString());
    }

    @Test
    void accentedLettersStayReadableInSlugs() {
        final Album album = onlyAlbum(
                file("a/1.mp3").title("Neonröhren").number(1).build(),
                file("a/2.mp3").title("Straße à Ørsted").number(2).build());

        assertEquals(List.of("neonrohren", "strasse-a-orsted"), album.tracks().stream().map(Track::slug).toList());
    }

    @Test
    void albumsAreSortedNewestFirst() {
        final MusicLibrary library = MusicLibrary.of(List.of(
                file("a/1.mp3").album("No date").build(),
                file("b/1.mp3").album("Old").date("1999").build(),
                file("c/1.mp3").album("New").date("2024-05-17").build()));

        assertEquals(List.of("New", "Old", "No date"),
                library.artists().getFirst().albums().stream().map(Album::title).toList());
    }

    @Test
    void parsesTheDatesFoundInTheWild() {
        assertEquals(Optional.of(LocalDate.of(2024, 5, 17)), MusicLibrary.parseDate("2024-05-17T10:00:00"));
        assertEquals(Optional.of(LocalDate.of(2024, 5, 1)), MusicLibrary.parseDate("2024-05"));
        assertEquals(Optional.of(LocalDate.of(1999, 1, 1)), MusicLibrary.parseDate("1999"));
        assertEquals(Optional.of(LocalDate.of(1999, 1, 1)), MusicLibrary.parseDate("1999-00-00"));
        assertEquals(Optional.empty(), MusicLibrary.parseDate("0000"));
        assertEquals(Optional.empty(), MusicLibrary.parseDate("soon"));
        assertEquals(Optional.empty(), MusicLibrary.parseDate(null));
    }

    @Test
    void formatsDurations() {
        assertEquals("0:07", RoqGarageProcessor.duration(7));
        assertEquals("1:00:01", RoqGarageProcessor.duration(3601));
    }

    private static Album onlyAlbum(TrackTags... files) {
        final MusicLibrary library = MusicLibrary.of(List.of(files));
        assertEquals(1, library.artists().size());
        assertEquals(1, library.artists().getFirst().albums().size());
        return library.artists().getFirst().albums().getFirst();
    }

    private static List<String> names(MusicLibrary library) {
        return library.artists().stream().map(Artist::name).toList();
    }

    private static Builder file(String path) {
        return new Builder(path);
    }

    private static final class Builder {
        private final String path;
        private String title = "Title";
        private String artist = "Foo";
        private String album = "Album";
        private String albumArtist;
        private String date;
        private int disc;
        private int number;

        Builder(String path) {
            this.path = path;
        }

        Builder title(String title) {
            this.title = title;
            return this;
        }

        Builder artist(String artist) {
            this.artist = artist;
            return this;
        }

        Builder album(String album) {
            this.album = album;
            return this;
        }

        Builder albumArtist(String albumArtist) {
            this.albumArtist = albumArtist;
            return this;
        }

        Builder date(String date) {
            this.date = date;
            return this;
        }

        Builder disc(int disc) {
            this.disc = disc;
            return this;
        }

        Builder number(int number) {
            this.number = number;
            return this;
        }

        TrackTags build() {
            return new TrackTags(Path.of(path), path, title, artist, album, albumArtist, false, date, null, null, disc,
                    number, 60, false);
        }
    }
}
