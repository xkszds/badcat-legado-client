package app.badcat.client

import android.app.Activity
import android.graphics.Color
import android.text.InputType
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import io.legado.app.help.HighlightStyle

/** Edits the complete pinned HighlightStyle model used by automatic highlight rules. */
internal object ReaderHighlightRuleStyleDialog {
    fun show(activity: Activity, initialValue: HighlightStyle, onSave: (HighlightStyle) -> Unit) {
        val initial = initialValue.normalized()
        val form = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(activity, 18), dp(activity, 8), dp(activity, 18), dp(activity, 8))
        }
        fun label(value: String) {
            form.addView(TextView(activity).apply {
                text = value
                textSize = 13f
                setTextColor(Color.DKGRAY)
                setPadding(0, dp(activity, 8), 0, dp(activity, 4))
            })
        }
        fun input(title: String, value: String, hint: String = "", type: Int = InputType.TYPE_CLASS_TEXT): EditText {
            label(title)
            return EditText(activity).apply {
                setText(value)
                this.hint = hint
                inputType = type
                isSingleLine = true
                form.addView(this, LinearLayout.LayoutParams(-1, -2))
            }
        }
        fun check(title: String, checked: Boolean) = CheckBox(activity).apply {
            text = title
            isChecked = checked
            form.addView(this, LinearLayout.LayoutParams(-1, -2))
        }
        fun <T> choices(title: String, values: List<T>, selected: T, name: (T) -> String): Pair<RadioGroup, List<Pair<Int,T>>> {
            label(title)
            val group = RadioGroup(activity).apply { orientation = RadioGroup.VERTICAL }
            val ids = values.map { value ->
                val id = android.view.View.generateViewId()
                group.addView(RadioButton(activity).apply { this.id = id; text = name(value) })
                id to value
            }
            ids.firstOrNull { it.second == selected }?.first?.let(group::check)
            form.addView(group)
            return group to ids
        }
        fun parseColor(raw: String, fallback: Int): Int {
            val value = raw.trim().removePrefix("#")
            if (value.isEmpty()) return fallback
            val argb = when (value.length) { 6 -> "FF$value"; 8 -> value; else -> return fallback }
            return argb.toLongOrNull(16)?.toInt() ?: fallback
        }
        fun float(raw: String, fallback: Float? = null): Float? =
            raw.trim().takeIf(String::isNotEmpty)?.toFloatOrNull() ?: fallback
        val decimal = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED

        val fillChoices = listOf("无底色" to 0, "黄色" to 0x66FFEB3B, "绿色" to 0x6654D6A0, "蓝色" to 0x6660A5FA, "粉色" to 0x66FF80AB, "橙色" to 0x66FFB74D)
        val fillGroup = choices("背景颜色", fillChoices, fillChoices.firstOrNull { it.second == initial.fill } ?: ("自定义" to initial.fill)) { it.first }
        val fillHex = input("自定义背景色（AARRGGBB / RRGGBB）", "", "留空使用上方颜色")
        val shapeGroup = choices("背景形状", HighlightStyle.FillShape.values().toList(), initial.resolvedFillShape) { it.name }
        val textChoices = listOf("默认" to 0, "黑色" to 0xFF202020.toInt(), "红色" to 0xFFE53935.toInt(), "蓝色" to 0xFF1976D2.toInt())
        val textGroup = choices("文字颜色", textChoices, textChoices.firstOrNull { it.second == initial.textColor } ?: ("自定义" to initial.textColor)) { it.first }
        val textHex = input("自定义文字色（AARRGGBB / RRGGBB）", "", "留空使用上方颜色")
        val bold = check("粗体", initial.bold)
        val italic = check("斜体", initial.italic)
        val underline = check("下划线", initial.underline != null)
        val strike = check("删除线", initial.strike != null)
        val box = check("边框", initial.box != null)
        val emphasis = check("强调点", initial.emphasis != null)
        val shadow = check("文字阴影", initial.shadow != null)
        val reserve = check("预留文字空间", initial.reserveTextSpace)
        val underlineKind = choices("下划线类型", HighlightStyle.Kind.values().toList(), initial.underline?.kind ?: HighlightStyle.Kind.SOLID) { it.name }
        val underlineColor = input("下划线颜色", initial.underline?.color?.takeIf { it != 0 }?.let { "%08X".format(it) }.orEmpty(), "AARRGGBB")
        val underlineWidth = input("下划线宽度（dp）", initial.underline?.width?.toString() ?: "1", "0–10", decimal)
        val underlineDistance = input("下划线距离（dp）", initial.underline?.distance?.toString() ?: "0", "0–30", decimal)
        val strikeColor = input("删除线颜色", initial.strike?.color?.takeIf { it != 0 }?.let { "%08X".format(it) }.orEmpty(), "AARRGGBB")
        val boxColor = input("边框颜色", initial.box?.color?.takeIf { it != 0 }?.let { "%08X".format(it) }.orEmpty(), "AARRGGBB")
        val emphasisColor = input("强调点颜色", initial.emphasis?.color?.takeIf { it != 0 }?.let { "%08X".format(it) }.orEmpty(), "AARRGGBB")
        val shadowRadius = input("阴影半径", initial.shadow?.radius?.toString() ?: "3", "0–10", decimal)
        val shadowDx = input("阴影 X 偏移", initial.shadow?.dx?.toString() ?: "2", "-10–10", decimal)
        val shadowDy = input("阴影 Y 偏移", initial.shadow?.dy?.toString() ?: "2", "-10–10", decimal)
        val shadowColor = input("阴影颜色", initial.shadow?.color?.let { "%08X".format(it) } ?: "80000000", "AARRGGBB")
        val fontPath = input("字体文件路径", initial.resolvedFontPath, "留空使用默认字体")
        val fontSize = input("字体大小（sp）", initial.resolvedFontSize?.toString().orEmpty(), "5–100，可留空", decimal)
        val letterSpacing = input("字间距", initial.resolvedLetterSpacing?.toString().orEmpty(), "-0.5–1，可留空", decimal)
        val horizontalPadding = input("水平内边距（dp）", initial.resolvedHorizontalPadding?.toString().orEmpty(), "0–64，可留空", decimal)
        val pillScale = input("胶囊内边距比例", initial.pillPaddingScale?.toString().orEmpty(), "0.25–2，可留空", decimal)
        val scroll = ScrollView(activity).apply { addView(form); isFillViewport = true }
        BadcatTheme.alertBuilder(activity).setTitle("规则高亮样式")
            .setView(scroll).setNegativeButton("取消", null)
            .setPositiveButton("保存") { _, _ ->
                val fillBase = fillGroup.first.checkedRadioButtonId.let { id -> fillGroup.second.firstOrNull { it.first == id }?.second?.second } ?: initial.fill
                val textBase = textGroup.first.checkedRadioButtonId.let { id -> textGroup.second.firstOrNull { it.first == id }?.second?.second } ?: initial.textColor
                val shape = shapeGroup.first.checkedRadioButtonId.let { id -> shapeGroup.second.firstOrNull { it.first == id }?.second } ?: initial.resolvedFillShape
                val kind = underlineKind.first.checkedRadioButtonId.let { id -> underlineKind.second.firstOrNull { it.first == id }?.second } ?: HighlightStyle.Kind.SOLID
                val fill = parseColor(fillHex.text.toString(), fillBase)
                val textColor = parseColor(textHex.text.toString(), textBase)
                val strikeInk = parseColor(strikeColor.text.toString(), initial.strike?.color ?: 0)
                val boxInk = parseColor(boxColor.text.toString(), initial.box?.color ?: 0)
                val emphasisInk = parseColor(emphasisColor.text.toString(), initial.emphasis?.color ?: 0)
                val shadowInk = parseColor(shadowColor.text.toString(), initial.shadow?.color ?: 0x80000000.toInt())
                onSave(HighlightStyle(
                    fill = fill, fillShape = if (fill == 0) null else shape,
                    textColor = textColor, bold = bold.isChecked, italic = italic.isChecked,
                    underline = if (underline.isChecked) HighlightStyle.Underline(
                        kind, parseColor(underlineColor.text.toString(), initial.underline?.color ?: 0),
                        float(underlineWidth.text.toString(), 1f) ?: 1f,
                        float(underlineDistance.text.toString(), 0f) ?: 0f,
                    ) else null,
                    strike = if (strike.isChecked) HighlightStyle.Deco(strikeInk) else null,
                    box = if (box.isChecked) HighlightStyle.Deco(boxInk) else null,
                    emphasis = if (emphasis.isChecked) HighlightStyle.Deco(emphasisInk) else null,
                    shadow = if (shadow.isChecked) HighlightStyle.Shadow(
                        float(shadowRadius.text.toString(), 3f) ?: 3f,
                        float(shadowDx.text.toString(), 2f) ?: 2f,
                        float(shadowDy.text.toString(), 2f) ?: 2f,
                        shadowInk,
                    ) else null,
                    fontPath = fontPath.text.toString().trim(),
                    fontSize = float(fontSize.text.toString()),
                    letterSpacing = float(letterSpacing.text.toString()),
                    horizontalPadding = float(horizontalPadding.text.toString()),
                    pillPaddingScale = if (shape == HighlightStyle.FillShape.PILL) float(pillScale.text.toString(), 1f) else null,
                    reserveTextSpace = reserve.isChecked,
                ).normalized())
            }.show()
    }

    private fun dp(activity: Activity, value: Int): Int =
        (value * activity.resources.displayMetrics.density).toInt()
}
