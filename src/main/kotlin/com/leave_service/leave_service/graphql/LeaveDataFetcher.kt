package com.leave_service.leave_service.graphql

import com.leave_service.leave_service.service.LeaveService
import com.netflix.graphql.dgs.DgsComponent
import com.netflix.graphql.dgs.DgsEntityFetcher
import com.netflix.graphql.dgs.DgsMutation
import com.netflix.graphql.dgs.DgsQuery
import com.netflix.graphql.dgs.context.DgsContext
import graphql.schema.DataFetchingEnvironment
import java.util.UUID

@DgsComponent
class LeaveDataFetcher(
    private val leaveService: LeaveService,
) {
    @DgsQuery
    fun myLeaves(dfe: DataFetchingEnvironment): List<Leave> {
        return leaveService.myLeaves(currentUserId(dfe))
    }

    @DgsMutation
    fun applyLeave(days: Int, dfe: DataFetchingEnvironment): Leave {
        return leaveService.apply(currentUserId(dfe), days)
    }

    @DgsEntityFetcher(name = "User")
    fun user(values: Map<String, Any>, dfe: DataFetchingEnvironment): User? {
        val id = parseUserId(values["id"]?.toString()) ?: return null
        if (id != currentUserId(dfe)) {
            return null
        }
        return leaveService.userView(id)
    }

    private fun currentUserId(dfe: DataFetchingEnvironment): UUID {
        val header = DgsContext.getRequestData(dfe)?.headers?.getFirst("x-user-id")
        return parseUserId(header) ?: throw graphqlError("Not authenticated", "UNAUTHENTICATED")
    }

    private fun parseUserId(value: String?): UUID? {
        if (value.isNullOrBlank()) {
            return null
        }
        return try {
            UUID.fromString(value)
        } catch (exception: IllegalArgumentException) {
            null
        }
    }
}
