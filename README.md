# RoqGarage

[![Build](https://github.com/cerker/roqgarage/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/cerker/roqgarage/actions/workflows/build.yml)

A [Roq](https://iamroq.dev) plugin that turns a directory of MP3 files into a music site: a page for each artist, album
and track, playable in the browser. Everything comes from the ID3 tags.

The result is a static site. The tags are read at build time. In the browser there is only HTML, one CSS file and one
small script without dependencies, so it works on any web server and next to any frontend framework.

**[See the example site](https://cerker.github.io/roqgarage/)**

## Usage

Add the plugin to a Roq site (Java 21+, built with Roq 2.2 and Quarkus 3.40):

```xml
<dependency>
    <groupId>io.github.cerker.roqgarage</groupId>
    <artifactId>roqgarage</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

Put your files into `music/`, next to `content/`. Subdirectories can be organized as you like.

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
| `quarkus.roqgarage.downloads` | `false` | Show links to download the tracks |
| `quarkus.roqgarage.layouts.artist` | `roqgarage/artist` | Layout of artist pages |
| `quarkus.roqgarage.layouts.album` | `roqgarage/album` | Layout of album pages |
| `quarkus.roqgarage.layouts.track` | `roqgarage/track` | Layout of track pages |

## Integration into an existing site

Without further setup, the music pages have a simple frame with its own look. To show them inside your site, create
`templates/layouts/roqgarage/main.html` and name the layout of your site which provides the frame:

```html
---
layout: default
---
{#insert /}
```

The layout needs `{#insert head /}` in its `<head>`, where the stylesheet and the player are loaded.

These work with the themes of Roq:

| Theme | `layout` | Around `{#insert /}` |
|---|---|---|
| Default | `roq-default/main` | `<article class="page-content">` for the spacing |
| The Code | `roq-the-code/main` | |
| Linktree | `roq-linktree/page` | |
| Resume | `roq-base/default` | see below |

The layouts of the Resume theme don't pass on `head`, so use the base layout of Roq with the classes of the theme.
The music pages stay light there, because the switch for the dark mode is only part of the résumé page:

```html
---
layout: roq-base/default
---
<div class="min-h-dvh bg-main text-body dark:bg-main-dark dark:text-body-dark">
  <main class="container mx-auto max-w-7xl p-5">
    {#insert /}
  </main>
</div>
```

The pages then use the font and colors of your site, including its dark mode, and adapt to the width they get.

**Accent color:** set these variables in the CSS of your site.

```css
:root {
  --rg-accent: #0a6;
  --rg-on-accent: #fff; /* the icon on the play button */
}
```

More variables are listed in [roqgarage.css](runtime/src/main/resources/public/roqgarage/roqgarage.css). They also work
for the simple frame.

**Other languages:** set the texts in the front matter of `content/index.html`. All are optional.

```yaml
roqgarage:
  albums: Alben
  artists: Künstler
  by: von            # by <artist>
  from: aus          # from <album>
  released: Erschienen
  tracks: Titel      # 12 tracks
  disc: CD
  lyrics: Songtext
  cover: Cover von   # Cover of <album>
  play: Abspielen
  pause: Anhalten
  previous: Vorheriger Titel
  next: Nächster Titel
  seek: Position
  download: Herunterladen
```

## Customization

**Single pages:** any layout can be replaced by your own, for example with `templates/layouts/roqgarage/album.html`. Use
`{#include partials/roqgarage/head /}` to load the stylesheet and the player.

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

- Supported browsers: Safari 16.2, Chrome and Edge 111, Firefox 113 or newer. The simple frame with its own look needs
  Safari 17.5, Chrome and Edge 123, Firefox 120.
- Published MP3 files can be downloaded by everyone, even without download links. They keep all their tags, so check them
  for private comments. With download links visitors get names like `01 Artist - Title.mp3`.
- Playback stops when a visitor opens another page, because pages are separate documents.
- To publish the site in a subdirectory, build it with `-Dquarkus.http.root-path=/<directory>`.
- Your web server should support HTTP range requests, as nearly all do. Without them the player downloads the complete
  file before it seeks.

## Development

```bash
./mvnw install
```

runs all tests, as GitHub does for every push and pull request. They check the exported example site, and in
`integration-tests` a site with the default theme of Roq.

```bash
cd example && ../mvnw quarkus:dev
```

starts the example site. To export it to `example/target/roq`:

```bash
cd example && ../mvnw package && java -jar target/quarkus-app/quarkus-run.jar
```

[RELEASING.md](RELEASING.md) describes how to publish a new version.

The music and covers of the example are synthesized for this project; artists and titles are fictional.

[jaudiotagger](https://bitbucket.org/ijabz/jaudiotagger) (LGPL) reads the tags. It is a build-time dependency and is
not part of the generated site.

## License

[Apache License 2.0](LICENSE)
