package com.leave_service.leave_service.repository

import com.leave_service.leave_service.models.Leave
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface LeaveRepository : JpaRepository<Leave, UUID> {
    fun findByUserId(userId: UUID): List<Leave>

    @Query("select coalesce(sum(l.days), 0) from Leave l where l.userId = :userId")
    fun sumDaysByUserId(@Param("userId") userId: UUID): Long
}
