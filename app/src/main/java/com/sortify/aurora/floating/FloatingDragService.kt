package com.sortify.aurora.floating

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ClipData
import android.content.ClipDescription
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import kotlin.math.abs
import android.media.ThumbnailUtils
import android.text.TextUtils
import android.text.format.DateFormat
import android.text.format.Formatter
import android.util.LruCache
import android.util.Size
import android.widget.FrameLayout
import android.widget.ImageView
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.webkit.MimeTypeMap
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import com.sortify.aurora.R
import java.io.File
import java.util.Date
import java.util.concurrent.Executors

class FloatingDragService : Service() {
    private var root: LinearLayout? = null
    private var expanded = true
    private val selected = linkedSetOf<String>()
    private lateinit var params: WindowManager.LayoutParams
    private var scroller: HorizontalScrollView? = null
    private var scrollPosition = 0
    private val thumbs = LruCache<String, Bitmap>(40)
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(com.sortify.aurora.util.AppLocale.wrap(newBase))
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startInForeground()
        if (intent?.action == ACTION_STOP || !Settings.canDrawOverlays(this)) {
            queue.clear()
            stopSelf()
            return START_NOT_STICKY
        }
        intent?.getStringArrayListExtra(EXTRA_PATHS)?.forEach { if (it !in queue) queue.add(it) }
        expanded = true
        if (root == null) attach()
        render(animate = true)
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        queue.clear()
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        worker.shutdownNow()
        root?.let { getSystemService(WindowManager::class.java).removeView(it) }
        root = null
        super.onDestroy()
    }

    private fun startInForeground() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.float_title), NotificationManager.IMPORTANCE_LOW)
        )
        val stop = PendingIntent.getService(
            this, 0, Intent(this, javaClass).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_sortify)
            .setContentTitle(getString(R.string.float_title))
            .addAction(Notification.Action.Builder(null, getString(R.string.float_close), stop).build())
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun attach() {
        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(8)
        }
        val view = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        getSystemService(WindowManager::class.java).addView(view, params)
        root = view
    }

    private fun render(animate: Boolean = false) {
        val view = root ?: return
        scrollPosition = scroller?.scrollX ?: scrollPosition
        scroller = null
        view.removeAllViews()
        view.background = shape(colors.surface, if (expanded) 28 else 26, colors.outline)
        if (expanded) expandedContent(view) else view.addView(pill())
        if (animate) {
            view.alpha = 0f
            view.scaleX = 0.82f
            view.scaleY = 0.82f
            view.pivotY = 0f
            view.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setDuration(260).setInterpolator(OvershootInterpolator(0.9f)).start()
        }
    }

    private fun expandedContent(view: LinearLayout) {
        val width = minOf(resources.displayMetrics.widthPixels - dp(32), dp(400))
        val grabber = View(this).apply { background = shape(colors.outline, 2, colors.outline) }
        view.addView(grabber, LinearLayout.LayoutParams(dp(36), dp(4)).apply { topMargin = dp(2) })
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val now = Date()
        val stamp = DateFormat.getMediumDateFormat(this).format(now) + "  " + DateFormat.getTimeFormat(this).format(now)
        val title = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(text(getString(R.string.float_shelf), colors.text, 16f).apply { gravity = Gravity.START })
            addView(text(stamp, colors.muted, 11f).apply { gravity = Gravity.START })
        }
        makeHandle(title) {}
        makeHandle(grabber) {}
        header.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        if (queue.isNotEmpty()) {
            header.addView(icon(R.drawable.ic_shelf_clear, R.string.float_clear, colors.accent) {
                queue.clear()
                render()
            })
        }
        header.addView(icon(R.drawable.ic_shelf_collapse, R.string.float_collapse, colors.text) {
            expanded = false
            render(animate = true)
        })
        header.addView(icon(R.drawable.ic_shelf_close, R.string.float_close, colors.text) {
            queue.clear()
            stopSelf()
        })
        view.addView(header, LinearLayout.LayoutParams(width, -2))
        view.addView(if (queue.isEmpty()) emptyZone() else shelf(), LinearLayout.LayoutParams(width, dp(132)))
    }

    private fun pill(): View {
        val content = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(48)
            setPadding(dp(14), 0, dp(8), 0)
        }
        val image = ImageView(this).apply {
            setImageResource(R.drawable.ic_shelf_inbox)
            setColorFilter(colors.accent)
        }
        content.addView(image, LinearLayout.LayoutParams(dp(24), dp(24)))
        content.addView(text(getString(R.string.float_shelf), colors.text, 14f).apply { setPadding(dp(8), 0, dp(10), 0) })
        val badge = text(queue.size.toString(), colors.onAccent, 13f).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, this@FloatingDragService.colors.gradient).apply {
                cornerRadius = dp(14).toFloat()
            }
            minWidth = dp(28)
            minHeight = dp(28)
        }
        content.addView(badge)
        makeHandle(content) {
            expanded = true
            render(animate = true)
        }
        return content
    }

    private fun makeHandle(handle: View, onTap: () -> Unit) {
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var startX = 0f
        var startY = 0f
        var originX = 0
        var originY = 0
        var moved = false
        handle.setOnClickListener { onTap() }
        handle.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    startY = event.rawY
                    originX = params.x
                    originY = params.y
                    moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - startX
                    val dy = event.rawY - startY
                    if (moved || abs(dx) > slop || abs(dy) > slop) {
                        moved = true
                        val screen = resources.displayMetrics
                        params.x = (originX + dx.toInt()).coerceIn(-screen.widthPixels / 2, screen.widthPixels / 2)
                        params.y = (originY + dy.toInt()).coerceIn(0, screen.heightPixels - dp(96))
                        root?.let { getSystemService(WindowManager::class.java).updateViewLayout(it, params) }
                    }
                }
                MotionEvent.ACTION_UP -> if (!moved) v.performClick()
            }
            true
        }
    }

    private fun icon(image: Int, label: Int, tint: Int, onClick: () -> Unit) = ImageView(this).apply {
        setImageResource(image)
        setColorFilter(tint)
        contentDescription = getString(label)
        scaleType = ImageView.ScaleType.CENTER
        layoutParams = LinearLayout.LayoutParams(dp(44), dp(48))
        setOnClickListener { onClick() }
    }

    private fun emptyZone() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        background = GradientDrawable().apply {
            cornerRadius = dp(18).toFloat()
            setStroke(dp(1), this@FloatingDragService.colors.outline, dp(6).toFloat(), dp(4).toFloat())
        }
        addView(ImageView(context).apply { setImageResource(R.drawable.ic_shelf_inbox) }, LinearLayout.LayoutParams(dp(40), dp(40)))
        addView(text(getString(R.string.float_empty), colors.text, 14f))
        addView(text(getString(R.string.float_hint), colors.muted, 12f))
    }

    private fun shelf(): View {
        val row = LinearLayout(this)
        queue.forEach { row.addView(tile(it)) }
        val list = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
            addOnLayoutChangeListener(object : View.OnLayoutChangeListener {
                override fun onLayoutChange(v: View, l: Int, t: Int, r: Int, b: Int, ol: Int, ot: Int, or: Int, ob: Int) {
                    v.scrollTo(scrollPosition, 0)
                    v.removeOnLayoutChangeListener(this)
                }
            })
        }
        scroller = list
        return LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(icon(R.drawable.ic_shelf_left, R.string.float_previous, colors.muted) { list.smoothScrollBy(-list.width, 0) }, LinearLayout.LayoutParams(dp(32), dp(48)))
            addView(list, LinearLayout.LayoutParams(0, -2, 1f))
            addView(icon(R.drawable.ic_shelf_right, R.string.float_next, colors.muted) { list.smoothScrollBy(list.width, 0) }, LinearLayout.LayoutParams(dp(32), dp(48)))
        }
    }

    private fun tile(path: String): View {
        val file = File(path)
        val picture = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(if (file.isDirectory) R.drawable.ic_shelf_folder else R.drawable.ic_shelf_file)
        }
        loadThumbnail(file, picture)
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(6), dp(6), dp(6), dp(6))
            fun mark() {
                background = if (path in selected) shape(this@FloatingDragService.colors.selected, 16, this@FloatingDragService.colors.accent) else null
            }
            mark()
            addView(picture, LinearLayout.LayoutParams(dp(56), dp(64)))
            addView(text(file.name, colors.text, 12f))
            val detail = if (!file.exists()) getString(R.string.marks_missing)
            else if (file.isDirectory) getString(R.string.float_folder)
            else Formatter.formatShortFileSize(context, file.length())
            addView(text(detail, colors.muted, 11f))
            setOnClickListener {
                if (!selected.remove(path)) selected.add(path)
                mark()
                scaleX = 0.92f
                scaleY = 0.92f
                animate().scaleX(1f).scaleY(1f).setDuration(180).setInterpolator(DecelerateInterpolator()).start()
            }
            setOnLongClickListener { drag(this, path) }
        }
        return FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(12) }
            addView(column, FrameLayout.LayoutParams(dp(92), -2))
            val remove = text("×", colors.text, 14f).apply {
                background = shape(colors.chip, 14, colors.outline)
                contentDescription = getString(R.string.float_remove)
                setOnClickListener {
                    queue.remove(path)
                    render()
                }
            }
            addView(remove, FrameLayout.LayoutParams(dp(28), dp(28), Gravity.TOP or Gravity.END))
        }
    }

    private fun loadThumbnail(file: File, target: ImageView) {
        val type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: return
        if (file.isDirectory || !(type.startsWith("image/") || type.startsWith("video/"))) return
        thumbs.get(file.path)?.let {
            target.setImageBitmap(it)
            return
        }
        worker.execute {
            val bitmap = runCatching {
                val size = Size(dp(64), dp(64))
                if (type.startsWith("image/")) ThumbnailUtils.createImageThumbnail(file, size, null)
                else ThumbnailUtils.createVideoThumbnail(file, size, null)
            }.getOrNull() ?: return@execute
            thumbs.put(file.path, bitmap)
            main.post { target.setImageBitmap(bitmap) }
        }
    }

    private fun drag(view: View, pressed: String): Boolean {
        val paths = if (pressed in selected) selected.toList() else listOf(pressed)
        if (paths.any { File(it).isDirectory }) {
            Toast.makeText(this, R.string.float_folder_unsupported, Toast.LENGTH_LONG).show()
            return true
        }
        val files = paths.map(::File).filter { it.isFile }
        if (files.size != paths.size) {
            Toast.makeText(this, R.string.float_missing, Toast.LENGTH_SHORT).show()
            return true
        }
        val uris = files.map { FileProvider.getUriForFile(this, "$packageName.fileprovider", it) }
        val types = files.map {
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(it.extension.lowercase())
                ?: "application/octet-stream"
        }
        val data = ClipData(
            ClipDescription("Sortify", types.distinct().toTypedArray()),
            ClipData.Item(uris.first())
        )
        uris.drop(1).forEach { data.addItem(ClipData.Item(it)) }
        val started = view.startDragAndDrop(
            data,
            View.DragShadowBuilder(view),
            null,
            View.DRAG_FLAG_GLOBAL or View.DRAG_FLAG_GLOBAL_URI_READ
        )
        com.sortify.aurora.engine.AppLog.result("drag ${paths.joinToString()}", started)
        if (started) {
            expanded = false
            root?.let { panel -> for (child in 0 until panel.childCount) panel.getChildAt(child).visibility = View.GONE }
            main.post {
                root?.let { panel ->
                    panel.background = shape(colors.surface, 26, colors.outline)
                    panel.addView(pill())
                }
            }
        }
        return true
    }

    private val colors: Palette
        get() {
            val mode = getSharedPreferences("settings", Context.MODE_PRIVATE).getString("theme_mode", "DARK")
            val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            val dark = mode == "DARK" || (mode == "SYSTEM" && night == Configuration.UI_MODE_NIGHT_YES)
            return if (dark) DARK else LIGHT
        }

    private fun text(value: String, color: Int, size: Float) = TextView(this).apply {
        text = value
        setTextColor(color)
        textSize = size
        gravity = Gravity.CENTER
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        setPadding(dp(4), dp(2), dp(4), dp(2))
    }

    private fun button(value: String, color: Int, onClick: () -> Unit) = text(value, color, 15f).apply {
        minWidth = dp(44)
        minHeight = dp(48)
        setOnClickListener { onClick() }
    }

    private fun shape(color: Int, radius: Int, stroke: Int) = GradientDrawable().apply {
        setColor(color)
        setStroke(dp(1), stroke)
        cornerRadius = dp(radius).toFloat()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private class Palette(
        val surface: Int,
        val chip: Int,
        val selected: Int,
        val outline: Int,
        val text: Int,
        val muted: Int,
        val accent: Int,
        val onAccent: Int,
        val gradient: IntArray
    )

    companion object {
        private fun rgb(value: Long) = value.toInt()
        private val DARK = Palette(
            rgb(0xF50A0B10), rgb(0xFF1A1D27), rgb(0xFF1E3A5F), rgb(0xFF33415C), rgb(0xFFF1F5F9),
            rgb(0xFF94A3B8), rgb(0xFF93C5FD), rgb(0xFF0B1220),
            intArrayOf(rgb(0xFFBFDBFE), rgb(0xFF7DD3FC), rgb(0xFF38BDF8))
        )
        private val LIGHT = Palette(
            rgb(0xF2FFFFFF), rgb(0xFFE8EEF8), rgb(0xFFDBEAFE), rgb(0xFF94A3B8), rgb(0xFF0F172A),
            rgb(0xFF475569), rgb(0xFF1D4ED8), rgb(0xFFFFFFFF),
            intArrayOf(rgb(0xFF1E40AF), rgb(0xFF1D4ED8), rgb(0xFF0369A1))
        )
        private const val ACTION_STOP = "com.sortify.aurora.floating.STOP"
        private const val EXTRA_PATHS = "paths"
        private const val CHANNEL = "floating_drag"
        private const val NOTIFICATION_ID = 4101
        private val queue = mutableListOf<String>()

        fun add(context: Context, paths: List<String>) {
            context.startForegroundService(
                Intent(context, FloatingDragService::class.java)
                    .putStringArrayListExtra(EXTRA_PATHS, ArrayList(paths))
            )
        }
    }
}
