---
title: Automatic builds and dependency updates
status: in progress
created: 2026-12-29
---
**Why:** every change and every update shall be tested, not only on the computer of the developer.

**Done when:**
- [x] GitHub Actions runs all tests on every push to `main` and on every pull request
- [x] Dependabot suggests updates of the Maven dependencies and of the actions
- [x] The README shows whether the build passes
- [ ] The first run on GitHub has passed

**Notes:**
- The build uses Java 21, the minimum version named in the README. It has read access only and needs no secrets.
- Dependabot runs once a month. Quarkus and Roq share a pull request, because their versions have to match. Nothing is
  merged automatically.
- Not included: releases, which would need the GPG key and the token for Maven Central on GitHub (see T-002), and
  publishing the example site.
