package com.example.familywardrobe.data.repository

import com.example.familywardrobe.data.local.dao.WearLogDao
import com.example.familywardrobe.data.mapper.toDomain
import com.example.familywardrobe.data.mapper.toEntity
import com.example.familywardrobe.domain.model.WearLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WearLogRepository @Inject constructor(private val dao: WearLogDao) {
    fun getAllLogs(): Flow<List<WearLog>> = dao.getAllLogs().map { it.map { it.toDomain() } }
    suspend fun insert(log: WearLog) = dao.insertLog(log.toEntity())
}