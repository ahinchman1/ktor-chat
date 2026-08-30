package io.ktor.chat.client.telemetry

import io.ktor.chat.SignalingCommand
import io.ktor.chat.trace.generateW3CTraceParent
import io.ktor.chat.trace.withTrace
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.receiveDeserialized
import io.ktor.client.plugins.websocket.sendSerialized
import io.ktor.websocket.DefaultWebSocketSession
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class TelemetryWebSocketSession(
    private val delegate: DefaultClientWebSocketSession
) : DefaultWebSocketSession by delegate {

    suspend fun sendCommand(command: SignalingCommand) {
        val tracedCommand = if (command.trace == null) {
            command.withTrace(generateW3CTraceParent())
        } else {
            command
        }
        delegate.sendSerialized(tracedCommand)
    }

    suspend fun receiveCommand(): SignalingCommand {
        val command = delegate.receiveDeserialized<SignalingCommand>()
        return command
    }
}

@OptIn(ExperimentalUuidApi::class)
private fun generateUUID(): String = Uuid.random().toString()
