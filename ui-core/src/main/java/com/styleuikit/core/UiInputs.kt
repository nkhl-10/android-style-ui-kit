package com.styleuikit.core

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.text.InputType
import android.text.TextUtils
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.appcompat.app.AppCompatDialog
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.widget.AppCompatEditText
import androidx.core.view.ViewCompat

/**
 * A text field: a visible label above, the input box, and a helper line that turns into the error
 * message when [error] is set. Styles draw the box ([onBoxState]); the label is a real label for
 * TalkBack, not a placeholder, so it stays visible while the user types.
 */
abstract class UiField @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    /** Restyle [box] for its state. Called on focus and error changes. */
    protected abstract fun onBoxState(box: View, focused: Boolean, error: Boolean)
    @ColorInt protected abstract fun inkColor(): Int
    @ColorInt protected abstract fun mutedColor(): Int
    @ColorInt protected abstract fun errorColor(): Int

    val labelView = TextView(context)
    val box = FrameLayout(context)
    val input = AppCompatEditText(context)
    val helperView = TextView(context)

    private var helper: CharSequence? = null

    var error: CharSequence? = null
        set(value) {
            field = value
            updateHelper()
            onBoxState(box, input.hasFocus(), value != null)
        }

    var text: CharSequence?
        get() = input.text
        set(value) { input.setText(value) }

    init {
        orientation = VERTICAL
        val a = context.obtainStyledAttributes(attrs, R.styleable.UiField, defStyleAttr, 0)
        labelView.text = a.getText(R.styleable.UiField_uiLabel)
        helper = a.getText(R.styleable.UiField_uiHelper)
        input.hint = a.getText(R.styleable.UiField_android_hint)
        input.inputType = a.getInt(R.styleable.UiField_android_inputType, InputType.TYPE_CLASS_TEXT)
        a.getText(R.styleable.UiField_android_text)?.let { input.setText(it) }
        a.recycle()

        labelView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        labelView.paint.isFakeBoldText = true
        addView(labelView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = Ink.px(context, 6f)
            marginStart = Ink.px(context, 4f)
        })

        input.id = generateViewId()
        labelView.labelFor = input.id
        input.background = null
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        input.minHeight = Ink.px(context, 48f)
        val padH = Ink.px(context, 16f)
        input.setPadding(padH, 0, padH, 0)
        input.gravity = Gravity.CENTER_VERTICAL or Gravity.START
        box.addView(input, FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(box, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        helperView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        // Errors are read out when they appear, without moving TalkBack's focus.
        ViewCompat.setAccessibilityLiveRegion(helperView, ViewCompat.ACCESSIBILITY_LIVE_REGION_POLITE)
        addView(helperView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = Ink.px(context, 6f)
            marginStart = Ink.px(context, 4f)
        })

        input.setOnFocusChangeListener { _, focused -> onBoxState(box, focused, error != null) }
    }

    /** Applies colours and the first box state. Call at the end of the subclass's init. */
    protected fun build() {
        labelView.setTextColor(inkColor())
        input.setTextColor(inkColor())
        input.setHintTextColor(mutedColor())
        updateHelper()
        onBoxState(box, false, error != null)
    }

    private fun updateHelper() {
        val e = error
        helperView.text = e ?: helper
        helperView.setTextColor(if (e != null) errorColor() else mutedColor())
        helperView.visibility = if (helperView.text.isNullOrEmpty()) GONE else VISIBLE
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        input.isEnabled = enabled
        alpha = if (enabled) 1f else Ink.DISABLED
    }
}

/**
 * A search field: a search icon, the query, and an optional voice button. Submitting (the
 * keyboard's search key) calls [onSubmit]. Styles give it a background and a voice button.
 */
