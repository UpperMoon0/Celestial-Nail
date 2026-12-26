# Behavior and visual reference

Detailed command behavior, impact semantics and rendering notes. Start with [usage](../USAGE.md) for everyday operation or [contributing](../CONTRIBUTING.md) for development setup.

## Commands

All commands require game-master/operator permission. In single-player, enabling cheats grants the required permission.

```text
/celestialnail summon <id> <x> <y> <z> [power] [scale]
/celestialnail launch <id>
/celestialnail remove <id>
/celestialnail list
```

`id` must be unique across every loaded dimension. `power` is the crater radius in blocks, accepts `4` through `128`, and defaults to `32`. The summon position is the Nail's final floating tip and the vertical line it will strike. `scale` defaults to `1` (72 blocks tall), accepts `0.1` through `4`, and scales the entire nail and portal uniformly. It does not change explosion power.

For example, `/celestialnail summon sky_nail ~ ~80 ~ 32 1` creates a 72-block nail with a 32-block impact radius. Use `32 0.5` for 36 blocks tall or `32 2` for 144 blocks tall.

On summon, a luminous aperture with three overlapping gold loops opens over 1.5 seconds. The nail emerges tip-first through it over the next 7 seconds, with geometry above the aperture hidden. The nail continues down until its tip reaches the command coordinates, leaving a gap of half its height between crown and portal (36 blocks at scale 1). The portal stays open at that higher anchor while the nail floats. Previously saved floating nails receive the larger gap on reload. Launch is available once emergence finishes; it collapses the portal and fades its sound over 1.5 seconds, then begins descent. The animation clock, scale and portal anchor are synchronized and saved, so reconnecting clients and reloaded worlds retain the sequence. The opening sound plays once to nearby clients rather than restarting when an old nail is encountered.

The ten-second opening layers grinding stone over a crossfaded ten-second pressure loop. A low groan marks readiness and recurs more quietly during extended hovering. Charging draws air inward, locks with a heavy clunk, and cuts to a brief hush before the rush of descent. Contact plays a heavy stone thud, followed by the distance-delayed boom and dust front. The final collapse has its own rock and glass cue. All twelve stereo Ogg Vorbis assets are original Sound effects, edited and layered for this mod. The archived portal master and legacy scripts are excluded from the mix. Legacy exports now go to `build/legacy-sounds`.

`/celestialnail remove <id>` starts a 2.7-second harmless removal: stone sections subtly separate along real fragment boundaries before releasing into thick tumbling fragments and dust, then the entity disappears. This works while emerging, floating, descending, impacting or embedded. Removal cancels all further damage and terrain clearing immediately; the visual debris never places or breaks blocks. Repeating the command does not restart the animation.

A summoned Nail is a real persistent, networked entity. It floats in place, displays its ID, and force-loads only its own chunk so it remains addressable after players leave or the server restarts. `/celestialnail launch <id>` accelerates it straight down until its tip intersects terrain.

## Impact behavior

On impact, the Nail starts an inside-out spherical destruction wave. During the active blast, nearby living entities take damage every ten ticks; the traveling shock front also damages living entities it reaches outside the crater. Normal damage immunity frames are respected. Damage stops when the blast and wave finish, or immediately when an administrator removes the nail. The nail pierces downward over 18 ticks, with most penetration in the initial impact, until its tip is embedded below the crater floor, then remains permanently. Its embedded phase, exact impact height and blast-completion state are saved, so loading the world does not restart the explosion. Terrain is removed in bounded per-tick batches instead of executing one giant vanilla explosion. All impacts in a dimension share a limit of 3,000 block changes, 45,000 scan steps and one new impact-chunk request per tick, plus an eight-millisecond cooperative work window. The window stops before the next operation; it cannot preempt an individual vanilla or mod callback and is not a guaranteed server tick time. Cold impact chunks are requested without synchronously loading them. Blocks and vanilla container inventories do not drop items; custom block callbacks may define additional behavior.

The wave clears fluid-bearing blocks as well as solids, suppresses neighbor-shape update cascades during removal, and finishes with two bounded top-down fluid sweeps separated by a settling period. Source water, flowing water, lava and waterlogged states are cleared inside the sphere, including both valid build-height boundaries. A final bounded pass reconciles the shapes and survival of the one-block six-neighbor boundary. Unsupported attachments in that layer can disappear without drops; fluid ticks scheduled by boundary states are allowed to run naturally. This is not a general recursive redstone/physics settlement pass. Sources outside the blast remain intact and can subsequently flow naturally; the mod does not install permanent invisible fluid barriers.

