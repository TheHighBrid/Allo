package com.kenza.callsim.script

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiScriptGeneratorTest {

    private companion object {
        const val TEST_API_KEY = "test-key"
    }

    @Test
    fun `generates a non-demo script through the configured Gemini model`() = runBlocking {
        val transport = RecordingTransport(Result.success("Hey, I was hoping I would catch you. [listening pause 3 seconds]"))
        val generator = GeminiScriptGenerator(
            apiKey = TEST_API_KEY,
            model = "gemini-test-model",
            transport = transport,
        )

        val result = generator.generate(
            ScriptRequest(
                requestedMinutes = 10,
                mode = ScriptMode.PLAYFUL,
                language = "French",
                callReason = "A light evening catch-up",
            ),
        ).getOrThrow()

        assertFalse(result.isDemo)
        assertEquals("French", result.language)
        assertEquals(ScriptMode.PLAYFUL, result.mode)
        assertEquals("gemini-test-model", transport.model)
        assertTrue(transport.prompt.contains("Only output Kenza's audible side."))
        assertTrue(transport.prompt.contains("A light evening catch-up"))
        assertTrue(transport.prompt.contains("LISTENER PAUSE CONTRACT"))
        assertTrue(transport.prompt.contains("1-2 seconds: brief acknowledgment"))
        assertTrue(transport.prompt.contains("8-15 seconds: detailed or emotional response"))
        assertTrue(transport.prompt.contains("Do not place a pause after every line"))
        assertTrue(transport.prompt.contains("30-45% of total duration"))
    }

    @Test
    fun `turns a Gemini timeout into a recoverable Script Studio error`() = runBlocking {
        val generator = GeminiScriptGenerator(
            apiKey = TEST_API_KEY,
            transport = RecordingTransport(Result.failure(java.net.SocketTimeoutException("timeout"))),
        )

        val error = generator.generate(ScriptRequest(requestedMinutes = 10)).exceptionOrNull()

        assertEquals(
            "Gemini is taking too long. Your draft is safe; please try again or create a demo script.",
            error?.message,
        )
    }

    @Test
    fun `propagates cancellation so the editor can immediately leave its loading state`() = runBlocking {
        val generator = GeminiScriptGenerator(
            apiKey = TEST_API_KEY,
            transport = RecordingTransport(Result.failure(kotlinx.coroutines.CancellationException("cancelled"))),
        )

        val thrown = runCatching {
            generator.generate(ScriptRequest(requestedMinutes = 10)).getOrThrow()
        }.exceptionOrNull()

        assertTrue(thrown is CancellationException)
    }

    @Test
    fun `rejects invalid requests before the Gemini transport is called`() = runBlocking {
        val transport = RecordingTransport(Result.success("This must not be used."))
        val generator = GeminiScriptGenerator(apiKey = TEST_API_KEY, transport = transport)

        val result = generator.generate(ScriptRequest(requestedMinutes = 8))

        assertTrue(result.isFailure)
        assertEquals(0, transport.calls)
    }

    private class RecordingTransport(
        private val response: Result<String>,
    ) : GeminiScriptTransport {
        var calls = 0
        var model = ""
        var prompt = ""

        override suspend fun generate(model: String, apiKey: String, prompt: String): Result<String> {
            calls += 1
            this.model = model
            this.prompt = prompt
            return response
        }
    }
}
