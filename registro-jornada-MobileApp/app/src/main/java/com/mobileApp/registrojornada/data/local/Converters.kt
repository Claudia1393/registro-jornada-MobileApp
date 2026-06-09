package com.mobileApp.registrojornada.data.local

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class Converters {

    private val gson = Gson()

    @TypeConverter
    fun fromPauseList(value: List<Pause>): String {
        return gson.toJson(value)
    }

    @TypeConverter
    fun toPauseList(value: String): List<Pause> {
        val type = object : TypeToken<List<Pause>>() {}.type
        return gson.fromJson(value, type) ?: emptyList()
    }
}