The destruction path intentionally uses server-authorized direct block mutation rather than a vanilla explosion or player break action. Therefore it intentionally ignores `mobGriefing` and protection filters that only cancel normal explosion/player-grief events, including FTB Chunks claim explosion/break protection. Treat the command as an administrative world-edit operation.

Deep embedding is exempt from vanilla below-world entity disposal, and removed entities cannot reacquire tickets. Visual-sized bounds do not participate in fluid-volume scans. Boundary progress is saved; completed impacts cannot accept temporary impact-ticket ownership.

If a Nail occupies a chunk that was already force-loaded by an administrator or another system, removing the Nail will not un-force that pre-existing chunk. When multiple Nails share one chunk, force-load ownership is transferred until the last owning Nail is removed.

## Cataclysm atmosphere and visibility

Storm clouds gather around the gold sky emblem. A cyan glow surrounds the hovering Nail. The charge builds toward a heated descent. The opening sound fades on launch or removal.

Impact opens with a white burst against black, followed by gold light, flying stone and a dust front. The synchronized impact update triggers the frame on every tracking client inside its configured horizontal render range, with additional distance attenuation out to 640 blocks. It preserves scene silhouettes, is strongest when facing the Nail and becomes a softer peripheral pulse when looking away. It never pauses simulation, moves the player's view toward the Nail, or replays a completed impact on reconnect. An already tracked Nail grants a one-shot receipt grace for a delayed impact update (up to two seconds old), so network latency does not swallow the short pulse. Its presentation starts on the first rendered frame and advances using monotonic real time, so impact terrain work and tick catch-up cannot consume it before it is shown; duplicate updates do not restart it. Dust and shockwave timing continue to use the synchronized clock. The custom GLSL compositor runs after world post-processing and before the HUD; it does not replace the working vanilla body materials.

A dense procedural world-space dust curtain and filled wake surge outward from the impact center, with radially advected billows and a taller rising plume around the Nail, then fades over 12 seconds. It ray-marches a tightly bounded volume against world depth captured before the hand/HUD clear, so opaque terrain occludes it. The storm and dust sample a shared, procedurally generated 48 x 48 x 48 texture. Overlapping strikes use the strongest nearby dust volume and the maximum impact pulse, keeping cost fixed and avoiding additive flashes. The volume uses 16 samples by default, with an 8–24 sample setting. The pass owns only its program, a 3D noise texture, two scratch textures and two temporary framebuffers, restores the GL state it touches, releases attachments after use, resizes scratch textures with the window and closes them with the renderer. A shader failure logs once and disables the new compositor while ordinary Nail rendering continues. The 26.1.2 adapter requires the OpenGL GPU backend.

After the minute-long aftermath, an embedded Nail retains a faint cold grade, sparse motes and occasional quiet crystal resonance within 96 blocks. This is an artistic interpretation of persistent celestial influence, not a simulation of Ley Lines or forbidden-knowledge purification. Removal or loss of entity tracking ends this lingering presence. The local boom and restrained camera shake arrive with the wave (12 blocks per tick after an eight-tick delay). Tumbling stone fragments rise from the strike and fall back within four seconds. Smoke, drifting ash, blue particle seams on the crater bowl and intermittent aftershocks fade over one minute. These are client effects; they do not create falling-block entities or add chunk tickets. Particle spawning is capped at 48 per client tick across all nails. Effects honor horizontal visibility and audio category volume; other game sounds are attenuated during the sequence.

Nail tracking and the extra distance fade use horizontal distance. Rendering uses the vanilla entity pipelines, including vanilla or shader-pack fog; altitude can therefore affect fog visibility. The former custom shader bypassed vertical fog but was incompatible with shader replacement. A smooth extra fade remains over the final two horizontal chunks. The camera far plane expands only for a tracked, horizontally visible nail or impact column; terrain fog and chunk loading remain unchanged. Both projection and frustum clipping use the expanded distance. The impact timestamp is saved and synchronized; existing impacts without a timestamp do not replay a cinematic on upgrade.

### Client cinematic preferences

The first tracked Nail creates `config/celestial-nail-cinematics.properties` in the client's game directory. Restart the client after editing. `impactMode` accepts `full` (default, strong flashing), `reduced` (smooth grade without flashes), or `off`. `impactIntensity` (default `0.8`) and `shakeIntensity` (default `1.0`) accept values from 0 to 1; zero disables that effect. `dustSamples=0` disables impact and removal volume dust while preserving the storm; otherwise values are bounded to 8–24 (default 16). `lingeringAtmosphere=false` disables the persistent grade, motes and resonance. The impact frame and lingering grade also honor Minecraft's Distortion Effects slider. Preferences are local to each player and never change server damage or terrain behavior.

