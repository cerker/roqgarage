package io.github.cerker.roqgarage.it;

import static io.restassured.RestAssured.get;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import io.quarkiverse.roq.testing.RoqAndRoll;
import io.quarkiverse.roq.testing.RoqLinks;
import io.quarkus.test.junit.QuarkusTest;

/** The music pages in a site with another theme and language. */
@QuarkusTest
@RoqAndRoll
class ThemedSiteTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "/",
            "/artists/ada-morn/",
            "/albums/ada-morn/salt-letters/",
            "/albums/ada-morn/salt-letters/paper-boats/" })
    void pagesUseTheFrameOfTheTheme(String path) {
        final String page = get(path).then().statusCode(200)
                .body(containsString("class=\"sidebar main\""))
                .body(not(containsString("rg-page")))
                .body(not(containsString("rg-root")))
                .extract().asString();
        final String head = page.substring(0, page.indexOf("</head>"));
        assertEquals(2, head.split("roqgarage\\.css", -1).length, "the stylesheet is linked once in the head");
        assertEquals(2, head.split("roqgarage\\.js", -1).length, "the script is linked once in the head");
    }

    @Test
    void textsCanBeTranslated() {
        get("/").then().body(containsString("Alben")).body(containsString("Künstler"));
        get("/albums/ada-morn/salt-letters/").then()
                .body(containsString("von <a"))
                .body(containsString("Erschienen 2025"))
                .body(containsString("2 Titel,"))
                .body(containsString("label-play=\"Abspielen\""))
                // Not translated in this site
                .body(containsString("label-pause=\"Pause\""));
    }

    @Test
    void tracksCanBeDownloaded() {
        final String link = "href=\"/albums/ada-morn/salt-letters/02-paper-boats.mp3\" download=\"02 Ada Morn - Paper Boats.mp3\"";
        get("/albums/ada-morn/salt-letters/").then()
                .body(containsString(link + " aria-label=\"Herunterladen: Paper Boats\""));
        get("/albums/ada-morn/salt-letters/paper-boats/").then()
                .body(containsString(link + ">Herunterladen</a>"));
    }

    @Test
    void thereAreNoBrokenLinks() {
        assertEquals(Map.of(), RoqLinks.checkAll(checker -> checker.checkRemoteLinks(false)));
    }
}
