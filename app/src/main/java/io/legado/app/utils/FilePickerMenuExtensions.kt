@file:Suppress("unused")

package io.legado.app.utils

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.ImageButton
import androidx.appcompat.view.menu.MenuBuilder
import androidx.appcompat.view.menu.MenuItemImpl
import androidx.appcompat.view.menu.SubMenuBuilder
import androidx.appcompat.widget.SearchView
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.view.forEach
import io.legado.app.R
import io.legado.app.constant.Theme
import io.legado.app.lib.theme.getToolbarTextColor
import io.legado.app.lib.theme.primaryTextColor
import java.lang.reflect.Method

@SuppressLint("RestrictedApi")
@Suppress("UsePropertyAccessSyntax")
fun Menu.applyTint(
    context: Context,
    theme: Theme = Theme.Auto,
    transparentBar: Boolean = false
): Menu = this.let { menu ->
    if (menu is MenuBuilder) menu.setOptionalIconsVisible(true)
    val defaultTextColor = context.getCompatColor(R.color.primaryText)
    val tintColor = MenuExtensions.getMenuColor(context, theme, transparentBar = transparentBar)
    menu.forEach { item ->
        (item as MenuItemImpl).let { impl ->
            impl.icon?.let { icon ->
                DrawableCompat.setTint(
                    DrawableCompat.wrap(icon.mutate()),
                    if (impl.requiresOverflow()) defaultTextColor else tintColor
                )
            }
            (impl.actionView as? SearchView)?.applyTint(tintColor)
        }
    }
    menu
}

@SuppressLint("RestrictedApi")
fun Menu.applyOpenTint(context: Context, showIcon: Boolean = true) {
    if (javaClass.simpleName.equals("MenuBuilder", ignoreCase = true)) {
        val defaultTextColor = context.getCompatColor(R.color.primaryText)
        runCatching {
            var method: Method =
                javaClass.getDeclaredMethod("setOptionalIconsVisible", java.lang.Boolean.TYPE)
            method.isAccessible = true
            method.invoke(this, showIcon)
            if (showIcon) {
                method = javaClass.getDeclaredMethod("getNonActionItems")
                val items = method.invoke(this)
                if (items is ArrayList<*>) {
                    items.filterIsInstance<MenuItem>().forEach { item ->
                        item.icon?.let {
                            DrawableCompat.setTint(DrawableCompat.wrap(it.mutate()), defaultTextColor)
                        }
                    }
                }
            }
        }
    } else if (javaClass.simpleName.equals("SubMenuBuilder", ignoreCase = true)) {
        val defaultTextColor = context.getCompatColor(R.color.primaryText)
        (this as? SubMenuBuilder)?.forEach { item ->
            item.icon?.let {
                DrawableCompat.setTint(DrawableCompat.wrap(it.mutate()), defaultTextColor)
            }
        }
    }
}

fun Menu.iconItemOnLongClick(id: Int, function: (view: View) -> Unit) {
    findItem(id)?.let { item ->
        item.setActionView(R.layout.view_action_button)
        item.actionView?.run {
            contentDescription = item.title
            findViewById<ImageButton>(R.id.item).setImageDrawable(item.icon)
            setOnLongClickListener {
                function(this)
                true
            }
            setOnClickListener { performIdentifierAction(id, 0) }
        }
    }
}

@SuppressLint("RestrictedApi")
inline fun Menu.transaction(block: (Menu) -> Unit) {
    val builder = this as? MenuBuilder
    builder?.stopDispatchingItemsChanged()
    try {
        block(this)
    } finally {
        builder?.startDispatchingItemsChanged()
    }
}

object MenuExtensions {
    fun getMenuColor(
        context: Context,
        theme: Theme = Theme.Auto,
        requiresOverflow: Boolean = false,
        transparentBar: Boolean = false
    ): Int {
        val defaultTextColor = context.getCompatColor(R.color.primaryText)
        if (requiresOverflow) return defaultTextColor
        val primary = context.primaryTextColor
        return when (theme) {
            Theme.Dark -> Color.WHITE
            Theme.Light -> Color.BLACK
            else -> if (transparentBar) context.getToolbarTextColor(true) else primary
        }
    }
}
