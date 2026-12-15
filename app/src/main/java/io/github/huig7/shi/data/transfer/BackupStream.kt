package io.github.huig7.shi.data.transfer

import android.util.JsonReader
import android.util.JsonToken
import io.github.huig7.shi.data.repository.validateSnapshot
import io.github.huig7.shi.domain.model.*
import java.io.Reader
import java.io.Writer
import org.json.JSONArray
import org.json.JSONObject

/** 只为当前项构造 JSON 对象，避免同时保留原文、完整 JSON 树和业务快照。 */
internal object BackupStream {
    suspend fun write(out: Writer, metadata: LedgerSnapshot, digest: java.security.MessageDigest? = null,
        batch: suspend (Long) -> List<Pair<Long, ExportedEvent>>) {
        val header = JSONObject(TransferJson.encode(metadata))
        header.remove("events")
        out.write(header.toString().dropLast(1))
        // 各份备份的导出时间不同，内容指纹只比较用户数据和格式版本。
        if (digest != null) {
            header.remove("exportedAt")
            digest.update(header.toString().toByteArray())
        }
        out.write(""","events":[""")
        var cursor = 0L
        while (true) {
            val page = batch(cursor)
            if (page.isEmpty()) break
            for ((id, event) in page) {
                if (cursor != 0L) out.write(",")
                val json = TransferJson.eventJson(event).toString()
                digest?.update(json.toByteArray())
                out.write(json)
                cursor = id
            }
        }
        out.write("]}")
        out.flush()
    }

    fun read(reader: Reader): LedgerSnapshot = JsonReader(reader).use { input ->
        val categories = mutableListOf<ExportedCategory>()
        val events = mutableListOf<ExportedEvent>()
        val plans = mutableListOf<ExportedCategoryPlan>()
        val guesses = mutableListOf<io.github.huig7.shi.domain.model.TimeGuess>()
        val wishes = mutableListOf<io.github.huig7.shi.domain.model.YearWish>()
        val fields = hashSetOf<String>()
        var exported = 0L
        input.beginObject()
        with(TransferJson) {
            while (input.hasNext()) {
                val name = input.nextName()
                require(fields.add(name)) { "备份包含重复字段" }
                when (name) {
                    "schema" -> require(input.nextInt() in 1..SCHEMA_VERSION) { "不支持此备份版本" }
                    "exportedAt" -> exported = input.nextLong()
                    "categories" -> input.items { categories += it.toCategory() }
                    "events" -> input.items { events += it.toEvent() }
                    "guesses" -> input.items { guesses += it.toGuess() }
                    "wishes" -> input.items { wishes += it.toWish() }
                    "plans" -> input.items { plans += it.toPlan() }
                    else -> input.skipValue()
                }
            }
        }
        input.endObject()
        require(input.peek() == JsonToken.END_DOCUMENT && fields.containsAll(listOf("schema", "categories", "events"))) {
            "备份不完整"
        }
        LedgerSnapshot(exported, categories, events, plans, guesses, wishes).also(::validateSnapshot)
    }

    private fun JsonReader.items(block: (JSONObject) -> Unit) {
        beginArray()
        while (hasNext()) block(item())
        endArray()
    }

    private fun JsonReader.item(nested: Boolean = false): JSONObject {
        val result = JSONObject()
        beginObject()
        while (hasNext()) {
            val name = nextName()
            when (peek()) {
                JsonToken.STRING -> result.put(name, nextString())
                JsonToken.NUMBER -> result.put(name, nextLong())
                JsonToken.BOOLEAN -> result.put(name, nextBoolean())
                JsonToken.NULL -> nextNull()
                JsonToken.BEGIN_ARRAY -> if (!nested && name == "fixedTimes") {
                    val times = JSONArray()
                    beginArray()
                    while (hasNext()) times.put(item(true))
                    endArray()
                    result.put(name, times)
                } else skipValue()
                else -> skipValue()
            }
        }
        endObject()
        return result
    }
}
