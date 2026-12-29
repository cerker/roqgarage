package io.github.cerker.roqgarage.example;

import static io.restassured.RestAssured.get;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.quarkiverse.roq.testing.RoqAndRoll;
import io.quarkiverse.roq.testing.RoqLinks;
import io.quarkus.test.junit.QuarkusTest;

/** Runs against the exported static files, not against the Quarkus application. */
@QuarkusTest
@RoqAndRoll
class ExampleSiteTest {

    @Test
    void homeListsAlbumsAndArtists() {
        get("/").then().statusCode(200)
                .body(containsString("Erste Schicht"))
                .body(containsString("Hinterhof Sampler"))
                .body(containsString("href=\"/artists/various-artists/\""));
    }

    @Test
    void standaloneFrameHasItsOwnLook() {
        get("/").then().statusCode(200)
                .body(containsString("class=\"rg-root\""))
                .body(containsString("href=\"/roqgarage/roqgarage.css\""));
    }

    @Test
    void albumHasPlayableTracks() throws Exception {
        get("/albums/lumen-kontor/erste-schicht/").then().statusCode(200)
                .body(containsString("<roqgarage-player"))
                .body(containsString("src=\"/albums/lumen-kontor/erste-schicht/01-stechuhr.mp3\""))
                .body(containsString("Released 2024"));

        assertArrayEquals(Files.readAllBytes(Path.of("music/Lumen Kontor/Erste Schicht/01.mp3")),
                get("/albums/lumen-kontor/erste-schicht/01-stechuhr.mp3").then().statusCode(200)
                        .extract().asByteArray());
    }

    @Test
    void coverComesFromTheTagsOrTheDirectory() throws Exception {
        get("/albums/lumen-kontor/erste-schicht/cover.jpg").then().statusCode(200);
        assertArrayEquals(Files.readAllBytes(Path.of("music/Ada Morn/Salt Letters/cover.jpg")),
                get("/albums/ada-morn/salt-letters/cover.jpg").then().statusCode(200).extract().asByteArray());
    }

    @Test
    void compilationShowsDiscsAndTrackArtists() {
        get("/albums/various-artists/hinterhof-sampler/").then().statusCode(200)
                .body(containsString("Disc 2"))
                .body(containsString("Fahrradkeller"));
        get("/albums/ada-morn/salt-letters/").then().body(not(containsString("Disc 1")));
    }

    @Test
    void downloadLinksAreOffByDefault() {
        get("/albums/lumen-kontor/erste-schicht/").then().body(not(containsString(" download=")));
        get("/albums/lumen-kontor/erste-schicht/stechuhr/").then().body(not(containsString(" download=")));
    }

    @Test
    void trackPageHasLyrics() {
        get("/albums/lumen-kontor/spatdienst/flurlicht-feat-ada-morn/").then().statusCode(200)
                .body(containsString("Das Licht im Flur"));
    }

    @Test
    void thereAreNoBrokenLinks() {
        assertEquals(Map.of(), RoqLinks.checkAll(checker -> checker.checkRemoteLinks(false)));
    }
}
