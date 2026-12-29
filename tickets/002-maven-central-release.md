---
title: Prepare the Maven Central release
status: open
created: 2026-12-29
---
**Why:** other Roq users can only add the plugin as a dependency once it is published.

**Done when:**
- [ ] There is a public repository
- [ ] The POM has the project URL, SCM and developer details
- [ ] The namespace `io.github.cerker` is verified
- [ ] Sources and Javadoc JARs are built
- [ ] Artifacts are signed with GPG
- [ ] The example and the integration tests are not published
- [ ] A version without `-SNAPSHOT` is released, and the README names it
