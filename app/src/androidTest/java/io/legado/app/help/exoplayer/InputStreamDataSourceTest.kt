package io.legado.app.help.exoplayer

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.datasource.DataSpec
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.ByteArrayInputStream
import java.io.EOFException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InputStreamDataSourceTest {
    @Test
    fun readsOnlyRequestedRangeAfterApplyingDataSpecPosition() {
        val payload = byteArrayOf(0, 1, 2, 3, 4, 5, 6)
        val dataSource = InputStreamDataSource { ByteArrayInputStream(payload) }
        val spec = DataSpec.Builder()
            .setUri(Uri.parse("https://media.example/audio"))
            .setPosition(2)
            .setLength(3)
            .build()

        assertEquals(3L, dataSource.open(spec))
        val buffer = ByteArray(8)
        assertEquals(3, dataSource.read(buffer, 0, buffer.size))
        assertArrayEquals(byteArrayOf(2, 3, 4), buffer.copyOfRange(0, 3))
        assertEquals(C.RESULT_END_OF_INPUT, dataSource.read(buffer, 0, buffer.size))
        assertEquals(spec.uri, dataSource.uri)
        dataSource.close()
    }

    @Test
    fun unknownLengthReadsUntilEndOfStream() {
        val payload = byteArrayOf(10, 11, 12)
        val dataSource = InputStreamDataSource { ByteArrayInputStream(payload) }
        val spec = DataSpec.Builder()
            .setUri(Uri.parse("https://media.example/live"))
            .setPosition(1)
            .setLength(C.LENGTH_UNSET.toLong())
            .build()

        assertEquals(C.LENGTH_UNSET.toLong(), dataSource.open(spec))
        val buffer = ByteArray(8)
        assertEquals(2, dataSource.read(buffer, 0, buffer.size))
        assertArrayEquals(byteArrayOf(11, 12), buffer.copyOfRange(0, 2))
        assertEquals(C.RESULT_END_OF_INPUT, dataSource.read(buffer, 0, buffer.size))
        dataSource.close()
    }

    @Test
    fun prematureEndOfKnownLengthThrowsEofException() {
        val dataSource = InputStreamDataSource { ByteArrayInputStream(byteArrayOf(1, 2)) }
        val spec = DataSpec.Builder()
            .setUri(Uri.parse("https://media.example/truncated"))
            .setLength(3)
            .build()

        dataSource.open(spec)
        val buffer = ByteArray(4)
        assertThrows(EOFException::class.java) {
            dataSource.read(buffer, 0, buffer.size)
        }
        dataSource.close()
    }
}
