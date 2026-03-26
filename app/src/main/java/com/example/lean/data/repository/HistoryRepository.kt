package com.example.lean.data.repository

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.example.lean.data.local.HistoryStorage
import com.example.lean.data.serializer.HistorySerializer
import com.example.lean.domain.model.ApplicationVersion
import org.json.JSONArray
import java.util.UUID
import java.util.concurrent.Executors

class HistoryRepository(context: Context) {
    private val storage = HistoryStorage(context)
    private val serializer = HistorySerializer()
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun loadAll(callback: (List<ApplicationVersion>) -> Unit) {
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

    fun saveAll(list: List<ApplicationVersion>, callback: (() -> Unit)? = null) {
        executor.execute {
            val json = serializer.listToJson(list).toString()
            storage.write(json)
            mainHandler.post { callback?.invoke() }
        }
    }

    fun append(version: ApplicationVersion, callback: (() -> Unit)? = null) {
        loadAll { list ->
            val mutable = list.toMutableList()
            mutable.add(version)
            saveAll(mutable, callback)
        }
    }

    fun getByApplication(applicationId: String, callback: (List<ApplicationVersion>) -> Unit) {
        loadAll { list ->
            callback(list.filter { it.applicationId == applicationId }.sortedByDescending { it.createdAt })
        }
    }

    fun deleteByApplication(applicationId: String, callback: (() -> Unit)? = null) {
        loadAll { list ->
            val filtered = list.filterNot { it.applicationId == applicationId }
            saveAll(filtered, callback)
        }
    }

    fun newVersionId(): String = UUID.randomUUID().toString()
}
