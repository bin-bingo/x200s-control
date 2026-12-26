package com.x200s.smartgov.control.core

import android.net.LocalServerSocket
import android.net.LocalSocket
import android.net.LocalSocketAddress
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

const val SOCKET_NAME = "x200s_control"

class ProtocolDispatcher(private val engine: SchedulerEngine) {
    fun dispatch(line: String): String {
        var id: Any = JSONObject.NULL
        try {
            val request = JSONObject(line)
            id = request.opt("id") ?: JSONObject.NULL
            val method = request.optString("method").trim()
            if (method.isEmpty()) throw EngineException("BAD_REQUEST", "method 不能为空")
            val params = request.optJSONObject("params") ?: JSONObject()
            val data = engine.handle(method, params)
            return JSONObject().put("id", id).put("ok", true).put("data", data).toString()
        } catch (e: EngineException) {
            return JSONObject().put("id", id).put("ok", false)
                .put("error", JSONObject().put("code", e.code).put("message", e.message)).toString()
        } catch (e: Exception) {
            return JSONObject().put("id", id).put("ok", false)
                .put("error", JSONObject().put("code", "BAD_REQUEST").put("message", e.message ?: "bad request")).toString()
        }
    }
}

class DaemonServer(private val engine: SchedulerEngine) {
    private val running = AtomicBoolean(false)

    fun stop() { running.set(false) }

    fun run() {
        val server = LocalServerSocket(SOCKET_NAME)
        val scheduler = Executors.newSingleThreadScheduledExecutor { r ->
            Thread(r, "x200s-scheduler").apply { isDaemon = true }
        }
        scheduler.scheduleWithFixedDelay({
            try { engine.tick() } catch (t: Throwable) { System.err.println("tick: ${t.message}") }
        }, 0, 1000, TimeUnit.MILLISECONDS)
        running.set(true)
        try {
            while (running.get()) {
                val client = server.accept()
                try { handleClient(client) } catch (_: Exception) { } finally { try { client.close() } catch (_: Exception) { } }
            }
        } finally {
            scheduler.shutdownNow()
            try { server.close() } catch (_: Exception) { }
        }
    }

    private fun handleClient(client: LocalSocket) {
        val reader = BufferedReader(InputStreamReader(client.inputStream))
        val writer = BufferedWriter(OutputStreamWriter(client.outputStream))
        val dispatcher = ProtocolDispatcher(engine)
        var line = reader.readLine()
        while (line != null) {
            writer.write(dispatcher.dispatch(line)); writer.newLine(); writer.flush()
            line = reader.readLine()
        }
    }
}
