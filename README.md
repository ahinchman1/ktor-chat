# Ktor Chat

A full-stack example application using:
- Ktor Server / Client
- Compose Multi-platform
- Exposed 

The features presented in the application include:
- Real-time messaging
- Chat room management
- Authentication and user management

## Project Structure

The project consists of the following amper modules:

| module                           | description                                                  |
|----------------------------------|--------------------------------------------------------------|
| [core](core)                     | domain data objects, interfaces, and exceptions              |
| [server / common](server/common) | common server functionality                                  |
| [server / rest](server/rest)     | ktor server REST implementation                              |
| [server / admin](server/admin)   | admin service for making sensitive changes                   |
| [app / common](app/common)       | shared front-end application code                            |
| [app / android](app/android)     | android front-end application                                |
| [app / desktop](app/desktop)     | jvm desktop front-end application                            |
| [db](db)                         | exposed database schema types and repository implementations |
| [client](client)                 | common client library for interacting with the back-end      |

Below is a diagram of how the modules depend on one another:

```mermaid
mindmap
  root((core))
    id(app)
      desktop
      android
    id(server)
      rest
      htmx
      admin
    id{{client}}
    id{{db}}
```

This structure illustrates an [inversion of control](https://en.wikipedia.org/wiki/Inversion_of_control) 
for a full-stack Kotlin application, with a nod to architectures like _Onion_, _Hexagonal_, or _Clean_.

## Running

There are multiple chat client implementations under `./app/*` that can be executed independently 
with a mock environment, or with a server running.

### Running on Android

To run the android client you should specify the valid server url in the [ChatViewModelProvider.kt](app/common/src@android/ktor/chat/vm/ChatViewModelProvider.kt).
Remember: The emulator has its own `localhost`. You can check your local ip using `ifconfig | grep "inet "`.

### Running the Server

Start the REST server:

```bash
./gradlew :server:rest:run
```

The server listens on `http://0.0.0.0:8080`.

### Recording a Perfetto Trace

This project includes a lightweight tracing utility (`server/common/src/main/kotlin/FTrace.kt`) 
that writes Chrome Trace Event JSON to `build/perfetto_trace.json` at the project root.

1. Start the server:
   ```bash
   ./gradlew :server:rest:run
   ```

2. In another terminal, send some requests:
   ```bash
   curl 'http://localhost:8080/messages?room=1'
   curl -X POST 'http://localhost:8080/messages' \
     -H 'Content-Type: application/json' \
     -d '{"text":"hello","room":1,"author":1}'
   ```

3. Stop the server with `Ctrl+C`. This finalizes the trace file.

4. Open `build/perfetto_trace.json` in [ui.perfetto.dev](https://ui.perfetto.dev) to view the timeline.

On Linux hosts with tracefs mounted at `/sys/kernel/tracing/trace_marker`, the same plugin writes 
directly to the kernel ftrace buffer instead of the JSON file.

Here is a list of the commands for running each program:

| application | main source                       | gradle command                  |
|-------------|-----------------------------------|---------------------------------|
| server-rest | `server/rest/src/Application.kt`  | `./gradlew :server:rest:run`    |
| desktop app | `app/desktop/src/main.kt`         | `./gradlew :app:desktop:jvmRun` |
| android app | `app/android/src/MainActivity.kt` |                                 |

### With Docker

If you'd like to run everything in a containerized environment:

First, publish images locally using:
 - `./gradlew :server:rest:publishImageToLocalRegistry`
 - `./gradlew :server:admin:publishImageToLocalRegistry`

Now, you can run docker compose:
```bash
docker compose up
```

## Screenshots

![](docs/chat-desktop.png)
![](docs/chat-phone.png)
