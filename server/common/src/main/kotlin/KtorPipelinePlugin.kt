package io.ktor.chat

import io.ktor.server.application.createApplicationPlugin
import io.ktor.server.request.*

val FtracePlugin = createApplicationPlugin(name = "FtracePlugin") {
    onCall { call ->
        val uri = call.request.uri
        val method = call.request.httpMethod.value
        Ftrace.begin("Ktor: $method $uri")
    }

    onCallRespond { call ->
        Ftrace.end()
    }
}