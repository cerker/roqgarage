package io.github.cerker.roqgarage.deployment;

import java.text.Normalizer;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import io.quarkiverse.tools.stringpaths.StringPaths;

/**
 * Organizes tagged files into artists, albums and tracks.
 */
public record MusicLibrary(List<Artist> artists) {

    public static final String VARIOUS_ARTISTS = "Various Artists";
    public static final String UNKNOWN_ARTIST = "Unknown Artist";
    public static final String UNKNOWN_ALBUM = "Unknown Album";

    private static final Pattern DATE = Pattern.compile("(\\d{4})(?:-(\\d{2}))?(?:-(\\d{2}))?");

    private static final Comparator<TrackTags> TRACK_ORDER = Comparator
            .comparingInt((TrackTags t) -> Math.max(t.disc(), 1))
            .thenComparingInt(t -> t.number() == 0 ? Integer.MAX_VALUE : t.number())
            .thenComparing(TrackTags::relativePath);

    private static final Comparator<Album> NEWEST_FIRST = Comparator
            .comparing((Album a) -> a.date().orElse(LocalDate.MIN), Comparator.reverseOrder())
            .thenComparing(a -> key(a.title()));

    public record Artist(String name, String slug, List<Album> albums) {
    }

    public record Album(String title, String slug, String artist, Optional<LocalDate> date, String genre,
            List<Track> tracks) {

        public int seconds() {
            return tracks.stream().mapToInt(Track::seconds).sum();
        }

        public boolean multiDisc() {
            return tracks.stream().map(Track::disc).distinct().count() > 1;
        }
    }

    /**
     * @param artist the artist of this track, which may differ from the artist of the album
     */
    public record Track(String title, String slug, String artist, int disc, int number, TrackTags tags) {

        public int seconds() {
            return tags.seconds();
        }
    }

    private record AlbumKey(String artist, String album) {
    }

