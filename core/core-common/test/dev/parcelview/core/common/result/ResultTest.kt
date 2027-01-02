package dev.parcelview.core.common.result

import dev.parcelview.core.common.error.AppError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private enum class TestError : AppError { BOOM, OTHER }

class ResultTest {

    private val success: Result<Int, TestError> = Result.Success(2)
    private val failure: Result<Int, TestError> = Result.Failure(TestError.BOOM)

    @Test
    fun mapTransformsSuccessAndKeepsFailure() {
        assertEquals(Result.Success(4), success.map { it * 2 })
        assertEquals(Result.Failure(TestError.BOOM), failure.map { it * 2 })
    }

    @Test
    fun mapErrorTransformsFailureAndKeepsSuccess() {
        assertEquals(Result.Success(2), success.mapError { TestError.OTHER })
        assertEquals(Result.Failure(TestError.OTHER), failure.mapError { TestError.OTHER })
    }

    @Test
    fun flatMapChainsOnlyFromSuccess() {
        assertEquals(Result.Success("2"), success.flatMap { Result.Success(it.toString()) })
        assertEquals(
            Result.Failure(TestError.OTHER),
            success.flatMap<Int, TestError, String> { Result.Failure(TestError.OTHER) },
        )
        assertEquals(Result.Failure(TestError.BOOM), failure.flatMap { Result.Success(it.toString()) })
    }

    @Test
    fun onSuccessAndOnFailureRunOnlyForTheirCase() {
        val seen = mutableListOf<String>()
        success.onSuccess { seen += "success $it" }.onFailure { seen += "failure $it" }
        failure.onSuccess { seen += "success $it" }.onFailure { seen += "failure $it" }
        assertEquals(listOf("success 2", "failure BOOM"), seen)
    }

    @Test
    fun asEmptyResultDropsTheValue() {
        assertEquals(Result.Success(Unit), success.asEmptyResult())
        assertEquals(Result.Failure(TestError.BOOM), failure.asEmptyResult())
    }

    @Test
    fun getOrNullReturnsValueOnlyOnSuccess() {
        assertEquals(2, success.getOrNull())
        assertNull(failure.getOrNull())
    }
}
