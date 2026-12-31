package com.example

import com.example.data.host.DeviceProgressReport
import com.example.data.host.ExamHtmlGenerator
import com.example.data.host.LocalExamServer
import com.example.data.model.AnswerStatus
import com.example.data.model.ExtractedFormJson
import com.example.data.model.ExtractedQuestionJson
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicReference

class HostAndHtmlExportTest {

    private fun sampleExam(): ExtractedFormJson = ExtractedFormJson(
        title = "Physics </script><script>alert(1)</script> Quiz",
        description = "Landscape & portrait test",
        sourceUrl = "https://docs.google.com/forms/d/e/test/viewform",
        extractedAt = "2026-12-29T00:00:00Z",
        junkAttemptSubmitted = false,
        answersReleased = true,
        scoreSummary = "1 / 1",
        statusMessage = "OK",
        totalQuestions = 2,
        answersFound = 2,
        questions = listOf(
            ExtractedQuestionJson(
                index = 1,
                entryId = "entry.1",
                question = "What is 2 + 2?",
                description = null,
                type = "multiple_choice",
                required = true,
                choices = listOf("3", "4", "5"),
                answers = listOf("4"),
                answerStatus = AnswerStatus.FOUND.jsonName,
                answerSource = "manual",
                feedback = "Basic math.",
                gridRows = null,
            ),
            ExtractedQuestionJson(
                index = 2,
                entryId = "entry.2",
                question = "ما هي عاصمة مصر؟",
                description = null,
                type = "multiple_choice",
                required = true,
                choices = listOf("الإسكندرية", "القاهرة"),
                answers = listOf("القاهرة"),
                answerStatus = AnswerStatus.FOUND.jsonName,
                answerSource = "manual",
                feedback = null,
                gridRows = null,
            ),
        ),
    )

    @Test
    fun htmlGenerator_createsSafeResponsiveLiveAndOfflineHtml() {
        val htmlOffline = ExamHtmlGenerator.generate(sampleExam(), examId = 7L, liveHostMode = false)
        assertTrue(htmlOffline.contains("@media (orientation: landscape)"))
        assertTrue(htmlOffline.contains("data-theme"))
        assertTrue(htmlOffline.contains("AR_LETTERS"))
        assertTrue(htmlOffline.contains("\"liveHost\":false"))
        // Raw </script> inside title must be escaped so script tag cannot break out
        assertFalse(htmlOffline.contains("Physics </script><script>alert(1)</script>"))
        assertTrue(htmlOffline.contains("&lt;/script&gt;"))

        val htmlLive = ExamHtmlGenerator.generate(sampleExam(), examId = 7L, liveHostMode = true)
        assertTrue(htmlLive.contains("\"liveHost\":true"))
        assertTrue(htmlLive.contains("/api/progress"))

        val arFileName = ExamHtmlGenerator.suggestedHtmlFileName("اختبار الفيزياء")
        assertTrue(arFileName.endsWith(".html"))
        assertTrue(arFileName.contains("اختبار"))
    }

    @Test
    fun localExamServer_servesHtmlTracksProgressAndReturnsRenamedDevice() {
        val captured = AtomicReference<DeviceProgressReport?>(null)
        val server = LocalExamServer(
            onProgressReceived = { report ->
                captured.set(report)
                "Ahmed iPad"
            },
            onResolveDeviceName = { devId, _ ->
                if (devId == "dev_abc1") "Ahmed iPad" else null
            },
        )
        try {
            val state = server.start(
                examId = 42L,
                examTitle = "Physics Live",
                htmlContent = "<html><body><h1>Recall Live Test</h1></body></html>",
                preferredPort = 0,
            )
            assertTrue(state.isRunning)
            val baseUrl = "http://127.0.0.1:${state.port}"
            val client = OkHttpClient()

            // 1. Fetch hosted exam HTML
            client.newCall(Request.Builder().url("$baseUrl/").get().build()).execute().use { resp ->
                assertEquals(200, resp.code)
                assertTrue(resp.body?.string().orEmpty().contains("Recall Live Test"))
            }

            // 2. Post device progress
            val bodyJson = """
                {
                  "deviceId": "dev_abc1",
                  "examId": 42,
                  "examTitle": "Physics Live",
                  "displayName": "iPad · ABC1",
                  "deviceInfo": "iPad",
                  "currentQuestion": 3,
                  "totalQuestions": 10,
                  "answeredCount": 2,
                  "correctCount": 2,
                  "wrongCount": 0,
                  "totalGradable": 10,
                  "scorePct": 20,
                  "isFinished": false
                }
            """.trimIndent()
            val req = Request.Builder()
                .url("$baseUrl/api/progress")
                .post(bodyJson.toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                assertEquals(200, resp.code)
                assertTrue(resp.body?.string().orEmpty().contains("Ahmed iPad"))
            }

            val report = captured.get()
            assertNotNull(report)
            assertEquals("dev_abc1", report?.deviceId)
            assertEquals(3, report?.currentQuestion)
            assertEquals(2, report?.correctCount)
            assertEquals(20, report?.scorePct)

            // 3. Poll renamed name via /api/me
            client.newCall(Request.Builder().url("$baseUrl/api/me?deviceId=dev_abc1&examId=42").get().build()).execute().use { resp ->
                assertEquals(200, resp.code)
                assertTrue(resp.body?.string().orEmpty().contains("Ahmed iPad"))
            }
        } finally {
            server.stop()
        }
    }

