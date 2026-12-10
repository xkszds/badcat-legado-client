package app.badcat.client.runtime

import com.script.ScriptBindings
import com.script.ScriptException
import com.script.rhino.RhinoContext
import com.script.rhino.RhinoRecursionError
import com.script.rhino.RhinoScriptEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import org.htmlunit.corejs.javascript.BaseFunction
import org.htmlunit.corejs.javascript.Context
import org.htmlunit.corejs.javascript.Scriptable
import org.htmlunit.corejs.javascript.VarScope
import org.htmlunit.corejs.javascript.ScriptableObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RhinoNestedEvaluationContextTest {

    @Test
    fun nestedEvaluationKeepsOuterContextScopeAndExecutionGate() = runBlocking {
        val scope = ScriptBindings()
        var originalContext: RhinoContext? = null
        var originalCoroutineContext: kotlin.coroutines.CoroutineContext? = null
        var originalDepth = -1
        var stateRestored = false
        var sameThreadInsideNestedEval = false
        var sameContextInsideNestedEval = false
        var outerThread: Thread? = null
        val markerJob = Job()

        ScriptableObject.putProperty(scope, "nestedContextProbe", object : BaseFunction() {
            override fun call(
                cx: Context,
                callScope: VarScope,
                thisObj: Scriptable,
                args: Array<Any>,
            ): Any? {
                sameThreadInsideNestedEval = Thread.currentThread() === outerThread
                sameContextInsideNestedEval = Context.getCurrentContext() === originalContext
                return true
            }
        })

        ScriptableObject.putProperty(scope, "nested", object : BaseFunction() {
            override fun call(
                cx: Context,
                callScope: VarScope,
                thisObj: Scriptable,
                args: Array<Any>,
            ): Any? {
                val active = cx as RhinoContext
                outerThread = Thread.currentThread()
                originalContext = active
                active.coroutineContext = markerJob
                originalCoroutineContext = active.coroutineContext
                originalDepth = active.recursiveCount

                val nestedResult = RhinoScriptEngine.evalNested(
                    "nestedContextProbe(); var nestedValue = outerValue + '-nested'; nestedValue;",
                    scope,
                )

                stateRestored =
                    Context.getCurrentContext() === active &&
                    active.allowScriptRun &&
                    active.coroutineContext === originalCoroutineContext &&
                    active.recursiveCount == originalDepth
                return nestedResult
            }
        })

        try {
            val result = RhinoScriptEngine.evalSuspend(
                "var outerValue = 'outer'; var nestedResult = nested(); " +
                    "outerValue + ':' + nestedResult + ':' + nestedValue;",
                scope,
            )
            assertEquals("outer:outer-nested:outer-nested", result)
            assertTrue(stateRestored)
            assertTrue(sameThreadInsideNestedEval)
            assertTrue(sameContextInsideNestedEval)
            assertTrue(originalContext?.allowScriptRun == false)
            assertEquals(0, originalContext?.recursiveCount)
        } finally {
            markerJob.cancel()
        }
    }

    @Test
    fun nestedEvaluationFailureRestoresOuterGateAndAllowsOuterScriptToContinue() = runBlocking {
        val scope = ScriptBindings()
        var restoredAfterFailure = false

        ScriptableObject.putProperty(scope, "nestedFailure", object : BaseFunction() {
            override fun call(
                cx: Context,
                callScope: VarScope,
                thisObj: Scriptable,
                args: Array<Any>,
            ): Any? {
                val active = cx as RhinoContext
                val depth = active.recursiveCount
                try {
                    RhinoScriptEngine.evalNested("throw new Error('nested failure');", scope)
                } catch (_: ScriptException) {
                    restoredAfterFailure =
                        Context.getCurrentContext() === active &&
                        active.allowScriptRun &&
                        active.recursiveCount == depth
                }
                return "caught"
            }
        })

        val result = RhinoScriptEngine.evalSuspend(
            "nestedFailure() + ':outer-continues';",
            scope,
        )
        assertEquals("caught:outer-continues", result)
        assertTrue(restoredAfterFailure)
    }


    @Test
    fun nestedEvaluationCanReadAndUpdateOuterLexicalBinding() = runBlocking {
        val scope = ScriptBindings()

        ScriptableObject.putProperty(scope, "nestedLexical", object : BaseFunction() {
            override fun call(
                cx: Context,
                callScope: VarScope,
                thisObj: Scriptable,
                args: Array<Any>,
            ): Any? = RhinoScriptEngine.evalNested(
                "lexicalValue = lexicalValue + '-nested'; lexicalValue;",
                scope,
            )
        })

        val result = RhinoScriptEngine.evalSuspend(
            "let lexicalValue = 'outer-lexical'; nestedLexical(); lexicalValue;",
            scope,
        )

        assertEquals("outer-lexical-nested", result)
    }

    @Test
    fun nestedEvaluationFailsClosedOnAnotherThread() = runBlocking {
        val scope = ScriptBindings()
        var crossThreadFailure: Throwable? = null
        var workerFinished = false

        ScriptableObject.putProperty(scope, "probeOtherThread", object : BaseFunction() {
            override fun call(
                cx: Context,
                callScope: VarScope,
                thisObj: Scriptable,
                args: Array<Any>,
            ): Any? {
                val worker = Thread {
                    try {
                        RhinoScriptEngine.evalNested("1 + 1", scope)
                    } catch (failure: Throwable) {
                        crossThreadFailure = failure
                    } finally {
                        workerFinished = true
                    }
                }
                worker.start()
                worker.join(5_000)
                assertTrue(!worker.isAlive)
                assertTrue(workerFinished)
                return "checked"
            }
        })

        val result = RhinoScriptEngine.evalSuspend(
            "probeOtherThread() + ':outer-continues';",
            scope,
        )

        assertEquals("checked:outer-continues", result)
        assertTrue(crossThreadFailure is IllegalStateException)
    }

    @Test
    fun nestedEvaluationPreservesParentCancellation() {
        val scope = ScriptBindings()

        ScriptableObject.putProperty(scope, "cancelNested", object : BaseFunction() {
            override fun call(
                cx: Context,
                callScope: VarScope,
                thisObj: Scriptable,
                args: Array<Any>,
            ): Any? {
                val active = cx as RhinoContext
                val previousContext = active.coroutineContext
                val cancelledJob = Job().apply { cancel() }
                active.coroutineContext = cancelledJob
                try {
                    return RhinoScriptEngine.evalNested("1 + 1", scope)
                } finally {
                    active.coroutineContext = previousContext
                }
            }
        })

        assertThrows(CancellationException::class.java) {
            runBlocking {
                RhinoScriptEngine.evalSuspend("cancelNested();", scope)
            }
        }
    }

    @Test
    fun nestedEvaluationFailsClosedWithoutAnActiveRhinoContext() {
        val scope = ScriptBindings()
        assertThrows(IllegalStateException::class.java) {
            RhinoScriptEngine.evalNested("1 + 1", scope)
        }
    }

    @Test
    fun nestedEvaluationEnforcesRecursionLimitAndRestoresDepth() = runBlocking {
        val scope = ScriptBindings()
        var restoredDepth = -1

        ScriptableObject.putProperty(scope, "atRecursionLimit", object : BaseFunction() {
            override fun call(
                cx: Context,
                callScope: VarScope,
                thisObj: Scriptable,
                args: Array<Any>,
            ): Any? {
                val active = cx as RhinoContext
                active.recursiveCount = 9
                try {
                    assertThrows(RhinoRecursionError::class.java) {
                        RhinoScriptEngine.evalNested("1 + 1", scope)
                    }
                } finally {
                    restoredDepth = active.recursiveCount
                    active.recursiveCount = 1
                }
                return "limited"
            }
        })

        val result = RhinoScriptEngine.evalSuspend(
            "atRecursionLimit() + ':outer-continues';",
            scope,
        )
        assertEquals("limited:outer-continues", result)
        assertEquals(1, restoredDepth)
    }
}