    public static MusicLibrary of(Collection<TrackTags> files) {
        final Map<String, List<TrackTags>> withoutAlbumArtist = new HashMap<>();
        for (TrackTags file : files) {
            if (file.albumArtist() == null) {
                withoutAlbumArtist.computeIfAbsent(folderKey(file), k -> new ArrayList<>()).add(file);
            }
        }
        final Map<String, String> guessedArtists = new HashMap<>();
        withoutAlbumArtist.forEach((k, tracks) -> guessedArtists.put(k, guessAlbumArtist(tracks)));

        // Files are sorted first so names (which may differ in case only) and slugs don't depend on the file system
        final Map<AlbumKey, List<TrackTags>> byAlbum = new LinkedHashMap<>();
        final Map<String, String> artistNames = new LinkedHashMap<>();
        for (TrackTags file : files.stream().sorted(Comparator.comparing(TrackTags::relativePath)).toList()) {
            final String artist = file.albumArtist() != null ? file.albumArtist() : guessedArtists.get(folderKey(file));
            artistNames.putIfAbsent(key(artist), artist);
            byAlbum.computeIfAbsent(new AlbumKey(key(artist), key(albumTitle(file))), k -> new ArrayList<>()).add(file);
        }

        final Set<String> artistSlugs = new HashSet<>();
        final List<Artist> artists = new ArrayList<>();
        artistNames.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
            final Set<String> albumSlugs = new HashSet<>();
            final List<Album> albums = byAlbum.entrySet().stream()
                    .filter(e -> e.getKey().artist().equals(entry.getKey()))
                    .map(e -> album(entry.getValue(), e.getValue(), albumSlugs))
                    .sorted(NEWEST_FIRST)
                    .toList();
            artists.add(new Artist(entry.getValue(), uniqueSlug(entry.getValue(), "artist", artistSlugs), albums));
        });
        return new MusicLibrary(List.copyOf(artists));
    }

    private static Album album(String artist, List<TrackTags> files, Set<String> albumSlugs) {
        final String title = albumTitle(files.getFirst());
        final Set<String> trackSlugs = new HashSet<>();
        final List<Track> tracks = new ArrayList<>();
        for (TrackTags file : files.stream().sorted(TRACK_ORDER).toList()) {
            final String trackTitle = file.title() != null ? file.title() : StringPaths.removeExtension(file.fileName());
            tracks.add(new Track(trackTitle, uniqueSlug(trackTitle, "track", trackSlugs),
                    file.artist() != null ? file.artist() : artist,
                    Math.max(file.disc(), 1), file.number(), file));
        }
        return new Album(title, uniqueSlug(title, "album", albumSlugs), artist,
                files.stream().map(f -> parseDate(f.date())).flatMap(Optional::stream).findFirst(),
                files.stream().map(TrackTags::genre).filter(Objects::nonNull).findFirst().orElse(null),
                List.copyOf(tracks));
    }

    private static String albumTitle(TrackTags file) {
        if (file.album() != null) {
            return file.album();
        }
        final String directory = file.directory();
        return directory.isEmpty() ? UNKNOWN_ALBUM : directory.substring(directory.lastIndexOf('/') + 1);
    }

    private static String folderKey(TrackTags file) {
        return file.directory() + "\n" + key(albumTitle(file));
    }

    /**
     * Many files have no album artist tag. All tracks of an album in one directory still have to end up on one album:
     * "Foo" and "Foo feat. Bar" make an album by "Foo", unrelated artists make a compilation.
     */
    private static String guessAlbumArtist(List<TrackTags> tracks) {
        if (tracks.stream().anyMatch(TrackTags::compilation)) {
            return VARIOUS_ARTISTS;
        }
        final TreeSet<String> names = new TreeSet<>(Comparator.comparingInt(String::length)
                .thenComparing(Comparator.naturalOrder()));
        tracks.stream().map(TrackTags::artist).filter(Objects::nonNull).forEach(names::add);
        if (names.isEmpty()) {
            return UNKNOWN_ARTIST;
        }
        final String shortest = names.first();
        final boolean sameMainArtist = names.stream().allMatch(name -> startsWithName(key(name), key(shortest)));
        return sameMainArtist ? shortest : VARIOUS_ARTISTS;
    }

    private static boolean startsWithName(String name, String prefix) {
        return name.startsWith(prefix)
                && (name.length() == prefix.length() || !Character.isLetterOrDigit(name.charAt(prefix.length())));
    }

    static Optional<LocalDate> parseDate(String value) {
        final Matcher matcher = DATE.matcher(value == null ? "" : value);
        if (!matcher.find() || "0000".equals(matcher.group(1))) {
            return Optional.empty();
        }
        final int year = Integer.parseInt(matcher.group(1));
        try {
            return Optional.of(LocalDate.of(year,
                    matcher.group(2) == null ? 1 : Integer.parseInt(matcher.group(2)),
                    matcher.group(3) == null ? 1 : Integer.parseInt(matcher.group(3))));
        } catch (DateTimeException e) {
            return Optional.of(LocalDate.of(year, 1, 1));
        }
    }

    static String key(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFKC).strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    /** "Größe" becomes "Grosse", so accented letters are not lost in URLs. */
    private static String toAscii(String name) {
        final String withoutLigatures = name.replace("ß", "ss")
                .replace("æ", "ae").replace("Æ", "Ae")
                .replace("œ", "oe").replace("Œ", "Oe")
                .replace("ø", "o").replace("Ø", "O")
                .replace("ł", "l").replace("Ł", "L");
        return Normalizer.normalize(withoutLigatures, Normalizer.Form.NFKD).replaceAll("\\p{M}+", "");
    }

    private static String uniqueSlug(String name, String fallback, Set<String> used) {
        String slug = StringPaths.slugify(toAscii(name), false, false).toLowerCase(Locale.ROOT);
        if (slug.isBlank() || slug.equals("-")) {
            // Names without any latin letter or digit
            slug = fallback + "-" + Integer.toHexString(key(name).hashCode());
        }
        String unique = slug;
        for (int i = 2; !used.add(unique); i++) {
            unique = slug + "-" + i;
        }
        return unique;
    }
}
