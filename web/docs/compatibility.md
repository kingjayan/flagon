# Compatibility

This page lists what desktop Java and LWJGL code can do in a browser. CI runs the self-tests on every backend in Chromium and Firefox.

## Backends

Every build makes three bundles, and the page picks one when it loads.

| Backend | Browsers | Notes |
| --- | --- | --- |
| WebAssembly GC with JSPI | Chrome 137+ | Pauses the WebAssembly stack. It is the smallest and fastest. |
| WebAssembly GC | Chrome 119+, Firefox 120+, Safari 18.2+ | Pauses through a coroutine rewrite. |
| JavaScript | All others | Java arrays are typed arrays. |

Every bundle compiles in TeaVM's strict mode. So a null dereference throws `NullPointerException`, and a bad index throws `ArrayIndexOutOfBoundsException`.

## Platform services

| Area | Browser API | Behavior |
| --- | --- | --- |
| Wall clock | `Date.now()` | Millisecond resolution. |
| Monotonic clock | `performance.now()` | The browser clamps the resolution. |
| `System.out`, `System.err` | `console` | Line-buffered, and also sent to the host page. |
| Files | Origin Private File System | Kept for each origin across visits. See [Files](#files). |
| Threads | none | Green threads that share one core. See [Threads](#threads). |
| Bundle workers | Web Workers | `dev.jayanpatel.flagon.platform.workers` runs a catalog program on another core and sends it messages. See [Threads](#threads). |
| Sockets, HTTP | WebSocket | Through the socket proxy. See [Networking](#networking). |
| `java.net.http` | `fetch` | The page's CORS rules apply. See [Networking](#networking). |
| Graphics | WebGL 2, or optionally WebGPU | Desktop GL 1.1 to 3.3, plus Vulkan 1.3 on WebGPU. See [OpenGL](#opengl), [WebGPU](#webgpu) and [Vulkan](#vulkan). |
| Audio | Web Audio | OpenAL 1.1. See [Audio](#audio). |
| Input | DOM events, Pointer Lock | Keyboard, mouse, wheel and one touch point. |
| Web APIs | WebCodecs, WebTransport, WebRTC, Web Bluetooth, WebUSB, IndexedDB | Bindings in `platform/web`. Firefox has no Web Bluetooth or WebUSB, so there `get()` returns null. See the [API reference](api.md#web-api-bindings). |

## Java runtime

### Not supported

- Loading classes at run time. The page has no bytecode, so `ClassLoader.defineClass` cannot work, and neither can runtime ASM or the Mixin, Forge and Fabric loaders. Transform the JARs before the build.
- Processes and native code. `Runtime.exec`, `System.loadLibrary` and `System.load` throw `UnsupportedOperationException`.
- Method handle combinators and var handles. `Lookup.findStatic`, `findVirtual`, `findConstructor` and `unreflect` work for members that keep [reflection](#reflection) data, and `invoke`, `invokeExact` and `invokeWithArguments` call them. Combinators such as `insertArguments`, and `VarHandle` access, throw `UnsupportedOperationException`. `Class.forName` does not find `MethodHandle`, `MethodHandles` or `VarHandle`, so libraries that check for them use their fallback.
- Listening sockets and UDP. `ServerSocket`, `DatagramSocket` and `MulticastSocket` throw.
- Parallel CPU work on shared memory. Threads take turns on one core. A bundle worker runs on another core, but it shares no heap and talks only through messages.

### Reflection

The compiler removes every member that code does not call directly. By default, this still works:

- `Class.forName`, `isInstance`, `getSuperclass`, `getInterfaces` and `cast` work for every kept class.
- `getDeclaredFields`, `getDeclaredMethods`, `getDeclaredConstructors` and their public forms return empty arrays instead of throwing.
- `isRecord`, `getPackageName`, `arrayType`, `componentType`, `descriptorString`, `getAnnotationsByType` and `isAnonymousClass` work.
- Typed `Field` and `Array` reads and writes, such as `getInt` and `setLong`, widen values as the JVM does.
- Subclasses of Guava `TypeCapture`, Gson `TypeToken`, Jackson `TypeReference` and Netty's typed handlers, such as `MessageToByteEncoder`, keep their generic superclass.

To keep a class's fields, methods and constructors, opt it in. Either annotate it with `@Reflectable` from `toolchain/reflect-policy`, or name it in `reflectClasses` for a bundle module or in the program's `reflect.txt` in `vendor/<name>/`.

An opted-in class also keeps:

- Its generic superclass, interfaces and type variable bounds.
- Its record components and permitted subclasses.
- Its enclosing method or constructor, if the enclosing class is opted in too.
- Annotation member defaults and `Method.isDefault`.
- Parameter names if the class was compiled with `-parameters`. If not, the names are `arg0`, `arg1` and so on.

These settings keep more:

| Setting | What it keeps |
| --- | --- |
| `reflectProxies` | A proxy class for each matching interface, for `Proxy.newProxyInstance`. |
| `reflectConverted` | `valueOf(String)` and the `(String)` constructor, which option parsers call. |
| `flagon.preserve`, `vendor/<name>/preserve.txt` | Classes that only a classpath scan names. |
| GraalVM `reflect-config.json` or `reachability-metadata.json` in a JAR | The classes, fields, methods and constructors it lists. `make app` skips JDK classes and entries with a condition. |
| Log4j `@Plugin` | The class by name and its static methods, for Log4j versions with no GraalVM metadata. |

If a reflective call needs a removed member, the log names the class to opt in.

### Serialization

`ObjectOutputStream` and `ObjectInputStream` use the JVM's stream format, protocol version 2. For the same objects, the browser writes the same bytes as the JVM, and it reads streams that the JVM wrote.

The build keeps every `Serializable` class of yours and can find it by name. To keep fewer, use `reflectSerializable` or `vendor/<name>/serial.txt`, but leave out only classes that no stream holds. The build computes the default `serialVersionUID` from the class file.

These features work: `writeObject`, `readObject`, `readObjectNoData`, `writeReplace`, `readResolve`, `Externalizable`, records, enums, arrays, `serialPersistentFields`, `putFields`, `readFields` and `registerValidation`.

These JDK classes serialize: boxed primitives, `String`, `ArrayList`, `LinkedList`, `ArrayDeque`, `HashMap`, `LinkedHashMap`, `HashSet`, `LinkedHashSet`, `TreeMap`, `TreeSet`, `Date`, `UUID`, `List.of`, `Set.of`, `Map.of`, the empty, singleton and unmodifiable wrappers from `Collections`, `StackTraceElement`, and `Throwable` with its common subclasses. Other JDK classes throw `NotSerializableException`.

Some limits remain. Proxy classes do not serialize. `HashMap` writes a bucket count based on its size, not its history. A `LinkedHashMap` in access order reads back in insertion order.

### Resources

The build puts every non-class file from the JARs into `<bundle>.pack`, gzipped. The page streams the pack along with the bundle and keeps it in Cache Storage.

- `getResourceAsStream` reads from the pack. `Class.getResourceAsStream` looks up a relative name next to the class.
- `getResource` returns a `flagon:` URL for a file in the pack, and `null` for other names. `openStream` on the URL reads the file. `Path.of(url.toURI())` gives a path in a read-only file system over the pack.
- `getResources` returns at most one URL. A bundle holds one copy of each name, taken from the first JAR. The exceptions are `META-INF/services` lists and Log4j `Log4j2Plugins.dat` caches: the build merges these from every JAR into one file.
- Files of `apartFrom` size or larger, and files named in `vendor/<name>/apart.txt`, load in the background after the program starts, smallest first. Reading one before it arrives throws `IOException`. Reads never wait, because the reader may hold a lock. The page keeps up to 64 MiB of them in memory and the rest in Cache Storage. A file read before it is back in memory throws too. On later visits, cached files read in the first minute of the last visit are ready before the program starts.

### JDK shims

These JDK calls behave differently in a browser:

| API | Behavior |
| --- | --- |
| `Runtime.maxMemory()` | 512 MB. |
| `Runtime.availableProcessors()` | The browser's `navigator.hardwareConcurrency`. |
| `System.exit`, `Runtime.exit` | Run the shutdown hooks, then stop the program. |
| `Runtime.halt` | Stops the program without running the hooks. |
| Shutdown hooks | Run on exit, but not when the tab closes or reloads. |
| `ManagementFactory` | Reports uptime, start time and heap use from the runtime. |
| `new UUID(long, long)`, `UUID.fromString` | Work. |
| `Class.isAnonymousClass` | Returns true if the name after the last `$` is all digits. |
| `FileChannel.open`, `Files.newByteChannel` | Seek, read and write the file. `map` throws. Every lock is granted. |
| `getChannel` on file streams and `RandomAccessFile` | Throws `UnsupportedCapabilityException`. |
| `Charset.isSupported` | Returns true for the charsets that TeaVM includes. |
| `HexFormat` | Works. |
| Static initializers | As on the JVM, a class's static initializer first initializes its superclass, and an exception from it throws `ExceptionInInitializerError`. |

### Class libraries

| Area | Supported | Not supported |
| --- | --- | --- |
| `java.security`, `javax.crypto` | `MessageDigest` MD5, SHA-1, SHA-256, SHA-384 and SHA-512. `Mac` HMAC over each. `SecretKeyFactory` `PBKDF2WithHmac*`. `Cipher` `AES/CFB8/NoPadding` and `RSA/ECB/PKCS1Padding`. `Signature` SHA-1 and SHA-2 with RSA or ECDSA. `KeyAgreement` ECDH. RSA and EC (secp256r1, secp384r1, secp521r1) keys from `KeyPairGenerator` and `KeyFactory`, with X.509 and PKCS#8 encodings. `KeyGenerator` AES. | Other algorithms throw `NoSuchAlgorithmException`. No `KeyStore`. EC math is not constant-time. |
| `java.awt`, `java.awt.geom` | `Graphics2D` on a `BufferedImage`, drawn on an `OffscreenCanvas`, with shapes, text, transforms, clips, `BasicStroke` and `AlphaComposite`. Java draws opaque fills, thin straight lines and unscaled copies itself, so they match the JDK pixel for pixel. Logical fonts map to the browser's `sans-serif`, `serif` and `monospace`. The `geom` shapes, `Path2D` and `AffineTransform` work. | Aliased canvas drawing, since shapes and text are always antialiased. Paints other than `Color`. `Area`, `Arc2D`, `GlyphVector` and XOR mode. Windows. |
| `java.awt.image`, `javax.imageio` | `BufferedImage` with the integer, byte and gray types. `ImageIO` reads PNG in Java, and JPEG, GIF, BMP and WebP with the browser. It writes PNG. | Writing other formats. `ImageReader` and `ImageWriter`. |
| `java.awt.datatransfer` | A clipboard inside the page. | The system clipboard. |
| `java.nio.channels` | `FileChannel`. `Selector.open()` with no keys, where `select` waits for its timeout or `wakeup`. That is enough for a Netty event loop to run tasks and local channels. | `SocketChannel`, `ServerSocketChannel`, `DatagramChannel`. |
| `java.nio.file` | The `jar` provider opens and creates zip files as file systems. The `flagon` provider reads the resource pack. A zip file loads into memory and is written back on `close()`. | Symbolic links, file stores, watch services. |
| `javax.sound.midi` | The types. | Any device. `MidiSystem` throws `MidiUnavailableException`. |
| `javax.xml.parsers`, `org.w3c.dom` | `DocumentBuilder` parses XML into a DOM. | Schema validation, XSLT. |
| `java.sql` | `Date`, `Time`, `Timestamp`. | JDBC. |
| `java.text`, `java.util.Locale` | `NumberFormat`, `DecimalFormat`, `DateFormat`, `SimpleDateFormat`, `DateFormatSymbols`, `Collator`, and locale and currency names, using the page's `Intl` data for each locale. | `RuleBasedCollator`, `BreakIterator`, `Normalizer`. A `CollationKey` compares correctly, but its bytes do not sort. |
| `java.time` | `LocalDate`, `LocalTime`, `LocalDateTime`, `Instant`, `Duration`, `Period`, `ZonedDateTime`, `OffsetDateTime`, `Year`, `YearMonth`, `Clock`, and `ZoneId` with the page's zone rules. `DateTimeFormatter` with the ISO formats, patterns and localized styles. The `ChronoField` and `ChronoUnit` fields and units, and `TemporalAdjusters`. | Other calendars, week fields, `MonthDay`, `OffsetTime`, `DateTimeFormatterBuilder`, `ZoneId.getAvailableZoneIds`. |
| `javax.naming` | The types. | Every lookup throws `NameNotFoundException`. |

## Files

`java.io` works on the Origin Private File System (OPFS).

- In a private window, or if OPFS refuses access, files stay in memory for the session.
- Only the first look at a folder and the first read of a file wait for OPFS. After that, up to 8 MiB of recently used files of 64 KiB or less stay in memory.
- Writes, deletes and renames return right away, and a background thread applies them to OPFS in order. A rename moves the file in OPFS without copying it.
- A failed save stays in memory and retries. The error goes to the console.
- A file of 64 KiB or less loads when it opens. Larger files load in blocks as a program reads them.
- A save writes only the changed ranges of a large file. A worker writes them in place, or the browser copies the file first if it has no sync access handles.
- Streams write on `flush()` and `close()`.
- `RandomAccessFile` writes on `close()`, or on every write in `rwd` and `rws` modes.
- Changes from another tab on the same origin show up after a reload.

### Shipped files

Folders next to the JARs, such as `vendor/<name>/assets/`, ship as read-only files under `/`.

- Reading them never touches OPFS.
- A program can add files to a shipped folder, but it cannot replace a shipped file.
- A shipped `defaults/<path>` is copied to a writable `/<path>` once, unless the program already saved one.
- A file that loads after start opens right away, but reads throw `IOException` until it arrives.

## Networking

Each socket goes over a WebSocket to the socket proxy, and the proxy opens the TCP or TLS connection.

```text
green thread  ──WebSocket──>  socket proxy  ──TCP/TLS──>  server
```

| API | Behavior |
| --- | --- |
| `Socket` | Works through the proxy. Small writes are held until `flush()`, a read, or the end of the current task, then sent as one message. |
| `URL`, `HttpURLConnection` | Work through the proxy. |
| `HttpsURLConnection` | The proxy makes the TLS connection, so casts to `javax.net.ssl.HttpsURLConnection` and certificate pinning do not work. |
| `Socket.setSoTimeout` | Stores the value, but reads still wait for data. |
| `InetAddress.getByName` | Returns an unresolved address, and the proxy resolves the name. |
| `ServerSocket` | Throws, because a page cannot listen. |
| `DatagramSocket`, `MulticastSocket` | Throw, because the transport carries only streams. |

To run a proxy, see [Socket proxy](packaging.md#socket-proxy).

### java.net.http

`HttpClient` sends each request with the page's `fetch` instead of the socket proxy. `send` pauses the calling green thread. `sendAsync` runs `send` on the client's executor, or on a new thread if it has none.

| API | Behavior |
| --- | --- |
| Cross-origin requests | The server must allow them with CORS headers. |
| `Redirect.NEVER`, the default | A redirect throws `IOException`, because the browser hides where it points. Use `NORMAL` or `ALWAYS` to follow it. |
| Request headers | The browser drops the ones it forbids, such as `Cookie`. |
| `timeout`, `connectTimeout` | Cover the wait for the response headers only. |
| Response bodies | Arrive in full before a body handler sees them, so `ofInputStream` reads from memory. |
| `version()` of a response | Always `HTTP_1_1`, since the browser does not say. |
| Cookies, proxies, TLS settings | The browser handles them. The builder has no `cookieHandler`, `proxy`, `sslContext` or `sslParameters`. |
| `close`, `shutdownNow` | Stop new requests, but requests already sent still finish. |
| `WebSocket` | Not supported. |

## Threads

Java threads are green threads on the page's single thread. You get concurrency, but no parallelism. Workers on a cross-origin isolated page can share linear memory and atomics. They cannot share WebAssembly GC objects, though, and every Java object is one. So no two threads ever run at once. A thread yields when it waits, and code that never waits blocks the page until it returns. The main thread draws frames, so it goes first: another thread that holds no monitor and runs no static initializer gives way at its next `synchronized` block after three times the main thread's last turn, between 16 and 150 ms. The shell logs a warning if the page stays blocked for more than 1 s.

For parallel work, `Platforms.get().workers().spawn(program)` starts the bundle again in a Web Worker and runs that catalog program there. The two sides send text and bytes over a `Channel`. A worker has no display and no audio output. See [the API reference](api.md#devjayanpatelflagonplatformworkers).

| API | Behavior |
| --- | --- |
| `Thread.sleep`, `Object.wait`, `notify` | Pause the green thread and yield. |
| `synchronized` | Pauses the thread while another thread holds the monitor. |
| `Executors.newFixedThreadPool(n)` | Makes `n` green threads that share one queue. |
| `Executors.newCachedThreadPool()` | Makes a fixed pool of `availableProcessors()` threads. |
| `Executors.newWorkStealingPool()` | Makes a `ForkJoinPool`. |
| `ScheduledThreadPoolExecutor` | Works. |
| `ExecutorService.close()` | Works in try-with-resources, although an executor is not an `AutoCloseable`. |
| `ForkJoinPool`, `RecursiveTask`, `RecursiveAction`, `CountedCompleter` | Work, with `commonPool()`. If a worker joins a task that no thread has started, it runs the task itself. A worker that runs tasks back to back gives other threads a turn in the same way. |
| `CompletableFuture` | The whole `CompletionStage` API, plus `orTimeout`, `completeOnTimeout` and `delayedExecutor`. Failures are wrapped in `CompletionException`, as on the JVM. |
| `ReentrantLock`, `Condition`, `Semaphore`, `CountDownLatch` | Pause the thread while it is blocked. |
| `CyclicBarrier`, `Phaser`, `Exchanger` | Work, with timeouts and tiered phasers. |
| `ReentrantReadWriteLock` | Works. Taking the write lock while holding the read lock throws `IllegalStateException`. |
| `StampedLock` | Works, with optimistic reads and stamp conversion. |
| `ConcurrentHashMap`, `ConcurrentSkipListMap`, `ConcurrentSkipListSet`, atomics | Work. Iterators over the skip-list types walk a snapshot. |
| `ConcurrentLinkedQueue`, `LinkedBlockingQueue`, `PriorityBlockingQueue`, `DelayQueue` | Work. |

The `java.util.concurrent` self-test prints the same output in the browser as on the JVM.

## WASI

A [WASI component](packaging.md#wasi) runs without a display in a WASI preview 2 host. wasmtime 51 or later runs it with `-W gc=y,function-references=y,exceptions=y`.

| Area | Behavior |
| --- | --- |
| Arguments | The first one picks the program, and the program gets the rest. |
| `System.out`, `System.err` | Write to stdout and stderr as UTF-8. |
| Clocks, `Thread.sleep` | Use WASI clocks. If every thread sleeps, the component blocks. |
| Threads | Green threads on one core, as in a page. |
| Files | `java.io` works under the first preopened directory, which becomes `/`. With no preopened directory, files stay in memory until exit. |
| Exit status | `System.exit` runs the shutdown hooks. Preview 2 only reports success or failure, so any status other than 0 exits with 1. |
| `@Export` methods | Become functions of the component. They take and return only primitives. |
| Exceptions | Print their class and message, without a stack trace. |
| Sockets | A connection throws `NetworkException`. |
| Display, `java.net.http`, `java.awt` drawing, bundle workers | Throw `UnsupportedCapabilityException`. `ImageIO` throws `IOException`. |
| Audio | Plays with no sound. |
| Locale data | Every locale uses en-US, and every zone is UTC. |

## LWJGL

| Module | What it provides |
| --- | --- |
| `lwjgl/lwjgl2` | `Display`, `GL11` to `GL21` and `GL11C` to `GL21C`, the common ARB and EXT extensions, `Keyboard`, `Mouse`, OpenAL, `BufferUtils`, `GLU`, `util.vector` and `WaveData`. |
| `lwjgl/lwjgl3` | `GLFW` with its callbacks, `GL30` to `GL33` and `GL30C` to `GL33C`, `GLES20`, `GLES30`, `GLES`, `GLESCapabilities`, `MemoryUtil`, `MemoryStack`, `PointerBuffer`, FreeType, SDL3, STB, shaderc, SPIRV-Cross, and Vulkan 1.3 with `KHRSurface`, `KHRSwapchain`, `GLFWVulkan`, `SDLVulkan` and VMA. |

`lwjgl/lwjgl3` includes `lwjgl/lwjgl2`. If LWJGL 2 and LWJGL 3 both have a class with the same name, it lives in `lwjgl/lwjgl2` and has both forms. For example, `ALC10` takes either an `ALCdevice` or a `long` handle, and `GL20` has both `glUniformMatrix4` and `glUniformMatrix4fv`.

The GL classes inherit in a single chain: `GL11C`, `GL11`, `GL12C`, `GL12` and so on up to `GL33`. As in LWJGL 3, each class can reach the calls of the versions before it, so `GL33.glClear` works.

### Display

- `Display.update()` and `glfwSwapBuffers()` copy the frame to the canvas, then wait for `requestAnimationFrame`. Drawing goes to a back buffer, so a half-drawn frame never shows.
- `Display.sync(fps)` waits between frames to hold the rate.
- `Display.setIcon` and `glfwSetWindowPos` do nothing, because the page controls the tab icon and the canvas position.

### SDL3

- `org.lwjgl.sdl` windows share the canvas, and the newest window gets input. `SDL_PollEvent` returns window, keyboard, text, mouse and wheel events.
- `SDL_ShowMessageBox` writes to stderr and picks the first button. `SDL_OpenURL` fails. The clipboard holds text, and only inside the page.

### STB

- `stbi_load_from_memory` reads PNG. Other formats fail, and `stbi_failure_reason` says why.
- `stbir_resize_uint8_linear` resizes with bilinear filtering, and `stbi_write_png_to_func` writes PNG.

## OpenGL

Flagon runs desktop GL 1.1 to 3.3 on WebGL 2.

| Feature | Support | Details |
| --- | --- | --- |
| Immediate mode | Yes | Each `glBegin`/`glEnd` block goes after the previous one in a stream buffer, so a draw never waits for the one before it. |
| `GL_QUADS` | Unindexed only | Drawn as pairs of triangles. Indexed quads throw, because Flagon does not rewrite the caller's index buffer. |
| Client arrays | Yes | Copied into buffers before the draw. Arrays interleaved in one buffer share one upload. Indices in client memory also go through a buffer. |
| Display lists | Yes | `glGenLists`, `glNewList`, `glCallList` and `glDeleteLists`. The blocks of a list share one buffer for each vertex layout. |
| Lighting | Yes | 8 lights in eye space. Lighting is one-sided, so back faces use the front material. `glColorMaterial` can track any one material. |
| Matrix stacks | Yes | `GL_MODELVIEW`, `GL_PROJECTION`, and one `GL_TEXTURE` stack for each unit. |
| Texture environment | Yes | `GL_MODULATE`, `GL_REPLACE`, `GL_ADD`, `GL_DECAL`, `GL_BLEND`, and `GL_COMBINE` without `GL_DOT3`. |
| Texture coordinate generation | Partly | Object linear, eye linear and sphere map for S, T, R and Q. `GL_NORMAL_MAP` and `GL_REFLECTION_MAP` throw. |
| Flat shading | Yes | Uses the last vertex's color, as GL does. |
| Fog, alpha test | Yes | Handled in the generated shaders. |
| Logic ops | No effect | WebGL has no logic op stage. Flagon keeps the state, but draws use `GL_COPY`. |
| Seamless cube maps, program point size, debug output | Fixed | WebGL has no switch for them. Flagon keeps the state, but cube maps are always seamless, `gl_PointSize` always applies, and no debug messages come. |
| Polygon modes | `GL_FILL` only | No wireframe or point mode. |
| Textures | Yes | `GL_TEXTURE_2D` and cube maps. Byte color formats convert to RGBA, and other formats must be valid in OpenGL ES 3.0. `GL_TEXTURE_COMPARE_MODE` works on depth textures. `GL_TEXTURE_LOD_BIAS` has no effect. |
| Texture buffers | Yes | `glTexBuffer` copies the buffer into a 2D texture, so call it again after the buffer changes. |
| Mipmaps | Yes | Made with `glGenerateMipmap`. Every minification filter works. |
| Framebuffers | Yes | Several colour attachments with `glDrawBuffers`, `glReadBuffer`, `glBlitFramebuffer` and `glClearBuffer`. `gl_FragData` becomes an output array. |
| Uniform blocks, samplers | Yes | |
| Queries, fences | Yes | `glGetQueryObjectui(GL_QUERY_RESULT)` and `glClientWaitSync` let the page keep running until WebGL answers, which happens between frames. |
| Buffer mapping | A copy | `glMapBuffer` and `glMapBufferRange` return a copy. Writes reach the buffer at `glFlushMappedBufferRange` or `glUnmapBuffer`. |
| GLSL 1.10 to 3.30 | Translated | See [Shaders](#shaders). |
| GLSL above 3.30 | No | Throws `UnsupportedOperationException`. |

### Shaders

The translator rewrites desktop GLSL for WebGL 2:

- A shader with `#version` becomes GLSL ES 3.00, and one without becomes GLSL ES 1.00.
- A fragment output array that takes a variable index becomes a plain array, copied to the output after `main`.
- Names that ES 3.00 reserves, such as `sample`, get a `flagon_` prefix.
- Integer literals in float math become float literals.
- A constant uniform initializer is set after the program links.
- Fixed-function built-ins work. The matrices, such as `gl_ModelViewMatrix`, become uniforms, and `gl_Vertex`, `gl_Color`, `gl_Normal` and `gl_MultiTexCoord*` become attributes.
- If a program has only one stage, Flagon generates the other one.

## OpenGL ES

LWJGL 3's `GLES20` and `GLES30` provide GL ES 2.0 and 3.0. WebGL 2 is GL ES 3.0, so each call goes straight to it.

- Shaders in GLSL ES 1.00 and 3.00 compile as written.
- `GLESCapabilities` reports GL ES 3.0 and the WebGL 2 extensions it maps, such as `GL_EXT_color_buffer_float`. GL ES 3.1 and 3.2 are not available.
- Client arrays and client indices are copied into buffers before each draw. With no buffer bound, a `long` pointer is an address.
- `glMapBufferRange` returns a copy. Writes reach the buffer at `glFlushMappedBufferRange` or `glUnmapBuffer`.
- `glGetQueryObjectui(GL_QUERY_RESULT)` and `glClientWaitSync` let the page keep running until WebGL answers. WebGL only answers between frames.
- Shader and program binaries are not supported. `glShaderBinary` and `glProgramBinary` raise `GL_INVALID_ENUM`.
- A program can use GL ES or desktop GL, but not both.

## WebGPU

A bundle built with `webgpu = true` draws with WebGPU if the browser has it, and with WebGL 2 if not. To force WebGL 2, open the page with `?gpu=webgl`. WebGPU follows the same GL ES 3.0 contract as WebGL 2, so desktop GL and GL ES programs need no changes.

- GLSL ES 1.00 and 3.00 compile to WGSL in Java, at `glCompileShader` and `glLinkProgram`. Compile and link errors go to the info logs, as on WebGL.
- Triangle fans, line loops, byte indices, wide points and vertex formats that WebGPU lacks all work. A draw that needs them reads its vertices from storage buffers in the vertex shader.
- Transform feedback runs as a compute pass, and occlusion queries use WebGPU occlusion query sets.
- Integer textures, shadow samplers, texture arrays, 3D textures, multiple render targets, `glBlitFramebuffer`, `glCopyTexImage2D` and `glGenerateMipmap` work.
- Reads such as `glReadPixels`, `glGetBufferSubData` and `GL_QUERY_RESULT` let the page keep running until the GPU answers, as on WebGL.

These gaps remain:

- On shadow samplers, `textureLod` and `textureGrad` sample level 0 or use the implicit level.
- Strips that read their vertices from storage buffers ignore primitive restart.
- Each stage can have at most 10 uniform blocks.
- A struct that holds a sampler cannot be a function parameter.
- `glCopyTexImage2D` cannot write snorm or `GL_RGB9_E5` textures.

## Vulkan

A bundle built with `webgpu = true` runs Vulkan 1.3 on WebGPU. Without a WebGPU device, or with `?gpu=webgl`, `org.lwjgl.vulkan` acts like a loader with no driver. `glfwVulkanSupported()` returns false and `vkCreateInstance` returns `VK_ERROR_INCOMPATIBLE_DRIVER`, so the program can fall back to OpenGL.

- `VK10` to `VK13`, `KHRSurface`, `KHRSwapchain` and their structs match LWJGL 3.4.3, including the `KHR` and `EXT` aliases of core structs and `VkPhysicalDeviceMultiDrawPropertiesEXT`. The build writes them from the real jar. Structs keep the C layout in memory, so `pNext` chains, `create(address)` and `SIZEOF` work.
- There is one physical device with one queue for graphics, compute and transfer. The instance extensions are `VK_KHR_surface`, `VK_KHR_get_physical_device_properties2` and `VK_KHR_portability_enumeration`. The device extension is `VK_KHR_swapchain`. There are no layers.
- `glfwCreateWindowSurface` makes a surface on the page's canvas. The swapchain has 2 or 3 images and uses FIFO presentation. `vkQueuePresentKHR` shows the image at the next animation frame, and returns `VK_SUBOPTIMAL_KHR` after the canvas changes size.
- When a pipeline is made, Java compiles its SPIR-V to WGSL. This covers vertex, fragment and compute shaders, `GLSL.std.450`, push constants, specialization constants, atomics and input attachments.
- Command buffers record in Java and play back into WebGPU at `vkQueueSubmit`. Render passes with subpasses and resolve attachments, dynamic rendering, dynamic state, copies, blits, clears, occlusion queries, secondary command buffers, fences, events and timeline semaphores all work. Barriers and image layouts do nothing.
- Memory type 0 is device-local. Types 1 to 3 are host-visible and coherent. Host writes to mapped memory reach the GPU at the next submit. GPU writes to host-visible buffers come back once a fence, `vkQueueWaitIdle` or `vkDeviceWaitIdle` reports the work as done.
- `vkWaitForFences`, `vkQueueWaitIdle` and `VK_QUERY_RESULT_WAIT_BIT` let the page keep running until the GPU answers.

These gaps remain:

- No geometry or tessellation shaders, sparse resources, texel buffers, descriptor arrays, wide lines, non-fill polygon modes, depth bounds, triangle fans or pipeline statistics. `VkPhysicalDeviceFeatures` reports them as false.
- Push constants use a bind group of their own, so a pipeline layout can have at most `maxBindGroups` minus 1 sets, which is usually 3.
- Image views do not swizzle components. A view with a swizzle logs a warning once.
- Reading a depth image through `sampler2D` without compare fails.
- Timestamps read 0. `vkCmdDispatchBase` starts at group 0. `vkCmdDrawIndirectCount` reads its count from host memory.
- Clip and cull distances, `gl_PointSize`, `gl_BaseVertex` and `gl_DrawID` have no effect.
- `vkGetInstanceProcAddr` and `vkGetDeviceProcAddr` return `NULL`.

### VMA

- `org.lwjgl.util.vma` allocates through `org.lwjgl.vulkan`. Allocators, buffers, images, mapping and memory type queries work. Pools, budgets and defragmentation are not available.
- Each allocation gets its own `VkDeviceMemory`. `VMA_MEMORY_USAGE_AUTO` picks device-local memory, unless a host access flag asks for host-visible memory.

## Shader compilers

`org.lwjgl.util.shaderc` and `org.lwjgl.util.spvc` run in Java, so a program can compile and reflect shaders without native libraries.

- shaderc compiles Vulkan GLSL vertex, fragment and compute shaders to SPIR-V 1.0. Macros, include callbacks and automatic bindings work, and bindings and errors match glslang.
- Other source languages, targets and stages return an error. The options for optimization, debug info, warnings and SPIR-V version do nothing.
- spvc reflects resources, names, decorations, types and struct layouts the same way SPIRV-Cross does. Its GLSL backend turns vertex and fragment shaders into desktop GLSL for OpenGL to compile.
- This GLSL puts push constants in a `std140` uniform block. Stage inputs and outputs have no locations, so stages link by name.
- GLSL ES output, other backends, compute shaders, storage buffers, storage images and separate images or samplers return an error.

## FreeType

`org.lwjgl.util.freetype` renders fonts in Java, so a program can draw text without native FreeType.

- `FT_New_Memory_Face` and `FT_New_Face` open TrueType and OpenType fonts and collections with `glyf`, `CFF ` or `CFF2` outlines. CID-keyed CFF works, and `CFF2` fonts use their default instance. They also open BDF and PCF fonts, gzipped or not.
- Embedded bitmaps load from `EBLC`/`EBDT`, `CBLC`/`CBDT`, `sbix` and Apple `bloc`/`bdat` tables. `FT_Set_Pixel_Sizes` picks a strike of the same size, and `FT_Select_Size` picks one by index. Color glyphs need `FT_LOAD_COLOR` and give premultiplied BGRA. Without that flag, they come out gray. PNG images decode. JPEG and TIFF images return `FT_Err_Unknown_File_Format`, as in FreeType.
- `FT_Get_BDF_Charset_ID` and `FT_Get_BDF_Property` read BDF and PCF properties.
- `FT_Get_Glyph_Name` and `FT_Get_Name_Index` read `post` table and CFF charset names.
- Sizes, metrics, kerning and charmaps follow FreeType 2.14. They are scaled, then rounded to whole pixels unless `FT_LOAD_NO_HINTING` is set. Kerning comes from the `kern` table, not from `GPOS`.
- TrueType bytecode runs as in FreeType 2.14. The interpreter is v40 by default, and the `truetype` module's `interpreter-version` property selects v35. Fonts on the tricky list are always hinted.
- FreeType uses its autohinter for `FT_LOAD_TARGET_LIGHT`, `FT_LOAD_FORCE_AUTOHINT` and TrueType fonts without bytecode. Flagon loads those glyphs without hinting, but with grid-fitted metrics. CFF glyphs are not hinted either.
- Gray and mono glyphs match desktop FreeType bit for bit, hinted and unhinted. Mono glyphs keep the dropout control that the bytecode sets. LCD modes return `FT_Err_Cannot_Render_Glyph`.
- `FT_RENDER_MODE_SDF` renders signed distance fields from outlines and bitmaps, as FreeType's `sdf` and `bsdf` modules do. `FT_Property_Set` and `FT_Property_Get` accept their `spread`, `flip_sign`, `flip_y` and `overlaps` properties.
- `FT_GlyphSlot.outline()` gives the points, tags and contours. `FT_Outline_Decompose`, strokers and caches are not available.

## Audio

Flagon runs OpenAL 1.1 on Web Audio.

- Browsers only start audio after a user gesture, so Flagon resumes audio on the first click or key press. Source states still advance while audio waits, so game logic does not stall.
- The inverse, linear and exponential distance models map to `PannerNode`, with clamped distances.
- Doppler changes the playback rate based on the source and listener velocities.
- Streaming with `alSourceQueueBuffers` and `alSourceUnqueueBuffers` works.
- OpenAL comes in both the LWJGL 2 and the LWJGL 3 form: `AL10`, `AL11`, `ALC10` and `ALC11`, plus the LWJGL 3 `ALC`, `ALCCapabilities` and `ALCapabilities`. The capabilities report OpenAL 1.1 with `AL_EXT_LINEAR_DISTANCE`, `AL_EXT_EXPONENT_DISTANCE` and `AL_EXT_source_distance_model`. The `Direct` functions of `AL_EXT_direct_context` throw `UnsupportedOperationException`, and `ALC_SOFT_system_events` is not supported.
- `ALC10.alcGetCurrentContext()` returns the LWJGL 2 `ALCcontext`. Java cannot also declare the LWJGL 3 form, which returns a `long`.
- Capture (`ALC11`), cone outer gain and unclamped distance models are not supported.

## Input

- Mouse Y is flipped to match GL's bottom-left origin.
- Buttons are reordered from the DOM order (left, middle, right) to the LWJGL order (left, right, middle).
- Wheel pixels add up into ticks of 120.
- `Mouse.setGrabbed(true)` and `GLFW_CURSOR_DISABLED` use Pointer Lock, which needs a click first.
- `Mouse.setCursorPosition` does nothing, because browsers do not let pages move the cursor.
- The first touch point acts as the left mouse button. There is no multi-touch and no on-screen keyboard.
- Keys come from `KeyboardEvent.code`, so the keyboard layout does not change key codes.
