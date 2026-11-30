# Required admin key + Minecraft winter artwork

## Required activation
The installer ALWAYS shows a key-entry page, including reinstalls and updates; it no longer skips it by finding an older license file. Enter the full user key issued by YOUR Montana Admin panel, not its private XML. Empty, corrupted or unsigned keys cannot continue. Verification is local; there is no HWID, installation-ID binding or activation service.

After successful installation the launcher validates game/montana/license.key on startup, during its existing monitor and again before game launch. A valid saved key avoids repeat prompts on ordinary launcher starts. A missing, deleted or corrupt file brings back activation and blocks game launch; a key cached only in Settings cannot authorize launch. Normal uninstall removes the license. The existing owner signing identity and signature checks are preserved. Portable offline keys are reusable, not globally single-use.

## Winter backgrounds
New original Minecraft-style snowy village artwork is bundled offline in the launcher, game title menu, admin panel and installer. Fixed 16:9 crop, no stretch. Existing custom wallpaper files remain; the launcher defaults migrate to the new winter background. Custom images can still be selected. No videos or per-frame image decoding added. Unrelated game visuals and project source paths remain unchanged.

## Build THIS version
Extract into a NEW folder, for example C:\Montana. Run BUILD-RELEASE.bat with JDK21 and the required Windows build tools. Issue a user key with the freshly built Release/Owner/Montana-Admin.exe using your EXISTING private XML, then test the NEW Release/ForFriend/Montana-Setup.exe. Do not launch an EXE from an older ZIP.

This source archive deliberately excludes stale generated launchers, installers, admin EXEs, test output and Gradle caches so an old executable cannot masquerade as the repair. The source/build hierarchy and required tools/payload dependencies are preserved; full build rebuilds the mod first. No newly compiled Windows binaries are claimed.

## Checks
Java signature/lifecycle fixture tests and Java 21 syntax parsing were run here. The included RUN-KEY-GATE-TESTS.ps1 compiles the actual C# verifier and actual activation gate in an isolated test harness with ephemeral fixtures, then checks fresh, activated, restart, missing/deleted/corrupt keys and invalid signatures. It is now run during the Windows build, but has NOT been executed here (no Windows/.NET compiler). Tests do not use your private signing key, real licenses or player data. Full installation and Minecraft runtime still need Windows testing.
