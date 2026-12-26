# Releasing Celestial Nail

## Current automation

[Jenkinsfile](Jenkinsfile) invokes the central Jenkins library on main. Jenkins runs eligible same-repository owner PRs from a centrally controlled pipeline pinned to the reviewed source SHA. Fork PRs and drafts do not run on private workers. Contributors can run the [local checks](TESTING.md).

Both jobs request a general Linux Gradle worker with 8 GiB of memory. The fleet allocator can select any eligible worker with sufficient headroom. The client checks use Xvfb and software OpenGL, so they need no dedicated GPU or specific host.

The pipeline builds the pinned Perfomant Boom dependency, runs Python contracts, shared tests, five builds and NeoForge 1.21.1 GameTests, then stages the production JARs before compiling test fixtures. Four packaged clients run with and without Sodium Extras under Xvfb. Each report must match the SHA-512 of its staged JAR.

## Prepare a release

1. Make the required Boom API/artifacts available first. Match Nail's `boom_version` and ensure the central library's `BOOM_SHA` resolves that implementation.
2. Set `mod_version` in [gradle.properties](gradle.properties) for the intended release, add the matching `changelog/<version>.md`, and update [compatibility](docs/COMPATIBILITY.md) and [CURSEFORGE.md](CURSEFORGE.md).
3. Publish the matching Boom artifacts to Maven local, then run `./gradlew :common:test buildAll` and `./gradlew :neoforge-1.21.1:runGameTestServer` from Nail with Gradle on Java 21.
4. Retain runtime evidence and explicitly record untested loaders/features. Exercise summon, emergence, launch, impact, removal and world reload in disposable worlds for the affected target. Check that the actual loaded Boom JAR contains the current API, especially after same-version local iteration.
5. Collect only the runnable JARs below, check embedded version/dependency metadata and record checksums against the release commit. Exclude `sources`, `dev` and `dev-shadow` artifacts.

| Target | Artifact directory |
| --- | --- |
| Fabric 1.20.1 | `fabric-1.20.1/build/libs/` |
| Forge 1.20.1 | `forge-1.20.1/build/libs/` |
| Fabric 1.21.1 | `fabric-1.21.1/build/libs/` |
| NeoForge 1.21.1 | `neoforge-1.21.1/build/libs/` |
| NeoForge 26.1.2 | `neoforge-26.1.2/build/libs/` |

## Publication configuration

The central NsTut-CICD release catalog owns the project IDs, dependency matrix and cutover revision. The publisher obtains its CurseForge credential from Azure Key Vault. Keep publishing credentials out of build jobs.

A signed main push that increases `mod_version` after v0.3.0 can publish only once the artifact broker verifies the successful build for that SHA. A tag push, PR or unchanged version does not request a release. Check the central receipts before retrying a partial publication. Never move a published tag or resubmit an uncertain upload.

The host checks the source revision, changelog, five JARs, `SHA256SUMS` and `manifest.json`. It publishes GitHub and CurseForge files with Perfomant Boom required everywhere, Fabric API on Fabric, and Architectury API on both 1.20.1 loaders and Fabric 1.21.1. Verify the public downloads and relations after release.

The central description service syncs [CURSEFORGE.md](CURSEFORGE.md) from main separately. The project icon remains a separate page asset.