abstract class UiSearchBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    @ColorInt protected abstract fun inkColor(): Int
    @ColorInt protected abstract fun mutedColor(): Int

    /** The voice button, when `app:uiShowMic` is true. */
    protected open fun createMicButton(): View? = null

    val searchIcon = ImageView(context)
    val input = AppCompatEditText(context)
    var micButton: View? = null
        private set

    var onSubmit: ((String) -> Unit)? = null
    var onMic: (() -> Unit)? = null

    private val showMic: Boolean

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = Ink.px(context, 52f)
        val a = context.obtainStyledAttributes(attrs, R.styleable.UiSearchBar, defStyleAttr, 0)
        input.hint = a.getText(R.styleable.UiSearchBar_android_hint) ?: context.getString(R.string.ui_search_hint)
        showMic = a.getBoolean(R.styleable.UiSearchBar_uiShowMic, false)
        a.recycle()
    }

    protected fun build() {
        val icon = Ink.px(context, 22f)
        searchIcon.setImageDrawable(AppCompatResources.getDrawable(context, R.drawable.ui_ic_search))
        searchIcon.setColorFilter(mutedColor())
        searchIcon.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        addView(searchIcon, LayoutParams(icon, icon).apply { marginStart = Ink.px(context, 16f) })

        input.background = null
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        input.setTextColor(inkColor())
        input.setHintTextColor(mutedColor())
        input.maxLines = 1
        input.inputType = InputType.TYPE_CLASS_TEXT
        input.imeOptions = EditorInfo.IME_ACTION_SEARCH
        input.contentDescription = input.hint
        input.setPadding(Ink.px(context, 12f), 0, Ink.px(context, 8f), 0)
        input.minHeight = Ink.px(context, 48f)
        input.setOnEditorActionListener { v, actionId, event ->
            val search = actionId == EditorInfo.IME_ACTION_SEARCH ||
                (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
            if (search) onSubmit?.invoke(v.text.toString())
            search
        }
        addView(input, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        if (showMic) {
            createMicButton()?.let { mic ->
                mic.contentDescription = context.getString(R.string.ui_voice_search)
                mic.setOnClickListener { onMic?.invoke() }
                micButton = mic
                addView(mic)
            }
        }
        if (micButton == null) setPaddingRelative(paddingStart, paddingTop, Ink.px(context, 8f), paddingBottom)
    }

    var query: String
        get() = input.text?.toString().orEmpty()
        set(value) { input.setText(value) }
}

/**
 * A modal dialog on a style's own panel. The style builds the panel and the buttons; this lays
 * them out, dims the page behind (50 % black), and closes the dialog when any button is used.
 */
object UiDialogs {

    class Action(val button: View, val onClick: (() -> Unit)? = null)

    fun show(
        context: Context,
        panel: Drawable,
        title: CharSequence,
        message: CharSequence?,
        @ColorInt titleColor: Int,
        @ColorInt bodyColor: Int,
        actions: List<Action>,
        panelPadding: IntArray = intArrayOf(24, 24, 24, 16),
        content: View? = null,
    ): AppCompatDialog {
        val dialog = AppCompatDialog(context)
        val dp = { v: Int -> Ink.px(context, v.toFloat()) }
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = panel
            setPadding(dp(panelPadding[0]), dp(panelPadding[1]), dp(panelPadding[2]), dp(panelPadding[3]))
        }
        root.addView(TextView(context).apply {
            text = title
            setTextColor(titleColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            paint.isFakeBoldText = true
            ViewCompat.setAccessibilityHeading(this, true)
        })
        if (message != null) {
            root.addView(TextView(context).apply {
                text = message
                setTextColor(bodyColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setLineSpacing(0f, 1.25f)
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
        content?.let { root.addView(it, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) }) }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }
        actions.forEachIndexed { i, action ->
            action.button.setOnClickListener {
                dialog.dismiss()
                action.onClick?.invoke()
            }
            row.addView(action.button, LinearLayout.LayoutParams(-2, -2).apply { if (i > 0) marginStart = dp(8) })
        }
        if (actions.isNotEmpty()) root.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(20) })

        dialog.setContentView(root)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setDimAmount(0.5f)
            val screen = context.resources.displayMetrics.widthPixels
            setLayout(minOf(screen - dp(48), dp(400)), ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        dialog.show()
        return dialog
    }
}
