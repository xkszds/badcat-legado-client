package io.legado.app.ui.widget.dialog

import android.app.Dialog
import android.content.Context
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView

class WaitDialog(context: Context) : Dialog(context) {
    private val messageView = TextView(context)

    init {
        setCanceledOnTouchOutside(false)
        val density = context.resources.displayMetrics.density
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val horizontal = (density * 24).toInt()
            val vertical = (density * 20).toInt()
            setPadding(horizontal, vertical, horizontal, vertical)
            addView(ProgressBar(context), LinearLayout.LayoutParams(
                (density * 40).toInt(), (density * 40).toInt()
            ))
            messageView.text = "正在处理…"
            messageView.setPadding(horizontal, 0, 0, 0)
            addView(messageView, LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            ))
        }
        setContentView(content)
    }

    fun setText(text: String): WaitDialog {
        messageView.text = text
        return this
    }

    fun setText(res: Int): WaitDialog {
        messageView.setText(res)
        return this
    }
}
