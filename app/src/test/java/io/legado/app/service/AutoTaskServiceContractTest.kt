package io.legado.app.service

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AutoTaskServiceContractTest {
    private fun source(path: String): String {
        val root = generateSequence(File(requireNotNull(System.getProperty("user.dir"))).absoluteFile) { it.parentFile }
            .first { File(it, "app/src/main").isDirectory }
        return File(root, path).readText()
    }

    @Test
    fun persistedJobServiceIsDeclaredWithRequiredBootPermission() {
        val manifest = source("app/src/main/AndroidManifest.xml")
        val scheduler = source("app/src/main/java/io/legado/app/service/AutoTaskScheduler.kt")
        val service = source("app/src/main/java/io/legado/app/service/AutoTaskJobService.kt")
        assertTrue(manifest.contains("android.permission.RECEIVE_BOOT_COMPLETED"))
        assertTrue(manifest.contains("android.permission.BIND_JOB_SERVICE"))
        assertTrue(manifest.contains("io.legado.app.service.AutoTaskJobService"))
        assertTrue(scheduler.contains(".setPersisted(true)"))
        assertTrue(scheduler.contains("JOB_ID_FIRST"))
        assertTrue(scheduler.contains("JOB_ID_SECOND"))
        assertTrue(service.contains("AutoTaskRunner.runDueTasks"))
        assertTrue(service.contains("BadcatRuntimeBootstrap.ensure(applicationContext)"))
        assertTrue(service.contains("jobFinished(params, retry)"))
    }

    @Test
    fun applicationInstallsSharedRuntimeBeforeMigratingAndSchedulingTasks() {
        val application = source("app/src/main/java/app/badcat/client/BadcatApplication.kt")
        assertTrue(application.indexOf("BadcatRuntimeBootstrap.ensure(applicationContext)") <
            application.indexOf("AutoTask.all()"))
        assertTrue(application.indexOf("AutoTask.all()") < application.indexOf("AutoTaskScheduler.refresh(applicationContext)"))
        assertTrue(application.contains("createAutoTaskNotificationChannel"))
        assertTrue(application.contains("AppConst.channelIdWeb"))
    }
}
