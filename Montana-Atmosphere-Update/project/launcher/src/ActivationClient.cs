using System;
namespace MontanaLauncher {
 // Compatibility name only: local signed-key validation; no network or identity collection.
 static class ActivationClient {
  internal static string Resolve(string text){var key=LicenseKey.Check(text);if(!key.Ok)throw new InvalidOperationException(key.Message);return key.Clean;}
 }
}
