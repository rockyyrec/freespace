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

/**
 * Penyimpanan satu-satunya space freespace.
 *
 * Data lama yang memiliki banyak space otomatis digabung menjadi satu
 * space: clone dari semua space lama dipertahankan beserta user virtual
 * asalnya, sehingga data clone tidak hilang.
 */
class SpaceRepository(context: Context) {

    private val prefs = context.getSharedPreferences("freespace_spaces", Context.MODE_PRIVATE)

    fun load(): Space {
        val raw = prefs.getString(KEY_SPACES, null)
        if (raw.isNullOrBlank()) {
            return Space(id = UUID.randomUUID().toString()).also { save(it) }
        }
        return try {
            val array = JSONArray(raw)
            val spaces = List(array.length()) { spaceFromJson(array.getJSONObject(it)) }
            merge(spaces).also { save(it) }
        } catch (_: Exception) {
            Space(id = UUID.randomUUID().toString())
        }
    }

    fun save(space: Space) {
        val array = JSONArray().put(spaceToJson(space))
        prefs.edit().putString(KEY_SPACES, array.toString()).apply()
    }

    /** Menggabung space lama menjadi satu; clone dan datanya dipertahankan. */
    private fun merge(spaces: List<Space>): Space {
        val first = spaces.firstOrNull()
            ?: return Space(id = UUID.randomUUID().toString())
        val mergedClones = mutableListOf<CloneApp>()
        val copyCounters = mutableMapOf<String, Int>()
        spaces.forEach { space ->
            space.clones
                .filterNot { it.packageName in GOOGLE_MANAGED_PACKAGES }
                .forEach { clone ->
                    val copyNumber = (copyCounters[clone.packageName] ?: 0) + 1
                    copyCounters[clone.packageName] = copyNumber
                    mergedClones += clone.copy(copyNumber = copyNumber)
                }
        }
        val maxUserId = mergedClones.maxOfOrNull { it.userId } ?: 0
        return first.copy(
            name = "freespace",
            clones = mergedClones,
            nextCloneUserId = maxOf(first.nextCloneUserId, maxUserId + 1)
        )
    }

    private fun spaceToJson(space: Space): JSONObject = JSONObject().apply {
        put("id", space.id)
        put("name", space.name)
        put("googleMode", space.googleMode.name)
        put("metaServicesEnabled", space.metaServicesEnabled)
        put("copyExternalDataEnabled", space.copyExternalDataEnabled)
        put("nextCloneUserId", space.nextCloneUserId)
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
                            put("instanceId", clone.instanceId)
                            put("packageName", clone.packageName)
                            put("label", clone.label)
                            put("abi", clone.abi.name)
                            put("userId", clone.userId)
                            put("copyNumber", clone.copyNumber)
                        }
                    )
                }
            }
        )
    }

    private fun spaceFromJson(json: JSONObject): Space {
        val microGJson = json.optJSONObject("microG") ?: JSONObject()
        val clonesJson = json.optJSONArray("clones") ?: JSONArray()
        // Space lama menyimpan userId di level space; clone lama mewarisinya.
        val legacyUserId = json.optInt("userId", 0)
        return Space(
            id = json.optString("id", UUID.randomUUID().toString()),
            name = json.optString("name", "freespace"),
            googleMode = runCatching {
                GoogleMode.valueOf(json.optString("googleMode"))
            }.getOrDefault(GoogleMode.MICROG),
            microG = MicroGConfig(
                accountEnabled = microGJson.optBoolean("accountEnabled", true),
                pushNotifications = microGJson.optBoolean("pushNotifications", true),
                location = microGJson.optBoolean("location", true),
                deviceRegistration = microGJson.optBoolean("deviceRegistration", true)
            ),
            metaServicesEnabled = json.optBoolean("metaServicesEnabled", true),
            copyExternalDataEnabled = json.optBoolean("copyExternalDataEnabled", true),
            nextCloneUserId = json.optInt("nextCloneUserId", 1),
            clones = List(clonesJson.length()) { index ->
                val clone = clonesJson.getJSONObject(index)
                CloneApp(
                    instanceId = clone.optString("instanceId")
                        .ifBlank { UUID.randomUUID().toString() },
                    packageName = clone.optString("packageName"),
                    label = clone.optString("label"),
                    abi = runCatching {
                        AppAbi.valueOf(clone.optString("abi"))
                    }.getOrDefault(AppAbi.UNKNOWN),
                    userId = if (clone.has("userId")) {
                        clone.optInt("userId")
                    } else {
                        legacyUserId
                    },
                    copyNumber = clone.optInt("copyNumber", 1)
                )
            }
        )
    }

    private companion object {
        const val KEY_SPACES = "spaces_json"
        val GOOGLE_MANAGED_PACKAGES = setOf(
            "com.google.android.gms",
            "com.android.vending",
            // Meta Services dikelola pengaturan, bukan untuk di-clone.
            "com.facebook.services",
            "com.facebook.appmanager",
            "com.facebook.system"
        )
    }
}
