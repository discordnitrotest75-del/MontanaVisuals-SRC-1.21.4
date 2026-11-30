# Montana 0.10.3-hwid-rc1 — START HERE

This is the complete source candidate, not a precompiled Windows release and not a bug-free certification. Read this file instead of older delivery notes. Original source layout and Gradle tooling are retained; no size padding.

## Latest fixes
- Right Shift crash: the remembered cosmetic array had six slots while the live array had seven. Opening copied seven values from six. Closing could overflow too. Both now use a shared seven-tab count and bounded, sanitized migration. The seventh wardrobe tab is restored correctly.
- Sky smoke: continuous monotonic cyclic phase, moving/billowing domain-warped layers, a working speed control, zero-speed freeze and bounded resume. Existing quality caps remain; no new sky textures or ray marching. This is an original implementation inspired by the supplied visual references, not proprietary System DLC code.
- No visible Key section or activation sidebar shortcut in the launcher dashboard. Key entry and Copy HWID exist only in installer/startup activation. A valid installed key is reused without re-entry. Expired/mismatched licenses cannot enter the launcher dashboard; live expiry enforcement and the mod feature gate remain.
- Installer requires Inno Setup 7 (your 7.1.1 is the intended target): native dark polar style plus explicit near-white fonts/checklists. The illegal notebook.Color assignments remain fixed. Additive winter sidebar/icon/admin artwork is included. Original Minecraft wallpapers, scarf texture routes and default wing designs are untouched.

## HWID: implemented, with an important migration
New keys use a signed MONTANA3 payload containing expiry, random nonce, tier and device SHA-256 hash. The hash combines Windows installation MachineGuid + SMBIOS system UUID. The Java mod and .NET launcher use the same fixed collector and hash recipe. Missing/placeholder identifiers fail closed: no portable fallback.

1. Build the entire new package on Windows, not only the installer and not with an old payload.
2. Player opens startup activation or the installer, copies their MHW1-... code, and sends it to the owner.
3. Owner imports their existing private signing key into Montana-Admin, enters the player's HWID and issues a new key.
4. Player activates once. The signed key is saved atomically and reused on the same device. A copied key fails on another normally distinct device.

MONTANA1 and MONTANA2 are deliberately rejected: existing portable keys must be reissued. Windows reinstall or changed motherboard/SMBIOS identity requires reissue. The existing production RSA public key is unchanged; no owner private key is included or needed for the tests.

This is offline pre-bound licensing, not a server-side first-redemption/revocation system, TPM attestation, or protection against a patched client/cloned or spoofed hardware IDs. Raw machine identifiers are not uploaded or stored; only a hash is copied to the owner.

## Build and verify on your Windows machine
Use the original root BUILD-RELEASE.ps1 workflow with JDK 21, .NET Framework 4.8, .NET 8 SDK (auth helper), and Inno Setup 7.1.1. Do not reuse the old .package-payload or old EXEs: the new launcher rejects a payload lacking its HWID marker/class. A full mod rebuild is required.

The full build now runs tests/release-fixes/RUN-TESTS.ps1, reads the actual Windows/SMBIOS identity in Java, and checks that the freshly built .NET launcher derives the identical HWID. A mismatch stops the friend package. The digest is not printed and temporary digest files are removed. These checks execute on your Windows build host; they have not run on this Linux sandbox.

Before distribution, build and test: successful valid-key startup; same key rejected on a second distinct PC; expired key blocked; Right Shift open/close repeatedly; all seven cosmetic tabs; animated sky modes at speeds 0/default/3; installer task labels readable at 100/125/150% scaling. Preserve a backup of your existing signing key outside this source archive.

## Actually verified here
13 dependency-free Java suites, including 217,435 menu/sky timing assertions; all 206 mod Java sources parsed with Java-21 syntax; actual paid verifier and collector compiled for Java 21; protected-policy rebuild in an isolated test-only fixture (606 production-key checks, 690 ephemeral-key checks including all 64 HWID positions, expiry, tampering, legacy rejection, saved-key activation and resource-failure paths). Test hardware is mocked only in isolated test classes, never in distributed production code. SHA-256 identity golden vector and Java/.NET collector byte parity checked.

The fragment shader was compiled as a WebGL2 translation and rendered at 12 modes: smoke movement and bounded loop seams passed. This is NOT a Minecraft/Iris/NVIDIA or original desktop-GLSL driver test. All 30 recorded original assets retain their original hashes. Logs are in delivery/release-checks.

Not executed here: C# compilation/runtime, real Windows hardware collection, Inno compilation/UI, full Fabric build of this revision, real-game/Iris rendering, or activation on two physical PCs. Do not describe this source candidate as a fully tested Windows/game release or promise no bugs.

## Other messages in your log
The Right Shift fatal error is the Montana array-copy mismatch, not Sodium's optional reeses-sodium-options recommendation. Microsoft/Realms HTTP 401 is a separate account/session problem: refresh/re-sign into the Microsoft account; do not bypass authentication. Other mod refmap/conflict warnings are not the supplied fatal ClickGui stack trace.

## Earlier requests that are not completed by this candidate
True 10-character online configuration sharing, authenticated remote Montana-user badges, an authoritative FunTime-specific calibration, and a complete CS-quality knife model/audio/animation overhaul remain incomplete. No fake sharing codes or remote badges are presented as implemented. Earlier partial visual/cosmetic fixes are preserved.
