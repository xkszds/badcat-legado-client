package app.badcat.client.storage

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.badcat.engine.*
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoCoreRoomSchemaAcceptanceTest {
    private fun roomSchemaDatabase(): com.google.gson.JsonObject =
        JsonParser.parseString(
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
                .context.assets.open("room-schema.json").bufferedReader().use { it.readText() },
        ).asJsonObject.getAsJsonObject("database")

    private fun roomSchemaEntity(tableName: String): com.google.gson.JsonObject =
        roomSchemaDatabase().getAsJsonArray("entities")
            .firstOrNull { it.asJsonObject.get("tableName").asString == tableName }
            ?.asJsonObject
            ?: error("Room schema does not contain table '$tableName'")

    private fun assertRoomEntityMetadata(contract: LegadoRoomEntityContract) {
        val entity = roomSchemaEntity(contract.tableName)
        val fields = entity.getAsJsonArray("fields")
        val actualColumnShapes = fields.associate { element ->
            val field = element.asJsonObject
            field.get("columnName").asString to (
                field.get("affinity").asString to
                    !(field.get("notNull")?.asBoolean ?: false)
                )
        }
        val expectedColumnShapes = contract.columns.associate {
            it.name to (it.affinity to it.nullable)
        }
        assertEquals(expectedColumnShapes, actualColumnShapes)
        assertEquals(
            contract.primaryKey,
            entity.getAsJsonObject("primaryKey").getAsJsonArray("columnNames").map { it.asString },
        )
        val actualIndices = entity.getAsJsonArray("indices")?.map { element ->
            val index = element.asJsonObject
            LegadoRoomIndexContract(
                index.getAsJsonArray("columnNames").map { it.asString },
                index.get("unique").asBoolean,
            )
        } ?: emptyList()
        assertEquals(contract.indices, actualIndices)
        val actualForeignKeys = entity.getAsJsonArray("foreignKeys")?.map { element ->
            val key = element.asJsonObject
            LegadoRoomForeignKeyContract(
                parentTable = key.get("table").asString,
                parentColumns = key.getAsJsonArray("referencedColumns").map { it.asString },
                childColumns = key.getAsJsonArray("columns").map { it.asString },
                onDelete = key.get("onDelete").asString,
            )
        } ?: emptyList()
        assertEquals(contract.foreignKeys, actualForeignKeys)
        val actualDefaults = fields.mapNotNull { element ->
            val field = element.asJsonObject
            if (!field.has("defaultValue")) null
            else field.get("columnName").asString to field.get("defaultValue").asString
        }.toMap()
        assertEquals(contract.columnDefaults, actualDefaults)
    }

    private fun assertRawExtensionForeignKey(
        rawTableName: String,
        parentTableName: String,
        childColumns: List<String>,
        parentColumns: List<String>,
    ) {
        val entity = roomSchemaEntity(rawTableName)
        val foreignKeys = entity.getAsJsonArray("foreignKeys")
        assertEquals(1, foreignKeys.size())
        val foreignKey = foreignKeys.single().asJsonObject
        assertEquals(parentTableName, foreignKey.get("table").asString)
        assertEquals(parentColumns, foreignKey.getAsJsonArray("referencedColumns").map { it.asString })
        assertEquals(childColumns, foreignKey.getAsJsonArray("columns").map { it.asString })
        assertEquals("CASCADE", foreignKey.get("onDelete").asString)
    }

    @Test
    fun roomKspSchemaMatchesPinnedKeysIndexesForeignKeysAndSqlDefaults() {
        assertRoomEntityMetadata(LegadoPinnedRoomSchema.bookSource)
        assertRoomEntityMetadata(LegadoPinnedRoomSchema.book)
        assertRoomEntityMetadata(LegadoPinnedRoomSchema.bookChapter)
        assertRoomEntityMetadata(LegadoPinnedRoomSchema.searchBook)
    }

    @Test
    fun roomDatabaseRegistersPinnedCoreAndRawExtensionTables() {
        val database = roomSchemaDatabase()
        assertEquals(11, database.get("version").asInt)
        assertEquals(
            setOf(
                "book_sources",
                "books",
                "chapters",
                "searchBooks",
                "legado_book_source_raw",
                "legado_book_raw",
                "legado_chapter_raw",
                "legado_search_book_raw",
                "legado_migration_markers",
            ),
            database.getAsJsonArray("entities").map {
                it.asJsonObject.get("tableName").asString
            }.toSet(),
        )
    }

    @Test
    fun rawJsonExtensionTablesCascadeWithTheirExactParentIdentities() {
        assertRawExtensionForeignKey(
            "legado_book_source_raw",
            "book_sources",
            listOf("sourceId"),
            listOf("bookSourceUrl"),
        )
        assertRawExtensionForeignKey(
            "legado_book_raw",
            "books",
            listOf("bookUrl"),
            listOf("bookUrl"),
        )
        assertRawExtensionForeignKey(
            "legado_chapter_raw",
            "chapters",
            listOf("url", "bookUrl"),
            listOf("url", "bookUrl"),
        )
        assertRawExtensionForeignKey(
            "legado_search_book_raw",
            "searchBooks",
            listOf("bookUrl"),
            listOf("bookUrl"),
        )
    }
}
