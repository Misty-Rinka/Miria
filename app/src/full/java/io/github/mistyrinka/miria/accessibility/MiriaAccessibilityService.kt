package io.github.mistyrinka.miria.accessibility

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.LinearLayout
import android.widget.TextView
import io.github.mistyrinka.miria.core.model.ScreenSnapshot
import io.github.mistyrinka.miria.core.model.UiNodeElement
import io.github.mistyrinka.miria.data.AppControlSafety

class MiriaAccessibilityService : AccessibilityService(), AccessibilityController {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val nodeMap = LinkedHashMap<Int, AccessibilityNodeInfo>()
    private var overlayView: View? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        AppControlBridge.controller = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Passive: we only traverse on explicit agent read_screen requests.
    }

    override fun onInterrupt() {
        hideOverlay()
    }

    override fun onDestroy() {
        hideOverlay()
        clearNodes()
        if (AppControlBridge.controller === this) {
            AppControlBridge.controller = null
        }
        super.onDestroy()
    }

    private fun clearNodes() {
        nodeMap.clear()
    }

    override fun readCurrentScreen(): ScreenSnapshot {
        clearNodes()
        val root = rootInActiveWindow ?: return ScreenSnapshot(packageName = "", windowTitle = "")
        val pkg = root.packageName?.toString().orEmpty()
        // Never inspect protected apps
        if (AppControlSafety.isAlwaysBlockedPackage(pkg)) {
            return ScreenSnapshot(packageName = pkg, isSecureWindow = false)
        }
        // Check active window secure flag when available
        val activeWin = windows?.firstOrNull { it.isActive }
        val winTitle = activeWin?.title?.toString().orEmpty()
        val elements = mutableListOf<UiNodeElement>()
        var hasPw = false
        var nextId = 1

        fun walk(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || depth > 18 || elements.size >= 45) return
            if (!node.isVisibleToUser) return
            val isPw = node.isPassword
            if (isPw) hasPw = true
            val text = if (isPw) "" else node.text?.toString().orEmpty().trim()
            val desc = if (isPw) "" else node.contentDescription?.toString().orEmpty().trim()
            val interactive = node.isClickable || node.isEditable || node.isScrollable || text.isNotBlank() || desc.isNotBlank() || isPw
            if (interactive) {
                val rect = Rect()
                node.getBoundsInScreen(rect)
                val id = nextId++
                nodeMap[id] = node
                elements += UiNodeElement(
                    id = id,
                    className = node.className?.toString().orEmpty(),
                    text = text.take(90),
                    contentDescription = desc.take(90),
                    clickable = node.isClickable,
                    editable = node.isEditable,
                    scrollable = node.isScrollable,
                    isPassword = isPw,
                    bounds = "${rect.left},${rect.top},${rect.right},${rect.bottom}"
                )
            }
            for (i in 0 until node.childCount) {
                walk(node.getChild(i), depth + 1)
            }
        }
        walk(root, 0)
        return ScreenSnapshot(
            packageName = pkg,
            windowTitle = winTitle,
            elements = elements,
            isSecureWindow = false,
            hasPasswordField = hasPw
        )
    }

    override fun tapNode(elementId: Int): ScreenSnapshot {
        val node = nodeMap[elementId]
        var target: AccessibilityNodeInfo? = node
        while (target != null && !target.isClickable) {
            target = target.parent
        }
        target?.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        return readCurrentScreen()
    }

    override fun typeIntoNode(elementId: Int, text: String): ScreenSnapshot {
        val node = nodeMap[elementId] ?: return readCurrentScreen()
        if (node.isPassword) return readCurrentScreen()
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        return readCurrentScreen()
    }

    override fun scroll(direction: String): ScreenSnapshot {
        val scrollable = nodeMap.values.firstOrNull { it.isScrollable } ?: rootInActiveWindow
        val action = if (direction.equals("up", true)) {
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        } else {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
        }
        scrollable?.performAction(action)
        return readCurrentScreen()
    }

    override fun globalAction(action: String): Boolean {
        val code = when (action.lowercase()) {
            "back" -> GLOBAL_ACTION_BACK
            "home" -> GLOBAL_ACTION_HOME
            "recents" -> GLOBAL_ACTION_RECENTS
            "notifications" -> GLOBAL_ACTION_NOTIFICATIONS
            else -> return false
        }
        return performGlobalAction(code)
    }

    override fun showOverlay(statusText: String, onStopRequested: () -> Unit) {
        mainHandler.post {
            hideOverlayInternal()
            val wm = getSystemService(WINDOW_SERVICE) as? WindowManager ?: return@post
            val dp = resources.displayMetrics.density
            val container = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding((14 * dp).toInt(), (9 * dp).toInt(), (14 * dp).toInt(), (9 * dp).toInt())
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#E61A1D26"))
                    cornerRadius = 999 * dp
                    setStroke((1 * dp).toInt(), Color.parseColor("#40FFFFFF"))
                }
                setOnClickListener {
                    hideOverlayInternal()
                    onStopRequested()
                }
            }
            val dot = View(this).apply {
                layoutParams = LinearLayout.LayoutParams((10 * dp).toInt(), (10 * dp).toInt()).apply {
                    marginEnd = (8 * dp).toInt()
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#8AB4F8"))
                }
            }
            val tv = TextView(this).apply {
                text = "Miria  $statusText  ·  Tap to stop"
                setTextColor(Color.WHITE)
                textSize = 12.5f
            }
            container.addView(dot)
            container.addView(tv)

            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = (42 * dp).toInt()
            }
            runCatching {
                wm.addView(container, lp)
                overlayView = container
            }
        }
    }

    override fun hideOverlay() {
        mainHandler.post { hideOverlayInternal() }
    }

    private fun hideOverlayInternal() {
        val v = overlayView ?: return
        overlayView = null
        val wm = getSystemService(WINDOW_SERVICE) as? WindowManager ?: return
        runCatching { wm.removeView(v) }
    }
}
