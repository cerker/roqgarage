package io.github.cerker.roqgarage.deployment;

import static io.quarkiverse.roq.frontmatter.deployment.util.RoqFrontMatterLayoutUtils.getIncludeFilter;
import static io.quarkiverse.tools.stringpaths.StringPaths.toUnixPath;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.jboss.logging.Logger;

import io.github.cerker.roqgarage.deployment.MusicLibrary.Album;
import io.github.cerker.roqgarage.deployment.MusicLibrary.Artist;
import io.github.cerker.roqgarage.deployment.MusicLibrary.Track;
import io.quarkiverse.roq.deployment.items.RoqProjectBuildItem;
import io.quarkiverse.roq.frontmatter.deployment.items.assemble.RoqFrontMatterAttachment;
import io.quarkiverse.roq.frontmatter.deployment.items.assemble.RoqFrontMatterRawPageBuildItem;
import io.quarkiverse.roq.frontmatter.deployment.items.scan.RoqFrontMatterAvailableLayoutsBuildItem;
import io.quarkiverse.roq.frontmatter.deployment.util.RoqFrontMatterAssembleUtils.LayoutRef;
import io.quarkiverse.roq.frontmatter.runtime.config.ConfiguredCollection;
import io.quarkiverse.roq.frontmatter.runtime.config.RoqSiteConfig;
import io.quarkiverse.roq.frontmatter.runtime.model.SourceFile;
import io.quarkiverse.roq.frontmatter.runtime.model.TemplateSource;
import io.quarkus.deployment.annotations.BuildProducer;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.builditem.FeatureBuildItem;
import io.quarkus.deployment.builditem.HotDeploymentWatchedFileBuildItem;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;

/**
 * Turns the music directory into Roq pages. Pages, files and links go through the regular Roq pipeline, so the result
 * is plain HTML with audio files next to it.
 */
class RoqGarageProcessor {

    private static final Logger LOG = Logger.getLogger(RoqGarageProcessor.class);

    private static final String FEATURE = "roqgarage";
    private static final String ARTISTS = "artists";
    private static final String ALBUMS = "albums";
    private static final String TRACKS = "tracks";

    /** Images which are used as cover when they are next to the audio files, by priority. */
    private static final List<String> COVER_NAMES = List.of("cover", "folder", "front");
    private static final List<String> COVER_EXTENSIONS = List.of("jpg", "jpeg", "png", "webp");

    @BuildStep
    FeatureBuildItem feature() {
        return new FeatureBuildItem(FEATURE);
    }

    @BuildStep
    void generatePages(RoqGarageConfig config,
            RoqSiteConfig siteConfig,
            RoqProjectBuildItem roqProject,
            RoqFrontMatterAvailableLayoutsBuildItem layouts,
            BuildProducer<HotDeploymentWatchedFileBuildItem> watchedFiles,
            BuildProducer<RoqFrontMatterRawPageBuildItem> pages) {
        final Path musicDir = roqProject.fromLocalRoqDir(config.dir());
        if (musicDir == null || !Files.isDirectory(musicDir)) {
            LOG.warnf("RoqGarage has nothing to publish: there is no '%s' directory in the site directory", config.dir());
            return;
        }
        RoqProjectBuildItem.watchDirRecursively(musicDir, watchedFiles);

        final MusicLibrary library = MusicLibrary.of(scan(musicDir));
        final PageProducer producer = new PageProducer(config, siteConfig, roqProject, layouts, pages,
                sharedDirectories(library));
        for (Artist artist : library.artists()) {
            producer.artist(artist);
        }
        LOG.infof("RoqGarage found %d artists, %d albums and %d tracks in '%s'", library.artists().size(),
                library.artists().stream().mapToInt(a -> a.albums().size()).sum(),
                library.artists().stream().flatMap(a -> a.albums().stream()).mapToInt(a -> a.tracks().size()).sum(),
                config.dir());
    }

