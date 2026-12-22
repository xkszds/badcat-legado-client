package app.badcat.client.storage

import android.content.Context
import android.util.AtomicFile
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.withTransaction
import app.badcat.engine.*
import io.legado.app.data.entities.BookSourceCheckState
import io.legado.app.data.entities.BookSourcePart
import io.legado.app.data.entities.ReadRecord
import io.legado.app.data.entities.withDisplayMetadata
import io.legado.app.data.entities.Server
import io.legado.app.utils.GSON
import com.google.gson.JsonParser
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "book_sources", primaryKeys = ["bookSourceUrl"], indices = [Index(value = ["bookSourceUrl"], unique = false)])
@TypeConverters(LegadoRoomConverters::class)
data class LegadoBookSourceEntity(
    @ColumnInfo(name = "bookSourceUrl")
    val bookSourceUrl: String = "",
    @ColumnInfo(name = "bookSourceName")
    val bookSourceName: String = "",
    @ColumnInfo(name = "bookSourceGroup")
    val bookSourceGroup: String? = null,
    @ColumnInfo(name = "bookSourceType")
    val bookSourceType: Int = 0,
    @ColumnInfo(name = "bookUrlPattern")
    val bookUrlPattern: String? = null,
    @ColumnInfo(name = "customOrder", defaultValue = "0")
    val customOrder: Int = 0,
    @ColumnInfo(name = "enabled", defaultValue = "1")
    val enabled: Boolean = true,
    @ColumnInfo(name = "enabledExplore", defaultValue = "1")
    val enabledExplore: Boolean = true,
    @ColumnInfo(name = "jsLib")
    val jsLib: String? = null,
    @ColumnInfo(name = "enabledCookieJar", defaultValue = "0")
    val enabledCookieJar: Boolean? = true,
    @ColumnInfo(name = "concurrentRate")
    val concurrentRate: String? = null,
    @ColumnInfo(name = "header")
    val header: String? = null,
    @ColumnInfo(name = "loginUrl")
    val loginUrl: String? = null,
    @ColumnInfo(name = "loginUi")
    val loginUi: String? = null,
    @ColumnInfo(name = "loginCheckJs")
    val loginCheckJs: String? = null,
    @ColumnInfo(name = "coverDecodeJs")
    val coverDecodeJs: String? = null,
    @ColumnInfo(name = "bookSourceComment")
    val bookSourceComment: String? = null,
    @ColumnInfo(name = "variableComment")
    val variableComment: String? = null,
    @ColumnInfo(name = "lastUpdateTime")
    val lastUpdateTime: Long = 0L,
    @ColumnInfo(name = "respondTime")
    val respondTime: Long = 180000L,
    @ColumnInfo(name = "weight")
    val weight: Int = 0,
    @ColumnInfo(name = "exploreUrl")
    val exploreUrl: String? = null,
    @ColumnInfo(name = "exploreScreen")
    val exploreScreen: String? = null,
    @ColumnInfo(name = "ruleExplore")
    val ruleExplore: LegadoExploreRule? = null,
    @ColumnInfo(name = "searchUrl")
    val searchUrl: String? = null,
    @ColumnInfo(name = "ruleSearch")
    val ruleSearch: LegadoSearchRule? = null,
    @ColumnInfo(name = "ruleBookInfo")
    val ruleBookInfo: LegadoBookInfoRule? = null,
    @ColumnInfo(name = "ruleToc")
    val ruleToc: LegadoTocRule? = null,
    @ColumnInfo(name = "ruleContent")
    val ruleContent: LegadoContentRule? = null,
    @ColumnInfo(name = "ruleReview")
    val ruleReview: LegadoReviewRule? = null,
    @ColumnInfo(name = "mainJs")
    val mainJs: String? = null,
    @ColumnInfo(name = "eventListener", defaultValue = "0")
    val eventListener: Boolean = false,
    @ColumnInfo(name = "customButton", defaultValue = "0")
    val customButton: Boolean = false,
)

@Entity(tableName = "books", primaryKeys = ["bookUrl"], indices = [Index(value = ["name", "author"], unique = true)])
@TypeConverters(LegadoRoomConverters::class)
data class LegadoBookEntity(
    @ColumnInfo(name = "bookUrl", defaultValue = "''")
    val bookUrl: String = "",
    @ColumnInfo(name = "tocUrl", defaultValue = "''")
    val tocUrl: String = "",
    @ColumnInfo(name = "origin", defaultValue = "'loc_book'")
    val origin: String = "loc_book",
    @ColumnInfo(name = "originName", defaultValue = "''")
    val originName: String = "",
    @ColumnInfo(name = "name", defaultValue = "''")
    val name: String = "",
    @ColumnInfo(name = "author", defaultValue = "''")
    val author: String = "",
    @ColumnInfo(name = "kind")
    val kind: String? = null,
    @ColumnInfo(name = "customTag")
    val customTag: String? = null,
    @ColumnInfo(name = "coverUrl")
    val coverUrl: String? = null,
    @ColumnInfo(name = "customCoverUrl")
    val customCoverUrl: String? = null,
    @ColumnInfo(name = "intro")
    val intro: String? = null,
    @ColumnInfo(name = "customIntro")
    val customIntro: String? = null,
    @ColumnInfo(name = "charset")
    val charset: String? = null,
    @ColumnInfo(name = "type", defaultValue = "0")
    val type: Int = 8,
    @ColumnInfo(name = "group", defaultValue = "0")
    val group: Long = 0L,
    @ColumnInfo(name = "latestChapterTitle")
    val latestChapterTitle: String? = null,
    @ColumnInfo(name = "latestChapterTime", defaultValue = "0")
    val latestChapterTime: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "lastCheckTime", defaultValue = "0")
    val lastCheckTime: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "lastCheckCount", defaultValue = "0")
    val lastCheckCount: Int = 0,
    @ColumnInfo(name = "totalChapterNum", defaultValue = "0")
    val totalChapterNum: Int = 0,
    @ColumnInfo(name = "durChapterTitle")
    val durChapterTitle: String? = null,
    @ColumnInfo(name = "durChapterIndex", defaultValue = "0")
    val durChapterIndex: Int = 0,
    @ColumnInfo(name = "durVolumeIndex", defaultValue = "0")
    val durVolumeIndex: Int = 0,
    @ColumnInfo(name = "chapterInVolumeIndex", defaultValue = "0")
    val chapterInVolumeIndex: Int = 0,
    @ColumnInfo(name = "durChapterPos", defaultValue = "0")
    val durChapterPos: Int = 0,
    @ColumnInfo(name = "durChapterTime", defaultValue = "0")
    val durChapterTime: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "wordCount")
    val wordCount: String? = null,
    @ColumnInfo(name = "canUpdate", defaultValue = "1")
    val canUpdate: Boolean = true,
    @ColumnInfo(name = "order", defaultValue = "0")
    val order: Int = 0,
    @ColumnInfo(name = "originOrder", defaultValue = "0")
    val originOrder: Int = 0,
    @ColumnInfo(name = "variable")
    val variable: String? = null,
    @ColumnInfo(name = "readConfig")
    val readConfig: LegadoReadConfig? = null,
    @ColumnInfo(name = "syncTime", defaultValue = "0")
    val syncTime: Long = 0L,
    @ColumnInfo(name = "persistedCoverUrl")
    val persistedCoverUrl: String? = null,
)

@Entity(tableName = "chapters", primaryKeys = ["url", "bookUrl"], indices = [Index(value = ["bookUrl"], unique = false), Index(value = ["bookUrl", "index"], unique = true)], foreignKeys = [ForeignKey(entity = LegadoBookEntity::class, parentColumns = ["bookUrl"], childColumns = ["bookUrl"], onDelete = ForeignKey.CASCADE)])
@TypeConverters(LegadoRoomConverters::class)
data class LegadoBookChapterEntity(
    @ColumnInfo(name = "url")
    val url: String = "",
    @ColumnInfo(name = "title")
    val title: String = "",
    @ColumnInfo(name = "isVolume")
    val isVolume: Boolean = false,
    @ColumnInfo(name = "baseUrl")
    val baseUrl: String = "",
    @ColumnInfo(name = "bookUrl")
    val bookUrl: String = "",
    @ColumnInfo(name = "index")
    val index: Int = 0,
    @ColumnInfo(name = "isVip")
    val isVip: Boolean = false,
    @ColumnInfo(name = "isPay")
    val isPay: Boolean = false,
    @ColumnInfo(name = "resourceUrl")
    val resourceUrl: String? = null,
    @ColumnInfo(name = "tag")
    val tag: String? = null,
    @ColumnInfo(name = "wordCount")
    val wordCount: String? = null,
    @ColumnInfo(name = "start")
    val start: Long? = null,
    @ColumnInfo(name = "end")
    val end: Long? = null,
    @ColumnInfo(name = "startFragmentId")
    val startFragmentId: String? = null,
    @ColumnInfo(name = "endFragmentId")
    val endFragmentId: String? = null,
    @ColumnInfo(name = "variable")
    val variable: String? = null,
    @ColumnInfo(name = "imgUrl")
    val imgUrl: String? = null,
)

@Entity(tableName = "searchBooks", primaryKeys = ["bookUrl"], indices = [Index(value = ["bookUrl"], unique = true), Index(value = ["origin"], unique = false)], foreignKeys = [ForeignKey(entity = LegadoBookSourceEntity::class, parentColumns = ["bookSourceUrl"], childColumns = ["origin"], onDelete = ForeignKey.CASCADE)])
@TypeConverters(LegadoRoomConverters::class)
data class LegadoSearchBookEntity(
    @ColumnInfo(name = "bookUrl")
    val bookUrl: String = "",
    @ColumnInfo(name = "origin")
    val origin: String = "",
    @ColumnInfo(name = "originName")
    val originName: String = "",
    @ColumnInfo(name = "type")
    val type: Int = 8,
    @ColumnInfo(name = "name")
    val name: String = "",
    @ColumnInfo(name = "author")
    val author: String = "",
    @ColumnInfo(name = "kind")
    val kind: String? = null,
    @ColumnInfo(name = "coverUrl")
    val coverUrl: String? = null,
    @ColumnInfo(name = "intro")
    val intro: String? = null,
    @ColumnInfo(name = "wordCount")
    val wordCount: String? = null,
    @ColumnInfo(name = "latestChapterTitle")
    val latestChapterTitle: String? = null,
    @ColumnInfo(name = "tocUrl")
    val tocUrl: String = "",
    @ColumnInfo(name = "time")
    val time: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "variable")
    val variable: String? = null,
    @ColumnInfo(name = "originOrder")
    val originOrder: Int = 0,
    @ColumnInfo(name = "chapterWordCountText")
    val chapterWordCountText: String? = null,
    @ColumnInfo(name = "chapterWordCount", defaultValue = "-1")
    val chapterWordCount: Int = -1,
    @ColumnInfo(name = "respondTime", defaultValue = "-1")
    val respondTime: Int = -1,
)


@Entity(tableName = "legado_book_source_raw", foreignKeys = [ForeignKey(entity = LegadoBookSourceEntity::class, parentColumns = ["bookSourceUrl"], childColumns = ["sourceId"], onDelete = ForeignKey.CASCADE)], indices = [Index(value = ["sourceId"], unique = true)])
data class LegadoBookSourceRawEntity(@PrimaryKey val sourceId: String, val rawJson: String)


@Entity(tableName = "legado_book_raw", foreignKeys = [ForeignKey(entity = LegadoBookEntity::class, parentColumns = ["bookUrl"], childColumns = ["bookUrl"], onDelete = ForeignKey.CASCADE)])
data class LegadoBookRawEntity(@PrimaryKey val bookUrl: String, val rawJson: String)

@Entity(tableName = "legado_chapter_raw", primaryKeys = ["url", "bookUrl"], foreignKeys = [ForeignKey(entity = LegadoBookChapterEntity::class, parentColumns = ["url", "bookUrl"], childColumns = ["url", "bookUrl"], onDelete = ForeignKey.CASCADE)])
data class LegadoBookChapterRawEntity(val url: String, val bookUrl: String, val rawJson: String)

@Entity(tableName = "legado_search_book_raw", foreignKeys = [ForeignKey(entity = LegadoSearchBookEntity::class, parentColumns = ["bookUrl"], childColumns = ["bookUrl"], onDelete = ForeignKey.CASCADE)])
data class LegadoSearchBookRawEntity(@PrimaryKey val bookUrl: String, val rawJson: String)

@Entity(
 tableName = "book_source_check_states",
 foreignKeys = [ForeignKey(
  entity = LegadoBookSourceEntity::class,
  parentColumns = ["bookSourceUrl"],
  childColumns = ["bookSourceUrl"],
  onDelete = ForeignKey.CASCADE,
 )],
)
data class LegadoBookSourceCheckStateEntity(
 @PrimaryKey val bookSourceUrl: String,
 val revision: String = UUID.randomUUID().toString(),
 val sourceRevision: String = UUID.randomUUID().toString(),
 val status: String = "NEEDS_CHECK",
 val checkedAt: Long = 0L,
 val detail: String = "",
)

const val BOOK_SOURCE_PART_VIEW = """
select b.bookSourceUrl, bookSourceName, bookSourceGroup, customOrder, enabled, enabledExplore,
    (loginUrl is not null and trim(loginUrl) <> ''
     or (mainJs is not null and trim(mainJs) <> ''
         and loginUi is not null
         and replace(replace(replace(replace(loginUi, ' ', ''), char(9), ''), char(10), ''), char(13), '') not in ('', '[]'))) hasLoginUrl,
    lastUpdateTime, respondTime, weight,
    (exploreUrl is not null and trim(exploreUrl) <> '') hasExploreUrl,
    eventListener, bookSourceType,
    (mainJs is not null and trim(mainJs) <> '') hasJs,
    coalesce(c.status, 'NEEDS_CHECK') checkStatus,
    coalesce(c.revision, '') checkRevision,
    coalesce(c.sourceRevision, '') sourceRevision,
    coalesce(c.checkedAt, 0) checkedAt,
    coalesce(c.detail, '') checkDetail
    from book_sources b left join book_source_check_states c on b.bookSourceUrl = c.bookSourceUrl
"""


@Entity(
    tableName = "readRecord",
    primaryKeys = ["deviceId", "bookName", "author"],
    indices = [
        Index(
            name = "index_readRecord_snapshot",
            value = ["displayBookName", "displayAuthor", "lastRead", "deviceId", "bookName", "author"],
            orders = [Index.Order.ASC, Index.Order.ASC, Index.Order.DESC, Index.Order.ASC, Index.Order.ASC, Index.Order.ASC],
        ),
        Index(value = ["bookName", "author"]),
    ],
)
data class LegadoReadRecordEntity(
    val deviceId: String,
    val bookName: String,
    @ColumnInfo(defaultValue = "") val author: String = "",
    @ColumnInfo(defaultValue = "0") val readTime: Long = 0L,
    @ColumnInfo(defaultValue = "0") val lastRead: Long = 0L,
    val lastChapterTitle: String? = null,
    @ColumnInfo(defaultValue = "-1") val lastChapterIndex: Int = -1,
    @ColumnInfo(defaultValue = "0") val lastChapterPos: Int = 0,
    val coverUrl: String? = null,
    val resolvedAuthor: String? = null,
    @ColumnInfo(defaultValue = "''") val displayBookName: String = bookName,
    @ColumnInfo(defaultValue = "''") val displayAuthor: String = if (author.isEmpty()) resolvedAuthor.orEmpty() else author,
    @ColumnInfo(defaultValue = "0") val metadataEditedAt: Long = 0L,
    @ColumnInfo(defaultValue = "'{}'") val rawJson: String = "{}",
)

@Entity(tableName = "legado_migration_markers")
data class LegadoMigrationMarkerEntity(@PrimaryKey val id: String, val sha256: String, val importedCount: Int, val completedAt: Long)


fun LegadoBookSourceCheckStateEntity.toModel() = BookSourceCheckState(
 bookSourceUrl = bookSourceUrl,
 revision = revision,
 sourceRevision = sourceRevision,
 status = status,
 checkedAt = checkedAt,
 detail = detail,
)

fun BookSourceCheckState.toRoomEntity() = LegadoBookSourceCheckStateEntity(
 bookSourceUrl = bookSourceUrl,
 revision = revision,
 sourceRevision = sourceRevision,
 status = status,
 checkedAt = checkedAt,
 detail = detail,
)

class LegadoBookSourceCheckStateStore(private val db: LegadoCoreDatabase) {
 suspend fun get(sourceUrl: String): BookSourceCheckState? =
  db.bookSourceCheckStates().get(sourceUrl)?.toModel()
 suspend fun all(): List<BookSourceCheckState> =
  db.bookSourceCheckStates().all().map(LegadoBookSourceCheckStateEntity::toModel)
 suspend fun save(state: BookSourceCheckState) =
  db.bookSourceCheckStates().save(state.toRoomEntity())
 suspend fun delete(sourceUrl: String): Int =
  db.bookSourceCheckStates().delete(sourceUrl)
}

@Dao interface LegadoServerDao {
    @Query("SELECT * FROM servers WHERE id = :id LIMIT 1")
    fun get(id: Long): Server?

    @Query("SELECT * FROM servers ORDER BY sortNumber ASC, name COLLATE NOCASE ASC")
    fun all(): List<Server>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(server: Server)

    @Update
    fun update(server: Server)

    @Query("DELETE FROM servers WHERE id = :id")
    fun delete(id: Long): Int
}

