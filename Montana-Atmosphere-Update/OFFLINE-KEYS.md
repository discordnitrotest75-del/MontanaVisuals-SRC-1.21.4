CURRENT RELEASE: mandatory installer key page + canonical saved-key gate + Minecraft winter artwork. Read KEY-AND-WINTER-README.md and START-HERE.txt first.

# Restored offline signed keys

The owner tool now issues the old portable MONTANA2 key format using your existing signing identity. Installer, launcher and mod verify signatures locally. No activation service, ActivationUrl, hardware fingerprint, registration or installation ID is required. Build-RELEASE.bat no longer requests an endpoint.

Enter a valid owner-issued key once. It is saved only in game/montana/license.key and reused offline, without runtime expiry. Normal uninstall removes that file. launcher.cfg no longer saves or restores a second key. Worlds/accounts/settings remain unchanged. After reinstall the same signed key can be entered again.

Older signed MONTANA1/MONTANA2 keys and MONTANA4 tickets are accepted locally. Signed MONTANA3/MONTANA5 receipts may migrate as local keys: their old binding fields are ignored. Historical dates are not runtime expiry, matching the requested activation-until-uninstall behavior. Unknown formats, invalid tiers and bad signatures are still rejected.

Portable offline keys can be copied/reused. Global single-use, remote revocation and preventing transfer cannot be enforced by this design. Microsoft login and game/build dependency downloads still need internet for their usual purposes, not for key validation.

All implemented Cosmetics, hand-toggle and earlier knife source revisions remain. The complete new reference redesign is still pending. This is source, not newly compiled binaries. Rebuild with your original signing identity, JDK21 and required Windows .NET/Inno tools. No production private key was used here. Windows C#/Inno and full game testing are not claimed.
