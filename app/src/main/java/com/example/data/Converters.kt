package com.example.data

import androidx.room.TypeConverter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class Converters {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    @TypeConverter
    fun fromVideoClipList(value: List<VideoClip>?): String? {
        if (value == null) return null
        val type = Types.newParameterizedType(List::class.java, VideoClip::class.java)
        val adapter = moshi.adapter<List<VideoClip>>(type)
        return adapter.toJson(value)
    }

    @TypeConverter
    fun toVideoClipList(value: String?): List<VideoClip>? {
        if (value == null) return null
        val type = Types.newParameterizedType(List::class.java, VideoClip::class.java)
        val adapter = moshi.adapter<List<VideoClip>>(type)
        return adapter.fromJson(value)
    }

    @TypeConverter
    fun fromOverlayItemList(value: List<OverlayItem>?): String? {
        if (value == null) return null
        val type = Types.newParameterizedType(List::class.java, OverlayItem::class.java)
        val adapter = moshi.adapter<List<OverlayItem>>(type)
        return adapter.toJson(value)
    }

    @TypeConverter
    fun toOverlayItemList(value: String?): List<OverlayItem>? {
        if (value == null) return null
        val type = Types.newParameterizedType(List::class.java, OverlayItem::class.java)
        val adapter = moshi.adapter<List<OverlayItem>>(type)
        return adapter.fromJson(value)
    }

    @TypeConverter
    fun fromAudioItemList(value: List<AudioItem>?): String? {
        if (value == null) return null
        val type = Types.newParameterizedType(List::class.java, AudioItem::class.java)
        val adapter = moshi.adapter<List<AudioItem>>(type)
        return adapter.toJson(value)
    }

    @TypeConverter
    fun toAudioItemList(value: String?): List<AudioItem>? {
        if (value == null) return null
        val type = Types.newParameterizedType(List::class.java, AudioItem::class.java)
        val adapter = moshi.adapter<List<AudioItem>>(type)
        return adapter.fromJson(value)
    }
}
