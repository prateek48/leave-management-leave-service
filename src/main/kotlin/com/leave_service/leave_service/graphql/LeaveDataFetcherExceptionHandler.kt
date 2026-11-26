package com.leave_service.leave_service.graphql

import com.netflix.graphql.dgs.exceptions.DefaultDataFetcherExceptionHandler
import graphql.GraphqlErrorException
import graphql.execution.DataFetcherExceptionHandler
import graphql.execution.DataFetcherExceptionHandlerParameters
import graphql.execution.DataFetcherExceptionHandlerResult
import org.springframework.stereotype.Component
import java.util.concurrent.CompletableFuture

@Component
class LeaveDataFetcherExceptionHandler : DataFetcherExceptionHandler {
    private val fallback = DefaultDataFetcherExceptionHandler()

    override fun handleException(
        handlerParameters: DataFetcherExceptionHandlerParameters,
    ): CompletableFuture<DataFetcherExceptionHandlerResult> {
        val exception = handlerParameters.exception
        if (exception !is GraphqlErrorException) {
            return fallback.handleException(handlerParameters)
        }
        val error = GraphqlErrorException.newErrorException()
            .message(exception.message)
            .extensions(exception.extensions ?: emptyMap())
            .path(handlerParameters.path.toList())
            .sourceLocation(handlerParameters.sourceLocation)
            .build()
        return CompletableFuture.completedFuture(
            DataFetcherExceptionHandlerResult.newResult().error(error).build(),
        )
    }
}
