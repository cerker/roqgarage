---
title: Publish the example site
status: in progress
created: 2026-12-29
---
**Why:** people shall be able to try the plugin before they install it. It also tests a site in a subdirectory, as many
people will host it.

**Done when:**
- [x] The example site is checked in a subdirectory
- [ ] GitHub publishes it on GitHub Pages after every push to `main`, if all tests pass
- [x] The README links to it
- [ ] The published site works, including playback, seeking and downloads

**Notes:**
- The address is https://cerker.github.io/roqgarage/. The download links (T-006) are switched on there.
- Pages, files, covers and the player needed no changes for a subdirectory. Only `quarkus.http.root-path` has to be set
  at build time.
