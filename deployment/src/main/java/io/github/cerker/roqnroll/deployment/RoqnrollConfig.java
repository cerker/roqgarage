package io.github.cerker.roqnroll.deployment;

import io.quarkus.runtime.annotations.ConfigPhase;
import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

@ConfigMapping(prefix = "quarkus.roqnroll")
@ConfigRoot(phase = ConfigPhase.BUILD_TIME)
public interface RoqnrollConfig {

    /**
     * The directory (in the Roq site directory) which contains the MP3 files. Sub-directories are scanned too.
     */
    @WithDefault("music")
    String dir();

    /**
     * Generate a page for each track, in addition to the artist and album pages.
     */
    @WithDefault("true")
    boolean trackPages();

    /**
     * Layouts of the generated pages.
     */
    Layouts layouts();

    interface Layouts {
        /**
         * The layout of the artist pages.
         */
        @WithDefault("roqnroll/artist")
        String artist();

        /**
         * The layout of the album pages.
         */
        @WithDefault("roqnroll/album")
        String album();

        /**
         * The layout of the track pages.
         */
        @WithDefault("roqnroll/track")
        String track();
    }
}
