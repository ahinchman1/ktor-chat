package io.ktor.chat.telemetry

import io.ktor.chat.SignalingCommand

abstract class SignalingTelemetry {
    protected fun traceCommand(command: SignalingCommand): SignalingCommand {
        return if (command.trace == null) {
            command.withTrace(generateW3CTraceParent())
        } else {
            command
        }
    }
}
