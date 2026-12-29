---
title: Adopt the look of the host site
status: done
created: 2026-12-29
---
**Why:** the music pages should fit into existing websites. Colors followed the operating system instead of the site,
which made text unreadable when the two differed.

**Done when:**
- [x] Font, colors and dark mode come from the site
- [x] The layout adapts to the width the site provides
- [x] All texts can be translated
- [x] A site with the default theme of Roq is tested on every build
- [x] The README explains the integration

**Notes:**
- The frame is set with a small layout file, not with a configuration property: a property would have relied on
  internals of Roq.
- The player is neutral by default, because the accent color of a site can't be detected.
