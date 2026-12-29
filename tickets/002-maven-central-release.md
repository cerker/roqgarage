---
title: Prepare the Maven Central release
status: in progress
created: 2026-12-29
---
**Why:** other Roq users can only add the plugin as a dependency once it is published.

**Done when:**
- [x] There is a public repository
- [x] The POM has the project URL, SCM and developer details
- [ ] The namespace `io.github.cerker` is verified
- [x] Sources and Javadoc JARs are built
- [ ] Artifacts are signed with GPG
- [x] The example and the integration tests are not published
- [ ] A version without `-SNAPSHOT` is released, and the README names it

**Notes:**
- The repository is https://github.com/cerker/roqgarage.
- The release waits for the answer of the Roq team about the name (T-005).
- The profile `release` builds the JARs, signs them and uploads them: `./mvnw -Prelease deploy`. It needs a GPG key and a
  token of Maven Central as server `central` in the Maven settings. The upload is only validated there; the release has
  to be confirmed on central.sonatype.com.
- With `-DskipUpload=true -Dgpg.skip=true` it only builds `target/central-publishing/central-bundle.zip`, to look at. Use
  a version without `-SNAPSHOT` for this.
- The runtime module has no Java code, so its Javadoc JAR only contains the README, as Maven Central suggests.
- The steps of a release are described in `RELEASING.md`.
