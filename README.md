# RoqGarage

A [Roq](https://iamroq.dev) plugin that turns a directory of MP3 files into a music site: a page for each artist, album
and track, playable in the browser. Everything comes from the ID3 tags.

The result is a static site. The tags are read at build time. In the browser there is only HTML, one CSS file and one
small script without dependencies, so it works on any web server and next to any frontend framework.

## Usage

Add the plugin to a Roq site (Java 21+, built with Roq 2.2 and Quarkus 3.40):

```xml
<dependency>
    <groupId>io.github.cerker.roqgarage</groupId>
    <artifactId>roqgarage</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

Put your files into `music/`, next to `content/`. Sub-directories can be organized as you like.

Create `content/index.html`:

```html
---
layout: roqgarage/library
title: My label
---
<p>Welcome!</p>
```

In dev mode the site is updated when files are added, removed or tagged again.

## Pages

| Page | Path |
|---|---|
| Artist | `/artists/<artist>/` |
| Album | `/albums/<artist>/<album>/` |
| Track | `/albums/<artist>/<album>/<track>/` |

The MP3 files and the cover are published next to their album page.

## How tags are used

- **Album artist** decides which artist an album belongs to. Without this tag it is derived from the artists of the
  files in the same directory: "Foo" and "Foo feat. Bar" make an album by Foo, unrelated artists (or the compilation
  flag) make an album by "Various Artists". Only album artists get an artist page.
- **Order** is disc number, track number, file name.
- **Cover** is `cover`, `folder` or `front` (`.jpg`, `.jpeg`, `.png`, `.webp`) in the directory of the files, otherwise
  the image embedded in the tags. Images are published as they are, without resizing. An image in a directory shared by
  several albums is ignored.
- **Missing tags** fall back to the file name for the title and the directory name for the album.
- Title, date, genre and lyrics are used when present.

## Configuration

| Property | Default | |
|---|---|---|
| `quarkus.roqgarage.dir` | `music` | Directory with the MP3 files, in the site directory |
| `quarkus.roqgarage.track-pages` | `true` | Generate a page for each track |
| `quarkus.roqgarage.layouts.artist` | `roqgarage/artist` | Layout of artist pages |
| `quarkus.roqgarage.layouts.album` | `roqgarage/album` | Layout of album pages |
| `quarkus.roqgarage.layouts.track` | `roqgarage/track` | Layout of track pages |

## Customization

**Colors and font:** set the CSS variables listed at the top of
[roqgarage.css](runtime/src/main/resources/public/roqgarage/roqgarage.css), such as `--rg-accent`.

**Page frame:** create `templates/layouts/roqgarage/main.html` to replace the HTML around all pages with your own. Keep
`{#include partials/roqgarage/head /}` in the head and `{#insert /}` where the content goes.

**Single pages:** any other layout can be replaced the same way, for example `templates/layouts/roqgarage/album.html`.

**Your own templates:** artists, albums and tracks are regular Roq collections.

```html
{#for album in site.collections.get('albums')}
  <a href="{album.url}">{album.title} by {album.data.artist}</a>
{/for}
```

**The player** is a custom element which also works outside of this plugin. Any `<audio>` inside becomes a track, and
without JavaScript the native controls remain:

```html
<roqgarage-player album="Album" label-play="Abspielen" label-pause="Anhalten">
  <audio controls preload="none" src="one.mp3" data-title="One" data-artist="Foo" data-seconds="180"></audio>
</roqgarage-player>
```

It sends a bubbling `roqgarage-track` event when another track is selected.

## Good to know

- Published MP3 files can be downloaded by everyone.
- Playback stops when a visitor opens another page, because pages are separate documents.
- Your web server should support HTTP range requests, as nearly all do. Without them the player downloads the complete
  file before it seeks.

## Development

```bash
./mvnw install
```

runs all tests, including a check of the exported example site for broken links.

```bash
cd example && ../mvnw quarkus:dev
```

starts the example site. To export it to `example/target/roq`:

```bash
cd example && ../mvnw package && java -jar target/quarkus-app/quarkus-run.jar
```

The music and covers of the example are synthesized for this project; artists and titles are fictional.

[jaudiotagger](https://bitbucket.org/ijabz/jaudiotagger) (LGPL) reads the tags. It is a build-time dependency and is
not part of the generated site.

## License

[Apache License 2.0](LICENSE)
