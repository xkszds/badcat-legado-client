package io.legado.app.help

import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/** Pinned process-wide single-thread executor used for deferred bitmap recycling. */
val globalExecutor: ExecutorService by lazy { Executors.newSingleThreadExecutor() }
