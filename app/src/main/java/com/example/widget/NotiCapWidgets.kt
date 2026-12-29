package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.widget.CustomWidgetSpec
import com.example.data.widget.WidgetColorTheme
import com.example.data.widget.WidgetLiveSnapshot
import com.example.data.widget.WidgetMetricFocus
import com.example.data.widget.WidgetShape
import com.example.data.widget.WidgetStateStore
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object WidgetShapeRenderer {

    /**
     * Renders a crisp Pixel Material 3 Expressive widget silhouette (Circle, scalloped Cloud,
     * or rounded Pill Card) directly to a Bitmap for RemoteViews so every Android launcher
     * shows the exact shape cleanly.
     */
    fun renderBitmap(
        spec: CustomWidgetSpec,
        snapshot: WidgetLiveSnapshot,
        overrideShape: WidgetShape? = null,
    ): Bitmap {
        val shape = overrideShape ?: spec.shape
        val width = if (shape == WidgetShape.CIRCLE) 420 else 640
        val height = 420
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.colorTheme.bgColorArgb
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.colorTheme.accentColorArgb
            alpha = 46
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.colorTheme.accentColorArgb
            style = Paint.Style.FILL
        }
        val cx = width / 2f
        val cy = height / 2f

        val path = when (shape) {
            WidgetShape.CIRCLE -> buildScallopedBadgePath(cx, cy, radius = min(width, height) * 0.44f, lobes = 12, depth = 14f)
            WidgetShape.CLOUD -> buildCloudPath(width.toFloat(), height.toFloat())
            WidgetShape.PILL_CARD -> Path().apply {
                addRoundRect(
                    RectF(20f, 34f, width - 20f, height - 34f),
                    88f,
                    88f,
                    Path.Direction.CW,
                )
            }
        }
        canvas.drawPath(path, bgPaint)
        canvas.drawPath(path, strokePaint)

        // Subtle decorative highlight orb
        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            alpha = 85
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx + width * 0.18f, cy - height * 0.18f, 44f, orbPaint)

        val (primaryMetric, metricUnit) = when (spec.metricFocus) {
            WidgetMetricFocus.HELD_TODAY -> "${snapshot.heldToday}" to "held today"
            WidgetMetricFocus.FOCUS_TIMER -> if (snapshot.focusActive) snapshot.focusLabel to "focus left" else "Calm" to if (snapshot.masterEnabled) "guard on" else "paused"
            WidgetMetricFocus.BATTERY_RAM -> {
                val bat = if (snapshot.batteryPercent >= 0) "${snapshot.batteryPercent}%" else "—"
                val ram = "${"%.0f".format(Locale.US, snapshot.ramSavedKb)} KB"
                bat to "$ram saved"
            }
            WidgetMetricFocus.TOP_APP -> "${snapshot.topAppCount}" to snapshot.topAppName.take(16)
        }

        // Badge pill at top center
        if (spec.showStatusBadge) {
            val badgeText = if (snapshot.masterEnabled) spec.title.uppercase(Locale.US) else "PAUSED"
            val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = spec.colorTheme.onAccentColorArgb
                textSize = 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val pillW = (badgeTextPaint.measureText(badgeText) + 46f).coerceAtMost(width * 0.72f)
            val pillTop = if (shape == WidgetShape.CLOUD) 88f else 76f
            val pillRect = RectF(cx - pillW / 2f, pillTop, cx + pillW / 2f, pillTop + 44f)
            canvas.drawRoundRect(pillRect, 22f, 22f, badgePaint)
            canvas.drawText(
                badgeText.take(18),
                cx,
                pillRect.centerY() + 9f,
                badgeTextPaint,
            )
        }

        // Main Hero Value
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.colorTheme.accentColorArgb
            textSize = if (primaryMetric.length >= 5) 74f else 108f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(primaryMetric, cx, cy + 36f, valuePaint)

        // Metric label
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.colorTheme.onBgColorArgb
            textSize = 31f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(metricUnit, cx, cy + 84f, labelPaint)

        // Subtle footer caption
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.colorTheme.onBgColorArgb
            alpha = 175
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val subY = if (shape == WidgetShape.CLOUD) cy + 124f else cy + 122f
        canvas.drawText(spec.subtitle.take(24), cx, subY, subPaint)

        return bitmap
    }

    private fun buildScallopedBadgePath(
        cx: Float,
        cy: Float,
        radius: Float,
        lobes: Int,
        depth: Float,
    ): Path {
        val path = Path()
        val steps = 120
        for (i in 0..steps) {
            val angle = (2.0 * PI * i) / steps
            val r = radius + (sin(angle * lobes) * depth).toFloat()
            val x = cx + (cos(angle) * r).toFloat()
            val y = cy + (sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    private fun buildCloudPath(width: Float, height: Float): Path {
        val path = Path()
        // Smooth organic Pixel-style cloud made from overlapping circles/pill
        path.addRoundRect(RectF(66f, 138f, width - 66f, height - 56f), 110f, 110f, Path.Direction.CW)
        path.addCircle(176f, 198f, 122f, Path.Direction.CW)
        path.addCircle(width / 2f, 162f, 142f, Path.Direction.CW)
        path.addCircle(width - 176f, 198f, 122f, Path.Direction.CW)
        path.fillType = Path.FillType.WINDING
        return path
    }
}

abstract class BaseNotiCapWidgetProvider(
    private val overrideShape: WidgetShape? = null,
    private val fallbackColorTheme: WidgetColorTheme? = null,
) : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val baseSpec = WidgetStateStore.loadSpec(context)
        val spec = if (fallbackColorTheme != null && overrideShape != null) {
            baseSpec.copy(shape = overrideShape, colorTheme = fallbackColorTheme)
        } else if (overrideShape != null) {
            baseSpec.copy(shape = overrideShape)
        } else {
            baseSpec
        }
        val snapshot = WidgetStateStore.loadLiveSnapshot(context)
        val bitmap = WidgetShapeRenderer.renderBitmap(spec, snapshot, overrideShape)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            overrideShape?.ordinal ?: 99,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_noticap_surface).apply {
                setImageViewBitmap(R.id.widget_canvas_image, bitmap)
                setOnClickPendingIntent(R.id.widget_root, pi)
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}

class NotiCapCircleWidgetProvider : BaseNotiCapWidgetProvider(
    overrideShape = WidgetShape.CIRCLE,
    fallbackColorTheme = null,
)

class NotiCapCloudWidgetProvider : BaseNotiCapWidgetProvider(
    overrideShape = WidgetShape.CLOUD,
    fallbackColorTheme = null,
)

class NotiCapCustomWidgetProvider : BaseNotiCapWidgetProvider(
    overrideShape = null,
    fallbackColorTheme = null,
)

object NotiCapWidgetUpdater {
    fun refreshAll(context: Context) {
        val mgr = AppWidgetManager.getInstance(context) ?: return
        listOf(
            NotiCapCircleWidgetProvider::class.java,
            NotiCapCloudWidgetProvider::class.java,
            NotiCapCustomWidgetProvider::class.java,
        ).forEach { cls ->
            val component = ComponentName(context, cls)
            val ids = mgr.getAppWidgetIds(component)
            if (ids != null && ids.isNotEmpty()) {
                val intent = Intent(context, cls).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}

object WidgetPinHelper {
    fun pinToHomeScreen(context: Context, shape: WidgetShape?): String {
        val mgr = AppWidgetManager.getInstance(context)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !mgr.isRequestPinAppWidgetSupported) {
            return "Long-press your Home screen and choose Widgets → NotiCap Next."
        }
        val providerClass = when (shape) {
            WidgetShape.CIRCLE -> NotiCapCircleWidgetProvider::class.java
            WidgetShape.CLOUD -> NotiCapCloudWidgetProvider::class.java
            else -> NotiCapCustomWidgetProvider::class.java
        }
        val component = ComponentName(context, providerClass)
        val ok = runCatching { mgr.requestPinAppWidget(component, null, null) }.getOrDefault(false)
        return if (ok) {
            "Confirm the widget on your Home screen."
        } else {
            "Long-press your Home screen and pick NotiCap Next under Widgets."
        }
    }
}