    private static List<TrackTags> scan(Path musicDir) {
        try (Stream<Path> files = Files.walk(musicDir)) {
            return files.filter(Files::isRegularFile)
                    .filter(f -> f.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".mp3"))
                    // macOS writes "._name.mp3" companions on foreign file systems
                    .filter(f -> !f.getFileName().toString().startsWith("."))
                    .map(f -> TagReader.read(f, toUnixPath(musicDir.relativize(f).toString())))
                    .flatMap(Optional::stream)
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Can't scan the music directory " + musicDir, e);
        }
    }

    /** Directories with files of several albums: an image in there can't be the cover of all of them. */
    private static Set<Path> sharedDirectories(MusicLibrary library) {
        final Set<Path> seen = new HashSet<>();
        return library.artists().stream()
                .flatMap(a -> a.albums().stream())
                .flatMap(a -> directories(a).stream())
                .filter(d -> !seen.add(d))
                .collect(Collectors.toSet());
    }

    private static Set<Path> directories(Album album) {
        return album.tracks().stream().map(t -> t.tags().file().getParent())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static final class PageProducer {

        private final RoqGarageConfig config;
        private final RoqSiteConfig siteConfig;
        private final String siteDir;
        private final RoqFrontMatterAvailableLayoutsBuildItem layouts;
        private final BuildProducer<RoqFrontMatterRawPageBuildItem> pages;
        private final Set<Path> sharedDirectories;
        private final DateTimeFormatter dateFormat;

        PageProducer(RoqGarageConfig config, RoqSiteConfig siteConfig, RoqProjectBuildItem roqProject,
                RoqFrontMatterAvailableLayoutsBuildItem layouts, BuildProducer<RoqFrontMatterRawPageBuildItem> pages,
                Set<Path> sharedDirectories) {
            this.config = config;
            this.siteConfig = siteConfig;
            this.siteDir = toUnixPath(roqProject.local().roqDir().normalize().toAbsolutePath().toString());
            this.layouts = layouts;
            this.pages = pages;
            this.sharedDirectories = sharedDirectories;
            this.dateFormat = DateTimeFormatter.ofPattern(siteConfig.dateFormat())
                    .withZone(siteConfig.timeZoneOrDefault());
        }

        void artist(Artist artist) {
            final String path = ARTISTS + "/" + artist.slug();
            final JsonArray albumIds = new JsonArray();
            for (Album album : artist.albums()) {
                albumIds.add(album(artist, path, album));
            }
            page(ARTISTS, path, config.layouts().artist(), new JsonObject()
                    .put("title", artist.name())
                    .put("sortKey", MusicLibrary.key(artist.name()))
                    .put("albums", albumIds),
                    List.of());
        }

        private String album(Artist artist, String artistPath, Album album) {
            final String path = ALBUMS + "/" + artist.slug() + "/" + album.slug();
            final List<RoqFrontMatterAttachment> files = new ArrayList<>();
            final JsonArray tracks = new JsonArray();
            for (int i = 0; i < album.tracks().size(); i++) {
                final Track track = album.tracks().get(i);
                final String file = fileName(album, track, i + 1);
                files.add(new RoqFrontMatterAttachment(file, track.tags().file()));
                final JsonObject data = new JsonObject()
                        .put("title", track.title())
                        .put("artist", track.artist())
                        .put("guest", !MusicLibrary.key(track.artist()).equals(MusicLibrary.key(album.artist())))
                        .put("disc", track.disc())
                        .put("startsDisc", album.multiDisc()
                                && (i == 0 || album.tracks().get(i - 1).disc() != track.disc()))
                        .put("number", track.number() == 0 ? i + 1 : track.number())
                        .put("seconds", track.seconds())
                        .put("duration", duration(track.seconds()))
                        .put("file", file);
                if (config.downloads()) {
                    data.put("download", downloadName(album, track, i + 1));
                }
                if (config.trackPages()) {
                    data.put("page", track(path, album, track, data));
                }
                tracks.add(data);
            }

            final JsonObject data = new JsonObject()
                    .put("title", album.title())
                    .put("description", album.title() + " – " + album.artist())
                    .put("artist", album.artist())
                    .put("artistPage", id(artistPath))
                    .put("sortKey", sortKey(album))
                    .put("seconds", album.seconds())
                    .put("duration", duration(album.seconds()))
                    .put("tracks", tracks);
            putDate(data, album);
            if (album.genre() != null) {
                data.put("genre", album.genre());
            }
            cover(album, sharedDirectories).ifPresent(cover -> {
                files.add(cover);
                data.put("image", cover.name());
            });
            return page(ALBUMS, path, config.layouts().album(), data, files);
        }

        private String track(String albumPath, Album album, Track track, JsonObject albumEntry) {
            final JsonObject data = albumEntry.copy()
                    .put("description", track.title() + " – " + track.artist())
                    .put("album", id(albumPath));
            putDate(data, album);
            if (track.tags().lyrics() != null) {
                data.put("lyrics", track.tags().lyrics().replace("\r\n", "\n").replace('\r', '\n'));
            }
            return page(TRACKS, albumPath + "/" + track.slug(), config.layouts().track(), data, List.of());
        }

        private String page(String collectionId, String path, String layout, JsonObject data,
                List<RoqFrontMatterAttachment> files) {
            final String id = id(path);
            final String layoutId = layouts.resolveLayoutId(siteConfig.theme(), Optional.empty(),
                    new LayoutRef(layout, false));
            data.put("link", "/" + path + "/");
            pages.produce(new RoqFrontMatterRawPageBuildItem(
                    TemplateSource.create(id, null, new SourceFile(siteDir, id), id, id, false, true, true, false),
                    layoutId, data, collection(collectionId, layout),
                    getIncludeFilter(layoutId, true).apply(""),
                    files));
            return id;
        }

        private ConfiguredCollection collection(String id, String layout) {
            // A collection of the site configuration wins, so handwritten documents can be added to it
            return siteConfig.collections().stream().filter(c -> c.id().equals(id)).findFirst()
                    // Release dates may be in the future: an album without its page would leave dead links
                    .orElseGet(() -> new ConfiguredCollection(id, false, false, true, layout,
                            RoqSiteConfig.DEFAULT_COLLECTION_LINK, Optional.empty()));
        }

        private void putDate(JsonObject data, Album album) {
            album.date().ifPresent(date -> {
                data.put("year", date.getYear());
                data.put("date", dateFormat.format(date.atStartOfDay(siteConfig.timeZoneOrDefault())));
            });
        }

        private static String id(String path) {
            return path + "/index.html";
        }
    }

    /** Ascending order of this key is newest first, albums without a date come last. */
    private static String sortKey(Album album) {
        final long day = album.date().map(LocalDate::toEpochDay).orElse(-1_000_000L);
        return "%08d %s".formatted(10_000_000L - day, MusicLibrary.key(album.title()));
    }

    /** Numbered in album order, so a downloaded album is sorted, and always unique in the album. */
    private static String fileName(Album album, Track track, int position) {
        return numberPrefix(album, track, position) + "-" + track.slug() + ".mp3";
    }

    /** The name visitors get when they download a track, without characters which are not allowed in file names. */
    static String downloadName(Album album, Track track, int position) {
        final String name = (track.artist() + " - " + track.title())
                .replaceAll("[/\\\\:|]", "-")
                .replaceAll("[*?\"<>]", "")
                .replaceAll("[\\s\\p{Cntrl}]+", " ")
                .strip();
        return numberPrefix(album, track, position) + " " + name + ".mp3";
    }

    private static String numberPrefix(Album album, Track track, int position) {
        final String number = "%02d".formatted(track.number() == 0 ? position : track.number());
        return album.multiDisc() ? track.disc() + "-" + number : number;
    }

    static String duration(int seconds) {
        return seconds >= 3600
                ? "%d:%02d:%02d".formatted(seconds / 3600, seconds / 60 % 60, seconds % 60)
                : "%d:%02d".formatted(seconds / 60, seconds % 60);
    }

    private static Optional<RoqFrontMatterAttachment> cover(Album album, Set<Path> sharedDirectories) {
        for (Path directory : directories(album)) {
            if (sharedDirectories.contains(directory)) {
                continue;
            }
            final Optional<Path> image = coverFile(directory);
            if (image.isPresent()) {
                final String name = image.get().getFileName().toString();
                final String extension = name.substring(name.lastIndexOf('.')).toLowerCase(Locale.ROOT);
                return Optional.of(new RoqFrontMatterAttachment("cover" + extension, image.get()));
            }
        }
        return album.tracks().stream()
                .filter(t -> t.tags().hasArtwork())
                .map(t -> TagReader.readCover(t.tags()))
                .flatMap(Optional::stream)
                .findFirst()
                .map(c -> new RoqFrontMatterAttachment("cover." + c.extension(), c.content()));
    }

    private static Optional<Path> coverFile(Path directory) {
        try (Stream<Path> files = Files.list(directory)) {
            final List<Path> all = files.toList();
            for (String name : COVER_NAMES) {
                for (String extension : COVER_EXTENSIONS) {
                    for (Path file : all) {
                        if (file.getFileName().toString().equalsIgnoreCase(name + "." + extension)) {
                            return Optional.of(file);
                        }
                    }
                }
            }
            return Optional.empty();
        } catch (IOException e) {
            throw new UncheckedIOException("Can't look for a cover in " + directory, e);
        }
    }
}
