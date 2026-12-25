package app.freespace.data

import android.content.Context
import app.freespace.engine.AppAbi
import app.freespace.engine.CloneApp
import app.freespace.engine.GoogleMode
import app.freespace.engine.MicroGConfig
import app.freespace.engine.Space
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Penyimpanan space dan konfigurasi microG per space. */
class SpaceRepository(context: Context) {

    private val prefs = context.getSharedPreferences("freespace_spaces", Context.MODE_PRIVATE)

    fun load(): List<Space> {
        val raw = prefs.getString(KEY_SPACES, null)
        if (raw.isNullOrBlank()) {
            val initial = listOf(Space(id = UUID.randomUUID().toString(), name = "Space 1"))
            save(initial)
            return initial
        }
        return try {
            val array = JSONArray(raw)
            List(array.length()) { index -> spaceFromJson(array.getJSONObject(index)) }
        } catch (_: Exception) {
            listOf(Space(id = UUID.randomUUID().toString(), name = "Space 1"))
        }
    }

    fun save(spaces: List<Space>) {
        val array = JSONArray()
        spaces.forEach { array.put(spaceToJson(it)) }
        prefs.edit().putString(KEY_SPACES, array.toString()).apply()
    }

    private fun spaceToJson(space: Space): JSONObject = JSONObject().apply {
        put("id", space.id)
        put("name", space.name)
        put("userId", space.userId)
        put("googleMode", space.googleMode.name)
        put(
            "microG",
            JSONObject().apply {
                put("accountEnabled", space.microG.accountEnabled)
                put("pushNotifications", space.microG.pushNotifications)
                put("location", space.microG.location)
                put("deviceRegistration", space.microG.deviceRegistration)
            }
        )
        put(
            "clones",
            JSONArray().apply {
                space.clones.forEach { clone ->
                    put(
                        JSONObject().apply {
                            put("packageName", clone.packageName)
                            put("label", clone.label)
                            put("abi", clone.abi.name)
                        }
                    )
                }
            }
        )
    }

    private fun spaceFromJson(json: JSONObject): Space {
        val microGJson = json.optJSONObject("microG") ?: JSONObject()
        val clonesJson = json.optJSONArray("clones") ?: JSONArray()
        return Space(
            id = json.optString("id", UUID.randomUUID().toString()),
            name = json.optString("name", "Space"),
            userId = json.optInt("userId", 0),
            googleMode = runCatching {
                GoogleMode.valueOf(json.optString("googleMode"))
            }.getOrDefault(GoogleMode.MICROG),
            microG = MicroGConfig(
                accountEnabled = microGJson.optBoolean("accountEnabled", true),
                pushNotifications = microGJson.optBoolean("pushNotifications", true),
                location = microGJson.optBoolean("location", true),
                deviceRegistration = microGJson.optBoolean("deviceRegistration", true)
            ),
            clones = List(clonesJson.length()) { index ->
                val clone = clonesJson.getJSONObject(index)
                CloneApp(
                    packageName = clone.optString("packageName"),
                    label = clone.optString("label"),
                    abi = runCatching {
                        AppAbi.valueOf(clone.optString("abi"))
                    }.getOrDefault(AppAbi.UNKNOWN)
                )
            }
        )
    }

    private companion object {
        const val KEY_SPACES = "spaces_json"
    }
}
