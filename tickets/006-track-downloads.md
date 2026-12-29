---
title: Download links for tracks
status: done
created: 2026-12-29
---
**Why:** visitors shall be able to download a track, if the musician wants that.

**Done when:**
- [x] A setting for the whole site shows download links, it is off by default
- [x] Album pages have a download icon in each row, track pages have a link
- [x] Downloaded files have a readable name which starts with the track number
- [x] The text can be translated
- [x] The README describes it and mentions that the files are passed on with all their tags

**Notes:**
- Off by default: the files are public anyway, but a visible link is an invitation.
- The name is `01 Artist - Title.mp3`, or `2-01 Artist - Title.mp3` on albums with several discs. A file without a track
  number gets its position on the album, as on the album page.
- Not included: a setting for each album, and a ZIP file of a whole album. The ZIP files would have to be created at build
  time and would roughly double the space the music takes up.
- 2026-12-29: checked in Firefox in light and dark mode, 1200 and 500 px wide, with the simple frame, the default theme and
  a site with strong styles of its own. Safari and Chrome are not tested. `integration-tests` has the links switched on,
  the example has not.
