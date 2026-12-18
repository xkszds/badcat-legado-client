package app.badcat.client

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import app.badcat.client.runtime.ReadAloudParagraphRange

/**
 * Temporary in-Activity paragraph list. Kept isolated behind KEY_PARAGRAPH_MODE so it can
 * be removed without changing the retained WebView reader or the Legado reading engine.
 */
internal class ReaderParagraphAdapter(
    private val context: Context,
) : RecyclerView.Adapter<ReaderParagraphAdapter.Holder>() {
    private var items: List<ReadAloudParagraphRange> = emptyList()
    private var activeId: String? = null
    private var textSizeSp = 18f
    private var lineSpacing = 1.15f
    private var background = Color.WHITE
    private var foreground = Color.rgb(35, 35, 35)

    init {
        setHasStableIds(true)
    }

    fun submit(
        paragraphs: List<ReadAloudParagraphRange>,
        sizeSp: Float,
        spacing: Float,
        colors: Pair<Int, Int>,
    ) {
        items = paragraphs
        textSizeSp = sizeSp
        lineSpacing = spacing
        background = colors.first
        foreground = colors.second
        activeId?.let { selected -> if (items.none { it.id == selected }) activeId = null }
        notifyDataSetChanged()
    }

    fun itemAt(position: Int): ReadAloudParagraphRange? = items.getOrNull(position)

    fun indexOf(id: String): Int = items.indexOfFirst { it.id == id }

    fun setActive(id: String?) {
        if (activeId == id) return
        val old = indexOf(activeId.orEmpty())
        val next = indexOf(id.orEmpty())
        activeId = id
        if (old >= 0) notifyItemChanged(old)
        if (next >= 0) notifyItemChanged(next)
    }

    override fun getItemCount(): Int = items.size

    override fun getItemId(position: Int): Long {
        val item = items[position]
        return (item.startUtf16.toLong() shl 32) or (item.endUtf16.toLong() and 0xffffffffL)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = TextView(context).apply {
            layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            gravity = Gravity.START
            setPadding(dp(18), dp(8), dp(18), dp(8))
            textIsSelectable = true
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        }
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = items[position]
        (holder.itemView as TextView).apply {
            text = item.text
            textSize = textSizeSp
            setTextColor(foreground)
            setLineSpacing(0f, lineSpacing)
            if (item.id == activeId) {
                background = GradientDrawable().apply {
                    setColor(Color.argb(48, 55, 137, 222))
                    cornerRadius = dp(5).toFloat()
                }
            } else {
                setBackgroundColor(this@ReaderParagraphAdapter.background)
            }
            contentDescription = "段落 ${position + 1}：${item.text}"
            tag = item.id
            setTypeface(typeface, if (item.id == activeId) Typeface.BOLD else Typeface.NORMAL)
        }
    }


    private fun dp(value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    class Holder(view: View) : RecyclerView.ViewHolder(view)
}
