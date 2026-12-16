package io.legado.app.data.entities.rule

/** Pinned upstream declarative Login UI row model. */
data class RowUi(
    val name: String = "",
    val type: String = "text",
    val action: String? = null,
    val chars: Array<String?>? = null,
    val default: String? = null,
    var viewName: String? = null,
    val style: FlexChildStyle? = null,
    val key: String? = null,
    val hint: String? = null,
    val value: String? = null,
    val options: List<String>? = null,
    val countdown: Int? = null,
) {
    @Suppress("ConstPropertyName")
    object Type {
        const val text = "text"
        const val password = "password"
        const val button = "button"
        const val label = "label"
        const val toggle = "toggle"
        const val select = "select"
    }

    fun style(): FlexChildStyle = style ?: FlexChildStyle.defaultStyle

    override fun equals(other: Any?): Boolean =
        other is RowUi &&
            other.name == name &&
            other.type == type &&
            other.action == action &&
            other.default == default

    override fun hashCode(): Int {
        var result = name.hashCode() + type.hashCode()
        result = 31 * result + (action?.hashCode() ?: 0)
        result = 31 * result + (default?.hashCode() ?: 0)
        return result
    }
}
