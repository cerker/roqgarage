---
title: Automatic builds and dependency updates
status: done
created: 2026-12-29
---
**Why:** every change and every update shall be tested, not only on the computer of the developer.

**Done when:**
- [x] GitHub Actions runs all tests on every push to `main` and on every pull request
- [x] Dependabot suggests updates of the Maven dependencies and of the actions
- [x] The README shows whether the build passes
- [x] The first run on GitHub has passed

**Notes:**
- The build uses Java 21, the minimum version named in the README. It has read access only and needs no secrets.
- Dependabot runs once a month. Quarkus and Roq share a pull request, because their versions have to match. Nothing is
  merged automatically.
- Not included: releases, which would need the GPG key and the token for Maven Central on GitHub (see T-002), and
  publishing the example site.
- 2026-12-29: the first run passed, which is also the first test on Linux.
- Dependabot suggested Quarkus 4.0 right away. The build fails with it, because Roq 2.2.1 uses a version of the Quarkus
  extension Web Bundler which only works with Quarkus 3. This has to wait for a new version of Roq.
