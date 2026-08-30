package io.ktor.chat

import io.ktor.http.*
import io.ktor.serialization.kotlinx.KotlinxWebsocketSerializationConverter
import io.ktor.server.application.*
import io.ktor.server.metrics.micrometer.MicrometerMetrics
import io.ktor.server.plugins.*
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.routing.openapi.describe
import io.ktor.server.sse.*
import io.ktor.server.websocket.WebSockets
import io.ktor.util.*
import io.ktor.utils.io.ExperimentalKtorApi
import io.micrometer.core.instrument.binder.jvm.JvmGcMetrics
import io.micrometer.core.instrument.binder.jvm.JvmMemoryMetrics
import io.micrometer.core.instrument.binder.system.ProcessorMetrics
import io.micrometer.prometheusmetrics.PrometheusConfig
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry
import java.util.concurrent.atomic.AtomicInteger

val appMicrometerRegistry = PrometheusMeterRegistry(PrometheusConfig.DEFAULT)

fun Application.rest() {
    install(CORS) {
        allowNonSimpleContentTypes = true
        allowCredentials = true
        allowSameOrigin = true
        anyMethod()
        allowXHttpMethodOverride()

        // Allow headers
        allowHeader(HttpHeaders.Authorization)
        allowHeader(HttpHeaders.Upgrade)
        allowHeader(HttpHeaders.Connection)
        allowHeader("Sec-WebSocket-Key")
        allowHeader("Sec-WebSocket-Version")
        allowHeader("Sec-WebSocket-Extensions")
        allowHeader("Sec-WebSocket-Protocol")
        allowHeader("Sec-WebSocket-Accept") // Important for WebSocket handshake
        allowHeaders { true }
        anyHost()
    }
    install(StatusPages) {
        exception<ConflictingArgumentException> { call, ex ->
            call.respondText(ContentType.Text.Plain, HttpStatusCode.Conflict) {
                ex.message ?: "Duplicate value!"
            }
        }
        exception<IllegalArgumentException> { call, ex ->
            call.respondText(ContentType.Text.Plain, HttpStatusCode.BadRequest) {
                ex.message ?: "Bad input!"
            }
        }
        exception<Exception> { call, ex ->
            this@rest.environment.log.error("Internal server error, returning 500", ex)
            call.respondText(ContentType.Text.Plain, HttpStatusCode.InternalServerError) {
                "Internal error!"
            }
        }
    }
    install(SSE)
    install(WebSockets) {
        contentConverter = KotlinxWebsocketSerializationConverter(signalingCommandsFormat)
    }

    install(MicrometerMetrics) {
        registry = appMicrometerRegistry
        meterBinders = listOf(
            JvmMemoryMetrics(),
            JvmGcMetrics(),
            ProcessorMetrics()
        )
    }

    routing {
        get("/metrics") {
            call.respond(appMicrometerRegistry.scrape())
        }
    }
}

val activeConnections = appMicrometerRegistry.gauge(
    "chat.connections.active",
    AtomicInteger(0)
)
val messageCounter = appMicrometerRegistry.counter("chat.messages.received")

@OptIn(ExperimentalKtorApi::class)
inline fun <reified E : Identifiable<ULong>> Route.restGet(
    repository: Repository<E, ULong>
) {
    get {
        val query = MapQuery.of(call.queryParameters.toMap())
        call.respond(repository.list(query))
    }.describe {
        summary = "Get list of ${E::class.simpleName?.lowercase()}s"
    }
}

@OptIn(ExperimentalKtorApi::class)
inline fun <reified E : Identifiable<ULong>> Route.restMutations(
    repository: Repository<E, ULong>
) {
    post {
        val newEntity = repository.create(call.receive())
        call.respond(newEntity)
    }.describe {
        summary = "Create a ${E::class.simpleName?.lowercase()}"
    }
    put("{id}") {
        val entity = call.receive<E>()
        repository.update(entity)

        call.respond(HttpStatusCode.NoContent)
    }.describe {
        summary = "Update a ${E::class.simpleName?.lowercase()}"
    }
    delete("{id}") {
        val id = call.parameters["id"]?.toULongOrNull()
            ?: throw NotFoundException()
        repository.delete(id)

        call.respond(HttpStatusCode.NoContent)
    }.describe {
        summary = "Delete a ${E::class.simpleName?.lowercase()}"
    }
}
