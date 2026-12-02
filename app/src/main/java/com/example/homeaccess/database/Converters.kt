package com.example.homeaccess.database

import androidx.room.TypeConverter
import com.example.homeaccess.model.AccessType
import com.example.homeaccess.model.PassStatus
import com.example.homeaccess.model.UserRole

class Converters {

    @TypeConverter
    fun fromUserRole(role: UserRole): String = role.name

    @TypeConverter
    fun toUserRole(value: String): UserRole =
        runCatching { UserRole.valueOf(value) }.getOrDefault(UserRole.RESIDENTE)

    @TypeConverter
    fun fromAccessType(type: AccessType): String = type.name

    @TypeConverter
    fun toAccessType(value: String): AccessType =
        runCatching { AccessType.valueOf(value) }.getOrDefault(AccessType.VEHICULAR)

    @TypeConverter
    fun fromPassStatus(status: PassStatus): String = status.name

    @TypeConverter
    fun toPassStatus(value: String): PassStatus =
        runCatching { PassStatus.valueOf(value) }.getOrDefault(PassStatus.ACTIVO)
}