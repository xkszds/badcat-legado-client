package app.badcat.client

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.request.RequestOptions
import io.legado.app.help.glide.OkHttpModelLoader

/**
 * Temporary in-Activity paragraph list. Kept isolated behind KEY_PARAGRAPH_MODE so it can
 * be removed without changing the retained WebView reader or the Legado reading engine.
 */
internal class ReaderParagraphAdapter(
    private val context: Context,
) : RecyclerView.Adapter<ReaderParagraphAdapter.Holder>() {
    var onImageClick: ((app.badcat.engine.ChapterImageAnchor) -> Unit)? = null
    var onParagraphMenu: (() -> Unit)? = null
    var onLastItemSizeChanged: (() -> Unit)? = null
    private var items: List<ReaderParagraphRow> = emptyList()
    private var activeId: String? = null
    private var sourceId: String = ""
    private var textSizeSp = 18f
    private var lineSpacing = 1.15f
    private var background = Color.WHITE
    private var foreground = Color.rgb(35, 35, 35)

    init { setHasStableIds(true) }

    fun submit(
        paragraphs: List<app.badcat.client.runtime.ReadAloudParagraphRange>,
        imageAnchors: List<app.badcat.engine.ChapterImageAnchor>,
        imageSourceId: String,
        sizeSp: Float,
        spacing: Float,
        colors: Pair<Int, Int>,
    ) {
        sourceId = imageSourceId
        items = ReaderParagraphItems.build(paragraphs, imageAnchors)
        textSizeSp = sizeSp
        lineSpacing = spacing
        background = colors.first
        foreground = colors.second
        activeId?.let { selected -> if (items.none { it.id == selected }) activeId = null }
        notifyDataSetChanged()
    }

    fun itemAt(position: Int): ReaderParagraphRow? = items.getOrNull(position)

    fun positionAt(index: Int): Int = ReaderParagraphPosition.positionAt(items, index)

    fun indexForPosition(positionUtf16: Int): Int =
        ReaderParagraphPosition.indexForPosition(items, positionUtf16)

    fun progressPercentAt(index: Int, chapterLength: Int): Int =
        ReaderParagraphPosition.progressPercent(items, index, chapterLength)

    fun textItemAt(positionUtf16: Int): ReaderParagraphRow.Text? {
        val textItems = items.filterIsInstance<ReaderParagraphRow.Text>()
        return textItems.firstOrNull {
            positionUtf16 >= it.range.startUtf16 && positionUtf16 < it.range.endUtf16
        } ?: textItems.firstOrNull { it.range.startUtf16 >= positionUtf16 }
            ?: textItems.lastOrNull()
    }

    fun indexOf(id: String): Int = items.indexOfFirst { it.id == id }

    /** Resolves legacy WebView paragraph IDs after an image splits that paragraph into rows. */
    fun indexForViewport(id: String): Int {
        val exact = indexOf(id)
        if (exact >= 0) return exact
        val match = Regex("""p:(\d+):(\d+)""").matchEntire(id) ?: return -1
        val start = match.groupValues[1].toIntOrNull() ?: return -1
        val end = match.groupValues[2].toIntOrNull() ?: return -1
        return items.indexOfFirst { row ->
            row is ReaderParagraphRow.Text &&
                row.range.startUtf16 < end && row.range.endUtf16 > start
        }
    }

    /** Maps an image-row viewport back to the nearest text node when returning to WebView. */
    fun textItemForViewport(id: String): ReaderParagraphRow.Text? {
        val index = indexOf(id)
        if (index < 0) return null
        (items.getOrNull(index) as? ReaderParagraphRow.Text)?.let { return it }
        return items.drop(index + 1).filterIsInstance<ReaderParagraphRow.Text>().firstOrNull()
            ?: items.take(index).filterIsInstance<ReaderParagraphRow.Text>().lastOrNull()
    }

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
        var hash = -3750763034362895579L
        for (character in items[position].id) {
            hash = (hash xor character.code.toLong()) * 1099511628211L
        }
        return hash
    }

    override fun getItemViewType(position: Int): Int =
        if (items[position] is ReaderParagraphRow.Image) VIEW_IMAGE else VIEW_TEXT

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view: View = if (viewType == VIEW_IMAGE) {
            ImageView(context).apply {
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
                scaleType = ImageView.ScaleType.FIT_CENTER
                adjustViewBounds = true
                minimumHeight = dp(64)
                maxHeight = dp(520)
                setPadding(dp(8), dp(8), dp(8), dp(12))
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            }
        } else {
            TextView(context).apply {
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
                gravity = Gravity.START
                setPadding(dp(18), dp(8), dp(18), dp(8))
                setTextIsSelectable(true)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
                ViewCompat.addAccessibilityAction(this, "阅读操作") { _, _ ->
                    onParagraphMenu?.invoke()
                    true
                }
            }
        }
        val holder = Holder(view)
        view.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            if (holder.bindingAdapterPosition == itemCount - 1) onLastItemSizeChanged?.invoke()
        }
        return holder
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = items[position]
        holder.boundId = item.id
        when (item) {
            is ReaderParagraphRow.Text -> (holder.itemView as TextView).apply {
                text = item.range.text
                textSize = textSizeSp
                setTextColor(this@ReaderParagraphAdapter.foreground)
                setLineSpacing(0f, lineSpacing)
                if (item.id == activeId) {
                    background = GradientDrawable().apply {
                        setColor(Color.argb(48, 55, 137, 222))
                        cornerRadius = dp(5).toFloat()
                    }
                } else {
                    setBackgroundColor(this@ReaderParagraphAdapter.background)
                }
                contentDescription = "段落 ${position + 1}：${item.range.text}"
                tag = item.id
                setTypeface(typeface, if (item.id == activeId) Typeface.BOLD else Typeface.NORMAL)
            }
            is ReaderParagraphRow.Image -> (holder.itemView as ImageView).apply {
                setBackgroundColor(this@ReaderParagraphAdapter.background)
                contentDescription = item.anchor.altText?.let { "章节图片：$it，点击查看大图" } ?: "章节图片，点击查看大图"
                tag = item.id
                isClickable = !item.anchor.sourceUrl.isNullOrBlank()
                setOnClickListener { onImageClick?.invoke(item.anchor) }
                val url = item.anchor.sourceUrl
                if (!url.isNullOrBlank()) {
                    Glide.with(context)
                        .load(url)
                        .apply(RequestOptions().set(OkHttpModelLoader.sourceOriginOption, sourceId))
                        .placeholder(android.R.drawable.ic_menu_gallery)
                        .error(android.R.drawable.ic_menu_report_image)
                        .into(this)
                } else {
                    setImageResource(android.R.drawable.ic_menu_report_image)
                }
            }
        }
    }

    override fun onViewRecycled(holder: Holder) {
        holder.boundId = null
        if (holder.itemView is ImageView) Glide.with(context).clear(holder.itemView as ImageView)
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        for (index in 0 until recyclerView.childCount) {
            val child = recyclerView.getChildAt(index)
            if (child is ImageView) Glide.with(context).clear(child)
        }
        super.onDetachedFromRecyclerView(recyclerView)
    }

    private fun dp(value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        var boundId: String? = null
    }

    private companion object {
        const val VIEW_TEXT = 0
        const val VIEW_IMAGE = 1
    }
}
