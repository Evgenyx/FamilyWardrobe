package com.example.familywardrobe.data.repository

import com.example.familywardrobe.data.local.dao.FamilyMemberDao
import com.example.familywardrobe.data.mapper.toDomain
import com.example.familywardrobe.data.mapper.toEntity
import com.example.familywardrobe.domain.model.FamilyMember
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FamilyMemberRepository @Inject constructor(private val dao: FamilyMemberDao) {
    fun getAllMembers(): Flow<List<FamilyMember>> = dao.getAllMembers().map { list -> list.map { it.toDomain() } }
    suspend fun insert(member: FamilyMember) = dao.insertMember(member.toEntity())
    suspend fun update(member: FamilyMember) = dao.updateMember(member.toEntity())
    suspend fun delete(member: FamilyMember) = dao.deleteMember(member.toEntity())
}