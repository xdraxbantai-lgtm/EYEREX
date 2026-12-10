package com.roniezack.eyerex

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.WallpaperManager
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView
import android.widget.Toast

class EyerexAutoService : AccessibilityService() {

    private lateinit var prefs: SharedPreferences
    private var windowManager: WindowManager? = null
    private var floatingOrbView: View? = null
    private var brain: EyerexBrainAndVoice? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = getSharedPreferences("EYEREX_PREFS", MODE_PRIVATE)
        brain = EyerexBrainAndVoice(this)

        if (prefs.getBoolean("mod_floating_orb", true)) {
            showFloatingOrb()
        }
        brain?.speak("EYEREX सिस्टम पूरी तरह एक्टिव हो गया है।")
    }

    // 1. स्क्रीन पर तैरता हुआ इंटरैक्टिव AI गोला (Floating Orb)
    private fun showFloatingOrb() {
        if (floatingOrbView != null) return
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val orb = TextView(this).apply {
            text = "◉"
            textSize = 24f
            setTextColor(Color.parseColor("#00E5FF"))
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#CC0B0E14"))
                setStroke(4, Color.parseColor("#00E5FF"))
            }
            setPadding(28, 20, 28, 20)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 60
            y = 300
        }

        // गोले को स्क्रीन पर कहीं भी खिसकाने और टैप करने का लॉजिक
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        orb.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager?.updateViewLayout(orb, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val moved = Math.abs(event.rawX - initialTouchX) + Math.abs(event.rawY - initialTouchY)
                    if (moved < 15) {
                        onOrbTapped()
                    }
                    true
                }
                else -> false
            }
        }

        floatingOrbView = orb
        windowManager?.addView(orb, params)
    }

    private fun onOrbTapped() {
        if (!prefs.getBoolean("mod_master_kill", true)) {
            Toast.makeText(this, "Master Kill-Switch बंद है", Toast.LENGTH_SHORT).show()
            return
        }
        brain?.askBrain("हाय EYEREX, क्या हाल है?") { reply ->
            Toast.makeText(this, reply, Toast.LENGTH_LONG).show()
        }
    }

    // 2. स्क्रीन पर अपने आप टच (Auto Screen Tap) करना
    fun performAutoTap(x: Float, y: Float) {
        if (!prefs.getBoolean("mod_screen_touch", true)) return
        val clickPath = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(clickPath, 0, 60)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }

    // 3. डायरेक्ट कॉल लगाना
    fun makeDirectCall(phoneNumber: String) {
        if (!prefs.getBoolean("mod_whatsapp_call", true)) return
        val callIntent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$phoneNumber")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(callIntent)
        } catch (e: SecurityException) {
            brain?.speak("कॉल करने की परमिशन नहीं मिली है।")
        }
    }

    // 4. वॉलपेपर मूड के हिसाब से बदलना
    fun setMoodWallpaper(hexColor: String) {
        if (!prefs.getBoolean("mod_device_wall", true)) return
        try {
            val wm = WallpaperManager.getInstance(this)
            val bmp = Bitmap.createBitmap(720, 1600, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(Color.parseColor(hexColor))
            wm.setBitmap(bmp)
            brain?.speak("तुम्हारे मूड के हिसाब से नया वॉलपेपर सेट कर दिया है।")
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // बैकग्राउंड स्क्रीन इवेंट्स पर नज़र रखना
    }

    override fun onInterrupt() {
        brain?.shutdown()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (floatingOrbView != null) {
            windowManager?.removeView(floatingOrbView)
            floatingOrbView = null
        }
        brain?.shutdown()
    }
}
