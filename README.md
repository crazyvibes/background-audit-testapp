# BackgroundAudit — Example App

**A working reference for integrating [BackgroundAudit](https://github.com/crazyvibes/background-audit).**

[![Uses BackgroundAudit](https://jitpack.io/v/crazyvibes/background-audit.svg)](https://github.com/crazyvibes/background-audit)

This isn't a demo you skim — it's a real Android app that exercises every check the
library makes, on a real device, with buttons that actually flip the underlying system
state so you can watch findings appear and clear. Point at this repo when you're
integrating BackgroundAudit and want to see the whole API surface used correctly in one
place, rather than piecing it together from the library's own README snippets.

<table>
<tr>
<td align="center"><b>Samsung (One UI)</b></td>
<td align="center"><b>OPPO (ColorOS)</b></td>
</tr>
<tr>
<td><img src="docs/screenshots/samsung-audit.png" width="360" alt="Example app output on a Samsung device"></td>
<td><img src="docs/screenshots/oppo-audit.png" width="360" alt="Example app output on an OPPO device"></td>
</tr>
</table>

## What it demonstrates

- **`BackgroundAudit.inspect(context)`**, re-run on every launch and every return to the
  app — `MainActivity.kt`.
- **Every `Finding` rendered as a card**, with severity colour-coding and a "Fix" button
  wired to `finding.remediation?.settingsIntent(context)` — including the null-safe
  fallback to the app's own settings page when no resolvable screen exists.
- **A permissions/toggles panel** (`PermissionCatalog.kt`) covering every state the
  library checks — location, background location, notifications, battery optimisation,
  exact alarms, Data Saver, usage access, background restriction, location services —
  each wired to either a real system permission request or the correct settings deep
  link, so you can flip state and watch findings change live.
- **`report.toReportString()`** logged verbatim in the in-app Activity Log
  (`AppLog.kt`), so you can see the SDK's raw output alongside the card UI.

## Running it

Requires Android Studio, JDK 17, and a device or emulator.

```bash
git clone https://github.com/crazyvibes/background-audit-testapp.git
cd background-audit-testapp
./gradlew :app:installDebug
```

Or open the folder directly in Android Studio and run the `app` configuration.

## Two ways this app can be wired up

By default this app depends on the **published JitPack artifact**
(`com.github.crazyvibes:background-audit:v0.1.0`) in `app/build.gradle.kts` — the same
way any real consumer would. That's deliberate: it proves the published release actually
works, not just the source tree.

For local development against an unreleased change to the library itself, `settings.gradle.kts`
has a commented-out `includeBuild("../background-audit")` block with a matching
`dependencySubstitution`. To use it:

1. Clone [`background-audit`](https://github.com/crazyvibes/background-audit) as a
   sibling directory to this one (`includeBuild` uses a relative path).
2. Uncomment the `includeBuild` block in `settings.gradle.kts`.
3. In `app/build.gradle.kts`, comment out the JitPack dependency line and uncomment the
   local one (`io.github.crazyvibes:background-audit:0.1.0`).
4. Sync — Gradle now builds against your local source directly, no publish step, no
   version bump needed to see a change reflected.

## Related

- [BackgroundAudit](https://github.com/crazyvibes/background-audit) — the library this app exercises.
- [Published on JitPack](https://jitpack.io/#crazyvibes/background-audit)

## License

Apache 2.0
