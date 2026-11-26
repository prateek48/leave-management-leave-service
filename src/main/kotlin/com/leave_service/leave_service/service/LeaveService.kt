package com.leave_service.leave_service.service

import com.leave_service.leave_service.graphql.Leave as GraphQLLeave
import com.leave_service.leave_service.graphql.LeaveStatus
import com.leave_service.leave_service.graphql.User as GraphQLUser
import com.leave_service.leave_service.graphql.graphqlError
import com.leave_service.leave_service.grpc.UserClient
import com.leave_service.leave_service.models.Leave
import com.leave_service.leave_service.repository.LeaveRepository
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class LeaveService(
    private val leaveRepository: LeaveRepository,
    private val userClient: UserClient,
) {
    fun apply(userId: UUID, days: Int): GraphQLLeave {
        if (days < 1) {
            throw graphqlError("Days must be at least 1", "INVALID_DAYS")
        }
        val user = userClient.getUser(userId.toString()) ?: throw graphqlError("User not found")
        val remaining = user.totalLeaves - usedDays(userId)
        if (days > remaining) {
            throw graphqlError("Not enough leave remaining", "INSUFFICIENT_BALANCE")
        }
        return leaveRepository.save(
            Leave(
                userId = userId,
                days = days,
            )
        ).toGraphql()
    }

    fun myLeaves(userId: UUID): List<GraphQLLeave> {
        requireUser(userId)
        return leaveRepository.findByUserId(userId).map { it.toGraphql() }
    }

    fun userView(userId: UUID): GraphQLUser {
        val user = requireUser(userId)
        val leaves = leaveRepository.findByUserId(userId).map { it.toGraphql() }
        return GraphQLUser(
            id = userId.toString(),
            leaves = leaves,
            remainingLeaves = user.totalLeaves - leaves.sumOf { it.days },
        )
    }

    private fun requireUser(userId: UUID) =
        userClient.getUser(userId.toString()) ?: throw graphqlError("User not found")

    private fun usedDays(userId: UUID): Int {
        return leaveRepository.sumDaysByUserId(userId).toInt()
    }

    private fun Leave.toGraphql(): GraphQLLeave {
        return GraphQLLeave(
            id = id.toString(),
            days = days,
            userId = userId.toString(),
            status = LeaveStatus.valueOf(status),
            createdAt = createdAt.toString(),
        )
    }
}
