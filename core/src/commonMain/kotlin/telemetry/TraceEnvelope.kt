package io.ktor.chat.telemetry

import kotlinx.serialization.Serializable

@Serializable
data class TraceEnvelope(
    val traceParent: String? = null,
    val traceState: String? = null,
)