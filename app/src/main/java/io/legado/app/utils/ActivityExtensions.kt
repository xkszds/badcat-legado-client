package io.legado.app.utils

import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.DialogFragment

fun AppCompatActivity.showDialogFragment(dialogFragment: DialogFragment) {
    if (isFinishing || isDestroyed || supportFragmentManager.isStateSaved) return
    dialogFragment.show(supportFragmentManager, dialogFragment::class.simpleName)
}
