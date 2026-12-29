package com.sortify.aurora.automation

import android.content.Context
import com.sortify.aurora.domain.Category
import com.sortify.aurora.domain.OrganizeAction
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import com.sortify.aurora.R
import com.sortify.aurora.util.AppStrings

data class AutomationSettings(
    val enabled: Boolean = true,
    val autoApply: Boolean = true,
    val action: OrganizeAction = OrganizeAction.COPY,
    val intervalHours: Int = 6,
    val notify: Boolean = true,
    val watched: Set<Long> = emptySet()
)

class AutomationStore(context: Context) {
    private val prefs = context.getSharedPreferences("automation", Context.MODE_PRIVATE)

    fun settings(): AutomationSettings = AutomationSettings(
        enabled = prefs.getBoolean(K_ENABLED, true),
        autoApply = prefs.getBoolean(K_AUTO, true),
        action = runCatching { OrganizeAction.valueOf(prefs.getString(K_ACTION, null) ?: "") }
            .getOrDefault(OrganizeAction.COPY),
        intervalHours = prefs.getInt(K_INTERVAL, 6).takeIf { it in ALLOWED_INTERVALS } ?: 6,
        notify = prefs.getBoolean(K_NOTIFY, true),
        watched = (prefs.getStringSet(K_WATCHED, emptySet()) ?: emptySet())
            .mapNotNull { it.toLongOrNull() }.toSet()
    )

    fun save(s: AutomationSettings) {
        prefs.edit()
            .putBoolean(K_ENABLED, s.enabled)
            .putBoolean(K_AUTO, s.autoApply)
            .putString(K_ACTION, s.action.name)
            .putInt(K_INTERVAL, s.intervalHours)
            .putBoolean(K_NOTIFY, s.notify)
            .putStringSet(K_WATCHED, s.watched.map { it.toString() }.toSet())
            .apply()
    }

    fun rules(): List<Rule> {
        val raw = prefs.getString(K_RULES, null) ?: return defaultRules()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { ruleFrom(array.getJSONObject(it)) }
        } catch (e: JSONException) {
            defaultRules()
        }
    }

    fun saveRules(rules: List<Rule>) {
        val array = JSONArray()
        rules.forEach { array.put(ruleTo(it)) }
        prefs.edit().putString(K_RULES, array.toString()).apply()
    }

    fun handled(locationId: Long): Set<String> =
        prefs.getStringSet(K_HANDLED + locationId, emptySet()) ?: emptySet()

    fun markHandled(locationId: Long, uris: Collection<String>) {
        val merged = (handled(locationId) + uris).toList().takeLast(MAX_HANDLED).toSet()
        prefs.edit().putStringSet(K_HANDLED + locationId, merged).apply()
    }

    fun pending(locationId: Long): Int = prefs.getInt(K_PENDING + locationId, 0)

    fun setPending(locationId: Long, count: Int) {
        prefs.edit().putInt(K_PENDING + locationId, count).apply()
    }

        private fun ruleTo(r: Rule): JSONObject = JSONObject()
        .put("id", r.id)
        .put("name", r.name)
        .put("on", r.enabled)
        .put("p", r.priority)
        .put("ext", JSONArray(r.conditions.extensions.toList()))
        .put("has", r.conditions.nameContains)
        .put("min", r.conditions.minSizeBytes)
        .put("max", r.conditions.maxSizeBytes)
        .put("mime", JSONArray(r.conditions.mimePrefixes.toList()))
        .put("cat", JSONArray(r.conditions.categories.map { it.name }))
        .put("old", r.conditions.olderThanDays)
        .put("new", r.conditions.newerThanDays)
        .put("dest", r.destination)
        .put("loc", JSONArray(r.locationIds.toList()))

    private fun ruleFrom(o: JSONObject): Rule {
        val ext = o.getJSONArray("ext")
        return Rule(
            id = o.getString("id"),
            name = o.getString("name"),
            enabled = o.getBoolean("on"),
            priority = o.getInt("p"),
            conditions = RuleConditions(
                extensions = (0 until ext.length()).map { ext.getString(it) }.toSet(),
                nameContains = o.getString("has"),
                minSizeBytes = o.getLong("min"),
                maxSizeBytes = o.getLong("max"),
                mimePrefixes = stringSetOf(o.optJSONArray("mime")),
                categories = stringSetOf(o.optJSONArray("cat"))
                    .mapNotNull { name -> runCatching { Category.valueOf(name) }.getOrNull() }
                    .toSet(),
                olderThanDays = o.optInt("old", 0),
                newerThanDays = o.optInt("new", 0)
            ),
            destination = o.getString("dest"),
            locationIds = o.optJSONArray("loc")
                ?.let { arr -> (0 until arr.length()).map { arr.getLong(it) }.toSet() }
                .orEmpty()
        )
    }

    private fun stringSetOf(array: JSONArray?): Set<String> =
        if (array == null) emptySet() else (0 until array.length()).map { array.getString(it) }.toSet()

    companion object {
        val ALLOWED_INTERVALS = setOf(1, 6, 24)
        private const val MAX_HANDLED = 5000
        private const val K_ENABLED = "enabled"
        private const val K_AUTO = "auto_apply"
        private const val K_ACTION = "action"
        private const val K_INTERVAL = "interval_hours"
        private const val K_NOTIFY = "notify"
        private const val K_WATCHED = "watched"
        private const val K_RULES = "rules"
        private const val K_HANDLED = "handled_"
        private const val K_PENDING = "pending_"

        fun defaultRules(): List<Rule> = listOf(
            Rule("r-pdf", AppStrings.get(R.string.rule_default_pdf), true, 10,
                RuleConditions(extensions = setOf("pdf")), "Documents/PDF"),
            Rule("r-img", AppStrings.get(R.string.rule_default_img), true, 20,
                RuleConditions(extensions = setOf("jpg", "jpeg", "png")), "Images"),
            Rule("r-mp4", AppStrings.get(R.string.rule_default_mp4), true, 30,
                RuleConditions(extensions = setOf("mp4")), "Videos"),
            Rule("r-apk", AppStrings.get(R.string.rule_default_apk), true, 40,
                RuleConditions(extensions = setOf("apk")), "Applications/APK")
        )
    }
}
