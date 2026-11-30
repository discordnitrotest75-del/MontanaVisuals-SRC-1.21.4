HISTORICAL NOTES — superseded by START-HERE-HWID-RELEASE.md for current licensing, navigation, tests and release status.

# MontanaVisuals — corrected full source

**Read `delivery/REQUEST-AUDIT.md` before building or distributing.** This is a development source package, not a verified finished release. The online/HWID requests and complete knife overhaul are still incomplete and are explicitly identified there.

## Preservation correction

Original scarf rendering, wallpaper artwork, original default wings and saved wallpaper selections are preserved. New scarf/wings/outerwear are explicit optional choices. Installer text is near-white; launcher activation is visible. Model attachment correction changes pose transforms, not skin UVs or original cosmetic textures.

`delivery/PRESERVED-ORIGINAL-ASSETS.json` records the original input hashes. Run `python project/tests/preservation/AssetPreservationTest.py` from a system with Python to verify them. Optional blue assets are under `art/optional/`; they do not replace default wallpapers.

## Contents and build

Original `Montana-Atmosphere-Update/` structure, complete authored source/resources, launcher/owner tools/installer scripts and recovered Gradle 8.12.1 tooling. The newer input wins overlapping paths; the larger prior archive supplied tooling rather than different shared authored files. See `delivery/MERGE-REPORT.json`.

Use JDK 21 for Minecraft 1.21.4/Fabric builds, not this sandbox's JDK 25. Follow the original project build scripts; rebuild the mod, launcher payload, protection stage, Windows launcher and Inno installer together. Do not reuse an old embedded payload as though it contained these source changes. No stale generated EXE/DLL is provided as a new build, and no owner signing private key is included.

`delivery/test-results/summary.json` and logs state exactly what was tested. All new rendering, GUI, sound and runtime mixin behavior still require testing in the game/Windows target environments.

This archive is intentionally kept below 200,000,000 bytes as a conservative delivery budget. The user did not specify a numeric cap. Build caches, generated outputs and artificial padding are excluded; source and required Gradle tooling are retained.
