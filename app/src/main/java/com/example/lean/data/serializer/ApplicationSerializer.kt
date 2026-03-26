package com.example.lean.data.serializer

import com.example.lean.domain.model.Currency
import com.example.lean.domain.model.FieldId
import com.example.lean.domain.model.LoanApplication
import com.example.lean.domain.model.LoanType
import com.example.lean.domain.model.MoneyValue
import org.json.JSONArray
import org.json.JSONObject

class ApplicationSerializer {
    fun toJson(application: LoanApplication): JSONObject {
        val json = JSONObject()
        json.put("id", application.id)
        json.put("type", application.type.name)
        json.put("createdAt", application.createdAt)
        json.put("updatedAt", application.updatedAt)

        val fieldsJson = JSONObject()
        application.fieldValues.forEach { (key, value) ->
            fieldsJson.put(key.name, value)
        }
        json.put("fields", fieldsJson)

        val moneyJson = JSONObject()
        application.moneyValues.forEach { (key, value) ->
            val item = JSONObject()
            item.put("amount", value.amount)
            item.put("currency", value.currency.code)
            moneyJson.put(key.name, item)
        }
        json.put("money", moneyJson)
        return json
    }

    fun fromJson(json: JSONObject): LoanApplication {
        val id = json.optString("id")
        val type = LoanType.fromCode(json.optString("type"))
        val createdAt = json.optLong("createdAt", System.currentTimeMillis())
        val updatedAt = json.optLong("updatedAt", createdAt)

        val fieldsJson = json.optJSONObject("fields") ?: JSONObject()
        val fieldValues = mutableMapOf<FieldId, String>()
        fieldsJson.keys().forEach { key ->
            runCatching { FieldId.valueOf(key) }.getOrNull()?.let { fieldId ->
                fieldValues[fieldId] = fieldsJson.optString(key)
            }
        }

        val moneyJson = json.optJSONObject("money") ?: JSONObject()
        val moneyValues = mutableMapOf<FieldId, MoneyValue>()
        moneyJson.keys().forEach { key ->
            val fieldId = runCatching { FieldId.valueOf(key) }.getOrNull() ?: return@forEach
            val item = moneyJson.optJSONObject(key) ?: return@forEach
            val amount = item.optDouble("amount", 0.0)
            val currency = Currency.fromCode(item.optString("currency", Currency.RUB.code))
            moneyValues[fieldId] = MoneyValue(amount, currency)
        }

        return LoanApplication(
            id = id,
            type = type,
            createdAt = createdAt,
            updatedAt = updatedAt,
            fieldValues = fieldValues,
            moneyValues = moneyValues
        )
    }

    fun listToJson(list: List<LoanApplication>): JSONArray {
        val array = JSONArray()
        list.forEach { array.put(toJson(it)) }
        return array
    }

    fun listFromJson(array: JSONArray): List<LoanApplication> {
        val result = mutableListOf<LoanApplication>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            result.add(fromJson(obj))
        }
        return result
    }
}
