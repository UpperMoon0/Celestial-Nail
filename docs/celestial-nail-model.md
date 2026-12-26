# Celestial Nail entity model

The Nail stands 72 blocks tall at scale 1. The crystal point anchors the model at the entity origin. The body, orbiting cube shards and portal scale together.

The Chasm sequence in [Stone and Contracts at 1:04](https://www.youtube.com/watch?v=LpIv4B5oSlc&t=64s) informed the proportions, stepped collar, chipped crest and exposed blue point. The [activation cutscene at 1:16](https://www.youtube.com/watch?v=tRXH_pFzxOA&t=76s) shows the window and diamond pattern from another angle. The crest profile and hidden fractures are interpretations. The mesh uses eight flat shaft panels, a flared collar with interwoven beveled bands, a ribbed overhang and a smooth pixel palette shared across all five loader targets.

## Texture scale

The generator packs the four 627 × 627 quadrants of `tools/nail-materials.png` at their supplied resolution. The blue channel uses a deeper azure palette while keeping the source pixel pattern. The 5,016 × 627 atlas includes highlighted glass and the three effect tiles. Each source texel spans 1/480 of a local model unit, about 0.020 blocks at the default height. Broad clusters of similar colors form the visible pixel pattern. Each facet gets two perpendicular unit axes, with the texture origin snapped to a whole pixel. Long facets are subdivided during baking to stay within one 627 × 627 tile. Clipped surfaces interpolate these coordinates. Fragments retain the original exterior mapping as they move and use the same scale on the cut surfaces.

The mesh uses 6,372 quads including the fifteen orbiting shards and triangles encoded as quads. Compare the [previous design](celestial-nail-model-before.png) with the current export below.

![Offline mesh preview](celestial-nail-model-preview.png)

The preview rasterizes the exported mesh, UVs and atlas under neutral lighting. In-game lighting, bloom and shader compatibility need a client check.

## Portal

![Portal sequence](celestial-portal-sequence.png)

The four-point aperture has a dark interior, layered emissive rims, counter-rotating crystal motes and long tapered light rays. Its opening, seven-second emergence and closing animation use the synchronized world clock. The anchor is 1.5 nail heights above the command tip, leaving 36 blocks of clearance over a default 72-block nail once it settles. The ten-second opening sound fades out over its last two seconds. The nail mesh is clipped against the aperture during emergence. On launch the portal collapses before descent; its position does not follow the falling entity.

## Verification

`gradlew.bat buildAll :common:test` builds all supported targets and runs geometry checks for finite unit normals, material indices, render bounds, the geometry budget, and emissive shard classification, alongside the existing math tests. Every output jar must contain `assets/celestial_nail/textures/entity/celestial_nail.png` and `CelestialNailMesh.class`.

## Reproduce the offline preview

With Java 17+ and Python with Pillow and NumPy installed, from the repository root:

```powershell
python tools/generate_nail_texture.py
javac -d build/mesh-preview common/src/main/java/com/nstut/celestialnail/client/CelestialNailMesh.java tools/ExportNailMesh.java
java -cp build/mesh-preview ExportNailMesh | Set-Content build/nail-mesh.txt
python tools/preview_nail.py
```

The preview uses the Windows Segoe UI font. The texture generator and preview tools are development utilities and are not needed by the mod at runtime.

## Live fluid regression

`neoforge-1.21.1:runSmokeServer` starts an isolated development server in `neoforge-1.21.1/run/portal-smoke`. Configure that disposable server with local RCON and `level-name=fluid-scale-test`, then run `python tools/smoke_nail.py`. The script deliberately refuses other world names, exercises default/custom scaling and premature launch rejection, destroys a test reservoir of water/lava/waterlogged blocks, verifies the 1,053-cell cleared volume and outside-fluid preservation, then shuts down the test server. It does not touch a player world.

To regenerate the portal contact sheet, compile `tools/ExportPortalScene.java` with the shared mesh, clipper and visual-timeline classes, export its output to `build/portal-scene.txt`, then run `python tools/preview_portal.py`.
