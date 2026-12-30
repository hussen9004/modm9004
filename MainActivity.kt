package com.smartai.keyboard

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.parseColor("#020617"))
            setPadding(48, 80, 48, 48)
        }

        val title = TextView(this).apply {
            text = "كيبورد ذكي AI ✨"
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "لوحة مفاتيح عربية مدعومة بالذكاء الاصطناعي وصانع ملصقات لجميع تطبيقاتك"
            textSize = 14f
            setTextColor(Color.parseColor("#94A3B8"))
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 40)
        }

        statusText = TextView(this).apply {
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
        }

        val btnEnable = createStyledButton("1. تفعيل الكيبورد من إعدادات أندرويد", "#4F46E5") {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }

        val btnSelect = createStyledButton("2. اختيار كيبورد ذكي AI كافتراضي", "#DB2777") {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        val testInput = EditText(this).apply {
            hint = "اضغط هنا لتجربة الكيبورد مباشرة..."
            setHintTextColor(Color.parseColor("#64748B"))
            setTextColor(Color.WHITE)
            textSize = 15f
            setPadding(36, 32, 36, 32)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#0F172A"))
                cornerRadius = 32f
                setStroke(2, Color.parseColor("#334155"))
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = 48
            layoutParams = lp
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(statusText)
        root.addView(btnEnable)
        root.addView(btnSelect)
        root.addView(testInput)

        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        updateKeyboardStatus()
    }

    private fun updateKeyboardStatus() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val isEnabled = imm.enabledInputMethodList.any { it.packageName == packageName }
        if (isEnabled) {
            statusText.text = "✓ الكيبورد مُفعّل وجاهز للاستخدام في التطبيقات"
            statusText.setTextColor(Color.parseColor("#34D399"))
        } else {
            statusText.text = "⚠️ الكيبورد غير مُفعّل بعد — اضغط الزر الأول لتفعيله"
            statusText.setTextColor(Color.parseColor("#FBBF24"))
        }
    }

    private fun createStyledButton(label: String, hexColor: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 15f
            isAllCaps = false
            background = GradientDrawable().apply {
                setColor(Color.parseColor(hexColor))
                cornerRadius = 36f
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = 24
            layoutParams = lp
            setPadding(24, 32, 24, 32)
            setOnClickListener { onClick() }
        }
    }
}
