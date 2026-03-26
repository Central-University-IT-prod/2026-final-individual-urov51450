package com.example.lean.data.serializer

import com.example.lean.domain.model.DraftApplication
import org.json.JSONArray
import org.json.JSONObject

class DraftSerializer(private val appSerializer: ApplicationSerializer = ApplicationSerializer()) {
    fun toJson(draft: DraftApplication): JSONObject {
        val json = JSONObject()
        json.put("application", appSerializer.toJson(draft.application))
        json.put("stepIndex", draft.stepIndex)
        return json
    }

    fun fromJson(json: JSONObject): DraftApplication? {
        val appJson = json.optJSONObject("application") ?: return null
        val stepIndex = json.optInt("stepIndex", 0)
        val application = appSerializer.fromJson(appJson)
        return DraftApplication(application, stepIndex)
    }

    fun listToJson(list: List<DraftApplication>): JSONArray {
        val array = JSONArray()
        list.forEach { array.put(toJson(it)) }
        return array
    }

    fun listFromJson(array: JSONArray): List<DraftApplication> {
        val result = mutableListOf<DraftApplication>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val draft = fromJson(obj) ?: continue
            result.add(draft)
        }
        return result
    }
}
