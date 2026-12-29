package io.github.cerker.roqgarage.deployment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import io.github.cerker.roqgarage.deployment.MusicLibrary.Album;
import io.github.cerker.roqgarage.deployment.MusicLibrary.Track;

class RoqGarageProcessorTest {

    @Test
    void downloadNameStartsWithTheTrackNumber() {
        assertEquals("03 Foo - Größe.mp3", downloadName(track("Foo", "Größe", 1, 3)));
        assertEquals("112 Foo - Bar.mp3", downloadName(track("Foo", "Bar", 1, 112)));
    }

    @Test
    void downloadNameUsesThePositionWhenThereIsNoTrackNumber() {
        assertEquals("01 Foo - Bar.mp3", downloadName(track("Foo", "Bar", 1, 0)));
    }

    @Test
    void downloadNameHasTheDiscWhenThereAreSeveral() {
        final Track second = track("Foo", "Bar", 2, 1);
        assertEquals("2-01 Foo - Bar.mp3", downloadName(second, track("Foo", "Other", 1, 1)));
    }

    @Test
    void downloadNameHasOnlyCharactersAllowedInFileNames() {
        assertEquals("01 AC-DC - Who's - Why.mp3",
                downloadName(track("AC/DC", "Who's \\ \"Why\"?\n", 1, 1)));
    }

    private static String downloadName(Track track, Track... others) {
        final List<Track> tracks = new ArrayList<>(List.of(others));
        tracks.add(track);
        return RoqGarageProcessor.downloadName(new Album("Album", "album", "Foo", Optional.empty(), null, tracks), track, 1);
    }

    private static Track track(String artist, String title, int disc, int number) {
        return new Track(title, "slug", artist, disc, number, null);
    }
}
