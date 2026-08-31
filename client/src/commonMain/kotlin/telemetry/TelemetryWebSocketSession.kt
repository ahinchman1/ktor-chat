package io.ktor.chat.client.telemetry

import io.ktor.chat.SignalingCommand
import io.ktor.chat.telemetry.SignalingTelemetry
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.receiveDeserialized
import io.ktor.client.plugins.websocket.sendSerialized
import io.ktor.websocket.DefaultWebSocketSession

class TelemetryWebSocketSession(
    private val delegate: DefaultClientWebSocketSession
) : DefaultWebSocketSession by delegate, SignalingTelemetry() {

    suspend fun sendCommand(command: SignalingCommand) {
        val tracedCommand = traceCommand(command)
        delegate.sendSerialized(tracedCommand)
    }

    suspend fun receiveCommand(): SignalingCommand {
        return delegate.receiveDeserialized()
    }
}
