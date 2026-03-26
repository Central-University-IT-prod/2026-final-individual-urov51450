package com.example.lean.data.repository

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.example.lean.data.local.DraftStorage
import com.example.lean.data.serializer.DraftSerializer
import com.example.lean.domain.model.DraftApplication
import org.json.JSONArray
import java.util.concurrent.Executors

class DraftsRepository(context: Context) {
    private val storage = DraftStorage(context)
    private val serializer = DraftSerializer()
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun loadAll(callback: (List<DraftApplication>) -> Unit) {
        executor.execute {
            val data = storage.read()
            val list = if (data.isNullOrBlank()) {
                emptyList()
            } else {
                runCatching { serializer.listFromJson(JSONArray(data)) }.getOrDefault(emptyList())
            }
            mainHandler.post { callback(list) }
        }
    }

    fun saveAll(list: List<DraftApplication>, callback: (() -> Unit)? = null) {
        executor.execute {
            val json = serializer.listToJson(list).toString()
            storage.write(json)
            mainHandler.post { callback?.invoke() }
        }
    }

    fun upsert(draft: DraftApplication, callback: (() -> Unit)? = null) {
        loadAll { list ->
            val mutable = list.toMutableList()
            val index = mutable.indexOfFirst { it.application.id == draft.application.id }
            // Храним только один черновик на заявку.
            if (index >= 0) {
                mutable[index] = draft
            } else {
                mutable.add(draft)
            }
            saveAll(mutable, callback)
        }
    }

    fun delete(applicationId: String, callback: (() -> Unit)? = null) {
        loadAll { list ->
            val mutable = list.filterNot { it.application.id == applicationId }
            saveAll(mutable, callback)
        }
    }

    fun findByType(typeName: String, callback: (DraftApplication?) -> Unit) {
        loadAll { list ->
            callback(list.firstOrNull { it.application.type.name == typeName })
        }
    }
}
