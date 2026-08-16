package io.github.crazyvibes.backgroundaudit.testapp

import android.Manifest
import android.app.ActivityManager
import android.app.AlarmManager
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

internal fun Context.hasPermission(permission: String): Boolean =
    checkPermission(permission, android.os.Process.myPid(), android.os.Process.myUid()) ==
        PackageManager.PERMISSION_GRANTED

internal enum class RowStatus(val display: String) {
    GRANTED("Granted"),
    DENIED("Denied"),
}

/** How a row is acted on: a direct system permission dialog, or a settings screen when
 * Android has no programmatic grant/revoke API for that state. */
internal sealed interface RowAction {
    data class RequestPermissions(val permissions: Array<String>) : RowAction
    data class OpenSettings(val intentProvider: (Context) -> Intent) : RowAction
}

/** One entry in the "Permissions & toggles" panel. */
internal data class PermissionRow(
    val label: String,
    val minSdk: Int = 0,
    val actionLabel: String,
    val status: (Context) -> RowStatus,
    val action: RowAction,
)

internal fun permissionCatalog(): List<PermissionRow> = listOf(
    PermissionRow(
        label = "Location (fine + coarse)",
        actionLabel = "Request",
        status = { ctx ->
            if (ctx.hasPermission(Manifest.permission.ACCESS_FINE_LOCATION) ||
                ctx.hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
            ) {
                RowStatus.GRANTED
            } else {
                RowStatus.DENIED
            }
        },
        action = RowAction.RequestPermissions(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
        ),
    ),
    PermissionRow(
        label = "Background location",
        minSdk = Build.VERSION_CODES.Q,
        actionLabel = "Request",
        status = { ctx ->
            if (ctx.hasPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) RowStatus.GRANTED else RowStatus.DENIED
        },
        action = RowAction.RequestPermissions(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION)),
    ),
    PermissionRow(
        label = "Notifications",
        minSdk = Build.VERSION_CODES.TIRAMISU,
        actionLabel = "Request",
        status = { ctx ->
            if (ctx.hasPermission(Manifest.permission.POST_NOTIFICATIONS)) RowStatus.GRANTED else RowStatus.DENIED
        },
        action = RowAction.RequestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS)),
    ),
    PermissionRow(
        label = "Battery optimisation exemption",
        minSdk = Build.VERSION_CODES.M,
        actionLabel = "Request exemption",
        status = { ctx ->
            val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
            if (pm.isIgnoringBatteryOptimizations(ctx.packageName)) RowStatus.GRANTED else RowStatus.DENIED
        },
        action = RowAction.OpenSettings { ctx ->
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}"))
        },
    ),
    PermissionRow(
        label = "Exact alarms",
        minSdk = Build.VERSION_CODES.S,
        actionLabel = "Request",
        status = { ctx ->
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (am.canScheduleExactAlarms()) RowStatus.GRANTED else RowStatus.DENIED
        },
        action = RowAction.OpenSettings { ctx ->
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))
        },
    ),
    PermissionRow(
        label = "Data Saver (unrestricted data)",
        minSdk = Build.VERSION_CODES.N,
        actionLabel = "Request unrestricted",
        status = { ctx ->
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            if (cm.restrictBackgroundStatus == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED) {
                RowStatus.DENIED
            } else {
                RowStatus.GRANTED
            }
        },
        action = RowAction.OpenSettings { ctx ->
            Intent(
                Settings.ACTION_IGNORE_BACKGROUND_DATA_RESTRICTIONS_SETTINGS,
                Uri.parse("package:${ctx.packageName}"),
            )
        },
    ),
    PermissionRow(
        label = "Usage access",
        actionLabel = "Open settings",
        status = { ctx ->
            val aom = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val mode = aom.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),
                ctx.packageName,
            )
            if (mode == AppOpsManager.MODE_ALLOWED) RowStatus.GRANTED else RowStatus.DENIED
        },
        action = RowAction.OpenSettings { Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS) },
    ),
    PermissionRow(
        label = "Background restriction",
        minSdk = Build.VERSION_CODES.P,
        actionLabel = "Open app settings",
        status = { ctx ->
            val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            if (am.isBackgroundRestricted) RowStatus.DENIED else RowStatus.GRANTED
        },
        action = RowAction.OpenSettings { ctx ->
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", ctx.packageName, null))
        },
    ),
    PermissionRow(
        label = "Location services (system-wide)",
        actionLabel = "Open settings",
        status = { ctx ->
            val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val enabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lm.isLocationEnabled
            } else {
                @Suppress("DEPRECATION")
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
            }
            if (enabled) RowStatus.GRANTED else RowStatus.DENIED
        },
        action = RowAction.OpenSettings { Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS) },
    ),
)
