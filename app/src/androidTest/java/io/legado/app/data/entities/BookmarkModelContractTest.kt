package io.legado.app.data.entities

import android.os.Parcel
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BookmarkModelContractTest {
    @Test
    fun pinnedBookmarkFieldsRoundTripThroughParcelable() {
        val expected = Bookmark(
            time = 1_735_689_600_000L,
            bookName = "Novel",
            bookAuthor = "Author",
            chapterIndex = 12,
            chapterPos = 345,
            chapterName = "Chapter 12",
            bookText = "selected text",
            content = "surrounding chapter content",
        )
        val parcel = Parcel.obtain()
        try {
            expected.writeToParcel(parcel, 0)
            parcel.setDataPosition(0)
            @Suppress("DEPRECATION")
            val actual = parcel.readParcelable<Bookmark>(Bookmark::class.java.classLoader)
            assertEquals(expected, actual)
        } finally {
            parcel.recycle()
        }
    }
}
