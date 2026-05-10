package com.crazycoderz.detectionapp.data.local

import androidx.room.TypeConverter
import com.crazycoderz.detectionapp.domain.models.FingerType
import com.crazycoderz.detectionapp.domain.models.HandType

class Converters {
    @TypeConverter
    fun fromHandType(value: HandType): String = value.name

    @TypeConverter
    fun toHandType(value: String): HandType = HandType.valueOf(value)

    @TypeConverter
    fun fromFingerType(value: FingerType): String = value.name

    @TypeConverter
    fun toFingerType(value: String): FingerType = FingerType.valueOf(value)
}
