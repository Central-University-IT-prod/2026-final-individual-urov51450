package com.example.lean.data.repository

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.example.lean.data.local.ApplicationStorage
import com.example.lean.data.serializer.ApplicationSerializer
import com.example.lean.domain.model.LoanApplication
import org.json.JSONArray
import java.util.concurrent.Executors

class ApplicationsRepository(context: Context) {
    private val storage = ApplicationStorage(context)
    private val serializer = ApplicationSerializer()
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun loadAll(callback: (List<LoanApplication>) -> Unit) {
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

    fun saveAll(list: List<LoanApplication>, callback: (() -> Unit)? = null) {
        executor.execute {
            val json = serializer.listToJson(list).toString()
            storage.write(json)
            mainHandler.post { callback?.invoke() }
        }
    }

    fun upsert(application: LoanApplication, callback: (() -> Unit)? = null) {
        loadAll { list ->
            val mutable = list.toMutableList()
            val index = mutable.indexOfFirst { it.id == application.id }
            if (index >= 0) {
                mutable[index] = application
            } else {
                mutable.add(application)
            }
            saveAll(mutable, callback)
        }
    }

    fun delete(applicationId: String, callback: (() -> Unit)? = null) {
        loadAll { list ->
            val mutable = list.filterNot { it.id == applicationId }
            saveAll(mutable, callback)
        }
    }
}
