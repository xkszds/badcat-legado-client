package io.legado.app.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoAppDatabaseFacadeTest {
    @Test
    fun replacementRuleDaoIsTheProcessSingletonProductionAdapter() {
        val first = appDb
        val second = appDb
        assertSame(first, second)
        assertSame(first.replaceRuleDao, second.replaceRuleDao)
        assertSame(first.coreDatabase, second.coreDatabase)
        assertSame(first.coreModelStore, second.coreModelStore)
        // Room UPDATE semantics: updating an unknown id is a no-op.
        first.replaceRuleDao.enable(Long.MAX_VALUE, false)
    }
}