@Dao interface LegadoBookSourcePartDao {
 @Query("SELECT * FROM book_sources_part WHERE bookSourceUrl = :sourceUrl LIMIT 1") suspend fun get(sourceUrl: String): BookSourcePart?
 @Query("SELECT * FROM book_sources_part ORDER BY customOrder ASC") suspend fun all(): List<BookSourcePart>
}

@Dao interface LegadoBookSourceCheckStateDao {
 @Query("SELECT * FROM book_source_check_states WHERE bookSourceUrl = :sourceUrl LIMIT 1") suspend fun get(sourceUrl: String): LegadoBookSourceCheckStateEntity?
 @Query("SELECT * FROM book_source_check_states ORDER BY bookSourceUrl ASC") suspend fun all(): List<LegadoBookSourceCheckStateEntity>
 @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun save(state: LegadoBookSourceCheckStateEntity)
 @Query("DELETE FROM book_source_check_states WHERE bookSourceUrl = :sourceUrl") suspend fun delete(sourceUrl: String): Int
}

@Dao interface LegadoBookSourceDao {
 @Query("SELECT * FROM book_sources ORDER BY customOrder ASC, bookSourceName COLLATE NOCASE ASC") suspend fun all(): List<LegadoBookSourceEntity>
 @Query("SELECT * FROM book_sources WHERE bookSourceUrl = :sourceId LIMIT 1") suspend fun get(sourceId: String): LegadoBookSourceEntity?
 @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(items: List<LegadoBookSourceEntity>)
 @Update suspend fun update(item: LegadoBookSourceEntity)
 @Query("DELETE FROM book_sources WHERE bookSourceUrl = :sourceId") suspend fun delete(sourceId: String): Int
}
@Dao interface LegadoBookSourceRawDao {
 @Query("SELECT * FROM legado_book_source_raw ORDER BY sourceId ASC") suspend fun all(): List<LegadoBookSourceRawEntity>
 @Query("SELECT * FROM legado_book_source_raw WHERE sourceId = :sourceId LIMIT 1") suspend fun get(sourceId: String): LegadoBookSourceRawEntity?
 @Query("DELETE FROM legado_book_source_raw WHERE sourceId = :sourceId") suspend fun delete(sourceId: String): Int
 @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(items: List<LegadoBookSourceRawEntity>)
}
@Dao interface LegadoBookDao {
 @Query("SELECT * FROM books ORDER BY `order` ASC") suspend fun all(): List<LegadoBookEntity>
 @Query("SELECT * FROM books ORDER BY `order` ASC") fun allBlocking(): List<LegadoBookEntity>
 @Query("SELECT * FROM books WHERE bookUrl = :url LIMIT 1") suspend fun get(url: String): LegadoBookEntity?
 @Query("SELECT * FROM books WHERE bookUrl = :url LIMIT 1") fun getBlocking(url: String): LegadoBookEntity?
 @Query("SELECT * FROM books WHERE name = :name AND author = :author LIMIT 1") suspend fun getByNameAuthor(name: String, author: String): LegadoBookEntity?
 @Query("SELECT * FROM books WHERE name = :name AND author = :author LIMIT 1") fun getByNameAuthorBlocking(name: String, author: String): LegadoBookEntity?
 @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(items: List<LegadoBookEntity>)
 @Insert(onConflict = OnConflictStrategy.REPLACE) fun insertAllBlocking(items: List<LegadoBookEntity>)
 @Update suspend fun update(item: LegadoBookEntity)
 @Update fun updateBlocking(item: LegadoBookEntity)
 @Query("DELETE FROM books WHERE bookUrl = :url") suspend fun delete(url: String): Int
 @Query("DELETE FROM books WHERE bookUrl = :url") fun deleteBlocking(url: String): Int
}
@Dao interface LegadoBookChapterDao {
 @Query("SELECT * FROM chapters WHERE bookUrl = :bookUrl ORDER BY `index` ASC") suspend fun byBook(bookUrl: String): List<LegadoBookChapterEntity>
 @Query("SELECT * FROM chapters WHERE bookUrl = :bookUrl ORDER BY `index` ASC") fun byBookBlocking(bookUrl: String): List<LegadoBookChapterEntity>
 @Query("SELECT * FROM chapters WHERE bookUrl = :bookUrl AND url = :url LIMIT 1") suspend fun get(bookUrl: String, url: String): LegadoBookChapterEntity?
 @Query("SELECT * FROM chapters WHERE bookUrl = :bookUrl AND url = :url LIMIT 1") fun getBlocking(bookUrl: String, url: String): LegadoBookChapterEntity?
 @Query("SELECT * FROM chapters ORDER BY bookUrl ASC, `index` ASC") suspend fun all(): List<LegadoBookChapterEntity>
 @Query("""SELECT "index" FROM chapters WHERE bookUrl = :bookUrl AND title LIKE '%' || :key || '%' ORDER BY "index" ASC""") fun searchIndexesBlocking(bookUrl: String, key: String): List<Int>
 @Query("""SELECT "index" FROM chapters WHERE bookUrl = :bookUrl AND "index" >= :start AND "index" <= :end AND title LIKE '%' || :key || '%' ORDER BY "index" ASC""") fun searchIndexesBlocking(bookUrl: String, key: String, start: Int, end: Int): List<Int>
 @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(items: List<LegadoBookChapterEntity>)
 @Insert(onConflict = OnConflictStrategy.REPLACE) fun insertAllBlocking(items: List<LegadoBookChapterEntity>)
 @Update suspend fun update(item: LegadoBookChapterEntity)
 @Update fun updateBlocking(item: LegadoBookChapterEntity)
 @Query("DELETE FROM chapters WHERE bookUrl = :bookUrl") suspend fun deleteForBook(bookUrl: String): Int
 @Query("DELETE FROM chapters WHERE bookUrl = :bookUrl") fun deleteForBookBlocking(bookUrl: String): Int
}
@Dao interface LegadoSearchBookDao {
 @Query("SELECT * FROM searchBooks WHERE origin = :sourceId ORDER BY time DESC") suspend fun bySource(sourceId: String): List<LegadoSearchBookEntity>
 @Query("SELECT * FROM searchBooks ORDER BY origin ASC, time DESC, bookUrl ASC") suspend fun all(): List<LegadoSearchBookEntity>
 @Query("SELECT * FROM searchBooks WHERE bookUrl = :bookUrl LIMIT 1") suspend fun get(bookUrl: String): LegadoSearchBookEntity?
 @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(items: List<LegadoSearchBookEntity>)
 @Update suspend fun update(item: LegadoSearchBookEntity)
 @Query("SELECT * FROM searchBooks WHERE time < :before ORDER BY time ASC, bookUrl ASC") suspend fun olderThan(before: Long): List<LegadoSearchBookEntity>
 @Query("DELETE FROM searchBooks WHERE time < :before") suspend fun deleteOlderThan(before: Long): Int
}

@Dao interface LegadoBookRawDao {
 @Query("SELECT * FROM legado_book_raw WHERE bookUrl = :bookUrl LIMIT 1") suspend fun get(bookUrl: String): LegadoBookRawEntity?
 @Query("SELECT * FROM legado_book_raw WHERE bookUrl = :bookUrl LIMIT 1") fun getBlocking(bookUrl: String): LegadoBookRawEntity?
 @Query("SELECT * FROM legado_book_raw ORDER BY bookUrl ASC") suspend fun all(): List<LegadoBookRawEntity>
 @Query("SELECT * FROM legado_book_raw ORDER BY bookUrl ASC") fun allBlocking(): List<LegadoBookRawEntity>
 @Query("DELETE FROM legado_book_raw WHERE bookUrl = :bookUrl") suspend fun delete(bookUrl: String): Int
 @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(item: LegadoBookRawEntity)
 @Insert(onConflict = OnConflictStrategy.REPLACE) fun insertBlocking(item: LegadoBookRawEntity)
}
@Dao interface LegadoBookChapterRawDao {
 @Query("SELECT * FROM legado_chapter_raw WHERE bookUrl = :bookUrl AND url = :url LIMIT 1") suspend fun get(bookUrl: String, url: String): LegadoBookChapterRawEntity?
 @Query("SELECT * FROM legado_chapter_raw WHERE bookUrl = :bookUrl AND url = :url LIMIT 1") fun getBlocking(bookUrl: String, url: String): LegadoBookChapterRawEntity?
 @Query("SELECT * FROM legado_chapter_raw WHERE bookUrl = :bookUrl") suspend fun byBook(bookUrl: String): List<LegadoBookChapterRawEntity>
 @Query("SELECT * FROM legado_chapter_raw WHERE bookUrl = :bookUrl") fun byBookBlocking(bookUrl: String): List<LegadoBookChapterRawEntity>
 @Query("SELECT * FROM legado_chapter_raw ORDER BY bookUrl ASC, url ASC") suspend fun all(): List<LegadoBookChapterRawEntity>
 @Query("DELETE FROM legado_chapter_raw WHERE bookUrl = :bookUrl AND url = :url") suspend fun delete(bookUrl: String, url: String): Int
 @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(items: List<LegadoBookChapterRawEntity>)
 @Insert(onConflict = OnConflictStrategy.REPLACE) fun insertBlocking(item: LegadoBookChapterRawEntity)
}
@Dao interface LegadoSearchBookRawDao {
 @Query("SELECT * FROM legado_search_book_raw WHERE bookUrl = :bookUrl LIMIT 1") suspend fun get(bookUrl: String): LegadoSearchBookRawEntity?
 @Query("SELECT * FROM legado_search_book_raw ORDER BY bookUrl ASC") suspend fun all(): List<LegadoSearchBookRawEntity>
 @Query("DELETE FROM legado_search_book_raw WHERE bookUrl = :bookUrl") suspend fun delete(bookUrl: String): Int
 @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(items: List<LegadoSearchBookRawEntity>)
}

@Dao
interface LegadoReadRecordDao {
    @Query("SELECT * FROM readRecord WHERE deviceId = :deviceId AND bookName = :bookName AND author = :author LIMIT 1")
    fun getRecordBlocking(deviceId: String, bookName: String, author: String): LegadoReadRecordEntity?
    @Query("SELECT * FROM readRecord ORDER BY lastRead DESC, deviceId ASC, bookName ASC, author ASC")
    fun allBlocking(): List<LegadoReadRecordEntity>
    @Query("SELECT * FROM readRecord")
    fun observeAll(): Flow<List<LegadoReadRecordEntity>>
    @Query("SELECT readTime FROM readRecord WHERE deviceId = :deviceId AND bookName = :bookName AND author = :author LIMIT 1")
    fun getReadTimeBlocking(deviceId: String, bookName: String, author: String): Long?
    @Query("SELECT * FROM readRecord WHERE displayBookName = :bookName AND displayAuthor = :author")
    fun byDisplayNameBlocking(bookName: String, author: String): List<LegadoReadRecordEntity>
    @Query("""SELECT * FROM readRecord WHERE bookName = :bookName AND author = :author AND (author != '' OR coalesce(resolvedAuthor, '') = :resolvedAuthor) AND metadataEditedAt > 0 ORDER BY metadataEditedAt DESC LIMIT 1""")
    fun latestMetadataBlocking(bookName: String, author: String, resolvedAuthor: String): LegadoReadRecordEntity?
    @Query("SELECT coalesce(max(metadataEditedAt), 0) FROM readRecord")
    fun latestMetadataEditTimeBlocking(): Long
    @Query("DELETE FROM readRecord WHERE displayBookName = :bookName AND displayAuthor = :author")
    fun deleteByDisplayBlocking(bookName: String, author: String): Int
    @Query("DELETE FROM readRecord")
    fun clearBlocking()
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertBlocking(record: LegadoReadRecordEntity)
    @Update
    fun updateBlocking(record: LegadoReadRecordEntity)
    @Query("DELETE FROM readRecord WHERE deviceId = :deviceId AND bookName = :bookName AND author = :author")
    fun deleteBlocking(deviceId: String, bookName: String, author: String): Int
}

@Dao interface LegadoMigrationMarkerDao {
 @Query("SELECT * FROM legado_migration_markers WHERE id = :id LIMIT 1") suspend fun get(id: String): LegadoMigrationMarkerEntity?
 @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insert(marker: LegadoMigrationMarkerEntity)
}

val LEGADO_MIGRATION_1_2 = object : Migration(1, 2) {
 override fun migrate(db: SupportSQLiteDatabase) {
  db.execSQL("""
   CREATE TABLE IF NOT EXISTS `book_source_check_states` (
    `bookSourceUrl` TEXT NOT NULL,
    `revision` TEXT NOT NULL,
    `sourceRevision` TEXT NOT NULL,
    `status` TEXT NOT NULL,
    `checkedAt` INTEGER NOT NULL,
    `detail` TEXT NOT NULL,
    PRIMARY KEY(`bookSourceUrl`),
    FOREIGN KEY(`bookSourceUrl`) REFERENCES `book_sources`(`bookSourceUrl`) ON UPDATE NO ACTION ON DELETE CASCADE
   )
  """.trimIndent())
 }
}


