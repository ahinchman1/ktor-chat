package io.ktor.chat.telemetry

import io.ktor.chat.IceExchange
import io.ktor.chat.JoinCall
import io.ktor.chat.LeaveCall
import io.ktor.chat.OngoingCall
import io.ktor.chat.PickUpCall
import io.ktor.chat.Reconnect
import io.ktor.chat.SdpAnswer
import io.ktor.chat.SignalingCommand
import kotlin.random.Random

fun generateW3CTraceParent(
    sampled: Boolean = true,
): String {
    val version = "00"
    val traceId = randomHex(16)
    val parentId = randomHex(8)
    val flags = if (sampled) "01" else "00"

    return "$version-$traceId-$parentId-$flags"
}

private fun randomHex(byteCount: Int): String {
    val bytes = Random.nextBytes(byteCount)
    val hexChars = "0123456789abcdef"
    val result = CharArray(byteCount * 2)
    for (i in 0 until byteCount) {
        val v = bytes[i].toInt() and 0xFF
        result[i * 2] = hexChars[v ushr 4]
        result[i * 2 + 1] = hexChars[v and 0x0F]
    }
    return result.concatToString()
}

fun SignalingCommand.withTrace(traceParent: String): SignalingCommand {
    val envelope = TraceEnvelope(traceParent = traceParent)
    return when (this) {
        is OngoingCall -> copy(trace = envelope)
        is JoinCall -> copy(trace = envelope)
        is PickUpCall -> copy(trace = envelope)
        is SdpAnswer -> copy(trace = envelope)
        is IceExchange -> copy(trace = envelope)
        is LeaveCall -> copy(trace = envelope)
        is Reconnect -> copy(trace = envelope)
    }
}