# Architecture

This page explains how Flagon compiles a program and runs it in a page.

## Layers

Each layer talks only to the layer below it.

```text
application JAR, unmodified
        │  compiled ahead of time
lwjgl/lwjgl2 · lwjgl/lwjgl3     org.lwjgl.* APIs
        │
lwjgl/core                        GL and AL state, fixed-function pipeline, GLSL translator, fonts
        │
platform/api                      host contracts: graphics, audio, files, input, network, clock
        │
platform/browser                  WebGL 2, Web Audio, OPFS, DOM events, WebSocket tunnel
platform/webgpu                   optional WebGPU graphics, GLSL to WGSL, the device Vulkan uses
platform/wasi                     headless: WASI preview 1 files, clocks, args and stdio
```

### Rules

1. Only `platform/browser` and its optional `platform/webgpu` use browser APIs, and only `platform/wasi` uses WASI. No other module names `window`, `document` or WebGL.
2. `lwjgl/core` and the LWJGL layers use only `platform/api`. So their tests run on a desktop JVM with recording and in-memory devices: `RecordingGraphicsDevice`, `SilentAudioDevice`, `MemoryFileStore` and `MemoryNetwork`.
3. LWJGL calls are static, such as `Display.create()` and `GL11.glClear()`. At boot, the runtime puts the active `Platform` in `Platforms`, and static code reads it from there.

## Modules

The Gradle modules are in `modules/`. For example, the project `:platform:api` is the folder `modules/platform/api`.

### Runtime

