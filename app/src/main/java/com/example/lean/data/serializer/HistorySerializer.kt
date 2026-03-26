package com.example.lean.data.serializer

import com.example.lean.domain.model.ApplicationVersion
import com.example.lean.domain.model.ChangeType
import com.example.lean.domain.model.FieldChange
import com.example.lean.domain.model.FieldId
import org.json.JSONArray
import org.json.JSONObject

class HistorySerializer(private val appSerializer: ApplicationSerializer = ApplicationSerializer()) {
    fun toJson(version: ApplicationVersion): JSONObject {
        val json = JSONObject()
        json.put("versionId", version.versionId)
        json.put("applicationId", version.applicationId)
        json.put("createdAt", version.createdAt)
        json.put("snapshot", appSerializer.toJson(version.snapshot))
        val changes = JSONArray()
        version.changes.forEach { change ->
            val item = JSONObject()
            item.put("fieldId", change.fieldId.name)
            item.put("type", change.type.name)
            item.put("oldValue", change.oldValue)
            item.put("newValue", change.newValue)
            changes.put(item)
        }
        json.put("changes", changes)
        return json
    }

    fun fromJson(json: JSONObject): ApplicationVersion? {
        val versionId = json.optString("versionId")
        val applicationId = json.optString("applicationId")
        val createdAt = json.optLong("createdAt", System.currentTimeMillis())
        val snapshotJson = json.optJSONObject("snapshot") ?: return null
        val snapshot = appSerializer.fromJson(snapshotJson)
        val changesArray = json.optJSONArray("changes") ?: JSONArray()
        val changes = mutableListOf<FieldChange>()
        for (i in 0 until changesArray.length()) {
            val item = changesArray.optJSONObject(i) ?: continue
            val fieldId = runCatching { FieldId.valueOf(item.optString("fieldId")) }.getOrNull() ?: continue
            val type = runCatching { ChangeType.valueOf(item.optString("type")) }.getOrNull() ?: ChangeType.UPDATED
            val oldValue = item.optString("oldValue")
            val newValue = item.optString("newValue")
            changes.add(FieldChange(fieldId, type, oldValue, newValue))
        }
        return ApplicationVersion(versionId, applicationId, createdAt, snapshot, changes)
    }

    fun listToJson(list: List<ApplicationVersion>): JSONArray {
        val array = JSONArray()
        list.forEach { array.put(toJson(it)) }
        return array
    }

    fun listFromJson(array: JSONArray): List<ApplicationVersion> {
        val result = mutableListOf<ApplicationVersion>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val version = fromJson(obj) ?: continue
            result.add(version)
        }
        return result
    }
}
