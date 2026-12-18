package io.legado.app.utils

import io.legado.app.constant.EventBus

fun postEvent(event: String, data: Any?) {
    EventBus.post(event, data)
}