| Module | What it does |
| --- | --- |
| `platform/api` | Defines the host contracts: `Platform`, `GraphicsDevice`, `EsContext`, `DisplaySurface`, `AudioDevice`, `FileStore`, `InputSource`, `Network`, `Clock` and `RuntimeHost`. It also holds the targets of the JDK reroutes. |
| `platform/browser` | Implements `platform/api` in the browser. |
| `platform/webgpu` | Adds an optional WebGPU `EsContext` and its GLSL ES to WGSL compiler. It also hands the same device to `lwjgl/lwjgl3` as a `WebGpu`. See [WebGPU](compatibility.md#webgpu). |
| `platform/wasi` | Implements `platform/api` over WASI with no display, for a [WASI component](packaging.md#wasi). |
| `runtime` | Starts a platform, picks a program, runs it and reports to the host. It installs `System.out`, the URL handlers and shutdown hooks. |
| `lwjgl/core` | Holds the GL and AL state machines, immediate mode, display lists, the fixed-function shader generator, the GLSL translator and the TrueType rasterizer. It has no `org.lwjgl` classes. |
| `lwjgl/lwjgl2` | Provides the LWJGL 2 API. |
| `lwjgl/lwjgl3` | Provides the LWJGL 3 API, the shader compilers and the Vulkan driver over `WebGpu` with its SPIR-V to WGSL compiler. A build step writes `org.lwjgl.vulkan` from the real LWJGL jar. |

### Class libraries

Each one adds JDK classes that TeaVM does not have.

| Module | What it adds |
| --- | --- |
| `toolchain/jdk-classlib` | Java serialization, `RecordComponent`, `Parameter`, `java.lang.management`, `javax.xml.parsers` with a DOM, `java.sql` dates, `javax.naming`, `Collator` and small stubs. |
| `toolchain/time-classlib` | `java.time`, with locale data and zone rules from the page's `Intl`. |
| `toolchain/concurrent-classlib` | `java.util.concurrent` executors, futures, locks and queues on green threads. |
| `toolchain/socket-classlib` | `java.net` sockets and addresses over the socket proxy. |
| `toolchain/http-classlib` | `java.net.http` over the page's `fetch`. |
| `toolchain/nio-classlib` | `FileChannel`, `Selector` and the channel types. |
| `toolchain/awt-classlib` | `Graphics2D` on an `OffscreenCanvas`, `java.awt.geom`, `BufferedImage`, `ImageIO` and an in-page clipboard. |
| `toolchain/crypto-classlib` | Digests, HMAC, PBKDF2, AES, RSA, EC keys, ECDSA and ECDH. |
| `toolchain/sound-classlib` | `javax.sound` types with no devices. |

### Build tools

| Module | What it does |
| --- | --- |
| `toolchain/jdk-shims` | Holds TeaVM class transformers. They send JDK calls that TeaVM lacks to `platform/api`. They also write the class-file facts that TeaVM drops into each reflectable class: generic signatures, record components, parameter names and the default `serialVersionUID`. |
| `toolchain/reflect-policy` | Holds `@Reflectable` and the compiler plugin that decides which classes keep their members. |
| `toolchain/app-entry` | Reads the JARs of a program in `vendor/<name>/` and writes its bundle's entry point. |
| `toolchain/classfile` | Reads constant pools, to tell whether a classpath has every class and method that a class names. |
| `toolchain/resource-pack` | Writes `<bundle>.pack` and `<bundle>.files/`, and re-encodes Vorbis. |
| `toolchain/js-types` | Writes `js/<bundle>.d.ts` from the class files of a bundle's `@JSExport` methods and the JSO types they name. |
| `teavm/core` | Rebuilds `teavm-core` 0.17.0 with fixes to the compiler and the class library. `java.text` and `Locale` read locale data from the page's `Intl` instead of CLDR data in the bundle. |
| `teavm/jso` | Rebuilds `teavm-jso-impl` 0.17.0, so a simple `@JSBody` compiles to backend operations instead of text. |
| `teavm` | Builds `teavm/core` and `teavm/jso` into `dev.jayanpatel.flagon:teavm` before the main build. The TeaVM plugin loads it instead of the stock JARs. |
| `artifacts/flagon` | Publishes the runtime, the platforms, LWJGL and the class libraries as `dev.jayanpatel.flagon:flagon`. |
| `artifacts/toolchain` | Publishes the bundle tools and the TeaVM plugins as `dev.jayanpatel.flagon:toolchain`. |
| `build-logic` | Holds the Gradle convention plugins. `flagon.bundle` applies the published `dev.jayanpatel.flagon.bundle` from `build-logic/bundle-plugin`. |

### Bundles and examples

| Module | What it holds |
| --- | --- |
| `bundles/sandbox` | The self-tests that the browser tests run, and the LWJGL demos. |
| `bundles/pausing` | A program that pauses during class setup, for the coroutine backend. |
| `bundles/wasi` | Headless programs and exports for the WASI component, which `make wasi` runs under wasmtime. |
| `examples/app`, `examples/thirdparty` | Sample LWJGL 2 programs and LWJGL's own LWJGL 3 sample, built against the real LWJGL. |
| `examples/bundle` | The `example` bundle of those programs. |
| `examples/standalone` | A separate build that applies `dev.jayanpatel.flagon.bundle` from the local Maven repository. `make standalone` builds it. |
| `bundles/app` | The build of each program in `vendor/<name>/`, as the project `:vendor:<name>`. |
| `web/playground` | A separate build that compiles javac and TeaVM 0.17 to WebAssembly for the playground. |
| `web` | The site, the bundle loader, the socket proxy and the Playwright tests. |

## Build pipeline

TeaVM compiles the bytecode before the page loads. The page has no JVM, no class loader and no JIT.

```text
bytecode (.class, .jar)
  │
  ├─ jdk-shims         reroute JDK calls, write reflection data
  ├─ reflect-policy    choose what reflection keeps
  ▼
TeaVM (patched 0.17.0)
  ├─ reachability      remove code nothing calls
  ├─ async transform   let threads pause
  │
  ├─► wasm/<name>.wasm   WebAssembly GC, coroutine pauses
  ├─► jspi/<name>.wasm   WebAssembly GC, JSPI pauses
  ├─► js/<name>.js       JavaScript
  └─► wasi/<name>.wasm   WASI preview 2 component, by the wasi task
resources ─► <name>.pack, <name>.files/
```

### Backends

WebAssembly GC keeps Java objects and arrays in the GC heap. When data goes to a browser API, such as a WebGL upload, `JsArrays` copies it out.

JSPI runs the same program without the coroutine rewrite. `WebAssembly.Suspending` parks the whole stack, so the code is smaller and faster.

In the JavaScript backend, Java arrays are typed arrays, so they go to browser APIs without a copy.

WASI is the coroutine build with `flagon.wasi` set. Each JavaScript import that TeaVM would make becomes Java over WASI preview 1, and the module exports the heap's memory. `wasm-tools` embeds the WIT world of the `@Export` methods, and wasmtime's adapter turns preview 1 into preview 2.

### Pausing

Browser APIs are asynchronous, but Java code expects calls to block. TeaVM finds every method that can reach an asynchronous call and rewrites it to save and restore its frame. A virtual call counts as asynchronous if any override can pause. So one override that pauses makes every caller of that method pausable, and the coroutine bundle grows. The JSPI backend skips this rewrite.

## Subsystems

### Graphics

- `GLState` tracks the whole GL state and applies only the differences before each draw.
- `glUseProgram` switches between the fixed-function shaders and the application's shaders.
- Immediate mode, client arrays and display lists go into stream buffers.
- `FixedFunctionPipeline` makes one shader for each mix of lighting, texturing, fog and alpha test in use.
- `GlslTranslator` parses desktop GLSL 1.10 to 3.30 and writes GLSL ES 1.00 or 3.00.
- GL ES calls skip `GLState` and go to the device's `EsContext`. In the browser, it runs on the same WebGL 2 context.
- `platform/webgpu` is an optional second `EsContext` on WebGPU. A Java compiler turns GLSL ES into WGSL, and the context records each frame's passes into one command encoder. A bundle with `webgpu = true` links it in through a TeaVM plugin. The page tries WebGPU first and uses WebGL 2 if it fails.
- Vulkan runs in `lwjgl/lwjgl3` on the `WebGpu` that `Platform.webgpu()` returns. The canvas draws with this same device. Command buffers record in Java and play back into one encoder for each submit. Each pipeline compiles its SPIR-V to WGSL for its layout and keeps one WebGPU pipeline for each mix of dynamic state. `vkQueuePresentKHR` draws the swapchain image into the canvas's back buffer.
- shaderc and spvc share the SPIR-V code in `lwjgl/lwjgl3`. The `glsl` package compiles Vulkan GLSL to SPIR-V. `Reflection` reads resources and layouts, and `Decompiler` writes GLSL 330 from SPIR-V, so a SPIR-V renderer can run on OpenGL.

### Threads

`concurrent-classlib` runs Java threads as green threads on the page's one thread. A thread pauses at I/O, `Thread.sleep`, `Object.wait`, a monitor or lock that another thread holds, and the end of each frame. Code that never pauses blocks the page until it returns.

### Files

`OpfsFileStore` keeps the files in OPFS. `StoreFileSystem` in `platform/api` runs `java.io` on any `FileStore`. It keeps the file tree in memory and replays changes to the store on a writer thread, so no caller waits for a write. Exit waits up to 10 s for queued changes to land. An open file holds the 64 KiB blocks the program touched, and `flush` and `close` write back only the changed ranges. `Opfs` writes ranges through a sync access handle in a worker. In `rwd` and `rws` modes, `RandomAccessFile` writes each change straight to the store.

### Audio

`WebAudioDevice` maps OpenAL buffers and sources to Web Audio nodes, and `ALState` holds the OpenAL state. Each source gets a `PannerNode`. Web Audio removed its own Doppler effect, so Flagon sets the playback rate instead.

### Network

`ProxyNetwork` opens one WebSocket to the socket proxy for each connection, and `NetworkSocket` gives `java.net.Socket` its stream. For `https` URLs, the proxy makes the TLS connection, through a `URLStreamHandlerFactory` that the runtime installs.

### Input

DOM events go into bounded queues, and `Frames.awaitNextFrame()` empties them once per frame. Keys come from `KeyboardEvent.code`. Mouse Y is flipped to match GL's origin.

## Reflection policy

The compiler removes members that no code calls directly. These settings keep them:

| Need | Setting | What it keeps |
| --- | --- | --- |
| Class identity | none | `getClass`, `isInstance`, `cast`, `forName` for kept classes. |
| Members of a class | `@Reflectable`, `flagon.reflect.classes` | Fields, methods, constructors and their metadata. |
| Members in `vendor/` | `vendor/<name>/reflect.txt` | Adds its globs to `flagon.reflect.classes`. |
| Proxies | `flagon.reflect.proxies` | A proxy class made at compile time. |
| Constructors in `vendor/` | `META-INF/flagon/constructed.txt` | Constructors of the classes the JARs name by a literal, a string, a resource or a field type. `-Pflagon.app.reflect` narrows them. |
| Classpath scans | `flagon.preserve`, `vendor/<name>/preserve.txt` | Classes that only a scan names. |
| Metadata in `vendor/` | `META-INF/native-image/**/reflect-config.json` | The members it lists. `make app` writes them to `META-INF/flagon/reflected.txt`. |
| Log4j plugins in `vendor/` | `@Plugin` | The class and its static factories, in `META-INF/flagon/preserved.txt`. |
| Serialization | `Serializable`, `flagon.reflect.serializable`, `vendor/<name>/serial.txt` | Fields, the serial methods and a constructor that skips the serializable ones. An enum keeps none, because it is stored by name. |

The page has no bytecode, so transform the JARs before the build.

## Host bridge

The page sets `window.__flagonHost` before it starts a bundle, and the runtime reports to it:

```ts
interface HostBridge {
  log(level: string, text: string): void;
  catalog(ids: string[], descriptions: string[]): void;
  status(phase: string, detail: string): void;
  ready(): void;
  exited(code: number): void;
  fatal(phase: string, message: string, stack: string): void;
}
```

| Call | When |
| --- | --- |
| `log` | Each console line. `level` is `DEBUG`, `INFO`, `WARN` or `ERROR`. |
| `catalog` | At boot, with the list of the bundle's programs. |
| `status` | At each phase: `platform`, `select` and `program`. |
| `ready` | Just before the program's `main`. |
| `exited` | When the program ends or calls `System.exit`. |
| `fatal` | When a phase throws. |

If `window.__flagonHost` is not set, the runtime writes to `console`.
