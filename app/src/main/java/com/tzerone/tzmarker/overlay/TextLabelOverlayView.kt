package com.tzerone.tzmarker.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import com.tzerone.tzmarker.R

class TextLabelOverlayView(
    context: Context,
    isDark: Boolean,
    private val onPlaceText: (String) -> Unit,
    private val onCancel: () -> Unit,
) : LinearLayout(context) {

    private val editText: EditText

    init {
        orientation = VERTICAL
        val c = OverlayStyle.colors(isDark)
        val pad = dp(16f)
        setPadding(pad, pad, pad, pad)
        elevation = dp(8f).toFloat()
        background = GradientDrawable().apply {
            setColor(c.surface)
            cornerRadius = dp(16f).toFloat()
            setStroke(dp(1f), c.border)
        }

        val titleView = TextView(context).apply {
            text = context.getString(R.string.text_label_prompt_title)
            typeface = Typeface.create(OverlayStyle.interTypeface(context), Typeface.BOLD)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(c.textPrimary)
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(10f)
            }
        }
        addView(titleView)

        editText = EditText(context).apply {
            hint = context.getString(R.string.text_label_hint)
            setHintTextColor(c.textMuted)
            setTextColor(c.textPrimary)
            typeface = OverlayStyle.banglaTypeface(context)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            imeOptions = EditorInfo.IME_ACTION_DONE
            maxLines = 2
            setPadding(dp(12f), dp(10f), dp(12f), dp(10f))
            background = GradientDrawable().apply {
                setColor(if (isDark) 0xFF0B0F14.toInt() else 0xFFF8F9FA.toInt())
                cornerRadius = dp(10f).toFloat()
                setStroke(dp(1f), c.border)
            }
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(12f)
            }
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    onPlaceText(text.toString())
                    true
                } else {
                    false
                }
            }
        }
        addView(editText)

        val btnRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.END
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        val cancelBtn = Button(context).apply {
            text = context.getString(R.string.action_cancel)
            isAllCaps = false
            setTextColor(c.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            background = GradientDrawable().apply {
                setColor(c.surface)
                cornerRadius = dp(10f).toFloat()
                setStroke(dp(1f), c.border)
            }
            setPadding(dp(16f), dp(8f), dp(16f), dp(8f))
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, dp(42f)).apply {
                marginEnd = dp(8f)
            }
            setOnClickListener { onCancel() }
        }

        val placeBtn = Button(context).apply {
            text = context.getString(R.string.action_place)
            isAllCaps = false
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            background = GradientDrawable().apply {
                setColor(c.accent)
                cornerRadius = dp(10f).toFloat()
            }
            setPadding(dp(18f), dp(8f), dp(18f), dp(8f))
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, dp(42f))
            setOnClickListener { onPlaceText(editText.text.toString()) }
        }

        btnRow.addView(cancelBtn)
        btnRow.addView(placeBtn)
        addView(btnRow)
    }

    fun focusAndShowKeyboard() {
        editText.requestFocus()
        postDelayed({
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showSoftInput(editText, InputMethodManager.SHOW_IMPLICIT)
        }, 80L)
    }

    private fun dp(value: Float): Int = OverlayStyle.dpToPxInt(context, value)
}
