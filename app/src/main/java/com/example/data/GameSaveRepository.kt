package com.example.data

import android.content.Context
import com.example.engine.MagicElement
import com.example.engine.PixelViewportConfig
import com.example.engine.QuestStatus
import com.example.engine.SkillNodeId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class GameSaveRepository(
    private val saveFile: File
) {
    constructor(context: Context) : this(
        File(File(context.filesDir, "saves"), "eldoria_slot_1.json")
    )

    suspend fun saveSnapshot(snapshot: SaveGameSnapshot): Result<SaveGameSnapshot> =
        withContext(Dispatchers.IO) {
            runCatching {
                val parent = saveFile.parentFile
                if (parent != null && !parent.exists()) {
                    parent.mkdirs()
                }
                val json = serializeSnapshot(snapshot)
                val tmpFile = File(saveFile.parentFile, "${saveFile.name}.tmp")
                tmpFile.writeText(json, Charsets.UTF_8)
                if (saveFile.exists()) {
                    saveFile.delete()
                }
                if (!tmpFile.renameTo(saveFile)) {
                    saveFile.writeText(json, Charsets.UTF_8)
                    tmpFile.delete()
                }
                snapshot
            }
        }

    suspend fun loadSnapshot(): SaveGameSnapshot? = withContext(Dispatchers.IO) {
        if (!saveFile.exists()) return@withContext null
        runCatching {
            val raw = saveFile.readText(Charsets.UTF_8)
            parseSnapshot(raw)
        }.getOrNull()
    }

    suspend fun deleteSave() = withContext(Dispatchers.IO) {
        if (saveFile.exists()) {
            saveFile.delete()
        }
    }

    fun hasSaveFile(): Boolean = saveFile.exists() && saveFile.length() > 0L

    companion object {
        fun serializeSnapshot(snapshot: SaveGameSnapshot): String {
            val sb = StringBuilder(1024)
            sb.append("{\n")
            sb.append("  \"saveVersion\": ").append(snapshot.saveVersion).append(",\n")
            sb.append("  \"savedAtEpochMs\": ").append(snapshot.savedAtEpochMs).append(",\n")
            sb.append("  \"regionId\": ").append(jsonQuote(snapshot.regionId)).append(",\n")
            sb.append("  \"regionName\": ").append(jsonQuote(snapshot.regionName)).append(",\n")
            sb.append("  \"checkpointId\": ").append(jsonQuote(snapshot.checkpointId)).append(",\n")
            sb.append("  \"checkpointName\": ").append(jsonQuote(snapshot.checkpointName)).append(",\n")
            sb.append("  \"discoveredObelisks\": ").append(jsonStringArray(snapshot.discoveredObelisks)).append(",\n")
            sb.append("  \"playtimeSeconds\": ").append(snapshot.playtimeSeconds).append(",\n")

            sb.append("  \"kael\": {\n")
            sb.append("    \"x\": ").append(snapshot.kaelX).append(",\n")
            sb.append("    \"y\": ").append(snapshot.kaelY).append(",\n")
            sb.append("    \"facing\": ").append(snapshot.kaelFacing).append(",\n")
            sb.append("    \"hp\": ").append(snapshot.hp).append(",\n")
            sb.append("    \"maxHp\": ").append(snapshot.maxHp).append(",\n")
            sb.append("    \"stamina\": ").append(snapshot.stamina).append(",\n")
            sb.append("    \"maxStamina\": ").append(snapshot.maxStamina).append(",\n")
            sb.append("    \"mana\": ").append(snapshot.mana).append(",\n")
            sb.append("    \"maxMana\": ").append(snapshot.maxMana).append(",\n")
            sb.append("    \"specialEnergy\": ").append(snapshot.specialEnergy).append(",\n")
            sb.append("    \"playerLevel\": ").append(snapshot.playerLevel).append(",\n")
            sb.append("    \"xpTotal\": ").append(snapshot.xpTotal).append(",\n")
            sb.append("    \"gold\": ").append(snapshot.gold).append("\n")
            sb.append("  },\n")

            sb.append("  \"equippedWeaponId\": ").append(jsonQuote(snapshot.equippedWeaponId)).append(",\n")
            sb.append("  \"equippedShieldId\": ").append(jsonQuote(snapshot.equippedShieldId)).append(",\n")

            sb.append("  \"inventory\": [")
            if (snapshot.inventory.isNotEmpty()) {
                sb.append("\n")
                snapshot.inventory.forEachIndexed { idx, item ->
                    sb.append("    {\"itemId\": ").append(jsonQuote(item.itemId))
                        .append(", \"quantity\": ").append(item.quantity).append("}")
                    if (idx < snapshot.inventory.lastIndex) sb.append(",")
                    sb.append("\n")
                }
                sb.append("  ")
            }
            sb.append("],\n")

            sb.append("  \"openedChests\": ").append(jsonStringArray(snapshot.openedChests)).append(",\n")
            sb.append("  \"brokenWalls\": ").append(jsonStringArray(snapshot.brokenWalls)).append(",\n")
            sb.append("  \"defeatedUniqueIds\": ").append(jsonStringArray(snapshot.defeatedUniqueIds)).append(",\n")

            sb.append("  \"quests\": {\n")
            sb.append("    \"mainQuestStatus\": ").append(jsonQuote(snapshot.mainQuestStatus.name)).append(",\n")
            sb.append("    \"wardenDefeated\": ").append(snapshot.wardenDefeated).append(",\n")
            sb.append("    \"shrineChestOpened\": ").append(snapshot.shrineChestOpened).append(",\n")
            sb.append("    \"bossDefeated\": ").append(snapshot.bossDefeated).append("\n")
            sb.append("  },\n")

            sb.append("  \"progression\": {\n")
            sb.append("    \"skillPoints\": ").append(snapshot.skillPoints).append(",\n")
            sb.append("    \"unlockedSkills\": ").append(jsonStringArray(snapshot.unlockedSkills.map { it.name }.toSet())).append(",\n")
            sb.append("    \"unlockedElements\": ").append(jsonStringArray(snapshot.unlockedElements.map { it.name }.toSet())).append(",\n")
            sb.append("    \"equippedElement\": ").append(jsonQuote(snapshot.equippedElement.name)).append(",\n")
            sb.append("    \"weaponUpgrades\": ").append(jsonIntMap(snapshot.weaponUpgrades)).append(",\n")
            sb.append("    \"shieldUpgrades\": ").append(jsonIntMap(snapshot.shieldUpgrades)).append("\n")
            sb.append("  }\n")
            sb.append("}\n")
            return sb.toString()
        }

        @Suppress("UNCHECKED_CAST")
        fun parseSnapshot(rawJson: String): SaveGameSnapshot {
            val root = SimpleJsonParser(rawJson).parseValue() as? Map<String, Any?> ?: emptyMap()
            val kaelObj = root["kael"] as? Map<String, Any?> ?: emptyMap()
            val questObj = root["quests"] as? Map<String, Any?> ?: emptyMap()
            val progObj = root["progression"] as? Map<String, Any?> ?: emptyMap()

            val invRaw = root["inventory"] as? List<Any?> ?: emptyList()
            val invList = invRaw.mapNotNull { entry ->
                val map = entry as? Map<String, Any?> ?: return@mapNotNull null
                val id = map["itemId"] as? String ?: ""
                val qty = (map["quantity"] as? Number)?.toInt() ?: 0
                if (id.isNotBlank() && qty > 0) SavedInventoryItem(id, qty) else null
            }

            fun readSetFrom(obj: Map<String, Any?>, key: String): Set<String> {
                val arr = obj[key] as? List<Any?> ?: return emptySet()
                return arr.mapNotNull { (it as? String)?.takeIf { s -> s.isNotBlank() } }.toSet()
            }

            fun readIntMapFrom(obj: Map<String, Any?>, key: String): Map<String, Int> {
                val map = obj[key] as? Map<String, Any?> ?: return emptyMap()
                val result = LinkedHashMap<String, Int>()
                map.forEach { (k, v) ->
                    val intVal = (v as? Number)?.toInt()
                    if (intVal != null && intVal > 0) result[k] = intVal
                }
                return result
            }

            val questStatusName = questObj["mainQuestStatus"] as? String ?: QuestStatus.NOT_STARTED.name
            val questStatus = runCatching { QuestStatus.valueOf(questStatusName) }
                .getOrDefault(QuestStatus.NOT_STARTED)

            val parsedSkills = readSetFrom(progObj, "unlockedSkills").mapNotNull { name ->
                runCatching { SkillNodeId.valueOf(name) }.getOrNull()
            }.toSet()

            val parsedElements = readSetFrom(progObj, "unlockedElements").mapNotNull { name ->
                runCatching { MagicElement.valueOf(name) }.getOrNull()
            }.toSet().ifEmpty { MagicElement.initialUnlocked() }

            val equippedElementName = progObj["equippedElement"] as? String ?: MagicElement.FOREST.name
            val parsedEquippedElement = runCatching { MagicElement.valueOf(equippedElementName) }
                .getOrDefault(MagicElement.FOREST)

            return SaveGameSnapshot(
                saveVersion = (root["saveVersion"] as? Number)?.toInt() ?: 2,
                savedAtEpochMs = (root["savedAtEpochMs"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                regionId = root["regionId"] as? String ?: "eldoria_forest",
                regionName = root["regionName"] as? String ?: "Bosque de Eldoria",
                checkpointId = root["checkpointId"] as? String ?: "cp_awakening",
                checkpointName = root["checkpointName"] as? String ?: "Claro del Despertar",
                discoveredObelisks = readSetFrom(root, "discoveredObelisks").ifEmpty { setOf("cp_awakening") },
                playtimeSeconds = (root["playtimeSeconds"] as? Number)?.toLong() ?: 0L,
                kaelX = (kaelObj["x"] as? Number)?.toFloat() ?: 160f,
                kaelY = (kaelObj["y"] as? Number)?.toFloat() ?: PixelViewportConfig.GROUND_Y,
                kaelFacing = (kaelObj["facing"] as? Number)?.toInt() ?: 1,
                hp = (kaelObj["hp"] as? Number)?.toFloat() ?: 100f,
                maxHp = (kaelObj["maxHp"] as? Number)?.toFloat() ?: 100f,
                stamina = (kaelObj["stamina"] as? Number)?.toFloat() ?: 100f,
                maxStamina = (kaelObj["maxStamina"] as? Number)?.toFloat() ?: 100f,
                mana = (kaelObj["mana"] as? Number)?.toFloat() ?: 60f,
                maxMana = (kaelObj["maxMana"] as? Number)?.toFloat() ?: 60f,
                specialEnergy = (kaelObj["specialEnergy"] as? Number)?.toFloat() ?: 0f,
                playerLevel = (kaelObj["playerLevel"] as? Number)?.toInt() ?: 1,
                xpTotal = (kaelObj["xpTotal"] as? Number)?.toInt() ?: 0,
                gold = (kaelObj["gold"] as? Number)?.toInt() ?: 15,
                skillPoints = (progObj["skillPoints"] as? Number)?.toInt() ?: 1,
                unlockedSkills = parsedSkills,
                unlockedElements = parsedElements,
                equippedElement = parsedEquippedElement,
                weaponUpgrades = readIntMapFrom(progObj, "weaponUpgrades"),
                shieldUpgrades = readIntMapFrom(progObj, "shieldUpgrades"),
                equippedWeaponId = root["equippedWeaponId"] as? String ?: "wpn_iron_sword",
                equippedShieldId = root["equippedShieldId"] as? String ?: "shd_dawn_shield",
                inventory = invList,
                openedChests = readSetFrom(root, "openedChests"),
                brokenWalls = readSetFrom(root, "brokenWalls"),
                defeatedUniqueIds = readSetFrom(root, "defeatedUniqueIds"),
                mainQuestStatus = questStatus,
                wardenDefeated = questObj["wardenDefeated"] as? Boolean ?: false,
                shrineChestOpened = questObj["shrineChestOpened"] as? Boolean ?: false,
                bossDefeated = questObj["bossDefeated"] as? Boolean ?: false
            )
        }

        private fun jsonQuote(value: String): String {
            val sb = StringBuilder(value.length + 2)
            sb.append('"')
            for (ch in value) {
                when (ch) {
                    '"' -> sb.append("\\\"")
                    '\\' -> sb.append("\\\\")
                    '\n' -> sb.append("\\n")
                    '\r' -> sb.append("\\r")
                    '\t' -> sb.append("\\t")
                    else -> sb.append(ch)
                }
            }
            sb.append('"')
            return sb.toString()
        }

        private fun jsonStringArray(items: Set<String>): String {
            return items.joinToString(prefix = "[", postfix = "]", separator = ", ") { jsonQuote(it) }
        }

        private fun jsonIntMap(map: Map<String, Int>): String {
            return map.entries.joinToString(prefix = "{", postfix = "}", separator = ", ") { (k, v) ->
                "${jsonQuote(k)}: $v"
            }
        }
    }
}

private class SimpleJsonParser(private val src: String) {
    private var idx = 0

    fun parseValue(): Any? {
        skipWs()
        if (idx >= src.length) return null
        return when (val c = src[idx]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't', 'f' -> parseBoolean()
            'n' -> parseNull()
            else -> if (c == '-' || c.isDigit()) parseNumber() else throw IllegalArgumentException("Unexpected '$c'")
        }
    }

    private fun parseObject(): Map<String, Any?> {
        idx++ // '{'
        val map = LinkedHashMap<String, Any?>()
        skipWs()
        if (peek() == '}') { idx++; return map }
        while (idx < src.length) {
            skipWs()
            val key = parseString()
            skipWs()
            if (peek() == ':') idx++
            val valObj = parseValue()
            map[key] = valObj
            skipWs()
            when (peek()) {
                ',' -> idx++
                '}' -> { idx++; return map }
                else -> return map
            }
        }
        return map
    }

    private fun parseArray(): List<Any?> {
        idx++ // '['
        val list = ArrayList<Any?>()
        skipWs()
        if (peek() == ']') { idx++; return list }
        while (idx < src.length) {
            list.add(parseValue())
            skipWs()
            when (peek()) {
                ',' -> idx++
                ']' -> { idx++; return list }
                else -> return list
            }
        }
        return list
    }

    private fun parseString(): String {
        idx++ // '"'
        val sb = StringBuilder()
        while (idx < src.length) {
            val c = src[idx++]
            if (c == '"') return sb.toString()
            if (c == '\\' && idx < src.length) {
                when (val esc = src[idx++]) {
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    '/' -> sb.append('/')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    else -> sb.append(esc)
                }
            } else {
                sb.append(c)
            }
        }
        return sb.toString()
    }

    private fun parseBoolean(): Boolean {
        return if (src.startsWith("true", idx)) {
            idx += 4; true
        } else {
            idx += 5; false
        }
    }

    private fun parseNull(): Any? {
        idx += 4
        return null
    }

    private fun parseNumber(): Number {
        val start = idx
        while (idx < src.length && (src[idx].isDigit() || src[idx] in listOf('-', '+', '.', 'e', 'E'))) {
            idx++
        }
        val token = src.substring(start, idx)
        return if (token.contains('.') || token.contains('e', ignoreCase = true)) {
            token.toDouble()
        } else {
            token.toLong()
        }
    }

    private fun skipWs() {
        while (idx < src.length && src[idx].isWhitespace()) idx++
    }

    private fun peek(): Char = if (idx < src.length) src[idx] else '\u0000'
}
