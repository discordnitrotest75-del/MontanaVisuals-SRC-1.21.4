CURRENT MODE: offline owner-signed keys only. No activation service, HWID or installation ID. OFFLINE-KEYS.md supersedes earlier online-activation instructions below.

# MontanaVisuals — source update, not a verified playable release

## Requested changes
- Small previews now appear in Cosmetics, beside the existing choice labels. The sky/Atmosphere menu and shaders are unchanged.
- 72 static thumbnails were rendered from Montana's own accessory, cape, wing and knife geometry/textures and sampled emote poses. “None” retains the X icon. A single cached 1024×864 atlas is used; no 3D models are rendered for menu previews each frame. The existing 4-column grid, scrolling, equip callbacks, labels and hit regions are retained.
- Cosmetics → Weapons now includes a compact `Руки: ВКЛ / ВЫКЛ` indicator/button. The same option is in Knife Skins settings as `Показывать руки с ножом`. It is saved by the existing configuration system. The global Custom Hand hide control still takes precedence; offhand items are not suppressed.
- Enabled knife hands use the native skinned arm-render path, not a hardcoded replacement mesh. Compatible 3D-skin mods may extend that path; actual compatibility must be tested. Karambit inspection twirls keep the wrist from performing a full revolution with the ring. Hand/weapon grip alignment still requires in-game review, especially after custom offset/rotation/scale changes.
- Knife curves retain the existing authored draw/inspect/slash/stab timing and smooth state blending. The optimization removes per-sample float[8] allocations, validates speed values and uses monotonic elapsed-time progress rather than per-frame increments. This does NOT establish an FPS guarantee or prove a match to both videos.
- The original procedural karambit curve and ring segmentation were modestly refined toward the curved ring-grip silhouette visible in the MP4 reference. Existing skins and independently hinged butterfly handles are preserved. This is an original approximation, not imported competitor models or an exact replica.
- First activation is one-time per random installation ID, without HWID collection or runtime expiry. See activation-service/DEPLOYMENT.md. An existing HTTPS service must be upgraded and new keys issued when migrating legacy users.

## What was actually checked
- 13 activation-service tests passed.
- Java installation identity and signed-receipt lifecycle checks passed: non-expiry, signature/tamper rejection, offline persistence, missing/deleted/mismatched ID rejection and production-key isolation.
- KnifeVisualsTest passed: finite/continuous animation samples, all model/skin meshes and butterfly parts, saved hand preference and clock/speed edge cases.
- 360,036 samples matched the pre-optimization animation curves exactly. Therefore this is a timing-preserving optimization, not a claim that all reference choreography was recreated.
- 217,435 menu/sky math assertions passed, and Java 21 syntax parsing passed for 213 source files.
- The generated thumbnail sheets were visually reviewed and front/back view errors corrected. These are offline model renders, not in-game screenshots.

## Unfinished validation and reference limitation
The MP4 reference could be inspected. Previewing the MOV reference was blocked, so its exact choreography and 3D-skin behavior could not be reviewed. Provide an accessible replacement clip or timestamps/stills for exact matching.

A full offline Fabric build was attempted but failed before compilation because the available Java 25 runtime is incompatible with the bundled Gradle/Groovy (`Unsupported class file major version 69`). Targeted Java type checking was also attempted but is blocked by absent LWJGL/JOML/Mixin dependencies. Use the project's required JDK 21 and let Gradle resolve the actual dependencies. No dependencies were replaced with fake runtime classes.

Windows C#/.NET and Inno compilation, Minecraft startup, real 3D-skin integration, hand/knife grip alignment, FPS/frame pacing and visual matching are NOT verified. This source patch must not be advertised as error-free or fully functional before those checks pass.

## Applying / building
The full source ZIP preserves every original path. The small patch ZIP mirrors the same folder hierarchy: overlay its contents on the original extracted archive. No existing files are deleted. Read the changed-files manifest before applying.

All prebuilt EXEs/JARs in the full source archive remain the ORIGINAL HWID-era binaries, deliberately preserved rather than misrepresented as rebuilt software. DO NOT DISTRIBUTE OR RUN THEM AS THE UPDATED VERSION. Build everything fresh with the existing scripts and the original owner signing identity. The pre-existing hardcoded mod-version mismatch in project/BUILD-NEXT.ps1 was corrected to read gradle.properties.

On Windows, run project/tests/release-fixes/RUN-TESTS.ps1 with JDK 21, then the full BUILD-RELEASE.ps1 pipeline. Review activation-service/DEPLOYMENT.md before deploying. The optional atlas generator is project/tests/release-fixes/generate-cosmetic-previews.py and requires a JDK with its compiler module, Python, NumPy and Pillow; the generated atlas is already included.

## Required in-game acceptance checks
1. Open every Cosmetics category at small/default/high GUI scales; check thumbnails, clipping, scrolling and equip/unequip.
2. Toggle knife hands from Weapons and settings, restart, and confirm persistence. Confirm the knife stays visible when only its hand option is off. Verify global Custom Hand behavior and offhand items remain unchanged.
3. Test default and slim player skins plus the intended 3D-skin mod with sleeves on/off, left/right main arm, shader/resource packs and invisibility/spectator states. Native hooks do not establish compatibility automatically.
4. Check hand/weapon alignment and ring/hinge pivots for every knife while drawing, inspecting, attacking, switching items, changing skin and returning from a menu. Test custom position/rotation/scale controls.
5. Capture frame times at 30/60/144+ FPS, not only average FPS, with 3D skins enabled. Compare the accessible reference clip side-by-side and refine poses if required.
6. Perform first key redemption, offline restart, an in-place update, normal uninstall and fresh reinstall using a staging activation service. Reusing an old key on a new installation must fail without deleting worlds/accounts.
