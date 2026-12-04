package io.astromg01.renderplus.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NativePlanJsonParserTest {
    @Test
    fun literalJsonNullProducesActionableErrorInsteadOfJsonObjectCrash() {
        val result = runCatching { NativePlanJsonParser.parsePlan("null") }
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("JSON null or another non-object value"))
    }

    @Test
    fun nullArgumentsAndNullOptionalFieldsAreHandledWithoutCrashing() {
        val content = """
            {
              "title": "Abandoned PSX Cat",
              "message": null,
              "operations": [
                null,
                {
                  "tool": "create_primitive",
                  "ref": null,
                  "arguments": null,
                  "primitive": "CUBE",
                  "name": "Cat Body"
                },
                {
                  "tool": "set_visibility",
                  "arguments": "{\"target\":\"Cat Body\",\"visible\":true}"
                }
              ]
            }
        """.trimIndent()

        val plan = NativePlanJsonParser.parsePlan(content)
        assertEquals("Abandoned PSX Cat", plan.title)
        assertEquals("The native tool plan is ready.", plan.message)
        assertEquals(2, plan.operations.size)
        assertEquals("CUBE", plan.operations[0].primitive)
        assertEquals("Cat Body", plan.operations[1].target)
        assertEquals(true, plan.operations[1].visible)
    }

    @Test
    fun nullFilmShotEntriesAreSkippedAndValidShotsRemain() {
        val content = """
            {
              "title": "Cat Short",
              "operations": [
                {
                  "tool": "build_film",
                  "arguments": {
                    "title": "Cat Short",
                    "shots": [
                      null,
                      {"title":"The abandoned hall","description":"An empty hall","durationSeconds":6,"environment":"PSX_CRYPT","palette":"STONE","animation":"PSX_IDLE","cameraMove":"PUSH_IN"}
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val plan = NativePlanJsonParser.parsePlan(content)
        assertEquals(1, plan.operations.single().shots.size)
        assertEquals("The abandoned hall", plan.operations.single().shots.single().title)
    }

    @Test
    fun providerNullContentFallsBackToParsedJsonObject() {
        val response = """
            {
              "choices": [
                {
                  "message": {
                    "content": null,
                    "parsed": {
                      "title": "Provider parsed plan",
                      "operations": [
                        {"tool":"create_primitive","arguments":{"primitive":"CUBE","name":"Body"}}
                      ]
                    }
                  }
                }
              ]
            }
        """.trimIndent()

        val content = NativePlanJsonParser.providerContent(response)
        val plan = NativePlanJsonParser.parsePlan(content)
        assertEquals("Provider parsed plan", plan.title)
        assertEquals("Body", plan.operations.single().name)
    }

    @Test
    fun jsonObjectCanBeExtractedFromSurroundingProviderText() {
        val wrapped = "Plan follows: " + """{"title":"Fenced","operations":[{"tool":"create_primitive","arguments":{"primitive":"CUBE"}}]}""" + " Done."
        val plan = NativePlanJsonParser.parsePlan(wrapped)
        assertEquals("Fenced", plan.title)
    }
    @Test
    fun parserPreservesExplicitFaceIndicesForNativeModelingActions() {
        val plan = NativePlanJsonParser.parsePlan(
            """{"title":"Edit the cat head","operations":[{"tool":"select_mesh_faces","arguments":{"target":"Cat Head","faceIndices":[0,2,5]}}]}"""
        )
        assertEquals(listOf(0, 2, 5), plan.operations.single().faceIndices)
    }


    @Test
    fun incompleteJsonReportsTruncationInsteadOfGenericConversionFailure() {
        val error = runCatching {
            NativePlanJsonParser.parsePlan("""{"title":"Cut off","operations":[{"tool":"create_primitive"}""")
        }.exceptionOrNull()
        assertTrue(error?.message.orEmpty().contains("incomplete JSON object"))
    }

    @Test
    fun providerPayloadPreservesFinishReasonForOutputLimitDiagnostics() {
        val response = """{"choices":[{"finish_reason":"length","message":{"content":"{\"title\":\"partial\",\"operations\":["}}]}"""
        val payload = NativePlanJsonParser.providerPayload(response)
        assertEquals("length", payload.finishReason)
    }
}
