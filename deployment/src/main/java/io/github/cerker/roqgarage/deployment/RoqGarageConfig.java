package io.github.cerker.roqgarage.deployment;

import io.quarkus.runtime.annotations.ConfigPhase;
import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

@ConfigMapping(prefix = "quarkus.roqgarage")
@ConfigRoot(phase = ConfigPhase.BUILD_TIME)
public interface RoqGarageConfig {

    /**
     * The directory (in the Roq site directory) which contains the MP3 files. Subdirectories are scanned too.
     */
    @WithDefault("music")
    String dir();

    /**
     * Generate a page for each track, in addition to the artist and album pages.
     */
    @WithDefault("true")
    boolean trackPages();

    /**
     * Show links to download the tracks. The MP3 files are published in any case, with all their tags.
     */
    @WithDefault("false")
    boolean downloads();

    /**
     * Layouts of the generated pages.
     */
    Layouts layouts();

    interface Layouts {
        /**
         * The layout of the artist pages.
         */
        @WithDefault("roqgarage/artist")
        String artist();

        /**
         * The layout of the album pages.
         */
        @WithDefault("roqgarage/album")
        String album();

        /**
         * The layout of the track pages.
         */
        @WithDefault("roqgarage/track")
        String track();
    }
}
