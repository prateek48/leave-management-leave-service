package com.leave_service.leave_service.graphql

import graphql.GraphqlErrorException

enum class LeaveStatus {
    APPLIED,
    FAILED,
}

data class Leave(
    val id: String,
    val days: Int,
    val userId: String,
    val status: LeaveStatus,
    val createdAt: String,
)

data class User(
    val id: String,
    val leaves: List<Leave>,
    val remainingLeaves: Int,
)

fun graphqlError(message: String, code: String? = null): GraphqlErrorException {
    val error = GraphqlErrorException.newErrorException().message(message)
    if (code != null) {
        error.extensions(mapOf("code" to code))
    }
    return error.build()
}
