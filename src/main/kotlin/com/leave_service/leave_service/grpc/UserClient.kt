package com.leave_service.leave_service.grpc

import com.leave_service.leave_service.graphql.graphqlError
import com.leavemanagement.user.grpc.GetUserRequest
import com.leavemanagement.user.grpc.GetUserResponse
import com.leavemanagement.user.grpc.UserServiceGrpc
import io.grpc.Status
import io.grpc.StatusRuntimeException
import org.springframework.beans.factory.annotation.Value
import org.springframework.grpc.client.GrpcChannelFactory
import org.springframework.stereotype.Component
import java.util.concurrent.TimeUnit

@Component
class UserClient(
    channelFactory: GrpcChannelFactory,
    @Value("\${user-service.grpc.timeout-ms:2000}") private val timeoutMs: Long,
    // Set only on Google Cloud Run: the user-service address that Google ID tokens must be issued for
    @Value("\${user-service.grpc.id-token-audience:}") idTokenAudience: String,
) {
    private val stub = UserServiceGrpc.newBlockingStub(channelFactory.createChannel("user-service")).let { stub ->
        if (idTokenAudience.isBlank()) stub else stub.withCallCredentials(GoogleIdTokenCredentials(idTokenAudience))
    }

    fun getUser(id: String): GetUserResponse? =
        try {
            // A deadline is a point in time, so it has to be set on every call, not once on the stub.
            stub.withDeadlineAfter(timeoutMs, TimeUnit.MILLISECONDS)
                .getUser(GetUserRequest.newBuilder().setId(id).build())
        } catch (exception: StatusRuntimeException) {
            when (exception.status.code) {
                Status.Code.NOT_FOUND -> null
                Status.Code.DEADLINE_EXCEEDED, Status.Code.UNAVAILABLE ->
                    throw graphqlError("User service is not responding, please try again", "SERVICE_UNAVAILABLE")
                else -> throw exception
            }
        }
}