## Model review renders

Run `tools/render_nail_job.ps1` to compile and export the actual shared entity mesh, then render the game atlas from front, back, left, right, top and bottom with close-ups. The output is `docs/celestial-nail-model-preview.png`. This is an offline mesh/material review, not an in-game capture; the portal, shader effects and world lighting are excluded. `docs/celestial-nail-model-before.png` preserves the previous design for comparison.

The [Chasm model](celestial-nail-model.md) has a chipped crest, alternating lancets and kites, a fractured quartz casing and an exposed sapphire point. Mesh tests check the pixel size along every edge and diagonal, including portal cuts and fracture interiors.

Crystal highlights now use ordinary atlas UVs and a restrained CPU-driven vertex tint. The body and crystal faces use full-bright light coordinates with directional shading. Portal, pulse and impact overlays use the vanilla translucent emissive pass. The traveling pulse is clipped into small strips and the shockwave is a real annulus, so shader replacement no longer erases their procedural carrier quads. The old camera-dependent refraction and star shader is no longer used in-game. Glow does not illuminate nearby blocks; bloom and fog depend on the active shader pack.

For a historical preview of the former custom shader, install Python packages `numpy Pillow moderngl glcontext`, export the mesh with `tools/render_nail_job.ps1`, then run `python tools/preview_crystal_shader.py`. It compiles both shader versions and renders the actual mesh/fragment shader into `build/crystal-glint-preview/`, checking animation, camera response and the clock loop. The preview substitutes Minecraft's matrix imports with equivalent uniforms; it is not an in-game capture.

The historical custom-shader pulse travels as staggered streams through individual crystal facets with a soft blue afterglow, rather than a continuous bright band. Run `tools/render_nail_shader_job.ps1 -Open` for an interactive offline preview with playback, scrubbing, turntable rotation and close-up views. The generated HTML is self-contained and works without starting Minecraft.

The embedded nail bypasses the terrain-section visibility gate for its buried tip, while retaining depth testing, model frustum culling and horizontal fading. Its camera depth range covers the entire body throughout impact and aftermath.

The portal opening audio has its own horizontal falloff: full strength through half its reach, then a smooth fade to a minimum 512-block radius (or twice the configured render distance, if larger). Portal altitude does not attenuate it. This applies to newly summoned nails received by the client; the server's entity-tracking/view-distance limit still controls which clients receive a nail. Ambient volume and the launch/removal fades still apply.

Boundary reconciliation revisits the immediate surviving layer until a full pass makes no changes, so adjacent scaffolds cannot keep each other floating using stale support distances. Revisits resume across ticks and saves under the same shared work allowance; they do not enable unrestricted survival ticks or block drops.

The boundary pass also recalculates leaf support directly: unsupported natural leaves are removed without drops, while persistent leaves and leaves with surviving support remain. This avoids cancelling vanilla's support-update tick without performing its calculation. Leaf dependencies within the immediate layer settle through the same bounded revisits.

Boundary settlement includes unsupported suspicious sand/gravel (with block-entity cleanup and no falling entities) and dehydrated vanilla coral (converted to its dead counterpart). Supported brushable blocks and hydrated coral are preserved; wall-fan orientation and waterlogging remain intact.

Heavy impact dust now spills downward from elevated strikes with a bounded gravity skirt, clipped against the captured terrain depth. Shape geometry is computed once per frame; empty ray segments skip procedural noise, and the rolling front and rising plume use three scales of cellular noise. Rendering stays at full resolution, with the existing 24-sample maximum and early opacity exit. Camera shake is sampled at camera setup on the impact presentation clock, with an immediate impulse and delayed wave, local intensity and screen-effect accessibility controls.

The 750 ms [impact sequence](nail-effects.md) opens on an ink-black field with a white burst, followed by a warm flash, expanding pressure wave and recovery through backlit dust. Fractures radiate from the projected impact position; off-screen contacts use a safe central focus. Strongest-event selection keeps overlapping impacts from stacking fullscreen passes. Local `impactMode=full|reduced|off` controls the sequence; Reduced has no threshold flashes, and Off suppresses sequence and camera shake. The HUD is composited afterward.
