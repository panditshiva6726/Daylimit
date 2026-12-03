package com.example.service

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.repository.BlockDecision

/**
 * Displays the full-screen "Time's up! Go study" block screen.
 * Uses SYSTEM_ALERT_WINDOW when granted for instant overlay over any app,
 * and falls back to launching BlockOverlayActivity otherwise.
 */
object OverlayBlockerManager {

    private var overlayView: View? = null

    fun showBlockScreen(context: Context, decision: BlockDecision) {
        if (Settings.canDrawOverlays(context)) {
            val shown = showSystemOverlay(context.applicationContext, decision)
            if (shown) return
        }
        launchOverlayActivity(context, decision)
    }

    fun dismissOverlay(context: Context) {
        val current = overlayView ?: return
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        runCatching { windowManager?.removeViewImmediate(current) }
        overlayView = null
    }

    fun goToHomeScreen(context: Context) {
        val homeIntent =
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        context.startActivity(homeIntent)
    }

    private fun launchOverlayActivity(context: Context, decision: BlockDecision) {
        val intent =
            Intent(context, BlockOverlayActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(BlockOverlayActivity.EXTRA_APP_NAME, decision.appName)
                putExtra(BlockOverlayActivity.EXTRA_REASON_LABEL, decision.reason.label)
                putExtra(BlockOverlayActivity.EXTRA_DETAIL_TEXT, decision.detailText)
            }
        context.startActivity(intent)
    }

    private fun showSystemOverlay(context: Context, decision: BlockDecision): Boolean {
        val windowManager =
            context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return false

        // Remove any stale overlay first
        dismissOverlay(context)

        val dp = { value: Int ->
            TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    value.toFloat(),
                    context.resources.displayMetrics,
                )
                .toInt()
        }

        val displayFont = ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.DEFAULT_BOLD
        val bodyFont = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.DEFAULT

        val root =
            LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setBackgroundColor(Color.parseColor("#0A0D0B"))
                setPadding(dp(28), dp(48), dp(28), dp(48))
                isFocusableInTouchMode = true
            }

        val heroCard =
            ImageView(context).apply {
                setImageResource(R.drawable.img_focus_hero_1796263754115)
                scaleType = ImageView.ScaleType.CENTER_CROP
                background =
                    GradientDrawable().apply {
                        cornerRadius = dp(24).toFloat()
                        setColor(Color.parseColor("#121714"))
                    }
                clipToOutline = true
                layoutParams =
                    LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            dp(180),
                        )
                        .apply { bottomMargin = dp(28) }
            }
        root.addView(heroCard)

        val pillBadge =
            TextView(context).apply {
                text = decision.reason.label.uppercase()
                textSize = 12f
                typeface = displayFont
                setTextColor(Color.parseColor("#7CFC5A"))
                setPadding(dp(16), dp(8), dp(16), dp(8))
                background =
                    GradientDrawable().apply {
                        cornerRadius = dp(50).toFloat()
                        setColor(Color.parseColor("#1A2A16"))
                        setStroke(dp(1), Color.parseColor("#7CFC5A"))
                    }
                layoutParams =
                    LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                        )
                        .apply { bottomMargin = dp(20) }
            }
        root.addView(pillBadge)

        val headline =
            TextView(context).apply {
                text = context.getString(R.string.block_headline)
                textSize = 32f
                typeface = displayFont
                setTextColor(Color.parseColor("#F2F7F3"))
                gravity = Gravity.CENTER
                layoutParams =
                    LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                        )
                        .apply { bottomMargin = dp(12) }
            }
        root.addView(headline)

        val subtitle =
            TextView(context).apply {
                text = "${decision.appName} is paused.\n${decision.detailText}"
                textSize = 15f
                typeface = bodyFont
                setTextColor(Color.parseColor("#A7B5AA"))
                gravity = Gravity.CENTER
                setLineSpacing(dp(4).toFloat(), 1f)
                layoutParams =
                    LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                        )
                        .apply { bottomMargin = dp(36) }
            }
        root.addView(subtitle)

        val closeButton =
            Button(context).apply {
                text = context.getString(R.string.block_close_button)
                textSize = 16f
                typeface = displayFont
                isAllCaps = false
                setTextColor(Color.parseColor("#062100"))
                background =
                    GradientDrawable().apply {
                        cornerRadius = dp(28).toFloat()
                        setColor(Color.parseColor("#7CFC5A"))
                    }
                setPadding(dp(24), dp(16), dp(24), dp(16))
                minimumHeight = dp(56)
                layoutParams =
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    )
                setOnClickListener {
                    dismissOverlay(context)
                    goToHomeScreen(context)
                }
            }
        root.addView(closeButton)

        val params =
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                PixelFormat.TRANSLUCENT,
            )

        return runCatching {
                windowManager.addView(root, params)
                overlayView = root
                true
            }
            .getOrElse { false }
    }
}
