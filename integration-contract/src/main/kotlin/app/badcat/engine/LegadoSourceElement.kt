package app.badcat.engine

import org.jsoup.Jsoup
import org.jsoup.select.Elements

/**
 * Safe JavaScript-facing wrapper for Legado's element helpers. Only parsed
 * text, HTML, attributes and descendant selection are exposed.
 */
class LegadoSourceElement(
    private val fragments: List<String>,
    private val baseUri: String = "",
    private val selectionContext: List<String>? = null,
    private val selectionIndex: Int = 0,
    private val selectionParents: List<String?>? = null,
    private val selectionAncestors: List<List<String>>? = null,
) {
    constructor(fragment: String, baseUri: String = "") : this(listOf(fragment), baseUri)

    private fun elements(): Elements {
        val result = Elements()
        fragments.forEach { fragment ->
            val body = Jsoup.parseBodyFragment(fragment, baseUri).body()
            if (body.children().isEmpty()) {
                if (body.html().isNotBlank()) result.add(body)
            } else result.addAll(body.children())
        }
        return result
    }

    fun text(): String = elements().text()
    fun html(): String = elements().html()
    fun attr(name: String): String = elements().firstOrNull()?.attr(name).orEmpty()
    fun hasAttr(name: String): Boolean = elements().firstOrNull()?.hasAttr(name) ?: false
    fun `val`(): String = elements().firstOrNull()?.`val`().orEmpty()
    fun data(): String = elements().firstOrNull()?.data().orEmpty()
    fun select(selector: String): LegadoSourceElement {
        val selected = elements().select(selector)
        val html = selected.map { it.outerHtml() }
        val inheritedParent = parent()?.toString()
        val inheritedAncestors = parents().map { it.toString() }
        val localAncestors = selected.map { element -> element.parents().map { it.outerHtml() } }
        return LegadoSourceElement(
            fragments = html,
            baseUri = baseUri,
            selectionContext = html,
            selectionParents = localAncestors.map { it.firstOrNull() ?: inheritedParent },
            selectionAncestors = localAncestors.map { chain ->
                if (chain.isEmpty()) inheritedAncestors else chain + inheritedAncestors
            },
        )
    }
    fun selectFirst(selector: String): LegadoSourceElement? = select(selector).first()
    fun first(): LegadoSourceElement? = if (contextHtml().isEmpty()) null else selectedElement(0)
    fun last(): LegadoSourceElement? = if (contextHtml().isEmpty()) null else selectedElement(contextHtml().lastIndex)
    fun parent(): LegadoSourceElement? = if (selectionContext != null) {
        selectionParents?.getOrNull(selectionIndex)?.let { LegadoSourceElement(it, baseUri) }
    } else {
        elements().firstOrNull()?.parents()?.firstOrNull()?.let { LegadoSourceElement(it.outerHtml(), baseUri) }
    }
    fun parents(): LegadoSourceElementList = LegadoSourceElementList(
        if (selectionContext != null) {
            selectionAncestors?.getOrNull(selectionIndex)?.map { LegadoSourceElement(it, baseUri) }.orEmpty()
        } else {
            elements().firstOrNull()?.parents()?.map { LegadoSourceElement(it.outerHtml(), baseUri) }.orEmpty()
        },
    )
    fun next(): LegadoSourceElement? = selectedElement(selectionIndex + 1)
    fun prev(): LegadoSourceElement? = selectedElement(selectionIndex - 1)
    fun siblings(): LegadoSourceElementList = LegadoSourceElementList(
        contextHtml().indices
            .filter { it != selectionIndex }
            .mapNotNull { index -> selectedElement(index) },
    )
    fun size(): Int = elements().size
    fun getLength(): Int = size()
    fun get(index: Int): LegadoSourceElement =
        selectedElement(index) ?: throw IndexOutOfBoundsException("Index: $index, size: ${contextHtml().size}")
    fun toArray(): Array<LegadoSourceElement> =
        contextHtml().indices.mapNotNull(::selectedElement).toTypedArray()

    private fun contextHtml(): List<String> =
        selectionContext ?: elements().map { it.outerHtml() }

    private fun contextParents(): List<String?> =
        if (selectionContext != null && selectionParents == null) emptyList()
        else selectionParents ?: elements().map { it.parents().firstOrNull()?.outerHtml() }

    private fun contextAncestors(): List<List<String>> =
        if (selectionContext != null && selectionAncestors == null) emptyList()
        else selectionAncestors ?: elements().map { element -> element.parents().map { it.outerHtml() } }

    /** A bounded snapshot of the selection navigation context for IPC. */
    fun selectionSnapshot(): SelectionSnapshot = SelectionSnapshot(
        items = contextHtml(),
        index = selectionIndex,
        parents = contextParents(),
        ancestors = contextAncestors(),
    )

    companion object {
        /** Preserve list order so JavaScript .first().next() and .last().prev() work. */
        fun fromSelection(
            items: List<String>,
            baseUri: String,
            parentHtml: String? = null,
            ancestors: List<String> = emptyList(),
            sourceHtml: String? = null,
            selectionParents: List<String?>? = null,
            selectionAncestors: List<List<String>>? = null,
        ): List<LegadoSourceElement> {
            // Re-associate selected fragments with their original document once
            // per collection so parent/ancestor methods do not lose DOM context
            // when the WebView bridge serializes individual elements.
            val sourceElements = sourceHtml?.let { Jsoup.parse(it, baseUri).getAllElements().toList() }.orEmpty()
            val usedSourceIndices = HashSet<Int>()
            val matched = items.map { html ->
                val index = sourceElements.indices.firstOrNull { candidate ->
                    candidate !in usedSourceIndices && sourceElements[candidate].outerHtml() == html
                }
                if (index == null) null else {
                    usedSourceIndices += index
                    sourceElements[index]
                }
            }
            val parentValues = selectionParents
                ?.takeIf { it.size == items.size }
                ?: items.indices.map { index -> matched[index]?.parent()?.outerHtml() ?: parentHtml }
            val ancestorValues = selectionAncestors
                ?.takeIf { it.size == items.size }
                ?: items.indices.map { index ->
                    matched[index]?.parents()?.map { it.outerHtml() }
                        ?: if (parentHtml != null) listOf(parentHtml) + ancestors else ancestors
                }
            return items.mapIndexed { index, html ->
                LegadoSourceElement(
                    fragments = listOf(html),
                    baseUri = baseUri,
                    selectionContext = items,
                    selectionIndex = index,
                    selectionParents = parentValues.takeIf { values -> values.any { it != null } },
                    selectionAncestors = ancestorValues.takeIf { values -> values.any { it.isNotEmpty() } },
                )
            }
        }
    }

    private fun selectedElement(index: Int): LegadoSourceElement? {
        val context = contextHtml()
        val html = context.getOrNull(index) ?: return null
        return LegadoSourceElement(
            fragments = listOf(html),
            baseUri = baseUri,
            selectionContext = context,
            selectionIndex = index,
            selectionParents = contextParents(),
            selectionAncestors = contextAncestors(),
        )
    }
    fun ownText(): String = elements().firstOrNull()?.ownText().orEmpty()
    fun tagName(): String = elements().firstOrNull()?.tagName().orEmpty()
    fun className(): String = elements().firstOrNull()?.className().orEmpty()
    fun id(): String = elements().firstOrNull()?.id().orEmpty()
    fun hasClass(name: String): Boolean = elements().firstOrNull()?.hasClass(name) ?: false
    fun isSelector(selector: String): Boolean = elements().any { it.`is`(selector) }
    fun has(selector: String): Boolean = elements().any { it.select(selector).isNotEmpty() }
    fun eachText(): List<String> = elements().map { it.text() }
    fun eachAttr(attribute: String): List<String> = elements().filter { it.hasAttr(attribute) }.map { it.attr(attribute) }
    fun not(selector: String): LegadoSourceElementList =
        LegadoSourceElementList(toArray().filterNot { it.isSelector(selector) })
    fun absUrl(attribute: String): String = elements().firstOrNull()?.absUrl(attribute).orEmpty()
    fun children(): LegadoSourceElementList {
        val inheritedAncestors = parents().map { it.toString() }
        return LegadoSourceElementList(
            elements().flatMap { element ->
                val childHtml = element.children().map { it.outerHtml() }
                fromSelection(
                    items = childHtml,
                    baseUri = baseUri,
                    parentHtml = element.outerHtml(),
                    ancestors = element.parents().map { it.outerHtml() } + inheritedAncestors,
                )
            },
        )
    }
    override fun toString(): String = elements().joinToString("") { it.outerHtml() }
}

