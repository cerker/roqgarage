# Releasing

How to publish a version of RoqGarage to Maven Central. A published version can't be changed or deleted.

Signing and uploading have not been tried yet. Correct this page with the first release.

## One-time setup

1. **Namespace:** sign in to [central.sonatype.com](https://central.sonatype.com) with the GitHub account `cerker` and
   check that the namespace `io.github.cerker` is verified.
2. **Token:** create a user token there and add it to `~/.m2/settings.xml`. Never commit it.

   ```xml
   <settings>
     <servers>
       <server>
         <id>central</id>
         <username>name of the token</username>
         <password>password of the token</password>
       </server>
     </servers>
   </settings>
   ```

3. **GPG key:** install GnuPG, create a key and publish its public part. The name and email address of the key become
   public. Keep a backup of the key and its passphrase.

   ```bash
   gpg --full-generate-key
   gpg --list-secret-keys --keyid-format long
   gpg --keyserver keyserver.ubuntu.com --send-keys <key id>
   ```

## Release

The examples release version `0.1.0`. Start on `main` with everything committed.

1. Set the version, also in the README (section "Usage"):

   ```bash
   ./mvnw versions:set -DnewVersion=0.1.0 -DgenerateBackupPoms=false
   ```

2. Run all tests:

   ```bash
   ./mvnw clean install
   ```

3. Rehearse without signing and uploading:

   ```bash
   ./mvnw -Prelease clean deploy -DskipUpload=true -Dgpg.skip=true
   unzip -l target/central-publishing/central-bundle.zip
   ```

   The bundle must contain `roqgarage-parent`, `roqgarage` and `roqgarage-deployment`, the last two with sources and
   Javadoc, but neither the example nor the integration tests.

4. Commit and tag:

   ```bash
   git commit -am "Release 0.1.0"
   git tag -a v0.1.0 -m "RoqGarage 0.1.0"
   ```

5. Sign and upload:

   ```bash
   ./mvnw -Prelease clean deploy
   ```

   This does not publish anything yet. Maven Central only checks the files.

6. Look at the deployment on [central.sonatype.com](https://central.sonatype.com/publishing/deployments) and press
   **Publish**, or **Drop** if something is wrong. This is the last chance to stop.

7. Push the commit and the tag:

   ```bash
   git push origin main v0.1.0
   ```

## Afterwards

1. Set the next version, but leave the released one in the README:

   ```bash
   ./mvnw versions:set -DnewVersion=0.2.0-SNAPSHOT -DgenerateBackupPoms=false
   git commit -am "Start 0.2.0"
   git push
   ```

2. Check that the new version can be found on Maven Central. This can take a while.
