---
title: Test with other Roq themes
status: done
created: 2026-12-29
---
**Why:** the integration has only been tested with the default theme.

**Done when:**
- [x] The other themes of Roq are checked in light and dark mode
- [x] A site with its own layouts and without a theme is checked
- [x] The README names what a theme needs, if anything is missing there

**Notes:**
- 2026-12-29: tested with Roq 2.2.1 in Firefox 162.0.2, in light and dark mode, 1200 and 500 px wide: The Code, Linktree
  and Resume, and a site with its own layout and strong styles of its own for lists, buttons and images.
- The Code and Linktree work without changes. The layouts of Resume replace `head`, so the stylesheet and the player were
  missing. The README shows a layout for it. It has no switch for the dark mode, which Resume only has on its own page.
- Fixed: covers were too wide when the site gives images a border.
- These sites are not part of the build. Only the default theme is tested on every build.