    @Test
    fun embeddedPythonHostServer_servesExamTracksProgressAndPersists() {
        val pyTest = """
            import json, os, sys, tempfile, urllib.request
            sys.path.insert(0, os.path.abspath("src/main/python"))
            import recall_host_server as srv

            with tempfile.TemporaryDirectory() as tmp:
                scores_file = os.path.join(tmp, "scores.json")
                started = json.loads(srv.start_server(12, "Physics Embedded", "<html><body>Recall Embedded Python</body></html>", 0, scores_file, "[]"))
                assert started["ok"], started
                port = started["port"]
                base = f"http://127.0.0.1:{port}"
                try:
                    html = urllib.request.urlopen(f"{base}/").read().decode("utf-8")
                    assert "Recall Embedded Python" in html

                    host_html = urllib.request.urlopen(f"{base}/host").read().decode("utf-8")
                    assert "RECALL PYTHON SERVER" in host_html

                    status = json.loads(urllib.request.urlopen(f"{base}/api/status").read().decode("utf-8"))
                    assert status["hosted"] is True and status["server"] == "python"

                    payload = json.dumps({
                        "deviceId": "dev_py1",
                        "examId": 12,
                        "examTitle": "Physics Embedded",
                        "displayName": "Phone · PY1",
                        "deviceInfo": "Phone",
                        "currentQuestion": 4,
                        "totalQuestions": 10,
                        "answeredCount": 3,
                        "correctCount": 3,
                        "wrongCount": 0,
                        "totalGradable": 10,
                        "scorePct": 30,
                        "isFinished": False
                    }).encode("utf-8")
                    req = urllib.request.Request(f"{base}/api/progress", data=payload, headers={"Content-Type": "application/json"}, method="POST")
                    resp = json.loads(urllib.request.urlopen(req).read().decode("utf-8"))
                    assert resp["ok"] is True

                    assert srv.rename_device("dev_py1", "12_dev_py1", "Mona Phone") is True
                    me = json.loads(urllib.request.urlopen(f"{base}/api/me?deviceId=dev_py1").read().decode("utf-8"))
                    assert me["displayName"] == "Mona Phone"

                    snapshot = json.loads(srv.get_devices_json())
                    assert len(snapshot["devices"]) == 1
                    assert snapshot["devices"][0]["displayName"] == "Mona Phone"
                    assert os.path.exists(scores_file)

                    assert srv.delete_device("12_dev_py1") is True
                    assert len(json.loads(srv.get_devices_json())["devices"]) == 0
                finally:
                    srv.stop_server()
                    assert srv.is_running() is False
            print("EMBEDDED_PY_OK")
        """.trimIndent()

        val proc = ProcessBuilder("python3", "-c", pyTest)
            .redirectErrorStream(true)
            .start()
        val out = proc.inputStream.bufferedReader().readText()
        val exit = proc.waitFor()
        assertEquals("Embedded Python server test failed: $out", 0, exit)
        assertTrue(out.contains("EMBEDDED_PY_OK"))
    }
}