val LEGADO_MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `auto_task_rules` (
                `id` TEXT NOT NULL, `name` TEXT NOT NULL, `enable` INTEGER NOT NULL,
                `cron` TEXT, `loginUrl` TEXT, `loginUi` TEXT, `loginCheckJs` TEXT,
                `comment` TEXT, `script` TEXT NOT NULL, `header` TEXT, `jsLib` TEXT,
                `concurrentRate` TEXT, `enabledCookieJar` INTEGER NOT NULL,
                `customOrder` INTEGER NOT NULL, `lastRunAt` INTEGER NOT NULL,
                `lastResult` TEXT, `lastError` TEXT, `lastLog` TEXT,
                PRIMARY KEY(`id`)
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_auto_task_rules_enable_customOrder` ON `auto_task_rules` (`enable`, `customOrder`)")
    }
}

val LEGADO_MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `dictRules` (
                `name` TEXT NOT NULL, `urlRule` TEXT NOT NULL, `showRule` TEXT NOT NULL,
                `enabled` INTEGER NOT NULL DEFAULT 1, `sortNumber` INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY(`name`)
            )
        """.trimIndent())
    }
}

val LEGADO_MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `txtTocRules` (
                `id` INTEGER NOT NULL, `name` TEXT NOT NULL, `rule` TEXT NOT NULL,
                `replacement` TEXT NOT NULL DEFAULT '', `example` TEXT,
                `serialNumber` INTEGER NOT NULL, `enable` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
        """.trimIndent())
    }
}

val LEGADO_MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `httpTTS` (
                `id` INTEGER NOT NULL, `name` TEXT NOT NULL, `url` TEXT NOT NULL,
                `contentType` TEXT, `pauseDuration` INTEGER NOT NULL DEFAULT 0,
                `concurrentRate` TEXT DEFAULT '0', `loginUrl` TEXT, `loginUi` TEXT,
                `header` TEXT, `jsLib` TEXT, `enabledCookieJar` INTEGER DEFAULT 0,
                `loginCheckJs` TEXT, `lastUpdateTime` INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY(`id`)
            )
        """.trimIndent())
    }
}

val LEGADO_MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `rssSources` (
                `sourceUrl` TEXT NOT NULL, `sourceName` TEXT NOT NULL, `sourceIcon` TEXT NOT NULL,
                `sourceGroup` TEXT, `sourceComment` TEXT, `enabled` INTEGER NOT NULL,
                `enableReadRecord` INTEGER NOT NULL DEFAULT 1, `variableComment` TEXT,
                `jsLib` TEXT, `enabledCookieJar` INTEGER DEFAULT 0, `concurrentRate` TEXT,
                `header` TEXT, `loginUrl` TEXT, `loginUi` TEXT, `loginCheckJs` TEXT,
                `coverDecodeJs` TEXT, `sortUrl` TEXT, `singleUrl` INTEGER NOT NULL,
                `articleStyle` INTEGER NOT NULL DEFAULT 0, `ruleArticles` TEXT,
                `ruleNextPage` TEXT, `ruleTitle` TEXT, `rulePubDate` TEXT,
                `ruleDescription` TEXT, `ruleImage` TEXT, `ruleLink` TEXT,
                `ruleContent` TEXT, `nextContentUrl` TEXT, `contentWhitelist` TEXT,
                `contentBlacklist` TEXT, `shouldOverrideUrlLoading` TEXT, `style` TEXT,
                `enableJs` INTEGER NOT NULL DEFAULT 1, `loadWithBaseUrl` INTEGER NOT NULL DEFAULT 1,
                `injectJs` TEXT, `preloadJs` TEXT, `startHtml` TEXT, `startStyle` TEXT,
                `startJs` TEXT, `showWebLog` INTEGER NOT NULL DEFAULT 0,
                `lastUpdateTime` INTEGER NOT NULL DEFAULT 0, `customOrder` INTEGER NOT NULL DEFAULT 0,
                `type` INTEGER NOT NULL DEFAULT 0, `preload` INTEGER NOT NULL DEFAULT 0,
                `cacheFirst` INTEGER NOT NULL DEFAULT 0, `searchUrl` TEXT,
                PRIMARY KEY(`sourceUrl`)
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_rssSources_sourceUrl` ON `rssSources` (`sourceUrl`)")
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `rssArticles` (
                `origin` TEXT NOT NULL, `sort` TEXT NOT NULL, `title` TEXT NOT NULL,
                `order` INTEGER NOT NULL, `link` TEXT NOT NULL, `pubDate` TEXT,
                `description` TEXT, `content` TEXT, `image` TEXT,
                `group` TEXT NOT NULL DEFAULT '默认分组', `read` INTEGER NOT NULL,
                `variable` TEXT, `type` INTEGER NOT NULL DEFAULT 0,
                `durPos` INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY(`origin`, `link`, `sort`)
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `rssStars` (
                `origin` TEXT NOT NULL, `sort` TEXT NOT NULL, `title` TEXT NOT NULL,
                `starTime` INTEGER NOT NULL, `link` TEXT NOT NULL, `pubDate` TEXT,
                `description` TEXT, `content` TEXT, `image` TEXT,
                `group` TEXT NOT NULL DEFAULT '默认分组', `variable` TEXT,
                `type` INTEGER NOT NULL DEFAULT 0, `durPos` INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY(`origin`, `link`)
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `rssReadRecords` (
                `record` TEXT NOT NULL, `title` TEXT, `readTime` INTEGER,
                `read` INTEGER NOT NULL, `origin` TEXT NOT NULL DEFAULT '',
                `sort` TEXT NOT NULL DEFAULT '', `image` TEXT,
                `type` INTEGER NOT NULL DEFAULT 0, `durPos` INTEGER NOT NULL DEFAULT 0,
                `pubDate` TEXT, PRIMARY KEY(`record`)
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_rssReadRecords_origin` ON `rssReadRecords` (`origin`)")
    }
}

val LEGADO_MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS highlightRules (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                uuid TEXT NOT NULL DEFAULT '',
                name TEXT NOT NULL,
                pattern TEXT NOT NULL,
                isRegex INTEGER NOT NULL,
                scope TEXT,
                isEnabled INTEGER NOT NULL,
                style TEXT NOT NULL,
                sortOrder INTEGER NOT NULL,
                timeoutMillisecond INTEGER NOT NULL,
                `group` TEXT DEFAULT '',
                applyToTitle INTEGER NOT NULL DEFAULT 0,
                applyToBody INTEGER NOT NULL DEFAULT 1
            )
        """.trimIndent())
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_highlightRules_uuid ON highlightRules (uuid)")
    }
}

val LEGADO_MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS servers (
                id INTEGER NOT NULL,
                name TEXT NOT NULL,
                type TEXT NOT NULL,
                config TEXT,
                sortNumber INTEGER NOT NULL,
                PRIMARY KEY(id)
            )""".trimIndent()
        )
    }
}

val LEGADO_MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS readRecord (
                deviceId TEXT NOT NULL,
                bookName TEXT NOT NULL,
                author TEXT NOT NULL DEFAULT '',
                readTime INTEGER NOT NULL DEFAULT 0,
                lastRead INTEGER NOT NULL DEFAULT 0,
                lastChapterTitle TEXT,
                lastChapterIndex INTEGER NOT NULL DEFAULT -1,
                lastChapterPos INTEGER NOT NULL DEFAULT 0,
                coverUrl TEXT,
                resolvedAuthor TEXT,
                displayBookName TEXT NOT NULL DEFAULT '',
                displayAuthor TEXT NOT NULL DEFAULT '',
                metadataEditedAt INTEGER NOT NULL DEFAULT 0,
                rawJson TEXT NOT NULL DEFAULT '{}',
                PRIMARY KEY(deviceId, bookName, author)
            )""".trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_readRecord_snapshot ON readRecord (displayBookName ASC, displayAuthor ASC, lastRead DESC, deviceId ASC, bookName ASC, author ASC)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_readRecord_bookName_author ON readRecord (bookName ASC, author ASC)")
    }
}

val LEGADO_MIGRATION_2_3 = object : Migration(2, 3) {
 override fun migrate(db: SupportSQLiteDatabase) {
  db.execSQL("CREATE VIEW IF NOT EXISTS `book_sources_part` AS $BOOK_SOURCE_PART_VIEW")
 }
}

@Database(entities = [LegadoBookSourceCheckStateEntity::class, LegadoBookSourceEntity::class, LegadoBookEntity::class, LegadoBookChapterEntity::class, LegadoSearchBookEntity::class, LegadoBookSourceRawEntity::class, LegadoBookRawEntity::class, LegadoBookChapterRawEntity::class, LegadoSearchBookRawEntity::class, LegadoMigrationMarkerEntity::class, LegadoReadRecordEntity::class, Server::class, io.legado.app.data.entities.HighlightRule::class, io.legado.app.data.entities.RssSource::class, io.legado.app.data.entities.RssArticle::class, io.legado.app.data.entities.RssStar::class, io.legado.app.data.entities.RssReadRecord::class, io.legado.app.data.entities.HttpTTS::class, io.legado.app.data.entities.TxtTocRule::class, io.legado.app.data.entities.DictRule::class, io.legado.app.data.entities.AutoTaskRule::class], views = [BookSourcePart::class], version = 11, exportSchema = true)
@TypeConverters(LegadoRoomConverters::class)
abstract class LegadoCoreDatabase : RoomDatabase() {
 abstract fun sourceParts(): LegadoBookSourcePartDao
 abstract fun bookSourceCheckStates(): LegadoBookSourceCheckStateDao
 abstract fun bookSources(): LegadoBookSourceDao
 abstract fun bookSourceRaw(): LegadoBookSourceRawDao
 abstract fun bookRaw(): LegadoBookRawDao
 abstract fun chapterRaw(): LegadoBookChapterRawDao
 abstract fun searchBookRaw(): LegadoSearchBookRawDao
 abstract fun books(): LegadoBookDao
 abstract fun chapters(): LegadoBookChapterDao
 abstract fun searchBooks(): LegadoSearchBookDao
 abstract fun migrationMarkers(): LegadoMigrationMarkerDao
 abstract fun readRecords(): LegadoReadRecordDao
 abstract fun serverDao(): LegadoServerDao
 abstract fun highlightRules(): io.legado.app.data.dao.HighlightRuleDao
 abstract fun rssSources(): io.legado.app.data.dao.RssSourceDao
 abstract fun rssArticles(): io.legado.app.data.dao.RssArticleDao
 abstract fun rssStars(): io.legado.app.data.dao.RssStarDao
 abstract fun rssReadRecords(): io.legado.app.data.dao.RssReadRecordDao
 abstract fun httpTTS(): io.legado.app.data.dao.HttpTTSDao
 abstract fun txtTocRules(): io.legado.app.data.dao.TxtTocRuleDao
 abstract fun dictRules(): io.legado.app.data.dao.DictRuleDao
 abstract fun autoTaskRules(): io.legado.app.data.dao.AutoTaskRuleDao
 companion object {
  @Volatile private var instance: LegadoCoreDatabase? = null
  fun get(context: Context): LegadoCoreDatabase = instance ?: synchronized(this) {
   instance ?: Room.databaseBuilder(context.applicationContext, LegadoCoreDatabase::class.java, "legado-core-v1.db").addMigrations(LEGADO_MIGRATION_1_2, LEGADO_MIGRATION_2_3, LEGADO_MIGRATION_3_4, LEGADO_MIGRATION_4_5, LEGADO_MIGRATION_5_6, LEGADO_MIGRATION_6_7, LEGADO_MIGRATION_7_8, LEGADO_MIGRATION_8_9, LEGADO_MIGRATION_9_10, LEGADO_MIGRATION_10_11).allowMainThreadQueries().build().also { instance = it }
  }
 }
}

class LegadoRoomConverters {
 @TypeConverter fun serverTypeFrom(value: String): Server.TYPE = Server.TYPE.valueOf(value)
 @TypeConverter fun serverTypeTo(value: Server.TYPE): String = value.name
 @TypeConverter fun exploreFrom(value:String?):LegadoExploreRule? = LegadoUpstreamModelJson.decodeBookSourceRuleColumn(LegadoBookSourceRuleKind.EXPLORE,value) as? LegadoExploreRule
 @TypeConverter fun exploreTo(value:LegadoExploreRule?):String = LegadoUpstreamModelJson.encodeBookSourceRuleColumn(LegadoBookSourceRuleKind.EXPLORE,value)
 @TypeConverter fun searchFrom(value:String?):LegadoSearchRule? = LegadoUpstreamModelJson.decodeBookSourceRuleColumn(LegadoBookSourceRuleKind.SEARCH,value) as? LegadoSearchRule
 @TypeConverter fun searchTo(value:LegadoSearchRule?):String = LegadoUpstreamModelJson.encodeBookSourceRuleColumn(LegadoBookSourceRuleKind.SEARCH,value)
 @TypeConverter fun infoFrom(value:String?):LegadoBookInfoRule? = LegadoUpstreamModelJson.decodeBookSourceRuleColumn(LegadoBookSourceRuleKind.BOOK_INFO,value) as? LegadoBookInfoRule
 @TypeConverter fun infoTo(value:LegadoBookInfoRule?):String = LegadoUpstreamModelJson.encodeBookSourceRuleColumn(LegadoBookSourceRuleKind.BOOK_INFO,value)
 @TypeConverter fun tocFrom(value:String?):LegadoTocRule? = LegadoUpstreamModelJson.decodeBookSourceRuleColumn(LegadoBookSourceRuleKind.TOC,value) as? LegadoTocRule
 @TypeConverter fun tocTo(value:LegadoTocRule?):String = LegadoUpstreamModelJson.encodeBookSourceRuleColumn(LegadoBookSourceRuleKind.TOC,value)
 @TypeConverter fun contentFrom(value:String?):LegadoContentRule? = LegadoUpstreamModelJson.decodeBookSourceRuleColumn(LegadoBookSourceRuleKind.CONTENT,value) as? LegadoContentRule
 @TypeConverter fun contentTo(value:LegadoContentRule?):String = LegadoUpstreamModelJson.encodeBookSourceRuleColumn(LegadoBookSourceRuleKind.CONTENT,value)
 @TypeConverter fun reviewFrom(value:String?):LegadoReviewRule? = LegadoUpstreamModelJson.decodeBookSourceRuleColumn(LegadoBookSourceRuleKind.REVIEW,value) as? LegadoReviewRule
 @TypeConverter fun reviewTo(value:LegadoReviewRule?):String = LegadoUpstreamModelJson.encodeBookSourceRuleColumn(LegadoBookSourceRuleKind.REVIEW,value)
 @TypeConverter fun readConfigFrom(value:String?):LegadoReadConfig? = LegadoUpstreamModelJson.decodeReadConfigColumn(value)
 @TypeConverter fun readConfigTo(value:LegadoReadConfig?):String = LegadoUpstreamModelJson.encodeReadConfigColumn(value)
}

object LegadoRoomEntityMapper {
 fun bookSource(v:LegadoUpstreamBookSource)=LegadoBookSourceEntity(bookSourceUrl=v.bookSourceUrl,bookSourceName=v.bookSourceName,bookSourceGroup=v.bookSourceGroup,bookSourceType=v.bookSourceType,bookUrlPattern=v.bookUrlPattern,customOrder=v.customOrder,enabled=v.enabled,enabledExplore=v.enabledExplore,jsLib=v.jsLib,enabledCookieJar=v.enabledCookieJar,concurrentRate=v.concurrentRate,header=v.header,loginUrl=v.loginUrl,loginUi=v.loginUi,loginCheckJs=v.loginCheckJs,coverDecodeJs=v.coverDecodeJs,bookSourceComment=v.bookSourceComment,variableComment=v.variableComment,lastUpdateTime=v.lastUpdateTime,respondTime=v.respondTime,weight=v.weight,exploreUrl=v.exploreUrl,exploreScreen=v.exploreScreen,ruleExplore=v.ruleExplore,searchUrl=v.searchUrl,ruleSearch=v.ruleSearch,ruleBookInfo=v.ruleBookInfo,ruleToc=v.ruleToc,ruleContent=v.ruleContent,ruleReview=v.ruleReview,mainJs=v.mainJs,eventListener=v.eventListener,customButton=v.customButton)
 fun book(v:LegadoBook)=LegadoBookEntity(bookUrl=v.bookUrl,tocUrl=v.tocUrl,origin=v.origin,originName=v.originName,name=v.name,author=v.author,kind=v.kind,customTag=v.customTag,coverUrl=v.coverUrl,customCoverUrl=v.customCoverUrl,intro=v.intro,customIntro=v.customIntro,charset=v.charset,type=v.type,group=v.group,latestChapterTitle=v.latestChapterTitle,latestChapterTime=v.latestChapterTime,lastCheckTime=v.lastCheckTime,lastCheckCount=v.lastCheckCount,totalChapterNum=v.totalChapterNum,durChapterTitle=v.durChapterTitle,durChapterIndex=v.durChapterIndex,durVolumeIndex=v.durVolumeIndex,chapterInVolumeIndex=v.chapterInVolumeIndex,durChapterPos=v.durChapterPos,durChapterTime=v.durChapterTime,wordCount=v.wordCount,canUpdate=v.canUpdate,order=v.order,originOrder=v.originOrder,variable=v.variable,readConfig=v.readConfig,syncTime=v.syncTime,persistedCoverUrl=v.persistedCoverUrl)
 fun chapter(v:LegadoBookChapter)=LegadoBookChapterEntity(url=v.url,title=v.title,isVolume=v.isVolume,baseUrl=v.baseUrl,bookUrl=v.bookUrl,index=v.index,isVip=v.isVip,isPay=v.isPay,resourceUrl=v.resourceUrl,tag=v.tag,wordCount=v.wordCount,start=v.start,end=v.end,startFragmentId=v.startFragmentId,endFragmentId=v.endFragmentId,variable=v.variable,imgUrl=v.imgUrl)
 fun searchBook(v:LegadoSearchBook)=LegadoSearchBookEntity(bookUrl=v.bookUrl,origin=v.origin,originName=v.originName,type=v.type,name=v.name,author=v.author,kind=v.kind,coverUrl=v.coverUrl,intro=v.intro,wordCount=v.wordCount,latestChapterTitle=v.latestChapterTitle,tocUrl=v.tocUrl,time=v.time,variable=v.variable,originOrder=v.originOrder,chapterWordCountText=v.chapterWordCountText,chapterWordCount=v.chapterWordCount,respondTime=v.respondTime)
 fun bookSourceProjection(v:LegadoBookSourceEntity, rawJson:String = "")=LegadoUpstreamBookSource(bookSourceUrl=v.bookSourceUrl,bookSourceName=v.bookSourceName,bookSourceGroup=v.bookSourceGroup,bookSourceType=v.bookSourceType,bookUrlPattern=v.bookUrlPattern,customOrder=v.customOrder,enabled=v.enabled,enabledExplore=v.enabledExplore,jsLib=v.jsLib,enabledCookieJar=v.enabledCookieJar,concurrentRate=v.concurrentRate,header=v.header,loginUrl=v.loginUrl,loginUi=v.loginUi,loginCheckJs=v.loginCheckJs,coverDecodeJs=v.coverDecodeJs,bookSourceComment=v.bookSourceComment,variableComment=v.variableComment,lastUpdateTime=v.lastUpdateTime,respondTime=v.respondTime,weight=v.weight,exploreUrl=v.exploreUrl,exploreScreen=v.exploreScreen,ruleExplore=v.ruleExplore,searchUrl=v.searchUrl,ruleSearch=v.ruleSearch,ruleBookInfo=v.ruleBookInfo,ruleToc=v.ruleToc,ruleContent=v.ruleContent,ruleReview=v.ruleReview,mainJs=v.mainJs,eventListener=v.eventListener,customButton=v.customButton,rawJson=rawJson)
 fun bookProjection(v:LegadoBookEntity, rawJson:String = "")=LegadoUpstreamModelJson.withBookProjectionSnapshot(
  LegadoBook(bookUrl=v.bookUrl,tocUrl=v.tocUrl,origin=v.origin,originName=v.originName,name=v.name,author=v.author,kind=v.kind,customTag=v.customTag,coverUrl=v.coverUrl,customCoverUrl=v.customCoverUrl,intro=v.intro,customIntro=v.customIntro,charset=v.charset,type=v.type,group=v.group,latestChapterTitle=v.latestChapterTitle,latestChapterTime=v.latestChapterTime,lastCheckTime=v.lastCheckTime,lastCheckCount=v.lastCheckCount,totalChapterNum=v.totalChapterNum,durChapterTitle=v.durChapterTitle,durChapterIndex=v.durChapterIndex,durVolumeIndex=v.durVolumeIndex,chapterInVolumeIndex=v.chapterInVolumeIndex,durChapterPos=v.durChapterPos,durChapterTime=v.durChapterTime,wordCount=v.wordCount,canUpdate=v.canUpdate,order=v.order,originOrder=v.originOrder,variable=v.variable,readConfig=v.readConfig,syncTime=v.syncTime,persistedCoverUrl=v.persistedCoverUrl,rawJson=rawJson),
  rawJson,
 )
 fun chapterProjection(v:LegadoBookChapterEntity, rawJson:String = "")=LegadoBookChapter(url=v.url,title=v.title,isVolume=v.isVolume,baseUrl=v.baseUrl,bookUrl=v.bookUrl,index=v.index,isVip=v.isVip,isPay=v.isPay,resourceUrl=v.resourceUrl,tag=v.tag,wordCount=v.wordCount,start=v.start,end=v.end,startFragmentId=v.startFragmentId,endFragmentId=v.endFragmentId,variable=v.variable,imgUrl=v.imgUrl,rawJson=rawJson)
 fun searchBookProjection(v:LegadoSearchBookEntity, rawJson:String = "")=LegadoUpstreamModelJson.withSearchBookProjectionSnapshot(
  LegadoSearchBook(bookUrl=v.bookUrl,origin=v.origin,originName=v.originName,type=v.type,name=v.name,author=v.author,kind=v.kind,coverUrl=v.coverUrl,intro=v.intro,wordCount=v.wordCount,latestChapterTitle=v.latestChapterTitle,tocUrl=v.tocUrl,time=v.time,variable=v.variable,originOrder=v.originOrder,chapterWordCountText=v.chapterWordCountText,chapterWordCount=v.chapterWordCount,respondTime=v.respondTime,rawJson=rawJson),
  rawJson,
 )
}


private fun checkedBookRaw(bookUrl: String, rawJson: String): String {
    val decoded = LegadoUpstreamModelJson.decodeBook(rawJson)
    check(decoded.bookUrl == bookUrl) {
        "Book raw JSON identity mismatch: row=$bookUrl, raw=${decoded.bookUrl}"
    }
    return rawJson
}

private fun checkedChapterRaw(bookUrl: String, url: String, rawJson: String): String {
    val decoded = LegadoUpstreamModelJson.decodeBookChapter(rawJson)
    check(decoded.bookUrl == bookUrl && decoded.url == url) {
        "Chapter raw JSON identity mismatch: row=$bookUrl / $url, raw=${decoded.bookUrl} / ${decoded.url}"
    }
    return rawJson
}

private fun checkedSearchBookRaw(bookUrl: String, rawJson: String): String {
    val decoded = LegadoUpstreamModelJson.decodeSearchBook(rawJson)
    check(decoded.bookUrl == bookUrl) {
        "SearchBook raw JSON identity mismatch: row=$bookUrl, raw=${decoded.bookUrl}"
    }
    return rawJson
}

private fun LegadoBookSourceEntity.withoutNestedRawJson(): LegadoBookSourceEntity = copy(
    ruleExplore = ruleExplore?.copy(rawJson = ""),
    ruleSearch = ruleSearch?.copy(rawJson = ""),
    ruleBookInfo = ruleBookInfo?.copy(rawJson = ""),
    ruleToc = ruleToc?.copy(rawJson = ""),
    ruleContent = ruleContent?.copy(rawJson = ""),
    ruleReview = ruleReview?.copy(rawJson = ""),
)

private fun LegadoBookEntity.withoutNestedRawJson(): LegadoBookEntity =
    copy(readConfig = readConfig?.copy(rawJson = ""))

private fun LegadoUpstreamBookSource.withoutNestedRawJson(): LegadoUpstreamBookSource = copy(
    ruleExplore = ruleExplore?.copy(rawJson = ""),
    ruleSearch = ruleSearch?.copy(rawJson = ""),
    ruleBookInfo = ruleBookInfo?.copy(rawJson = ""),
    ruleToc = ruleToc?.copy(rawJson = ""),
    ruleContent = ruleContent?.copy(rawJson = ""),
    ruleReview = ruleReview?.copy(rawJson = ""),
)

private fun LegadoBook.withoutNestedRawJson(): LegadoBook =
    copy(readConfig = readConfig?.copy(rawJson = ""))

private fun checkedBookEntity(entity: LegadoBookEntity, rawJson: String): String {
    val checkedJson = checkedBookRaw(entity.bookUrl, rawJson)
    val wire = JsonParser.parseString(checkedJson).asJsonObject
    val decoded = LegadoUpstreamModelJson.decodeBook(checkedJson)
    // These pinned upstream Book constructor defaults are time-dependent. If a
    // field was absent from the original wire document, decoding it again later
    // necessarily produces a different timestamp. Keep the persisted typed
    // value for only those omitted fields while still validating every field
    // that the source document actually supplied.
    val comparable = decoded.copy(
        latestChapterTime = if (wire.has("latestChapterTime")) decoded.latestChapterTime else entity.latestChapterTime,
        lastCheckTime = if (wire.has("lastCheckTime")) decoded.lastCheckTime else entity.lastCheckTime,
        durChapterTime = if (wire.has("durChapterTime")) decoded.durChapterTime else entity.durChapterTime,
    )
    check(LegadoRoomEntityMapper.book(comparable).withoutNestedRawJson() == entity.withoutNestedRawJson()) {
        "Book typed columns differ from raw JSON for ${entity.bookUrl}"
    }
    return rawJson
}

private fun checkedChapterEntity(entity: LegadoBookChapterEntity, rawJson: String): String {
    val decoded = LegadoUpstreamModelJson.decodeBookChapter(
        checkedChapterRaw(entity.bookUrl, entity.url, rawJson)
    )
    check(LegadoRoomEntityMapper.chapter(decoded) == entity) {
        "Chapter typed columns differ from raw JSON for ${entity.bookUrl} / ${entity.url}"
    }
    return rawJson
}

private fun checkedSearchBookEntity(entity: LegadoSearchBookEntity, rawJson: String): String {
    val checkedJson = checkedSearchBookRaw(entity.bookUrl, rawJson)
    val wire = JsonParser.parseString(checkedJson).asJsonObject
    val decoded = LegadoUpstreamModelJson.decodeSearchBook(checkedJson)
    // SearchBook.time also defaults to System.currentTimeMillis() upstream.
    // When the wire document omitted it, a later decode cannot reproduce the
    // timestamp originally stored in the typed Room row.
    val comparable = if (wire.has("time")) decoded else decoded.copy(time = entity.time)
    check(LegadoRoomEntityMapper.searchBook(comparable) == entity) {
        "SearchBook typed columns differ from raw JSON for ${entity.bookUrl}"
    }
    return rawJson
}

private fun checkedBookSourceRaw(sourceId: String, rawJson: String): String {
    val decoded = LegadoBookSourceCodec.decode(rawJson).single()
    check(decoded.sourceId == sourceId) {
        "BookSource raw JSON identity mismatch: row=$sourceId, raw=${decoded.sourceId}"
    }
    return rawJson
}

private fun checkedBookSourceEntity(
    entity: LegadoBookSourceEntity,
    rawJson: String,
): LegadoUpstreamBookSource {
    val checkedJson = checkedBookSourceRaw(entity.bookSourceUrl, rawJson)
    val decoded = LegadoUpstreamBookSource.decode(checkedJson)
    check(LegadoRoomEntityMapper.bookSource(decoded).withoutNestedRawJson() == entity.withoutNestedRawJson()) {
        "BookSource typed columns differ from raw JSON for ${entity.bookSourceUrl}"
    }
    return decoded
}

/**
 * Lossless model persistence for the remaining three pinned entities. Each typed
 * Room row and its raw JSON extension are committed atomically; unknown fields
 * therefore survive a database close/reopen even though rawJson is transient in
 * the upstream model projection.
 */
data class LegadoBookSnapshotJson(
    val bookJson: String,
    val chaptersJson: String,
)

data class LegadoCoreSnapshotJson(
    val bookSourcesJson: String,
    val booksJson: String,
    val chaptersJson: String,
    val searchBooksJson: String,
)

data class LegadoStoredBookSnapshot(
    val book: LegadoBook,
    val chapters: List<LegadoBookChapter>,
)

class LegadoCoreModelStore(private val db: LegadoCoreDatabase) {
    /** Return one lossless BookSource payload after validating its typed/raw pair. */
    suspend fun bookSourceRawJson(sourceId: String): String? {
        val entity = db.bookSources().get(sourceId)
        val raw = db.bookSourceRaw().get(sourceId)
        check((entity == null) == (raw == null)) {
            "BookSource typed/raw identity differs for $sourceId; refusing a partial model"
        }
        if (entity == null) return null
        checkedBookSourceEntity(entity, raw!!.rawJson)
        return raw.rawJson
    }

    /**
     * Validate the complete Book typed/raw identity set before returning a
     * lookup map. A per-row lookup alone cannot detect raw-only orphan records.
     */
    private suspend fun validatedBookRawByUrl(): Map<String, String> {
        val typedRows = db.books().all()
        val rawRows = db.bookRaw().all()
        val typedIds = typedRows.map { it.bookUrl }.toSet()
        val rawByUrl = rawRows.associateBy { it.bookUrl }
        check(typedIds == rawByUrl.keys) {
            val missing = typedIds - rawByUrl.keys
            val orphaned = rawByUrl.keys - typedIds
            "Book typed/raw identity sets differ; missing raw=[${missing.joinToString()}], orphan raw=[${orphaned.joinToString()}]"
        }
        typedRows.forEach { entity ->
            checkedBookEntity(entity, rawByUrl.getValue(entity.bookUrl).rawJson)
        }
        return rawByUrl.mapValues { it.value.rawJson }
    }

    /**
     * Validate SearchBook rows and raw extensions as a set before reads/exports.
     * This catches orphan raw snapshots as well as missing extension rows.
     */
    private suspend fun validatedSearchBookRawByUrl(): Map<String, String> {
        val typedRows = db.searchBooks().all()
        val rawRows = db.searchBookRaw().all()
        val typedIds = typedRows.map { it.bookUrl }.toSet()
        val rawByUrl = rawRows.associateBy { it.bookUrl }
        check(typedIds == rawByUrl.keys) {
            val missing = typedIds - rawByUrl.keys
            val orphaned = rawByUrl.keys - typedIds
            "SearchBook typed/raw identity sets differ; missing raw=[${missing.joinToString()}], orphan raw=[${orphaned.joinToString()}]"
        }
        typedRows.forEach { entity ->
            checkedSearchBookEntity(entity, rawByUrl.getValue(entity.bookUrl).rawJson)
        }
        return rawByUrl.mapValues { it.value.rawJson }
    }

    private suspend fun validateChapterSnapshotBeforeCascade(bookUrl: String) {
        val typedRows = db.chapters().byBook(bookUrl)
        val rawRows = db.chapterRaw().byBook(bookUrl)
        val typedByKey = typedRows.associateBy { it.url to it.bookUrl }
        val rawByKey = rawRows.associateBy { it.url to it.bookUrl }
        check(typedByKey.keys == rawByKey.keys) {
            "Chapter typed/raw extension identities differ for $bookUrl; refusing destructive replacement"
        }
        typedRows.forEach { chapter ->
            val raw = rawByKey[chapter.url to chapter.bookUrl]
                ?: error("Chapter raw JSON extension is missing for ${chapter.bookUrl} / ${chapter.url}")
            checkedChapterEntity(chapter, raw.rawJson)
        }
    }

    suspend fun saveBook(input: LegadoBook) {
        db.withTransaction { saveBookInTransaction(input) }
    }

    /**
     * Update one existing chapter and its lossless raw extension in one transaction.
     * Mirrors Room @Update's no-op behavior when the chapter identity is absent,
     * while refusing to split or overwrite a divergent typed/raw pair.
     */
    suspend fun updateChapter(input: LegadoBookChapter): Boolean =
        db.withTransaction { updateChapterInTransaction(input) }

    /**
     * Synchronous counterpart for the pinned BookChapter.update() host contract.
     * Like the upstream appDb, the Legado database permits main-thread queries;
     * callers retain the upstream blocking behavior rather than receiving a
     * silently deferred write.
     */
    fun updateChapterBlocking(input: LegadoBookChapter): Boolean =
        db.runInTransaction(java.util.concurrent.Callable {
            updateChapterInTransaction(input)
        })

    private fun updateChapterInTransaction(input: LegadoBookChapter): Boolean {
        val entity = db.chapters().getBlocking(input.bookUrl, input.url)
        val raw = db.chapterRaw().getBlocking(input.bookUrl, input.url)
        check((entity == null) == (raw == null)) {
            "Chapter typed/raw identity differs for ${input.bookUrl} / ${input.url}; refusing a lossy update"
        }
        if (entity == null) return false

        val oldRaw = checkedChapterEntity(entity, raw!!.rawJson)
        if (input.rawJson.isNotBlank()) {
            checkedChapterRaw(input.bookUrl, input.url, input.rawJson)
        }
        val incomingWire = LegadoUpstreamModelJson.encodeLossless(input.rawJson, input)
        checkedChapterRaw(input.bookUrl, input.url, incomingWire)
        val mergedRaw = LegadoUpstreamModelJson.mergeUnknownFields(oldRaw, incomingWire, input)
        val merged = input.copy(rawJson = mergedRaw)
        val updatedEntity = LegadoRoomEntityMapper.chapter(merged)
        val persistedRaw = LegadoUpstreamModelJson.encodeLossless(merged.rawJson, merged)
        checkedChapterEntity(updatedEntity, persistedRaw)

        db.chapters().updateBlocking(updatedEntity)
        db.chapterRaw().insertBlocking(
            LegadoBookChapterRawEntity(merged.url, merged.bookUrl, persistedRaw)
        )
        return true
    }




    fun readRecordBlocking(deviceId: String, bookName: String, author: String): ReadRecord? =
        db.readRecords().getRecordBlocking(deviceId, bookName, author)?.let(::checkedReadRecordEntity)

    fun readRecordsBlocking(): List<ReadRecord> =
        db.readRecords().allBlocking().map(::checkedReadRecordEntity)

    fun observeReadRecords(): Flow<List<ReadRecord>> =
        db.readRecords().observeAll().map { rows -> rows.map(::checkedReadRecordEntity) }

    fun readRecordTimeBlocking(deviceId: String, bookName: String, author: String): Long? =
        db.readRecords().getRecordBlocking(deviceId, bookName, author)
            ?.let(::checkedReadRecordEntity)?.readTime

    fun readRecordsByDisplayBlocking(bookName: String, author: String): List<ReadRecord> =
        db.readRecords().byDisplayNameBlocking(bookName, author).map(::checkedReadRecordEntity)

    fun latestReadRecordMetadataBlocking(bookName: String, author: String, resolvedAuthor: String): ReadRecord? =
        db.readRecords().latestMetadataBlocking(bookName, author, resolvedAuthor)?.let(::checkedReadRecordEntity)

    fun latestReadRecordMetadataEditTimeBlocking(): Long =
        db.readRecords().allBlocking().map(::checkedReadRecordEntity).maxOfOrNull { it.metadataEditedAt } ?: 0L

    fun insertReadRecordBlocking(record: ReadRecord) = insertReadRecordsBlocking(listOf(record))

    fun insertReadRecordsBlocking(records: List<ReadRecord>) {
        if (records.isEmpty()) return
        db.runInTransaction {
            records.groupBy {
                Triple(it.bookName, it.author, if (it.author.isEmpty()) it.resolvedAuthor.orEmpty() else "")
            }.forEach { (identity, batch) ->
                val storedMetadata = db.readRecords().latestMetadataBlocking(identity.first, identity.second, identity.third)
                    ?.let(::checkedReadRecordEntity)
                val incomingMetadata = batch.maxByOrNull { it.metadataEditedAt }
                val metadata = if ((storedMetadata?.metadataEditedAt ?: 0L) >= (incomingMetadata?.metadataEditedAt ?: 0L)) {
                    storedMetadata
                } else incomingMetadata
                batch.forEach { record ->
                    val existing = db.readRecords().getRecordBlocking(record.deviceId, record.bookName, record.author)
                    existing?.let(::checkedReadRecordEntity)
                    val normalized = record.withDisplayMetadata(metadata)
                    val rawJson = mergeReadRecordRaw(existing?.rawJson, normalized)
                    db.readRecords().insertBlocking(normalized.toLegadoReadRecordEntity(rawJson))
                }
                if (metadata != null && metadata.metadataEditedAt > 0L) {
                    db.readRecords().allBlocking()
                        .filter { it.bookName == identity.first && it.author == identity.second &&
                            (it.author.isNotEmpty() || it.resolvedAuthor.orEmpty() == identity.third) }
                        .forEach { entity ->
                            val current = checkedReadRecordEntity(entity)
                            val updated = current.withDisplayMetadata(metadata)
                            if (updated != current) {
                                db.readRecords().updateBlocking(
                                    updated.toLegadoReadRecordEntity(mergeReadRecordRaw(entity.rawJson, updated))
                                )
                            }
                        }
                }
            }
        }
    }

    fun updateReadRecordDisplayMetadataBlocking(
        oldName: String, oldAuthor: String, newName: String, newAuthor: String, editedAt: Long,
    ): Int = db.runInTransaction(java.util.concurrent.Callable {
        val affected = db.readRecords().allBlocking().filter {
            it.displayBookName == oldName && it.displayAuthor == oldAuthor
        }
        affected.forEach { entity ->
            val current = checkedReadRecordEntity(entity)
            val updated = current.copy(displayBookName = newName, displayAuthor = newAuthor, metadataEditedAt = editedAt)
            db.readRecords().updateBlocking(updated.toLegadoReadRecordEntity(mergeReadRecordRaw(entity.rawJson, updated)))
        }
        affected.size
    })

    fun deleteReadRecordsByDisplayBlocking(bookName: String, author: String): Int =
        db.runInTransaction(java.util.concurrent.Callable {
            val affected = db.readRecords().byDisplayNameBlocking(bookName, author)
            affected.forEach(::checkedReadRecordEntity)
            affected.forEach { db.readRecords().deleteBlocking(it.deviceId, it.bookName, it.author) }
            affected.size
        })

    fun clearReadRecordsBlocking() = db.runInTransaction {
        db.readRecords().allBlocking().forEach(::checkedReadRecordEntity)
        db.readRecords().clearBlocking()
    }

    fun updateReadRecordBlocking(record: ReadRecord): Boolean =
        db.runInTransaction(java.util.concurrent.Callable {
            val existing = db.readRecords().getRecordBlocking(record.deviceId, record.bookName, record.author)
                ?: return@Callable false
            checkedReadRecordEntity(existing)
            val rawJson = mergeReadRecordRaw(existing.rawJson, record)
            db.readRecords().updateBlocking(record.toLegadoReadRecordEntity(rawJson))
            true
        })

    /** Apply a pinned @Update vararg batch atomically; absent primary keys remain no-ops. */
    fun updateReadRecordsBlocking(records: List<ReadRecord>) = db.runInTransaction {
        val existing = records.mapNotNull { record ->
            db.readRecords().getRecordBlocking(record.deviceId, record.bookName, record.author)
                ?.let { entity -> entity to record }
        }
        existing.forEach { (entity, _) -> checkedReadRecordEntity(entity) }
        existing.forEach { (entity, record) ->
            db.readRecords().updateBlocking(
                record.toLegadoReadRecordEntity(mergeReadRecordRaw(entity.rawJson, record))
            )
        }
    }

    /** Validate every existing row before deleting any row in a pinned @Delete vararg batch. */
    fun deleteReadRecordsBlocking(records: List<ReadRecord>) = db.runInTransaction {
        val existing = records.mapNotNull { record ->
            db.readRecords().getRecordBlocking(record.deviceId, record.bookName, record.author)
        }
        existing.forEach(::checkedReadRecordEntity)
        existing.forEach { db.readRecords().deleteBlocking(it.deviceId, it.bookName, it.author) }
    }

    fun updateReadRecordSnapshotBlocking(
        deviceId: String,
        bookName: String,
        author: String,
        transform: (ReadRecord) -> ReadRecord,
    ): ReadRecord? = db.runInTransaction(java.util.concurrent.Callable {
        val existing = db.readRecords().getRecordBlocking(deviceId, bookName, author)
            ?: return@Callable null
        val current = checkedReadRecordEntity(existing)
        val updated = transform(current)
        val rawJson = mergeReadRecordRaw(existing.rawJson, updated)
        db.readRecords().updateBlocking(updated.toLegadoReadRecordEntity(rawJson))
        updated
    })

    fun updateReadRecordCoverIfUnchangedBlocking(
        deviceId: String, bookName: String, author: String, expectedCoverUrl: String, newCoverUrl: String,
    ): Boolean = db.runInTransaction(java.util.concurrent.Callable {
        val existing = db.readRecords().getRecordBlocking(deviceId, bookName, author) ?: return@Callable false
        val current = checkedReadRecordEntity(existing)
        if (current.coverUrl != expectedCoverUrl) return@Callable false
        val updated = current.copy(coverUrl = newCoverUrl)
        db.readRecords().updateBlocking(updated.toLegadoReadRecordEntity(mergeReadRecordRaw(existing.rawJson, updated)))
        true
    })

    fun deleteReadRecordBlocking(deviceId: String, bookName: String, author: String): Boolean =
        db.runInTransaction(java.util.concurrent.Callable {
            val existing = db.readRecords().getRecordBlocking(deviceId, bookName, author)
                ?: return@Callable false
            checkedReadRecordEntity(existing)
            db.readRecords().deleteBlocking(deviceId, bookName, author) > 0
        })

    fun resolveUnknownAuthorBlocking(bookName: String, author: String) {
        if (author.isBlank()) return
        db.runInTransaction {
            db.readRecords().allBlocking()
                .filter { it.bookName == bookName && it.author.isEmpty() && it.resolvedAuthor == null }
                .forEach { entity ->
                    val current = checkedReadRecordEntity(entity)
                    val updated = current.copy(
                        resolvedAuthor = author,
                        displayAuthor = if (current.metadataEditedAt == 0L) author else current.displayAuthor,
                    )
                    db.readRecords().updateBlocking(
                        updated.toLegadoReadRecordEntity(mergeReadRecordRaw(entity.rawJson, updated))
                    )
                }
        }
    }

    private fun mergeReadRecordRaw(existingRaw: String?, record: ReadRecord): String {
        val target = existingRaw?.takeIf { it.isNotBlank() }?.let {
            JsonParser.parseString(it).asJsonObject
        } ?: com.google.gson.JsonObject()
        GSON.toJsonTree(record).asJsonObject.entrySet().forEach { (key, value) ->
            target.add(key, value)
        }
        return target.toString()
    }

    private fun checkedReadRecordEntity(entity: LegadoReadRecordEntity): ReadRecord {
        val record = entity.toRuntimeReadRecord()
        val decoded = GSON.fromJson(entity.rawJson, ReadRecord::class.java)
        check(decoded == record) { "ReadRecord typed columns differ from raw JSON" }
        return record
    }

    /**
     * Pinned synchronous Book DAO backing methods. Every operation uses blocking
     * Room DAO calls inside one SQLite transaction; no runBlocking bridge is used.
     */
    /**
     * Synchronous, lossless Book+TOC replacement host. Validate every old parent/child
     * typed/raw pair before any REPLACE or foreign-key cascade, then commit the full snapshot.
     */
    fun replaceBookAndChaptersBlocking(
        book: LegadoBook,
        chapters: List<LegadoBookChapter>,
        previousBookUrl: String? = null,
    ) {
        require(chapters.all { it.bookUrl == book.bookUrl }) {
            "Every replacement chapter must belong to the replacement book"
        }
        db.runInTransaction {
            val targetEntity = db.books().getBlocking(book.bookUrl)
            val targetRaw = db.bookRaw().getBlocking(book.bookUrl)
            check((targetEntity == null) == (targetRaw == null)) {
                "Book typed/raw identity differs; refusing a lossy replacement"
            }
            val previous = previousBookUrl?.takeIf { it != book.bookUrl }?.let { previousUrl ->
                val entity = db.books().getBlocking(previousUrl)
                val raw = db.bookRaw().getBlocking(previousUrl)
                check((entity == null) == (raw == null)) {
                    "Previous Book typed/raw identity differs; refusing a lossy replacement"
                }
                if (entity == null) {
                    check(db.chapters().byBookBlocking(previousUrl).isEmpty() &&
                        db.chapterRaw().byBookBlocking(previousUrl).isEmpty()) {
                        "Previous Book has orphaned Chapter rows; refusing TOC migration"
                    }
                } else {
                    checkedBookEntity(entity, raw!!.rawJson)
                }
                entity
            }
            val old = targetEntity ?: previous ?: db.books().getByNameAuthorBlocking(book.name, book.author)
            val oldRaw = old?.let { entity ->
                val raw = db.bookRaw().getBlocking(entity.bookUrl)
                    ?: error("Book raw JSON extension is missing; refusing a lossy replacement")
                checkedBookEntity(entity, raw.rawJson)
            }.orEmpty()
            val candidateUrls = listOfNotNull(book.bookUrl, previousBookUrl, old?.bookUrl).distinct()
            candidateUrls.forEach { url ->
                val entity = db.books().getBlocking(url)
                val raw = db.bookRaw().getBlocking(url)
                check((entity == null) == (raw == null)) {
                    "Book typed/raw identity differs; refusing a lossy TOC migration"
                }
                if (entity == null) {
                    check(db.chapters().byBookBlocking(url).isEmpty() &&
                        db.chapterRaw().byBookBlocking(url).isEmpty()) {
                        "Book has orphaned Chapter rows; refusing a lossy TOC migration"
                    }
                } else {
                    checkedBookEntity(entity, raw!!.rawJson)
                    validateChapterSnapshotBeforeCascadeBlocking(url)
                }
            }

            val previousChapterRows = candidateUrls.flatMap { db.chapters().byBookBlocking(it) }
            val previousChapterRawRows = candidateUrls.flatMap { db.chapterRaw().byBookBlocking(it) }
            val typedKeys = previousChapterRows.map { it.url to it.bookUrl }.toSet()
            val rawByKey = previousChapterRawRows.associateBy { it.url to it.bookUrl }
            check(typedKeys == rawByKey.keys) {
                "Chapter typed/raw identities differ during TOC migration; refusing a lossy replacement"
            }
            previousChapterRows.forEach { chapter ->
                checkedChapterEntity(chapter, rawByKey.getValue(chapter.url to chapter.bookUrl).rawJson)
            }
            val previousRawByUrl = LinkedHashMap<String, LegadoBookChapterRawEntity>()
            previousChapterRawRows.forEach { raw ->
                if (!previousRawByUrl.containsKey(raw.url)) previousRawByUrl[raw.url] = raw
            }

            val mergedBase = if (old == null) book else book.copy(
                customCoverUrl = old.customCoverUrl,
                persistedCoverUrl = old.persistedCoverUrl,
                readConfig = old.readConfig,
                rawJson = "",
            )
            val serializationBase = if (old != null && book.rawJson.isBlank()) {
                mergedBase.copy(
                    rawProjectionJson = LegadoRoomEntityMapper.bookProjection(old, oldRaw).rawProjectionJson,
                )
            } else {
                mergedBase
            }
            val merged = serializationBase.copy(
                rawJson = LegadoUpstreamModelJson.mergeUnknownFields(oldRaw, book.rawJson, serializationBase),
            )
            val bookJson = LegadoUpstreamModelJson.encodeLossless(merged.rawJson, merged)
            db.books().insertAllBlocking(listOf(LegadoRoomEntityMapper.book(merged)))
            db.bookRaw().insertBlocking(LegadoBookRawEntity(merged.bookUrl, bookJson))
            if (previous != null && previous.bookUrl != book.bookUrl &&
                db.books().getBlocking(previous.bookUrl) != null
            ) {
                db.books().deleteBlocking(previous.bookUrl)
            }

            val mergedChapters = chapters.map { chapter ->
                val previousRaw = rawByKey[chapter.url to chapter.bookUrl]?.rawJson
                    ?: previousRawByUrl[chapter.url]?.rawJson.orEmpty()
                chapter.copy(rawJson = LegadoUpstreamModelJson.mergeUnknownFields(previousRaw, chapter.rawJson, chapter))
            }
            db.chapters().deleteForBookBlocking(book.bookUrl)
            db.chapters().insertAllBlocking(mergedChapters.map(LegadoRoomEntityMapper::chapter))
            mergedChapters.forEach { chapter ->
                db.chapterRaw().insertBlocking(
                    LegadoBookChapterRawEntity(
                        chapter.url, chapter.bookUrl,
                        LegadoUpstreamModelJson.encodeLossless(chapter.rawJson, chapter),
                    )
                )
            }
        }
    }

    fun updateChaptersBlocking(chapters: List<LegadoBookChapter>) {
        if (chapters.isEmpty()) return
        db.runInTransaction { chapters.forEach(::updateChapterInTransaction) }
    }

    fun chapterSearchIndexesBlocking(bookUrl: String, key: String): List<Int> =
        db.chapters().searchIndexesBlocking(bookUrl, key)

    fun chapterSearchIndexesBlocking(bookUrl: String, key: String, start: Int, end: Int): List<Int> =
        db.chapters().searchIndexesBlocking(bookUrl, key, start, end)

    fun saveBookBlocking(input: LegadoBook) {
        db.runInTransaction { saveBookInTransactionBlocking(input) }
    }

    fun bookBlocking(bookUrl: String): LegadoBook? =
        db.runInTransaction(java.util.concurrent.Callable {
            val rawByUrl = validatedBookRawByUrlBlocking()
            val entity = db.books().getBlocking(bookUrl)
            if (entity == null) null else {
                val raw = rawByUrl[bookUrl]
                    ?: error("Book raw JSON extension is missing for ${bookUrl}")
                LegadoRoomEntityMapper.bookProjection(entity, checkedBookEntity(entity, raw))
            }
        })

    fun booksBlocking(): List<LegadoBook> =
        db.runInTransaction(java.util.concurrent.Callable {
            val rawByUrl = validatedBookRawByUrlBlocking()
            db.books().allBlocking().map { entity ->
                val raw = rawByUrl[entity.bookUrl]
                    ?: error("Book raw JSON extension is missing for ${entity.bookUrl}")
                LegadoRoomEntityMapper.bookProjection(entity, checkedBookEntity(entity, raw))
            }
        })

    fun chaptersBlocking(bookUrl: String): List<LegadoBookChapter> =
        db.runInTransaction(java.util.concurrent.Callable {
            val typedRows = db.chapters().byBookBlocking(bookUrl)
            if (typedRows.isNotEmpty()) {
                check(db.books().getBlocking(bookUrl) != null) {
                    "Chapter rows reference missing Book parent ${bookUrl}"
                }
            }
            val rawRows = db.chapterRaw().byBookBlocking(bookUrl)
            val typedKeys = typedRows.map { it.url to it.bookUrl }.toSet()
            val rawByKey = rawRows.associateBy { it.url to it.bookUrl }
            check(typedKeys == rawByKey.keys) {
                val missing = typedKeys - rawByKey.keys
                val orphaned = rawByKey.keys - typedKeys
                "Chapter typed/raw identities differ for ${bookUrl}; missing raw=[${missing.joinToString()}], orphan raw=[${orphaned.joinToString()}]"
            }
            typedRows.map { entity ->
                val rawJson = rawByKey.getValue(entity.url to entity.bookUrl).rawJson
                LegadoRoomEntityMapper.chapterProjection(entity, checkedChapterEntity(entity, rawJson))
            }
        })

    fun deleteBookBlocking(bookUrl: String): Boolean =
        db.runInTransaction(java.util.concurrent.Callable {
            val entity = db.books().getBlocking(bookUrl)
            val rawBook = db.bookRaw().getBlocking(bookUrl)
            if (entity == null) {
                val orphanChapters = db.chapters().byBookBlocking(bookUrl)
                val orphanChapterRaw = db.chapterRaw().byBookBlocking(bookUrl)
                check(rawBook == null && orphanChapters.isEmpty() && orphanChapterRaw.isEmpty()) {
                    "Book ${bookUrl} has extension or chapter rows without a parent; refusing a destructive no-op"
                }
                false
            } else {
                val rawJson = rawBook?.rawJson
                    ?: error("Book raw JSON extension is missing for ${bookUrl}; refusing destructive deletion")
                checkedBookEntity(entity, rawJson)
                val chapterRows = db.chapters().byBookBlocking(bookUrl)
                val rawRows = db.chapterRaw().byBookBlocking(bookUrl)
                val rawByKey = rawRows.associateBy { it.url to it.bookUrl }
                val typedKeys = chapterRows.map { it.url to it.bookUrl }.toSet()
                val rawKeys = rawRows.map { it.url to it.bookUrl }.toSet()
                check(typedKeys == rawKeys) {
                    "Chapter typed/raw extension identities differ for ${bookUrl}; refusing destructive deletion"
                }
                chapterRows.forEach { chapter ->
                    val chapterRaw = rawByKey[chapter.url to chapter.bookUrl]
                        ?: error("Chapter raw JSON extension is missing for ${chapter.bookUrl} / ${chapter.url}")
                    checkedChapterEntity(chapter, chapterRaw.rawJson)
                }
                db.books().deleteBlocking(bookUrl) > 0
            }
        })

    private fun validatedBookRawByUrlBlocking(): Map<String, String> {
        val typedRows = db.books().allBlocking()
        val rawRows = db.bookRaw().allBlocking()
        val typedIds = typedRows.map { it.bookUrl }.toSet()
        val rawByUrl = rawRows.associateBy { it.bookUrl }
        check(typedIds == rawByUrl.keys) {
            val missing = typedIds - rawByUrl.keys
            val orphaned = rawByUrl.keys - typedIds
            "Book typed/raw identity sets differ; missing raw=[${missing.joinToString()}], orphan raw=[${orphaned.joinToString()}]"
        }
        typedRows.forEach { entity ->
            checkedBookEntity(entity, rawByUrl.getValue(entity.bookUrl).rawJson)
        }
        return rawByUrl.mapValues { it.value.rawJson }
    }

    private fun validateChapterSnapshotBeforeCascadeBlocking(bookUrl: String) {
        val typedRows = db.chapters().byBookBlocking(bookUrl)
        val rawRows = db.chapterRaw().byBookBlocking(bookUrl)
        val typedByKey = typedRows.associateBy { it.url to it.bookUrl }
        val rawByKey = rawRows.associateBy { it.url to it.bookUrl }
        check(typedByKey.keys == rawByKey.keys) {
            "Chapter typed/raw extension identities differ for ${bookUrl}; refusing destructive replacement"
        }
        typedRows.forEach { chapter ->
            val raw = rawByKey[chapter.url to chapter.bookUrl]
                ?: error("Chapter raw JSON extension is missing for ${chapter.bookUrl} / ${chapter.url}")
            checkedChapterEntity(chapter, raw.rawJson)
        }
    }

    private fun saveBookInTransactionBlocking(input: LegadoBook) {
        val existingByUrl = db.books().getBlocking(input.bookUrl)
        val rawAtIncomingUrl = db.bookRaw().getBlocking(input.bookUrl)
        check((existingByUrl == null) == (rawAtIncomingUrl == null)) {
            "Book typed/raw identity differs for ${input.bookUrl}; refusing a lossy overwrite"
        }
        if (existingByUrl == null) {
            val orphanChapters = db.chapters().byBookBlocking(input.bookUrl)
            val orphanChapterRaw = db.chapterRaw().byBookBlocking(input.bookUrl)
            check(orphanChapters.isEmpty() && orphanChapterRaw.isEmpty()) {
                "New Book ${input.bookUrl} has orphaned Chapter rows; refusing to attach them implicitly"
            }
        }
        val old = existingByUrl ?: db.books().getByNameAuthorBlocking(input.name, input.author)
        val oldRaw = old?.let { existing ->
            db.bookRaw().getBlocking(existing.bookUrl)?.rawJson?.let { checkedBookEntity(existing, it) }
                ?: error("Book raw JSON extension is missing for ${existing.bookUrl}; refusing a lossy overwrite")
        }.orEmpty()
        val incomingWire = input.rawJson.takeIf { it.isNotBlank() }?.let {
            JsonParser.parseString(it).asJsonObject
        }
        val retainStoredReadConfig = old != null && (
            incomingWire?.let { !it.has("readConfig") || it.get("readConfig").isJsonNull }
                ?: (input.readConfig == null)
        )
        val mergedBase = if (old == null) input else input.copy(
            customCoverUrl = old.customCoverUrl,
            persistedCoverUrl = old.persistedCoverUrl,
            readConfig = if (retainStoredReadConfig) old.readConfig else input.readConfig,
            rawJson = "",
        )
        // Runtime Book updates arrive without a wire snapshot. In that case the
        // current input is not its own serialization baseline: use the persisted
        // Room projection so encodeLossless can detect edited fields while
        // retaining omitted dynamic constructor defaults and unknown JSON fields.
        val serializationBase = if (old != null && input.rawJson.isBlank()) {
            val previousProjection = LegadoRoomEntityMapper.bookProjection(old, oldRaw)
            mergedBase.copy(rawProjectionJson = previousProjection.rawProjectionJson)
        } else {
            mergedBase
        }
        val mergedRawJson = LegadoUpstreamModelJson.mergeUnknownFields(
            oldRaw,
            input.rawJson,
            serializationBase,
        )
        val mergedReadConfig = serializationBase.readConfig?.let { config ->
            val nested = runCatching {
                JsonParser.parseString(mergedRawJson).asJsonObject.get("readConfig")
            }.getOrNull()
            if (nested?.isJsonObject == true) {
                config.copy(rawJson = LegadoUpstreamModelJson.encodeLossless(nested.toString(), config))
            } else config
        }
        val merged = serializationBase.copy(readConfig = mergedReadConfig, rawJson = mergedRawJson)
        val entity = LegadoRoomEntityMapper.book(merged)
        val json = LegadoUpstreamModelJson.encodeLossless(merged.rawJson, merged)
        if (existingByUrl != null) {
            db.books().updateBlocking(entity)
        } else {
            if (old != null) validateChapterSnapshotBeforeCascadeBlocking(old.bookUrl)
            db.books().insertAllBlocking(listOf(entity))
        }
        db.bookRaw().insertBlocking(LegadoBookRawEntity(merged.bookUrl, json))
    }

    /**
     * Import one Book object or an array of Books as one atomic Room operation.
     * Raw source documents are decoded before the transaction and retained by
     * each projection; a failure while writing any row rolls the whole batch back.
     */
    suspend fun importBooksJson(json: String): Int {
        val books = LegadoUpstreamModelJson.decodeBooks(json)
        db.withTransaction {
            books.forEach { saveBookInTransaction(it) }
        }
        return books.size
    }

    /**
     * Import a Book and its complete TOC from their upstream JSON wire shapes.
     * Parent and chapter rows/extensions are replaced in the same transaction.
     */
    suspend fun importBookSnapshotJson(bookJson: String, chaptersJson: String) {
        val book = LegadoUpstreamModelJson.decodeBook(bookJson)
        val chapters = LegadoUpstreamModelJson.decodeBookChapters(chaptersJson)
        replaceBookAndChapters(book, chapters)
    }

    /**
     * Import SearchBook object/array wire JSON through the batch merger, so
     * duplicate identities and previously persisted future fields use the same
     * atomic path as typed callers.
     */
    suspend fun importSearchBooksJson(json: String): Int {
        val books = LegadoUpstreamModelJson.decodeSearchBooks(json)
        saveSearchBooks(books)
        return books.size
    }

    private suspend fun saveBookInTransaction(input: LegadoBook) {
        val existingByUrl = db.books().get(input.bookUrl)
        val rawAtIncomingUrl = db.bookRaw().get(input.bookUrl)
        check((existingByUrl == null) == (rawAtIncomingUrl == null)) {
            "Book typed/raw identity differs for ${input.bookUrl}; refusing a lossy overwrite"
        }
        if (existingByUrl == null) {
            // Creating a parent Book can make FK-orphaned TOC rows visible again.
            // A metadata-only save must never silently adopt child snapshots left
            // behind by an external write that bypassed SQLite foreign keys.
            val orphanChapters = db.chapters().byBook(input.bookUrl)
            val orphanChapterRaw = db.chapterRaw().byBook(input.bookUrl)
            check(orphanChapters.isEmpty() && orphanChapterRaw.isEmpty()) {
                "New Book ${input.bookUrl} has orphaned Chapter rows; refusing to attach them implicitly"
            }
        }
        val old = existingByUrl ?: db.books().getByNameAuthor(input.name, input.author)
        val oldRaw = old?.let { existing ->
            db.bookRaw().get(existing.bookUrl)?.rawJson?.let { checkedBookEntity(existing, it) }
                ?: error("Book raw JSON extension is missing for ${existing.bookUrl}; refusing a lossy overwrite")
        }.orEmpty()
        val incomingWire = input.rawJson.takeIf { it.isNotBlank() }?.let {
            JsonParser.parseString(it).asJsonObject
        }
        // ReadConfig is local reading state: a source refresh that omits it or
        // explicitly sends null must retain the stored value. A supplied object,
        // or a typed edit with no parent wire snapshot, is an intentional update.
        val retainStoredReadConfig = old != null && (
            incomingWire?.let { !it.has("readConfig") || it.get("readConfig").isJsonNull }
                ?: (input.readConfig == null)
        )
        val mergedBase = if (old == null) input else input.copy(
            customCoverUrl = old.customCoverUrl,
            persistedCoverUrl = old.persistedCoverUrl,
            readConfig = if (retainStoredReadConfig) old.readConfig else input.readConfig,
            rawJson = "",
        )
        val serializationBase = if (old != null && input.rawJson.isBlank()) {
            mergedBase.copy(
                rawProjectionJson = LegadoRoomEntityMapper.bookProjection(old, oldRaw).rawProjectionJson,
            )
        } else {
            mergedBase
        }
        val mergedRawJson = LegadoUpstreamModelJson.mergeUnknownFields(
            oldRaw,
            input.rawJson,
            serializationBase,
        )
        // The Room ReadConfig column is independently serialized. Reattach the
        // merged nested wire object so future ReadConfig fields are not lost
        // when the parent Book's raw JSON is also stored.
        val mergedReadConfig = mergedBase.readConfig?.let { config ->
            val nested = runCatching {
                JsonParser.parseString(mergedRawJson).asJsonObject.get("readConfig")
            }.getOrNull()
            if (nested?.isJsonObject == true) {
                // The parent may be refreshed through a typed-only edit while the
                // nested ReadConfig still carries its previous raw snapshot. Merge
                // the edited typed values into that nested wire baseline now, so
                // the Room column and the parent snapshot cannot persist stale
                // known values alongside the preserved future fields.
                config.copy(
                    rawJson = LegadoUpstreamModelJson.encodeLossless(nested.toString(), config)
                )
            } else config
        }
        val merged = mergedBase.copy(
            readConfig = mergedReadConfig,
            rawJson = mergedRawJson,
        )
        val entity = LegadoRoomEntityMapper.book(merged)
        val json = LegadoUpstreamModelJson.encodeLossless(merged.rawJson, merged)
        // Updating the same book URL must not REPLACE the parent row: SQLite
        // REPLACE deletes it first and would cascade-delete its TOC chapters.
        if (existingByUrl != null) {
            db.books().update(entity)
        } else {
            // A different book URL with the same (name, author) follows the
            // pinned upstream unique-index REPLACE behavior. That REPLACE can
            // cascade-delete the old TOC, so validate every child snapshot
            // before allowing SQLite to perform the destructive operation.
            if (old != null) validateChapterSnapshotBeforeCascade(old.bookUrl)
            db.books().insertAll(listOf(entity))
        }
        db.bookRaw().insert(LegadoBookRawEntity(merged.bookUrl, json))
    }

    suspend fun replaceBookAndChapters(
        book: LegadoBook,
        chapters: List<LegadoBookChapter>,
        previousBookUrl: String? = null,
    ) {
        require(chapters.all { it.bookUrl == book.bookUrl }) {
            "Every replacement chapter must belong to the replacement book"
        }
        db.withTransaction {
            val targetEntity = db.books().get(book.bookUrl)
            val targetRaw = db.bookRaw().get(book.bookUrl)
            check((targetEntity == null) == (targetRaw == null)) {
                "Book typed/raw identity differs for ${book.bookUrl}; refusing a lossy replacement"
            }
            if (targetEntity == null) {
                // The target URL has no Book parent yet. Any existing TOC rows at
                // that identity are orphans, not a valid prior snapshot to merge
                // into the incoming complete replacement.
                val orphanChapters = db.chapters().byBook(book.bookUrl)
                val orphanChapterRaw = db.chapterRaw().byBook(book.bookUrl)
                check(orphanChapters.isEmpty() && orphanChapterRaw.isEmpty()) {
                    "New Book ${book.bookUrl} has orphaned Chapter rows; refusing to attach or replace them"
                }
            }
            val previous = previousBookUrl?.takeIf { it != book.bookUrl }?.let { previousUrl ->
                val previousEntity = db.books().get(previousUrl)
                val previousRaw = db.bookRaw().get(previousUrl)
                check((previousEntity == null) == (previousRaw == null)) {
                    "Previous Book typed/raw identity differs for $previousUrl; refusing a lossy replacement"
                }
                if (previousEntity == null) {
                    // A missing previous parent does not make its dependent TOC
                    // rows a valid migration source. Never adopt FK-orphaned
                    // chapters just because the caller supplied previousBookUrl.
                    val orphanChapters = db.chapters().byBook(previousUrl)
                    val orphanChapterRaw = db.chapterRaw().byBook(previousUrl)
                    check(orphanChapters.isEmpty() && orphanChapterRaw.isEmpty()) {
                        "Previous Book $previousUrl has orphaned Chapter rows; refusing to adopt them during replacement"
                    }
                } else {
                    // The target Book may already exist, in which case it is the
                    // merge base below and the previous Book is not otherwise
                    // projected. Still validate the previous typed/raw pair before
                    // deleting it: its parent cascade is destructive too.
                    val previousJson = previousRaw?.rawJson
                        ?: error("Previous Book raw JSON extension is missing for $previousUrl; refusing destructive replacement")
                    checkedBookEntity(previousEntity, previousJson)
                }
                previousEntity
            }
            val old = targetEntity ?: previous ?: db.books().getByNameAuthor(book.name, book.author)
            val oldRaw = old?.let { existing ->
                db.bookRaw().get(existing.bookUrl)?.rawJson?.let { checkedBookEntity(existing, it) }
                    ?: error("Book raw JSON extension is missing for ${existing.bookUrl}; refusing a lossy replacement")
            }.orEmpty()
            // Read chapter extensions before any REPLACE of the parent book, because
            // SQLite may cascade-delete the old chapter rows and their raw extensions.
            // A parent Book can also be replaced implicitly by the pinned
            // (name, author) unique index when previousBookUrl is absent. Capture
            // chapter extensions for every possible row that may be cascaded away.
            // Priority is: target identity, explicitly supplied previous identity,
            // then the same-name/author row selected above.
            val chapterIdentityCandidates = listOfNotNull(
                book.bookUrl,
                previousBookUrl,
                old?.bookUrl,
            ).distinct()
            val previousChapterRows = chapterIdentityCandidates
                .flatMap { db.chapters().byBook(it) }
            val previousChapterRawRows = chapterIdentityCandidates
                .flatMap { db.chapterRaw().byBook(it) }
            val previousChapterByKey = previousChapterRows.associateBy { it.url to it.bookUrl }
            previousChapterRawRows.forEach { row ->
                val typed = previousChapterByKey[row.url to row.bookUrl]
                    ?: error("Chapter typed row is missing for ${row.bookUrl} / ${row.url}")
                checkedChapterEntity(typed, row.rawJson)
            }
            val rawChapterKeys = previousChapterRawRows.map { it.url to it.bookUrl }.toSet()
            val missingChapterKeys = previousChapterRows
                .map { it.url to it.bookUrl }
                .filterNot(rawChapterKeys::contains)
            check(missingChapterKeys.isEmpty()) {
                "Chapter raw JSON extensions are missing for: ${missingChapterKeys.joinToString()}; refusing a lossy TOC replacement"
            }
            val previousChapterRaw = previousChapterRawRows.associateBy { it.url to it.bookUrl }
            val previousChapterRawByUrl = LinkedHashMap<String, LegadoBookChapterRawEntity>()
            previousChapterRawRows.forEach { raw ->
                if (!previousChapterRawByUrl.containsKey(raw.url)) {
                    previousChapterRawByUrl[raw.url] = raw
                }
            }
            val mergedBase = if (old == null) book else book.copy(
                customCoverUrl = old.customCoverUrl,
                persistedCoverUrl = old.persistedCoverUrl,
                readConfig = old.readConfig,
                rawJson = "",
            )
            val merged = mergedBase.copy(
                rawJson = LegadoUpstreamModelJson.mergeUnknownFields(oldRaw, book.rawJson, mergedBase),
            )
            val bookJson = LegadoUpstreamModelJson.encodeLossless(merged.rawJson, merged)
            db.books().insertAll(listOf(LegadoRoomEntityMapper.book(merged)))
            db.bookRaw().insert(LegadoBookRawEntity(merged.bookUrl, bookJson))
            if (previous != null) db.books().delete(previous.bookUrl)
            // Capture existing raw rows before replacing the TOC. A refreshed chapter
            // snapshot may come from an older client and omit fields unknown to this build.
            val mergedChapters = chapters.map { chapter ->
                val previousRaw = (
                    previousChapterRaw[chapter.url to chapter.bookUrl]
                        ?: previousChapterRawByUrl[chapter.url]
                    )?.rawJson.orEmpty()
                val mergedRaw = LegadoUpstreamModelJson.mergeUnknownFields(
                    previousRaw,
                    chapter.rawJson,
                    chapter,
                )
                chapter.copy(rawJson = mergedRaw)
            }
            db.chapters().deleteForBook(book.bookUrl)
            db.chapters().insertAll(mergedChapters.map(LegadoRoomEntityMapper::chapter))
            db.chapterRaw().insertAll(mergedChapters.map { chapter ->
                LegadoBookChapterRawEntity(
                    chapter.url,
                    chapter.bookUrl,
                    LegadoUpstreamModelJson.encodeLossless(chapter.rawJson, chapter),
                )
            })
        }
    }

    /**
     * Read the complete persisted Book collection from one Room snapshot.
     * Validate the full typed/raw identity set first so raw-only or missing
     * extensions cannot be hidden by a per-row lookup.
     */
    suspend fun books(): List<LegadoBook> = db.withTransaction {
        val rawByUrl = validatedBookRawByUrl()
        db.books().all().map { entity ->
            val raw = rawByUrl[entity.bookUrl]
                ?: error("Book raw JSON extension is missing for ${entity.bookUrl}")
            LegadoRoomEntityMapper.bookProjection(entity, checkedBookEntity(entity, raw))
        }
    }

    /**
     * Load a Book and its complete TOC from one Room snapshot. Callers that
     * need both models must not compose book() and chapters() as separate
     * transactions, because a concurrent TOC refresh could mix generations.
     */
    suspend fun bookSnapshot(bookUrl: String): LegadoStoredBookSnapshot? = db.withTransaction {
        val bookRawByUrl = validatedBookRawByUrl()
        val bookEntity = db.books().get(bookUrl)
        val chapterRows = db.chapters().byBook(bookUrl)
        val chapterRawRows = db.chapterRaw().byBook(bookUrl)
        if (bookEntity == null) {
            check(bookUrl !in bookRawByUrl && chapterRows.isEmpty() && chapterRawRows.isEmpty()) {
                "Book $bookUrl has raw or Chapter rows without a parent; refusing an incomplete snapshot"
            }
            return@withTransaction null
        }
        val bookRaw = bookRawByUrl[bookUrl]
            ?: error("Book raw JSON extension is missing for $bookUrl")
        val book = LegadoRoomEntityMapper.bookProjection(
            bookEntity,
            checkedBookEntity(bookEntity, bookRaw),
        )
        val typedKeys = chapterRows.map { it.url to it.bookUrl }.toSet()
        val rawByKey = chapterRawRows.associateBy { it.url to it.bookUrl }
        check(typedKeys == rawByKey.keys) {
            val missing = typedKeys - rawByKey.keys
            val orphaned = rawByKey.keys - typedKeys
            "Chapter typed/raw identities differ for $bookUrl; missing raw=[${missing.joinToString()}], orphan raw=[${orphaned.joinToString()}]"
        }
        val chapters = chapterRows.map { chapterEntity ->
            val raw = rawByKey.getValue(chapterEntity.url to chapterEntity.bookUrl).rawJson
            LegadoRoomEntityMapper.chapterProjection(
                chapterEntity,
                checkedChapterEntity(chapterEntity, raw),
            )
        }
        LegadoStoredBookSnapshot(book, chapters)
    }

    suspend fun book(bookUrl: String): LegadoBook? = db.withTransaction {
        val rawByUrl = validatedBookRawByUrl()
        val entity = db.books().get(bookUrl) ?: return@withTransaction null
        val raw = rawByUrl[bookUrl]
            ?: error("Book raw JSON extension is missing for $bookUrl")
        LegadoRoomEntityMapper.bookProjection(entity, checkedBookEntity(entity, raw))
    }

    suspend fun chapters(bookUrl: String): List<LegadoBookChapter> = db.withTransaction {
        val typedRows = db.chapters().byBook(bookUrl)
        if (typedRows.isNotEmpty()) {
            check(db.books().get(bookUrl) != null) {
                "Chapter rows reference missing Book parent $bookUrl"
            }
        }
        val rawRows = db.chapterRaw().byBook(bookUrl)
        val typedKeys = typedRows.map { it.url to it.bookUrl }.toSet()
        val rawByKey = rawRows.associateBy { it.url to it.bookUrl }
        check(typedKeys == rawByKey.keys) {
            val missing = typedKeys - rawByKey.keys
            val orphaned = rawByKey.keys - typedKeys
            "Chapter typed/raw identities differ for $bookUrl; missing raw=[${missing.joinToString()}], orphan raw=[${orphaned.joinToString()}]"
        }
        typedRows.map { entity ->
            val rawJson = rawByKey.getValue(entity.url to entity.bookUrl).rawJson
            LegadoRoomEntityMapper.chapterProjection(entity, checkedChapterEntity(entity, rawJson))
        }
    }

    /**
     * Delete a book only after its parent and every chapter have matching raw
     * extension rows. The FK cascade is destructive, so a partial/corrupt raw
     * snapshot must fail closed rather than silently erase future wire fields.
     */
    suspend fun deleteBook(bookUrl: String): Boolean = db.withTransaction {
        val entity = db.books().get(bookUrl)
        val rawBook = db.bookRaw().get(bookUrl)
        if (entity == null) {
            // A missing parent is a no-op only when every dependent snapshot is
            // absent too. FK checks can be disabled by external SQLite access,
            // so an early return would otherwise conceal raw-only Book/TOC data.
            val orphanChapters = db.chapters().byBook(bookUrl)
            val orphanChapterRaw = db.chapterRaw().byBook(bookUrl)
            check(rawBook == null && orphanChapters.isEmpty() && orphanChapterRaw.isEmpty()) {
                "Book $bookUrl has extension or chapter rows without a parent; refusing to treat deletion as a no-op"
            }
            return@withTransaction false
        }
        val rawJson = rawBook?.rawJson
            ?: error("Book raw JSON extension is missing for $bookUrl; refusing destructive deletion")
        checkedBookEntity(entity, rawJson)

        val chapterRows = db.chapters().byBook(bookUrl)
        val rawRows = db.chapterRaw().byBook(bookUrl)
        val rawByKey = rawRows.associateBy { it.url to it.bookUrl }
        val typedKeys = chapterRows.map { it.url to it.bookUrl }.toSet()
        val rawKeys = rawRows.map { it.url to it.bookUrl }.toSet()
        check(typedKeys == rawKeys) {
            "Chapter typed/raw extension identities differ for $bookUrl; refusing destructive deletion"
        }
        chapterRows.forEach { chapter ->
            val chapterRaw = rawByKey[chapter.url to chapter.bookUrl]
                ?: error("Chapter raw JSON extension is missing for ${chapter.bookUrl} / ${chapter.url}")
            checkedChapterEntity(chapter, chapterRaw.rawJson)
        }
        db.books().delete(bookUrl) > 0
    }

    suspend fun saveSearchBooks(items: List<LegadoSearchBook>) {
        db.withTransaction {
            // Search results are refreshed frequently. Merge each incoming snapshot
            // with its previous wire document before REPLACE updates the typed row.
            // Resolve duplicate identities in input order. A later snapshot for the
            // same bookUrl wins for known fields, but must also see unknown fields
            // introduced by an earlier item in this very batch (not only the DB row).
            val mergedByBookUrl = LinkedHashMap<String, LegadoSearchBook>()
            items.forEach { item ->
                // An earlier item in this batch can carry an empty rawJson when
                // it was built from a typed-only caller. Treat that as "no batch
                // snapshot" rather than as a usable previous document, otherwise
                // the existing Room raw extension (including future fields) is
                // skipped and a duplicate later in the batch can bypass fail-closed.
                val batchPreviousRaw = mergedByBookUrl[item.bookUrl]?.rawJson
                    ?.takeIf(String::isNotBlank)
                val previousRaw = batchPreviousRaw ?: run {
                    val existing = db.searchBooks().get(item.bookUrl)
                    val existingRaw = db.searchBookRaw().get(item.bookUrl)
                    check((existing == null) == (existingRaw == null)) {
                        "SearchBook typed/raw identity differs for ${item.bookUrl}; refusing a lossy overwrite"
                    }
                    if (existing != null) {
                        checkedSearchBookEntity(existing, existingRaw!!.rawJson)
                    } else {
                        ""
                    }
                }
                val mergedRaw = LegadoUpstreamModelJson.mergeUnknownFields(
                    previousRaw,
                    item.rawJson,
                    item,
                )
                mergedByBookUrl[item.bookUrl] = item.copy(rawJson = mergedRaw)
            }
            val mergedItems = mergedByBookUrl.values.toList()
            db.searchBooks().insertAll(mergedItems.map(LegadoRoomEntityMapper::searchBook))
            db.searchBookRaw().insertAll(mergedItems.map { item ->
                LegadoSearchBookRawEntity(
                    item.bookUrl,
                    LegadoUpstreamModelJson.encodeLossless(item.rawJson, item),
                )
            })
        }
    }

    /**
     * Read one persisted SearchBook by its upstream identity from a single
     * Room snapshot. Validate the complete typed/raw set and its BookSource
     * parent before exposing the lossless model.
     */
    suspend fun searchBook(bookUrl: String): LegadoSearchBook? = db.withTransaction {
        val rawByUrl = validatedSearchBookRawByUrl()
        val entity = db.searchBooks().get(bookUrl) ?: return@withTransaction null
        check(db.bookSources().get(entity.origin) != null) {
            "SearchBook ${entity.bookUrl} references missing BookSource parent ${entity.origin}"
        }
        val rawJson = rawByUrl[bookUrl]
            ?: error("SearchBook raw JSON extension is missing for $bookUrl")
        LegadoRoomEntityMapper.searchBookProjection(entity, checkedSearchBookEntity(entity, rawJson))
    }

    suspend fun searchBooks(sourceId: String): List<LegadoSearchBook> = db.withTransaction {
        val rawByUrl = validatedSearchBookRawByUrl()
        val rows = db.searchBooks().bySource(sourceId)
        if (rows.isNotEmpty()) {
            check(db.bookSources().get(sourceId) != null) {
                "SearchBook rows reference missing BookSource parent $sourceId"
            }
        }
        rows.map { entity ->
            val rawJson = rawByUrl[entity.bookUrl]
                ?: error("SearchBook raw JSON extension is missing for ${entity.bookUrl}")
            LegadoRoomEntityMapper.searchBookProjection(entity, checkedSearchBookEntity(entity, rawJson))
        }
    }

    /**
     * Export every first-phase model family from one Room transaction snapshot.
     * Each typed table must have an exact raw-extension identity set, and every
     * pair is checked against all known upstream fields before any JSON is returned.
     * The four payloads keep their native upstream array shapes.
     */
    suspend fun exportCompleteSnapshotJson(): LegadoCoreSnapshotJson = db.withTransaction {
        val sourceEntities = db.bookSources().all()
        val sourceRawRows = db.bookSourceRaw().all()
        val typedSourceIds = sourceEntities.map { it.bookSourceUrl }.toSet()
        val rawSourceById = sourceRawRows.associateBy { it.sourceId }
        val rawSourceIds = sourceRawRows.map { it.sourceId }.toSet()
        check(typedSourceIds == rawSourceIds) {
            "BookSource typed/raw extension identities differ; refusing complete snapshot export"
        }
        // Follow the typed catalog's customOrder/name ordering; the raw DAO's
        // full scan is deliberately independent of the parent table so orphan
        // extension rows cannot be hidden by an INNER JOIN.
        val sources = sourceEntities.map { entity ->
            val rawJson = rawSourceById[entity.bookSourceUrl]?.rawJson
                ?: error("BookSource raw JSON extension is missing for ${entity.bookSourceUrl}")
            checkedBookSourceEntity(entity, rawJson)
            LegadoBookSourceCodec.decode(rawJson).single()
        }

        val bookEntities = db.books().all()
        val bookRawRows = db.bookRaw().all()
        val booksByUrl = bookEntities.associateBy { it.bookUrl }
        val rawBooksByUrl = bookRawRows.associateBy { it.bookUrl }
        check(booksByUrl.keys == rawBooksByUrl.keys) {
            "Book typed/raw extension identities differ; refusing complete snapshot export"
        }
        val books = bookEntities.map { entity ->
            val raw = rawBooksByUrl[entity.bookUrl]?.rawJson
                ?: error("Book raw JSON extension is missing for ${entity.bookUrl}")
            LegadoRoomEntityMapper.bookProjection(entity, checkedBookEntity(entity, raw))
        }

        val chapterEntities = db.chapters().all()
        val chapterRawRows = db.chapterRaw().all()
        val chaptersByKey = chapterEntities.associateBy { it.url to it.bookUrl }
        val rawChaptersByKey = chapterRawRows.associateBy { it.url to it.bookUrl }
        check(chaptersByKey.keys == rawChaptersByKey.keys) {
            "Chapter typed/raw extension identities differ; refusing complete snapshot export"
        }
        val missingBookParents = chapterEntities
            .map { it.bookUrl }
            .filterNot(booksByUrl::containsKey)
            .toSet()
        check(missingBookParents.isEmpty()) {
            "Chapter rows reference missing Book parents; refusing complete snapshot export: ${missingBookParents.joinToString()}"
        }
        val chapters = chapterEntities.map { entity ->
            val raw = rawChaptersByKey[entity.url to entity.bookUrl]?.rawJson
                ?: error("Chapter raw JSON extension is missing for ${entity.bookUrl} / ${entity.url}")
            LegadoRoomEntityMapper.chapterProjection(entity, checkedChapterEntity(entity, raw))
        }

        val searchEntities = db.searchBooks().all()
        val missingSourceParents = searchEntities
            .map { it.origin }
            .filterNot(typedSourceIds::contains)
            .toSet()
        check(missingSourceParents.isEmpty()) {
            "SearchBook rows reference missing BookSource parents; refusing complete snapshot export: ${missingSourceParents.joinToString()}"
        }
        val searchRawRows = db.searchBookRaw().all()
        val searchByUrl = searchEntities.associateBy { it.bookUrl }
        val rawSearchByUrl = searchRawRows.associateBy { it.bookUrl }
        check(searchByUrl.keys == rawSearchByUrl.keys) {
            "SearchBook typed/raw extension identities differ; refusing complete snapshot export"
        }
        val searchBooks = searchEntities.map { entity ->
            val raw = rawSearchByUrl[entity.bookUrl]?.rawJson
                ?: error("SearchBook raw JSON extension is missing for ${entity.bookUrl}")
            LegadoRoomEntityMapper.searchBookProjection(entity, checkedSearchBookEntity(entity, raw))
        }

        LegadoCoreSnapshotJson(
            bookSourcesJson = LegadoBookSourceCodec.encode(sources),
            booksJson = LegadoUpstreamModelJson.encodeBooksLossless(books),
            chaptersJson = LegadoUpstreamModelJson.encodeBookChaptersLossless(chapters),
            searchBooksJson = LegadoUpstreamModelJson.encodeSearchBooksLossless(searchBooks),
        )
    }

    /**
     * Export a Book and its TOC from one Room transaction snapshot. Keeping the
     * two upstream JSON documents separate preserves their native wire shapes
     * while preventing a concurrent TOC refresh from producing a mixed export.
     */
    suspend fun exportBookSnapshotJson(bookUrl: String): LegadoBookSnapshotJson = db.withTransaction {
        val bookRawByUrl = validatedBookRawByUrl()
        val entity = db.books().get(bookUrl)
            ?: error("Book $bookUrl was not found; refusing to export an incomplete snapshot")
        val bookRaw = bookRawByUrl[bookUrl]
            ?: error("Book raw JSON extension is missing for $bookUrl; refusing lossy export")
        val book = LegadoRoomEntityMapper.bookProjection(entity, checkedBookEntity(entity, bookRaw))
        val chapterRows = db.chapters().byBook(bookUrl)
        val chapterRawRows = db.chapterRaw().byBook(bookUrl)
        val chapterKeys = chapterRows.map { it.url to it.bookUrl }.toSet()
        val rawByKey = chapterRawRows.associateBy { it.url to it.bookUrl }
        check(chapterKeys == rawByKey.keys) {
            val missing = chapterKeys - rawByKey.keys
            val orphaned = rawByKey.keys - chapterKeys
            "Chapter typed/raw identities differ for $bookUrl; missing raw=[${missing.joinToString()}], orphan raw=[${orphaned.joinToString()}]"
        }
        val chapters = chapterRows.map { chapterEntity ->
            val chapterRaw = rawByKey.getValue(chapterEntity.url to chapterEntity.bookUrl).rawJson
            LegadoRoomEntityMapper.chapterProjection(
                chapterEntity,
                checkedChapterEntity(chapterEntity, chapterRaw),
            )
        }
        LegadoBookSnapshotJson(
            bookJson = LegadoUpstreamModelJson.encodeLossless(book.rawJson, book),
            chaptersJson = LegadoUpstreamModelJson.encodeBookChaptersLossless(chapters),
        )
    }

    suspend fun exportBooksJson(): String = db.withTransaction {
        val rawByUrl = validatedBookRawByUrl()
        val books = db.books().all().map { entity ->
            val rawJson = rawByUrl[entity.bookUrl]
                ?: error("Book raw JSON extension is missing for ${entity.bookUrl}; refusing lossy export")
            LegadoRoomEntityMapper.bookProjection(entity, checkedBookEntity(entity, rawJson))
        }
        LegadoUpstreamModelJson.encodeBooksLossless(books)
    }

    suspend fun exportChaptersJson(bookUrl: String): String = db.withTransaction {
        val typedRows = db.chapters().byBook(bookUrl)
        if (typedRows.isNotEmpty()) {
            check(db.books().get(bookUrl) != null) {
                "Chapter rows reference missing Book parent $bookUrl; refusing export"
            }
        }
        val rawRows = db.chapterRaw().byBook(bookUrl)
        val typedKeys = typedRows.map { it.url to it.bookUrl }.toSet()
        val rawByKey = rawRows.associateBy { it.url to it.bookUrl }
        check(typedKeys == rawByKey.keys) {
            val missing = typedKeys - rawByKey.keys
            val orphaned = rawByKey.keys - typedKeys
            "Chapter typed/raw identities differ for $bookUrl; missing raw=[${missing.joinToString()}], orphan raw=[${orphaned.joinToString()}]"
        }
        val chapters = typedRows.map { entity ->
            val rawJson = rawByKey.getValue(entity.url to entity.bookUrl).rawJson
            LegadoRoomEntityMapper.chapterProjection(entity, checkedChapterEntity(entity, rawJson))
        }
        LegadoUpstreamModelJson.encodeBookChaptersLossless(chapters)
    }

    suspend fun exportSearchBooksJson(sourceId: String): String = db.withTransaction {
        val rawByUrl = validatedSearchBookRawByUrl()
        val rows = db.searchBooks().bySource(sourceId)
        if (rows.isNotEmpty()) {
            check(db.bookSources().get(sourceId) != null) {
                "SearchBook rows reference missing BookSource parent $sourceId; refusing export"
            }
        }
        val searchBooks = rows.map { entity ->
            val rawJson = rawByUrl[entity.bookUrl]
                ?: error("SearchBook raw JSON extension is missing for ${entity.bookUrl}; refusing lossy export")
            LegadoRoomEntityMapper.searchBookProjection(entity, checkedSearchBookEntity(entity, rawJson))
        }
        LegadoUpstreamModelJson.encodeSearchBooksLossless(searchBooks)
    }

    suspend fun clearExpiredSearchBooks(before: Long): Int = db.withTransaction {
        // Expiry cleanup is a destructive FK cascade: validate every row that
        // will be removed before deleting any of them, so a missing/corrupt raw
        // extension cannot be silently discarded with the typed SearchBook.
        // Validate the complete typed/raw identity set, not only the rows selected
        // by the expiry query. A raw-only orphan has no typed timestamp to select,
        // but it is still evidence of a damaged snapshot and must block cleanup.
        val rawByUrl = validatedSearchBookRawByUrl()
        val expired = db.searchBooks().olderThan(before)
        expired.forEach { entity ->
            check(rawByUrl.containsKey(entity.bookUrl)) {
                "SearchBook raw JSON extension is missing for ${entity.bookUrl}; refusing destructive cleanup"
            }
        }
        db.searchBooks().deleteOlderThan(before)
    }
}

private val legadoRoomCatalogMutex=Mutex()
class LegadoRoomBookSourceCatalog(
 context:Context,
 private val db:LegadoCoreDatabase = LegadoCoreDatabase.get(context.applicationContext),
):BookSourceCatalog {
 private val app=context.applicationContext
 private val legacy=AtomicFile(File(app.filesDir,"legado-book-sources.json"))
 private val backup=AtomicFile(File(app.filesDir,"legado-book-sources.json.pre-room.bak"))

 suspend fun rawJson(sourceId:String):EngineResult<String?> = withContext(Dispatchers.IO) {
  legadoRoomCatalogMutex.withLock {
   try {
    migrateLegacyOnce()
    val snapshot=db.withTransaction {
     val entity=db.bookSources().get(sourceId)
     val raw=db.bookSourceRaw().get(sourceId)
     check((entity == null) == (raw == null)) {
      "BookSource typed/raw identity differs for $sourceId; refusing a partial model"
     }
     if(entity == null) null else checkedBookSourceEntity(entity,raw!!.rawJson).rawJson
    }
    EngineResult.Success(snapshot)
   } catch(e:Exception){ if(e is CancellationException) throw e; EngineResult.Failure(EngineErrorCode.UNKNOWN,"Unable to read book source '$sourceId'",e) }
  }
 }
 override suspend fun all():EngineResult<List<BookSource>> = withContext(Dispatchers.IO) {
  legadoRoomCatalogMutex.withLock {
   try { migrateLegacyOnce(); EngineResult.Success(validatedRawSources().map { LegadoBookSourceCodec.decode(it.rawJson).single().toEngineSource() }) }
   catch(e:Exception){ if(e is CancellationException) throw e; EngineResult.Failure(EngineErrorCode.UNKNOWN,"Unable to read Room book-source catalog",e) }
  }
 }
 suspend fun importJson(json:String):EngineResult<Int> = withContext(Dispatchers.IO) {
  legadoRoomCatalogMutex.withLock {
   try {
    migrateLegacyOnce()
    val incoming=LegadoBookSourceCodec.decode(json)
    val all=LinkedHashMap<String,LegadoBookSource>()
    // An import only mutates the source IDs present in this document. Validate
    // those existing typed/raw pairs individually; a damaged unrelated raw-only
    // row must not prevent an otherwise safe import or replacement.
    incoming.map { it.sourceId }.distinct().forEach { sourceId ->
     val entity=db.bookSources().get(sourceId)
     val raw=db.bookSourceRaw().get(sourceId)
     check((entity == null) == (raw == null)) {
      "BookSource typed/raw identity differs for $sourceId; refusing a lossy import"
     }
     if(entity != null && raw != null) {
      checkedBookSourceEntity(entity,raw.rawJson)
      all[sourceId]=LegadoBookSourceCodec.decode(raw.rawJson).single()
     }
    }
    // The pinned importer accepts duplicate source URLs and the last snapshot
    // wins for known fields. Merge each duplicate in input order first, so
    // unknown fields introduced by an earlier item are not discarded before
    // the final deduplicated batch reaches Room.
    incoming.forEach { source ->
     val previous=all[source.sourceId]
     if(previous==null) {
      all[source.sourceId]=source
     } else {
      val incomingJson=LegadoBookSourceCodec.encode(listOf(source)).let { it.substring(1,it.length-1) }
      val incomingProjection=LegadoUpstreamBookSource.decode(incomingJson)
      val mergedJson=LegadoUpstreamModelJson.mergeUnknownFields(previous.rawJson,incomingJson,incomingProjection)
      all[source.sourceId]=LegadoBookSourceCodec.decode(mergedJson).single()
     }
    }
    val changed=incoming.map { it.sourceId }.distinct().map { all.getValue(it) }
    persist(changed)
    EngineResult.Success(incoming.size)
   } catch(e:Exception){ if(e is CancellationException) throw e; EngineResult.Failure(EngineErrorCode.INVALID_SOURCE,e.message ?: "Unable to import book sources",e) }
  }
 }
 suspend fun setEnabled(sourceId:String,enabled:Boolean):EngineResult<Unit> = withContext(Dispatchers.IO) {
   legadoRoomCatalogMutex.withLock {
    try {
     migrateLegacyOnce()
     db.withTransaction {
      val entity=db.bookSources().get(sourceId)
       ?: return@withTransaction EngineResult.Failure(EngineErrorCode.NOT_FOUND,"Book source '$sourceId' was not found")
      val row=db.bookSourceRaw().get(sourceId)
       ?: error("BookSource raw JSON extension is missing for $sourceId; refusing a lossy status update")
      checkedBookSourceEntity(entity,row.rawJson)
      val source=LegadoBookSourceCodec.decode(row.rawJson).single()
      persistInTransaction(listOf(LegadoBookSourceCodec.withEnabled(source,enabled)),replaceExisting=false)
      EngineResult.Success(Unit)
     }
    } catch(e:Exception){ if(e is CancellationException) throw e; EngineResult.Failure(EngineErrorCode.UNKNOWN,"Unable to update book source",e) }
   }
  }
 private suspend fun rawSearchBooksForSource(sourceId:String):List<LegadoSearchBookRawEntity> =
  db.searchBookRaw().all().filter { row ->
   val wire=try {
    JsonParser.parseString(row.rawJson).takeIf { it.isJsonObject }?.asJsonObject
   } catch (e:Exception) {
    null
   }
   check(wire != null && wire.has("origin") && wire.get("origin").isJsonPrimitive &&
       wire.get("origin").asJsonPrimitive.isString) {
    "SearchBook raw JSON ownership is unknown for ${row.bookUrl}; refusing source removal"
   }
   wire.get("origin").asString == sourceId
  }

 private suspend fun validateNoSearchBookChildrenForNewSources(sourceIds:Set<String>) {
  if(sourceIds.isEmpty()) return
  val typedChildren=db.searchBooks().all().filter { it.origin in sourceIds }
  val rawChildren=db.searchBookRaw().all().filter { row ->
   val wire=try {
    JsonParser.parseString(row.rawJson).takeIf { it.isJsonObject }?.asJsonObject
   } catch (e:Exception) {
    null
   }
   check(wire != null && wire.has("origin") && wire.get("origin").isJsonPrimitive &&
       wire.get("origin").asJsonPrimitive.isString) {
    "SearchBook raw JSON ownership is unknown for ${row.bookUrl}; refusing to attach a new BookSource"
   }
   wire.get("origin").asString in sourceIds
  }
  check(typedChildren.isEmpty() && rawChildren.isEmpty()) {
   val typedIds=typedChildren.map { it.bookUrl }
   val rawIds=rawChildren.map { it.bookUrl }
   "New BookSource parent would adopt orphan SearchBook rows; typed=[${typedIds.joinToString()}], raw=[${rawIds.joinToString()}]"
  }
 }

 private suspend fun validateSearchBookChildrenForSource(sourceId:String) {
  val typedRows=db.searchBooks().bySource(sourceId)
  val rawRows=rawSearchBooksForSource(sourceId)
  val typedById=typedRows.associateBy { it.bookUrl }
  val rawById=rawRows.associateBy { it.bookUrl }
  check(typedById.keys==rawById.keys) {
   val missing=typedById.keys-rawById.keys
   val orphaned=rawById.keys-typedById.keys
   "SearchBook children for source $sourceId differ; missing raw=[${missing.joinToString()}], orphan raw=[${orphaned.joinToString()}]; refusing source removal"
  }
  typedRows.forEach { row ->
   checkedSearchBookEntity(row,rawById.getValue(row.bookUrl).rawJson)
  }
 }
 suspend fun adjustSortNumber():EngineResult<Unit> = withContext(Dispatchers.IO) {
  legadoRoomCatalogMutex.withLock {
   try {
    migrateLegacyOnce()
    val sources=validatedRawSources().map { LegadoBookSourceCodec.decode(it.rawJson).single() }
    val orders=sources.map { it.customOrder }
    val needsRepair=orders.isNotEmpty() && (
     (orders.maxOrNull() ?: 0)>99999 ||
     (orders.minOrNull() ?: 0)<-99999 ||
     orders.distinct().size!=orders.size
    )
    if(needsRepair) {
     val normalized=sources.mapIndexed { index, source -> source.copy(customOrder=index) }
     persist(normalized,replaceExisting=false)
    }
    EngineResult.Success(Unit)
   } catch(e:Exception){ if(e is CancellationException) throw e; EngineResult.Failure(EngineErrorCode.UNKNOWN,"Unable to adjust book source order",e) }
  }
 }
 suspend fun remove(sourceId:String):EngineResult<Boolean> = withContext(Dispatchers.IO) {
  legadoRoomCatalogMutex.withLock {
   try {
    migrateLegacyOnce()
    EngineResult.Success(db.withTransaction {
     val entity=db.bookSources().get(sourceId)
     val raw=db.bookSourceRaw().get(sourceId)
     if (entity == null) {
      check(raw == null) {
       "BookSource $sourceId has a raw extension without a parent; refusing to treat removal as a no-op"
      }
      val orphanTypedChildren=db.searchBooks().bySource(sourceId)
      val orphanRawChildren=rawSearchBooksForSource(sourceId)
      check(orphanTypedChildren.isEmpty() && orphanRawChildren.isEmpty()) {
       "BookSource $sourceId has SearchBook children without a parent; refusing to treat removal as a no-op"
      }
      return@withTransaction false
     }
     val checkedRaw=raw
      ?: error("BookSource raw JSON extension is missing for $sourceId; refusing destructive removal")
     checkedBookSourceEntity(entity,checkedRaw.rawJson)
     validateSearchBookChildrenForSource(sourceId)
     db.bookSources().delete(sourceId)>0
    })
   } catch(e:Exception){ if(e is CancellationException) throw e; EngineResult.Failure(EngineErrorCode.UNKNOWN,"Unable to remove book source",e) }
  }
 }
 suspend fun removeAll(sourceIds:Collection<String>):EngineResult<Int> = withContext(Dispatchers.IO) {
  legadoRoomCatalogMutex.withLock {
   try {
    migrateLegacyOnce()
    val uniqueIds=sourceIds.filter { it.isNotBlank() }.distinct()
    if(uniqueIds.isEmpty()) {
     EngineResult.Success(0)
    } else {
     val removedCount=db.withTransaction {
      // Validate every parent, raw extension and SearchBook child before the
      // first FK cascade. A later invalid source must not leave an earlier
      // source deleted from a multi-select operation.
      val validated=uniqueIds.map { sourceId ->
       val entity=db.bookSources().get(sourceId)
       val raw=db.bookSourceRaw().get(sourceId)
       if(entity==null) {
        check(raw==null) {
         "BookSource $sourceId has a raw extension without a parent; refusing to treat removal as a no-op"
        }
        val orphanTypedChildren=db.searchBooks().bySource(sourceId)
        val orphanRawChildren=rawSearchBooksForSource(sourceId)
        check(orphanTypedChildren.isEmpty() && orphanRawChildren.isEmpty()) {
         "BookSource $sourceId has SearchBook children without a parent; refusing to treat removal as a no-op"
        }
        sourceId to false
       } else {
        val checkedRaw=raw
         ?: error("BookSource raw JSON extension is missing for $sourceId; refusing destructive removal")
        checkedBookSourceEntity(entity,checkedRaw.rawJson)
        validateSearchBookChildrenForSource(sourceId)
        sourceId to true
       }
      }
      var removedCount=0
      for((sourceId,exists) in validated) {
       if(exists && db.bookSources().delete(sourceId)>0) {
        removedCount++
       }
      }
      removedCount
     }
     EngineResult.Success(removedCount)
    }
   } catch(e:Exception){ if(e is CancellationException) throw e; EngineResult.Failure(EngineErrorCode.UNKNOWN,"Unable to remove book sources",e) }
  }
 }
 suspend fun exportJson():EngineResult<String> = withContext(Dispatchers.IO) {
  legadoRoomCatalogMutex.withLock {
   try { migrateLegacyOnce(); EngineResult.Success(LegadoBookSourceCodec.encode(validatedRawSources().map { LegadoBookSourceCodec.decode(it.rawJson).single() })) }
   catch(e:Exception){ if(e is CancellationException) throw e; EngineResult.Failure(EngineErrorCode.UNKNOWN,"Unable to export book sources",e) }
  }
 }
 private suspend fun validatedRawSources():List<LegadoBookSourceRawEntity> = db.withTransaction {
   val typedRows=db.bookSources().all()
   val typedIds=typedRows.map { it.bookSourceUrl }.toSet()
   val rawRows=db.bookSourceRaw().all()
   val rawIds=rawRows.map { it.sourceId }.toSet()
   check(typedIds == rawIds) {
    val missing=typedIds - rawIds
    val orphaned=rawIds - typedIds
    "BookSource typed/raw identity sets differ; missing raw=[${missing.joinToString()}], orphan raw=[${orphaned.joinToString()}]"
   }
   val rawById=rawRows.associateBy { it.sourceId }
   typedRows.map { entity ->
    val raw=rawById.getValue(entity.bookSourceUrl)
    checkedBookSourceEntity(entity,raw.rawJson)
    raw
   }
  }
 private suspend fun persist(items:List<LegadoBookSource>,replaceExisting:Boolean=true) {
   db.withTransaction { persistInTransaction(items,replaceExisting) }
  }
 private suspend fun validateSearchBookSnapshotsBeforeSourceCascade(sourceIds:Set<String>) {
  sourceIds.forEach { sourceId -> validateSearchBookChildrenForSource(sourceId) }
 }
 private suspend fun persistInTransaction(items:List<LegadoBookSource>,replaceExisting:Boolean) {
    val pairs=items.map { source ->
     val incomingJson=LegadoBookSourceCodec.encode(listOf(source)).let { it.substring(1,it.length-1) }
     val incomingProjection=LegadoUpstreamBookSource.decode(incomingJson)
     val existingEntity=db.bookSources().get(source.sourceId)
     val existingRawRow=db.bookSourceRaw().get(source.sourceId)
     check((existingEntity == null) == (existingRawRow == null)) {
      "BookSource typed/raw identity differs for ${source.sourceId}; refusing to resurrect or overwrite an orphan snapshot"
     }
     val previousRaw = if (existingEntity == null) {
      existingRawRow?.rawJson?.let { checkedBookSourceRaw(source.sourceId, it) }.orEmpty()
     } else {
      checkedBookSourceEntity(existingEntity, existingRawRow!!.rawJson).rawJson
     }
     val mergedJson=LegadoUpstreamModelJson.mergeUnknownFields(previousRaw,incomingJson,incomingProjection)
     val mergedSource=LegadoBookSourceCodec.decode(mergedJson).single()
     val json=LegadoBookSourceCodec.encode(listOf(mergedSource)).let { it.substring(1,it.length-1) }
     LegadoRoomEntityMapper.bookSource(LegadoUpstreamBookSource.decode(json)) to
      LegadoBookSourceRawEntity(source.sourceId,json)
    }
    val newSourceIds=pairs.mapNotNull { (entity,_) ->
     entity.bookSourceUrl.takeIf { db.bookSources().get(it)==null }
    }.toSet()
    // Validate the entire insertion batch in one scan. Otherwise a large
    // source import would rescan every SearchBook raw row once per new source.
    validateNoSearchBookChildrenForNewSources(newSourceIds)
    if(replaceExisting) {
     val replacedSourceIds=pairs.mapNotNull { (entity,_) ->
      entity.bookSourceUrl.takeIf { db.bookSources().get(it)!=null }
     }.toSet()
     // Validate only sources whose parent rows will be REPLACEd. Unrelated
     // sources' orphan snapshots must not block this batch.
     validateSearchBookSnapshotsBeforeSourceCascade(replacedSourceIds)
    }
    pairs.forEach { (entity,raw) ->
     val existing=db.bookSources().get(entity.bookSourceUrl)
     if(!replaceExisting && existing!=null) db.bookSources().update(entity)
     else db.bookSources().insertAll(listOf(entity))
     db.bookSourceRaw().insertAll(listOf(raw))
    }
  }
 private suspend fun migrateLegacyOnce() {
  val id="legacy-book-source-catalog-v1"
  if(db.migrationMarkers().get(id)!=null)return
  val legacyBackupFile=File(legacy.baseFile.path+".bak")
  // AtomicFile may leave only the backup after an interrupted write. openRead()
  // restores that last committed generation before exposing its contents.
  val hasLegacyGeneration=legacy.baseFile.exists() || legacyBackupFile.exists()
  val bytes=if(hasLegacyGeneration) legacy.openRead().use { input ->
   val out=ByteArrayOutputStream();val buf=ByteArray(8192)
   while(true){val n=input.read(buf);if(n<0)break;require(out.size()+n<=LegadoBookSourceCodec.MAX_IMPORT_BYTES){"Legacy catalog exceeds 5 MiB"};out.write(buf,0,n)}
   out.toByteArray()
  } else ByteArray(0)
  val digest=MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){"%02x".format(it)}
  val sources=if(bytes.isEmpty()) emptyList() else LegadoBookSourceCodec.decode(LegadoBookSourceCodec.decodeUtf8ToString(bytes))
  val lastWriteWins=LinkedHashMap<String,LegadoBookSource>()
  sources.forEach { source ->
   val previous=lastWriteWins[source.sourceId]
   if(previous==null) {
    lastWriteWins[source.sourceId]=source
   } else {
    // Keep the pinned importer semantics for known fields (last snapshot wins),
    // while carrying unknown fields forward across duplicate legacy entries.
    val incomingJson=LegadoBookSourceCodec.encode(listOf(source)).let { it.substring(1,it.length-1) }
    val incomingProjection=LegadoUpstreamBookSource.decode(incomingJson)
    val mergedJson=LegadoUpstreamModelJson.mergeUnknownFields(previous.rawJson,incomingJson,incomingProjection)
    lastWriteWins[source.sourceId]=LegadoBookSourceCodec.decode(mergedJson).single()
   }
  }
  val importedCount=lastWriteWins.size
  // Preserve only a fully decoded/validated generation. A malformed first
  // attempt must not occupy the one-time pre-Room backup slot and prevent a
  // later corrected source file from being backed up.
  if(bytes.isNotEmpty()&&!backup.baseFile.exists()){
   val out=backup.startWrite();try{out.write(bytes);out.flush();backup.finishWrite(out)}catch(e:Exception){backup.failWrite(out);throw e}
  }
  db.withTransaction {
   if(db.migrationMarkers().get(id)==null){
    // Use UPDATE for an already-present source. REPLACE would delete its
    // SearchBook children through the origin FK cascade during recovery from
    // a marker-missing/partially populated database.
    persistInTransaction(lastWriteWins.values.toList(),replaceExisting=false)
    // Commit the marker only after reading back and validating every migrated
    // typed/raw pair inside this same transaction.
    lastWriteWins.keys.forEach { sourceId ->
     val entity=db.bookSources().get(sourceId)
      ?: error("Migrated BookSource typed row is missing for $sourceId")
     val raw=db.bookSourceRaw().get(sourceId)?.rawJson
      ?: error("Migrated BookSource raw extension is missing for $sourceId")
     checkedBookSourceEntity(entity,raw)
    }
    db.migrationMarkers().insert(LegadoMigrationMarkerEntity(id,digest,importedCount,System.currentTimeMillis()))
   }
  }
 }
}