/** Java-list-compatible collection with .size(), .get(), .toArray() and indexed access. */
data class SelectionSnapshot(
    val items: List<String>,
    val index: Int,
    val parents: List<String?>,
    val ancestors: List<List<String>>,
)

class LegadoSourceElementList(private val items: List<LegadoSourceElement>) :
    java.util.AbstractList<LegadoSourceElement>() {
    override val size: Int
        get() = items.size

    override fun get(index: Int): LegadoSourceElement = items[index]
    fun first(): LegadoSourceElement? = items.firstOrNull()
    fun last(): LegadoSourceElement? = items.lastOrNull()
    fun getLength(): Int = size

    /** Collection-level methods mirror Jsoup Elements returned by AnalyzeRule.getElement(). */
    fun text(): String = items.map { it.text() }.filter(String::isNotBlank).joinToString(" ")
    fun html(): String = items.joinToString("") { it.html() }
    fun attr(name: String): String = items.firstOrNull()?.attr(name).orEmpty()
    fun hasAttr(name: String): Boolean = items.firstOrNull()?.hasAttr(name) ?: false
    fun `val`(): String = items.firstOrNull()?.`val`().orEmpty()
    fun data(): String = items.firstOrNull()?.data().orEmpty()
    fun ownText(): String = items.map { it.ownText() }.filter(String::isNotBlank).joinToString(" ")
    fun tagName(): String = items.firstOrNull()?.tagName().orEmpty()
    fun className(): String = items.firstOrNull()?.className().orEmpty()
    fun id(): String = items.firstOrNull()?.id().orEmpty()
    fun hasClass(name: String): Boolean = items.firstOrNull()?.hasClass(name) ?: false
    fun isSelector(selector: String): Boolean = items.any { it.isSelector(selector) }
    fun has(selector: String): Boolean = items.any { it.has(selector) }
    fun eachText(): List<String> = items.map { it.text() }
    fun eachAttr(attribute: String): List<String> = items.filter { it.hasAttr(attribute) }.map { it.attr(attribute) }
    fun not(selector: String): LegadoSourceElementList =
        LegadoSourceElementList(items.filterNot { it.isSelector(selector) })
    fun eq(index: Int): LegadoSourceElementList =
        LegadoSourceElementList(listOfNotNull(items.getOrNull(index)))
    fun absUrl(attribute: String): String = items.firstOrNull()?.absUrl(attribute).orEmpty()
    fun select(selector: String): LegadoSourceElementList =
        LegadoSourceElementList(items.flatMap { it.select(selector).toArray().toList() })
    fun selectFirst(selector: String): LegadoSourceElement? = select(selector).first()
    fun parent(): LegadoSourceElement? = items.firstOrNull()?.parent()
    fun parents(): LegadoSourceElementList =
        LegadoSourceElementList(items.flatMap { element -> element.parents().map { it } })
    fun children(): LegadoSourceElementList =
        LegadoSourceElementList(items.flatMap { parent -> parent.children().map { it } })
    fun outerHtml(): String = items.joinToString("") { it.toString() }
    override fun toString(): String = outerHtml()
}
