package com.liquidvelo.app.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.liquidvelo.app.model.RideRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class RideRepository(private val context: Context) {
    private val gson = Gson()
    private val file = File(context.filesDir, "rides_store.json")

    private val _ridesFlow = MutableStateFlow<List<RideRecord>>(emptyList())
    val ridesFlow: StateFlow<List<RideRecord>> = _ridesFlow.asStateFlow()

    init {
        loadRides()
    }

    private fun loadRides() {
        if (file.exists()) {
            try {
                val type = object : TypeToken<List<RideRecord>>() {}.type
                val loaded: List<RideRecord>? = gson.fromJson(file.readText(), type)
                if (loaded != null) {
                    val filtered = loaded.filter { record ->
                        record.title != "外滩滨江沿线晨巡破风" &&
                            record.title != "西湖龙井龙井路爬坡训练" &&
                            !record.title.contains("晨间巡航记录")
                    }
                    _ridesFlow.value = filtered
                    if (filtered.size != loaded.size) {
                        persist()
                    }
                    return
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        _ridesFlow.value = emptyList()
    }

    fun saveRide(record: RideRecord) {
        val updated = ArrayList(_ridesFlow.value)
        updated.add(0, record)
        _ridesFlow.value = updated
        persist()
    }

    fun renameRide(id: String, newTitle: String) {
        val updated = _ridesFlow.value.map { record ->
            if (record.id == id) record.copy(title = newTitle.trim()) else record
        }
        _ridesFlow.value = updated
        persist()
    }

    fun deleteRide(id: String) {
        _ridesFlow.value = _ridesFlow.value.filterNot { it.id == id }
        persist()
    }

    fun getRideById(id: String): RideRecord? {
        return _ridesFlow.value.firstOrNull { it.id == id }
    }

    private fun persist() {
        try {
            val json = gson.toJson(_ridesFlow.value)
            file.writeText(json)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
