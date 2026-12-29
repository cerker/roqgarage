---
title: Test in Safari and Firefox
status: done
created: 2026-12-29
---
**Why:** the player and the pages have only been checked in Chromium.

**Done when:**
- [x] Safari: playing, seeking and auto-advance work, with and without HTTP range requests
- [x] Safari: light and dark mode look right, standalone and in the default theme of Roq
- [x] Firefox: playing, seeking and auto-advance work, with and without HTTP range requests
- [x] Firefox: light and dark mode look right, standalone and in the default theme of Roq
- [x] The layout and the player work on an iPhone (simulator)
- [x] On a real iPhone: playback with the screen locked, controls on the lock screen, silent switch
- [x] The README names the oldest supported browsers

**Notes:**
- 2026-12-29: tested in Safari 27.3.1 on macOS, automated with `safaridriver`. Safari must be closed before, because the
  driver has to launch it itself. "Allow remote automation" must be on in the developer settings.
- Safari could seek without range requests too, so the fallback of the player was not used there. Only short files on a
  local server were tested.
- Fixed: the native audio controls were visible until the script had run. The script now blocks rendering, like the
  stylesheet does.
- Seen once each and not reproduced in 22 further attempts: a track started at about 10 seconds instead of 0, and a click
  on the play button of a track had no effect. The cause is unknown.
- The supported versions in the README follow from the CSS features used. The oldest versions were not tested.
- 2026-12-29: tested in Safari on a simulated iPhone 17 with iOS 27.0: playing, tapping and dragging the seek bar,
  auto-advance, with and without range requests, portrait and landscape, light and dark mode, and the default theme.
- Fixed: on phones even short track titles were cut off in the player. The time is below the title now.
- 2026-12-29: tested in Firefox 162.0.2 on macOS, without a visible window and automated through its built-in Marionette
  protocol. Everything worked without changes, including the phone layout at 400 px and the player script blocking
  rendering. As in Safari, seeking worked without range requests, so the fallback of the player was not used.
- 2026-12-29: tested by hand in Safari on a real iPhone: sound, playback and auto-advance with the screen locked, title,
  cover, buttons and seeking on the lock screen, and silent mode. Everything worked. The iOS version was not recorded.
