# Compatibility

What desktop Java and LWJGL code does in a browser. CI runs the self-tests on every backend in Chromium and Firefox.

## Backends

Every build makes three bundles. The page picks one at load time.

| Backend | Browsers | Notes |
| --- | --- | --- |
| WebAssembly GC with JSPI | Chrome 137+ | Pauses the WebAssembly stack. The smallest and fastest. |
| WebAssembly GC | Chrome 119+, Firefox 120+, Safari 18.2+ | Pauses through a coroutine rewrite. |
| JavaScript | All others | Java arrays are typed arrays. |

All bundles compile with TeaVM's strict mode, so a null dereference throws `NullPointerException` and a bad index throws `ArrayIndexOutOfBoundsException`.

## Platform services

| Area | Browser API | Behavior |
| --- | --- | --- |
| Wall clock | `Date.now()` | Millisecond resolution. |
| Monotonic clock | `performance.now()` | The browser clamps the resolution. |
| `System.out`, `System.err` | `console` | Line-buffered. Also sent to the host page. |
| Files | Origin Private File System | Persistent per origin. See [Files](#files). |
| Threads | none | Green threads on one core. See [Threads](#threads). |
| Bundle workers | Web Workers | `dev.jayanpatel.flagon.platform.workers` runs a catalog program on another core and passes it messages. See [Threads](#threads). |
| Sockets, HTTP | WebSocket | Through the socket proxy. See [Networking](#networking). |
| `java.net.http` | `fetch` | The page's CORS rules apply. See [Networking](#networking). |
| Graphics | WebGL 2, or WebGPU as an option | Desktop GL 1.1 to 3.3, and Vulkan 1.3 on WebGPU. See [OpenGL](#opengl), [WebGPU](#webgpu) and [Vulkan](#vulkan). |
| Audio | Web Audio | OpenAL 1.1. See [Audio](#audio). |
| Input | DOM events, Pointer Lock | Keyboard, mouse, wheel and one touch point. |
| Web APIs | WebCodecs, WebTransport, WebRTC, Web Bluetooth, WebUSB, IndexedDB | Bindings in `platform/web`. Firefox has no Web Bluetooth or WebUSB, so `get()` returns null there. See the [API reference](api.md#web-api-bindings). |

## Java runtime

### Not supported

- **Class loading at run time.** There is no bytecode in the page, so `ClassLoader.defineClass` and runtime ASM, Mixin, Forge or Fabric loaders cannot work. Transform the JARs before the build.
- **Processes and native code.** `Runtime.exec`, `System.loadLibrary` and `System.load` throw `UnsupportedOperationException`.
- **Method handles.** `MethodHandles.lookup` throws `UnsupportedOperationException`. `Class.forName` does not find `MethodHandle`, `MethodHandles` or `VarHandle`, so libraries that check for them use their fallback.
- **Listening sockets and UDP.** `ServerSocket`, `DatagramSocket` and `MulticastSocket` throw.
- **Parallel CPU work with shared memory.** Threads take turns on one core. A bundle worker runs on another core, but shares no heap: it talks by messages.

### Reflection

The compiler removes every member that code does not call directly. By default:

- `Class.forName`, `isInstance`, `getSuperclass`, `getInterfaces` and `cast` work for every kept class.
- `getDeclaredFields`, `getDeclaredMethods`, `getDeclaredConstructors` and their public forms return empty arrays. They do not throw.
- `isRecord`, `getPackageName`, `arrayType`, `componentType`, `descriptorString`, `getAnnotationsByType` and `isAnonymousClass` work.
- Typed `Field` and `Array` reads and writes (`getInt`, `setLong` and so on) widen as on the JVM.

Opt a class in to keep its fields, methods and constructors:

- Annotate it with `@Reflectable` from `toolchain/reflect-policy`.
- Or name it in `reflectClasses` (bundle module) or the program's `reflect.txt` in `vendor/<name>/`.

An opted-in class also keeps:

- generic superclass, interfaces and type variable bounds;
- record components and permitted subclasses;
- the enclosing method or constructor, when the enclosing class is opted in too;
- annotation member defaults and `Method.isDefault`;
- parameter names when compiled with `-parameters`, else `arg0`, `arg1` and so on.

Other settings:

| Setting | Keeps |
| --- | --- |
| `reflectProxies` | A proxy class for each matching interface, for `Proxy.newProxyInstance`. |
| `reflectConverted` | `valueOf(String)` and the `(String)` constructor, which option parsers call. |
| `flagon.preserve`, `vendor/<name>/preserve.txt` | Classes that only a classpath scan names. |
| GraalVM `reflect-config.json` or `reachability-metadata.json` in a JAR | The classes, fields, methods and constructors it lists. `make app` skips JDK classes and entries with a condition. |
| Log4j `@Plugin` | The class by name and its static methods, for Log4j versions with no GraalVM metadata. |

A reflective call to a removed member logs which class to opt in.

### Serialization

`ObjectOutputStream` and `ObjectInputStream` use the JVM's stream format, protocol version 2. The browser writes the same bytes as the JVM for the same objects, and reads streams the JVM wrote.

- **Your classes:** every `Serializable` class is kept and found by name. `reflectSerializable` or `vendor/<name>/serial.txt` narrows this. Leave out only classes that no stream holds. The build computes the default `serialVersionUID` from the class file.
- **Features:** `writeObject`, `readObject`, `readObjectNoData`, `writeReplace`, `readResolve`, `Externalizable`, records, enums, arrays, `serialPersistentFields`, `putFields`, `readFields` and `registerValidation`.
- **JDK classes:** boxed primitives, `String`, `ArrayList`, `LinkedList`, `ArrayDeque`, `HashMap`, `LinkedHashMap`, `HashSet`, `LinkedHashSet`, `TreeMap`, `TreeSet`, `Date`, `UUID`, `List.of`, `Set.of`, `Map.of`, the `Collections` empty, singleton and unmodifiable wrappers, `StackTraceElement`, and `Throwable` with its common subclasses. Other JDK classes throw `NotSerializableException`.
- **Limits:** no proxy classes. `HashMap` writes a bucket count from its size, not its history. A `LinkedHashMap` in access order reads back in insertion order.

### Resources

The build puts every non-class file of the JARs into `<bundle>.pack`, gzipped. The page streams the pack with the bundle and keeps it in Cache Storage.

- `getResourceAsStream` reads from the pack. `Class.getResourceAsStream` resolves a relative name beside the class.
- `getResource` returns a `flagon:` URL for a file in the pack, and `null` for other names. `openStream` on the URL reads the file.
- `getResources` returns at most one URL. A bundle holds one copy of each name: the first JAR's, except that `META-INF/services` lists and Log4j `Log4j2Plugins.dat` caches from every JAR are merged into one file.
- Files of `apartFrom` size or larger, or named in `vendor/<name>/apart.txt`, load in the background after the program starts, smallest first. A read of one before it arrives throws `IOException`. Reads never wait, because the reader can hold a lock. On a later visit, the files already in the browser cache are in before the program starts.

### JDK shims

These JDK calls act differently in a browser:

| API | Behavior |
| --- | --- |
| `Runtime.maxMemory()` | 512 MB. |
| `Runtime.availableProcessors()` | The browser's `navigator.hardwareConcurrency`. |
| `System.exit`, `Runtime.exit` | Run the shutdown hooks, then stop the program. |
| `Runtime.halt` | Stops the program without hooks. |
| Shutdown hooks | Run on exit. Not run when the tab closes or reloads. |
| `ManagementFactory` | Uptime, start time and heap use from the runtime. |
| `new UUID(long, long)`, `UUID.fromString` | Work. |
| `Class.isAnonymousClass` | True when the name after the last `$` is all digits. |
| `FileInputStream.getChannel`, `FileOutputStream.getChannel` | Return a `FileChannel` over the file. |
| `Charset.isSupported` | True for the charsets TeaVM carries. |
| `HexFormat` | Works. |
| Static initializers | An exception from a static initializer in your code throws `ExceptionInInitializerError`, as on the JVM. |

### Class libraries

| Area | Supported | Not supported |
| --- | --- | --- |
| `java.security`, `javax.crypto` | `MessageDigest` MD5, SHA-1, SHA-256, SHA-384 and SHA-512. `Mac` HMAC over each. `SecretKeyFactory` `PBKDF2WithHmac*`. `Cipher` `AES/CFB8/NoPadding` and `RSA/ECB/PKCS1Padding`. `Signature` SHA-1 and SHA-2 with RSA or ECDSA. `KeyAgreement` ECDH. RSA and EC (secp256r1, secp384r1, secp521r1) keys from `KeyPairGenerator` and `KeyFactory`, with X.509 and PKCS#8 encodings. `KeyGenerator` AES. | Other algorithms throw `NoSuchAlgorithmException`. No `KeyStore`. EC math is not constant-time. |
| `java.awt`, `java.awt.geom` | `Graphics2D` on a `BufferedImage`: shapes, text, transforms, clips, `BasicStroke` and `AlphaComposite`, drawn on an `OffscreenCanvas`. Opaque fills, thin straight lines and unscaled copies are drawn in Java and match the JDK pixel for pixel. Logical fonts map to the browser's `sans-serif`, `serif` and `monospace`. The `geom` shapes, `Path2D` and `AffineTransform`. | Aliased canvas drawing: shapes and text are always antialiased. Paints other than `Color`. `Area`, `Arc2D`, `GlyphVector`, XOR mode. Windows. |
| `java.awt.image`, `javax.imageio` | `BufferedImage` with the integer, byte and gray types. `ImageIO` reads PNG in Java, and JPEG, GIF, BMP, WebP and interlaced PNG with the browser. It writes PNG. | Writing other formats. `ImageReader` and `ImageWriter`. |
| `java.awt.datatransfer` | A clipboard inside the page. | The system clipboard. |
| `java.nio.channels` | `FileChannel`. `Selector.open()` with no keys: `select` waits for its timeout or `wakeup`, so a Netty event loop runs tasks and local channels. | `SocketChannel`, `ServerSocketChannel`, `DatagramChannel`. |
| `java.nio.file` | The `jar` provider opens and creates zip files as file systems. A zip loads into memory and writes back on `close()`. | Symbolic links, file stores, watch services. |
| `javax.sound.midi` | The types. | Every device: `MidiSystem` throws `MidiUnavailableException`. |
| `javax.xml.parsers`, `org.w3c.dom` | `DocumentBuilder` parses XML into a DOM. | Schema validation, XSLT. |
| `java.sql` | `Date`, `Time`, `Timestamp`. | JDBC. |
| `java.text`, `java.util.Locale` | `NumberFormat`, `DecimalFormat`, `DateFormat`, `SimpleDateFormat`, `DateFormatSymbols`, `Collator`, and locale and currency names, with the page's `Intl` data for each locale. | `RuleBasedCollator`, `BreakIterator`, `Normalizer`. A `CollationKey` compares, but its bytes do not sort. |
| `java.time` | `LocalDate`, `LocalTime`, `LocalDateTime`, `Instant`, `Duration`, `Period`, `ZonedDateTime`, `OffsetDateTime`, `Year`, `YearMonth`, `Clock`, and `ZoneId` with the page's zone rules. `DateTimeFormatter` with the ISO formats, patterns and localized styles. The `ChronoField` and `ChronoUnit` fields and units, and `TemporalAdjusters`. | Other calendars, week fields, `MonthDay`, `OffsetTime`, `DateTimeFormatterBuilder`, `ZoneId.getAvailableZoneIds`. |
| `javax.naming` | The types. | Every lookup throws `NameNotFoundException`. |

## Files

`java.io` works on the Origin Private File System (OPFS).

- In a private window, or where OPFS refuses access, files live in memory for the session.
- Only the first look at a folder and the first read of a file wait for OPFS. Files of 64 KiB or less stay in memory after that.
- Writes, deletes and renames return at once. A background thread applies them to OPFS in order.
- A file loads fully into memory when it opens.
- Streams write on `flush()` and `close()`.
- `RandomAccessFile` writes on `close()`, or on every write in `rwd` and `rws` modes.
- Changes from another tab on the same origin show after a reload.

### Shipped files

Folders beside the JARs, such as `vendor/<name>/assets/`, ship as read-only files under `/`.

- Reads never touch OPFS.
- A program can add files to a shipped folder, but cannot replace a shipped file.
- A file that loads after start opens at once. Its first read throws `IOException` until it arrives.

## Networking

Each socket goes through a WebSocket to the socket proxy, which opens the TCP or TLS connection.

```text
green thread  ──WebSocket──>  socket proxy  ──TCP/TLS──>  server
```

| API | Behavior |
| --- | --- |
| `Socket` | Works through the proxy. |
| `URL`, `HttpURLConnection` | Work through the proxy. |
| `HttpsURLConnection` | The proxy makes the TLS connection. Casts to `javax.net.ssl.HttpsURLConnection` and certificate pinning do not work. |
| `Socket.setSoTimeout` | Stored. Reads still wait for data. |
| `InetAddress.getByName` | Returns an unresolved address. The proxy resolves the name. |
| `ServerSocket` | Throws: a page cannot listen. |
| `DatagramSocket`, `MulticastSocket` | Throw: the transport carries streams only. |

See [Socket proxy](packaging.md#socket-proxy) to run one.

### java.net.http

`HttpClient` sends each request with the page's `fetch`, not the socket proxy. `send` pauses the calling green thread. `sendAsync` runs `send` on the client's executor, or on a new thread.

| API | Behavior |
| --- | --- |
| Cross-origin requests | The server must allow them with CORS headers. |
| `Redirect.NEVER`, the default | A redirect throws `IOException`: a browser does not show where it points. Use `NORMAL` or `ALWAYS` to follow it. |
| Request headers | The browser drops the ones it forbids, such as `Cookie`. |
| `timeout`, `connectTimeout` | Cover the wait for the response headers. |
| Response bodies | Arrive whole before a body handler sees them. `ofInputStream` reads from memory. |
| `version()` of a response | `HTTP_1_1`. The browser does not tell. |
| Cookies, proxies, TLS settings | The browser handles them. The builder has no `cookieHandler`, `proxy`, `sslContext` or `sslParameters`. |
| `close`, `shutdownNow` | Stop new requests. Requests already sent still finish. |
| `WebSocket` | Not supported. |

## Threads

Threads are green threads on the page's one thread. They give concurrency, not parallelism. Workers on a cross-origin isolated page can share linear memory and atomics, but not WebAssembly GC objects, which hold every Java object. So no two threads run at once. A thread yields when it waits; code that never waits holds the page until it returns. The shell logs a warning when the page stays blocked for over 1 s.

For parallel work, `Platforms.get().workers().spawn(program)` starts the bundle again in a Web Worker and runs that catalog program there. The two sides pass text and bytes over a `Channel`. A worker has no display and no audio output. See [the API reference](api.md#devjayanpatelflagonplatformworkers).

| API | Behavior |
| --- | --- |
| `Thread.sleep`, `Object.wait`, `notify` | Suspend the green thread and yield. |
| `synchronized` | Suspends the thread while another holds the monitor. |
| `Executors.newFixedThreadPool(n)` | `n` green threads over one queue. |
| `Executors.newCachedThreadPool()` | A fixed pool of `availableProcessors()` threads. |
| `Executors.newWorkStealingPool()` | A `ForkJoinPool`. |
| `ScheduledThreadPoolExecutor` | Works. |
| `ExecutorService.close()` | Works in try-with-resources. An executor is not an `AutoCloseable`. |
| `ForkJoinPool`, `RecursiveTask`, `RecursiveAction`, `CountedCompleter` | Work, with `commonPool()`. A worker that joins a task no thread has started runs it itself. |
| `CompletableFuture` | The whole `CompletionStage` API, `orTimeout`, `completeOnTimeout` and `delayedExecutor`. Failures wrap in `CompletionException` as on the JVM. |
| `ReentrantLock`, `Condition`, `Semaphore`, `CountDownLatch` | Suspend the thread while blocked. |
| `CyclicBarrier`, `Phaser`, `Exchanger` | Work, with timeouts and tiered phasers. |
| `ReentrantReadWriteLock` | Works. Taking the write lock while holding the read lock throws `IllegalStateException`. |
| `StampedLock` | Works, with optimistic reads and stamp conversion. |
| `ConcurrentHashMap`, `ConcurrentSkipListMap`, `ConcurrentSkipListSet`, atomics | Work. Iterators of the skip-list types walk a snapshot. |
| `ConcurrentLinkedQueue`, `LinkedBlockingQueue`, `PriorityBlockingQueue`, `DelayQueue` | Work. |

The `java.util.concurrent` self-test prints the same lines in the browser as on the JVM.

## WASI

A [WASI component](packaging.md#wasi) runs headless in a WASI preview 2 host. wasmtime 51 and later runs it with `-W gc=y,function-references=y,exceptions=y`.

| Area | Behavior |
| --- | --- |
| Arguments | The first picks the program. The rest go to it. |
| `System.out`, `System.err` | stdout and stderr, as UTF-8. |
| Clocks, `Thread.sleep` | WASI clocks. A sleep on every thread blocks the component. |
| Threads | Green threads on one core, as in a page. |
| Files | `java.io` under the first preopened directory, which is `/`. With none, files are in memory until exit. |
| Exit status | `System.exit` runs the shutdown hooks. Preview 2 reports success or failure, so a status other than 0 exits with 1. |
| `@Export` methods | Functions of the component. Primitives only. |
| Exceptions | The class and message print. There is no stack trace. |
| Sockets | A connection throws `NetworkException`. |
| Display, `java.net.http`, `java.awt` drawing, bundle workers | Refused with `UnsupportedCapabilityException`. `ImageIO` throws `IOException`. |
| Audio | Plays silently. |
| Locale data | en-US for every locale. Every zone is UTC. |

## LWJGL

| Module | Supplies |
| --- | --- |
| `lwjgl/lwjgl2` | `Display`, `GL11` to `GL21` and `GL11C` to `GL21C`, the common ARB and EXT extensions, `Keyboard`, `Mouse`, OpenAL, `BufferUtils`, `GLU`, `util.vector` and `WaveData`. |
| `lwjgl/lwjgl3` | `GLFW` with its callbacks, `GL30` to `GL33` and `GL30C` to `GL33C`, `GLES20`, `GLES30`, `GLES`, `GLESCapabilities`, `MemoryUtil`, `MemoryStack`, `PointerBuffer`, FreeType, SDL3, STB, shaderc, SPIRV-Cross, and Vulkan 1.3 with `KHRSurface`, `KHRSwapchain`, `GLFWVulkan`, `SDLVulkan` and VMA. |

`lwjgl/lwjgl3` brings `lwjgl/lwjgl2`. A class that LWJGL 2 and LWJGL 3 both name is in `lwjgl/lwjgl2` and has both forms. For example, `ALC10` takes an `ALCdevice` or a `long` handle, and `GL20` has `glUniformMatrix4` and `glUniformMatrix4fv`.

The GL classes inherit in one line, `GL11C`, `GL11`, `GL12C`, `GL12` and on to `GL33`, so each class reaches the calls of the versions before it, as in LWJGL 3. `GL33.glClear` works.

### Display

- `Display.update()` and `glfwSwapBuffers()` copy the frame to the canvas, then wait for `requestAnimationFrame`. Drawing goes to a back buffer, so a half-drawn frame never shows.
- `Display.sync(fps)` waits for frames to hold the rate.
- `Display.setIcon` and `glfwSetWindowPos` do nothing. The page owns the tab icon and canvas position.

### SDL3

- `org.lwjgl.sdl` has one window on the canvas, as GLFW does. Window, keyboard, text, mouse and wheel events come from `SDL_PollEvent`.
- `SDL_ShowMessageBox` writes to stderr and picks the first button. `SDL_OpenURL` fails. The clipboard holds text only for the page.

### STB

- `stbi_load_from_memory` reads PNG. Other formats fail, and `stbi_failure_reason` gives the cause.
- `stbir_resize_uint8_linear` resizes bilinearly. `stbi_write_png_to_func` writes PNG.

## OpenGL

Desktop GL 1.1 to 3.3, drawn with WebGL 2.

| Feature | Support | Details |
| --- | --- | --- |
| Immediate mode | Yes | Each `glBegin`/`glEnd` block goes after the last one in a stream buffer, so a draw never waits on the one before. |
| `GL_QUADS` | Unindexed only | Drawn as triangle pairs. Indexed quads throw: the caller's index buffer is not rewritten. |
| Client arrays | Yes | Copied into buffers before the draw. Arrays interleaved in one buffer share one upload. Indices in client memory go through a buffer too. |
| Display lists | Yes | `glGenLists`, `glNewList`, `glCallList`, `glDeleteLists`. A list's blocks share one buffer per vertex layout. |
| Lighting | Yes | 8 lights in eye space. One-sided: back faces use the front material. `glColorMaterial` tracks any one material. |
| Matrix stacks | Yes | `GL_MODELVIEW`, `GL_PROJECTION`, and a `GL_TEXTURE` stack per unit. |
| Texture environment | Yes | `GL_MODULATE`, `GL_REPLACE`, `GL_ADD`, `GL_DECAL`, `GL_BLEND`, and `GL_COMBINE` without `GL_DOT3`. |
| Texture coordinate generation | Partly | Object linear, eye linear and sphere map for S, T, R and Q. `GL_NORMAL_MAP` and `GL_REFLECTION_MAP` throw. |
| Flat shading | Yes | Takes the last vertex's color, as GL does. |
| Fog, alpha test | Yes | Done in the generated shaders. |
| Logic ops | No effect | WebGL has no logic op stage. The state is kept and draws use `GL_COPY`. |
| Polygon modes | `GL_FILL` only | No wireframe or point mode. |
| Textures | Yes | Byte formats convert to RGBA. No 16-bit integer channels. |
| Mipmaps | Yes | Through `glGenerateMipmap`. All minification filters. |
| Framebuffers | Yes | Several colour attachments with `glDrawBuffers`, `glReadBuffer`, `glBlitFramebuffer` and `glClearBuffer`. `gl_FragData` becomes an output array. |
| Uniform blocks, samplers | Yes | |
| Queries, fences | Yes | `glGetQueryObjectui(GL_QUERY_RESULT)` and `glClientWaitSync` let the page run until WebGL answers, between frames. |
| Buffer mapping | A copy | `glMapBuffer` and `glMapBufferRange` return a copy. Writes go back at `glFlushMappedBufferRange` or `glUnmapBuffer`. |
| GLSL 1.10 to 3.30 | Translated | See below. |
| GLSL above 3.30 | No | Throws `UnsupportedOperationException`. |

### Shaders

The build-time translator rewrites desktop GLSL for WebGL 2:

- A shader with `#version` becomes GLSL ES 3.00. One without becomes GLSL ES 1.00.
- Names ES 3.00 reserves, such as `sample`, get a `flagon_` prefix.
- Integer literals in float math become float literals.
- A constant uniform initializer is set after the program links.
- Fixed-function built-ins work: the matrices (`gl_ModelViewMatrix` and so on) become uniforms, and `gl_Vertex`, `gl_Color`, `gl_Normal` and `gl_MultiTexCoord*` become attributes.
- A program with only one stage gets a generated other stage.

## OpenGL ES

GL ES 2.0 and 3.0 through LWJGL 3's `GLES20` and `GLES30`. WebGL 2 is GL ES 3.0, so each call goes straight to it.

- Shaders compile as written: GLSL ES 1.00 and 3.00.
- `GLESCapabilities` reports GL ES 3.0 and the WebGL 2 extensions it maps, such as `GL_EXT_color_buffer_float`. No GL ES 3.1 or 3.2.
- Client arrays and client indices are copied into buffers before each draw. A `long` pointer with no buffer bound is an address.
- `glMapBufferRange` returns a copy. Writes go back at `glFlushMappedBufferRange` or `glUnmapBuffer`.
- `glGetQueryObjectui(GL_QUERY_RESULT)` and `glClientWaitSync` let the page run until WebGL answers. WebGL answers only between frames.
- No shader or program binaries: `glShaderBinary` and `glProgramBinary` raise `GL_INVALID_ENUM`.
- Use GL ES or desktop GL in a program, not both.

## WebGPU

A bundle built with `webgpu = true` draws with WebGPU where the browser has it, and with WebGL 2 where it does not. The page can force WebGL 2 with `?gpu=webgl`. WebGPU runs the same GL ES 3.0 contract as WebGL 2, so desktop GL and GL ES programs need no change.

- GLSL ES 1.00 and 3.00 compile to WGSL in Java, at `glCompileShader` and `glLinkProgram`. Compile and link errors go to the info logs as on WebGL.
- Triangle fans, line loops, byte indices, wide points and unsupported vertex formats work: a draw that needs them reads its vertices from storage buffers in the vertex shader.
- Transform feedback runs as a compute pass. Occlusion queries use WebGPU occlusion query sets.
- Integer textures, shadow samplers, texture arrays, 3D textures, multiple render targets, `glBlitFramebuffer`, `glCopyTexImage2D` and `glGenerateMipmap` work.
- Reads such as `glReadPixels`, `glGetBufferSubData` and `GL_QUERY_RESULT` let the page run until the GPU answers, as on WebGL.

Gaps:

- `textureLod` and `textureGrad` on shadow samplers sample level 0 or use the implicit level.
- Primitive restart is not applied in strips that read their vertices from storage buffers.
- At most 10 uniform blocks per stage.
- A struct that holds a sampler cannot be a function parameter.
- `glCopyTexImage2D` cannot write snorm or `GL_RGB9_E5` textures.

## Vulkan

A bundle built with `webgpu = true` runs Vulkan 1.3 on WebGPU. Without a WebGPU device, or with `?gpu=webgl`, `org.lwjgl.vulkan` acts as a loader with no driver: `glfwVulkanSupported()` returns false and `vkCreateInstance` returns `VK_ERROR_INCOMPATIBLE_DRIVER`, so a program falls back to OpenGL.

- `VK10` to `VK13`, `KHRSurface`, `KHRSwapchain` and their structs match LWJGL 3.4.3, with the `KHR` and `EXT` aliases of core structs and `VkPhysicalDeviceMultiDrawPropertiesEXT`. The build writes them from the real jar. Structs keep the C layout in memory, so `pNext` chains, `create(address)` and `SIZEOF` work.
- One physical device with one queue: graphics, compute and transfer. Instance extensions: `VK_KHR_surface`, `VK_KHR_get_physical_device_properties2` and `VK_KHR_portability_enumeration`. Device extension: `VK_KHR_swapchain`. No layers.
- `glfwCreateWindowSurface` makes a surface on the page's canvas. The swapchain has 2 or 3 images and FIFO presentation. `vkQueuePresentKHR` shows the image at the next animation frame. It returns `VK_SUBOPTIMAL_KHR` after the canvas changes size.
- SPIR-V compiles to WGSL in Java when a pipeline is made: vertex, fragment and compute shaders, `GLSL.std.450`, push constants, specialization constants, atomics and input attachments.
- Command buffers record in Java and play back into WebGPU at `vkQueueSubmit`. Render passes with subpasses and resolve attachments, dynamic rendering, dynamic state, copies, blits, clears, occlusion queries, secondary command buffers, fences, events and timeline semaphores work. Barriers and image layouts do nothing.
- Memory type 0 is device-local. Types 1 to 3 are host-visible and coherent. Host writes to mapped memory reach the GPU at the next submit. GPU writes to host-visible buffers come back when a fence, `vkQueueWaitIdle` or `vkDeviceWaitIdle` reports the work done.
- `vkWaitForFences`, `vkQueueWaitIdle` and `VK_QUERY_RESULT_WAIT_BIT` let the page run until the GPU answers.

Gaps:

- No geometry or tessellation shaders, sparse resources, texel buffers, descriptor arrays, wide lines, non-fill polygon modes, depth bounds, triangle fans or pipeline statistics. `VkPhysicalDeviceFeatures` reports them as false.
- Push constants take a bind group of their own, so a pipeline layout has at most `maxBindGroups` minus 1 sets, usually 3.
- Image views do not swizzle components. A view with a swizzle logs a warning once.
- A depth image read through `sampler2D`, without compare, fails.
- Timestamps read 0. `vkCmdDispatchBase` starts at group 0. `vkCmdDrawIndirectCount` reads its count from host memory.
- Clip and cull distances, `gl_PointSize`, `gl_BaseVertex` and `gl_DrawID` have no effect.
- `vkGetInstanceProcAddr` and `vkGetDeviceProcAddr` return `NULL`.

### VMA

- `org.lwjgl.util.vma` allocates through `org.lwjgl.vulkan`. Allocators, buffers, images, mapping and memory type queries work. Pools, budgets and defragmentation are absent.
- Each allocation gets its own `VkDeviceMemory`. `VMA_MEMORY_USAGE_AUTO` picks device-local memory unless a host access flag asks for host-visible memory.

## Shader compilers

`org.lwjgl.util.shaderc` and `org.lwjgl.util.spvc` run in Java, so a program can compile and reflect shaders without native libraries.

- shaderc compiles Vulkan GLSL to SPIR-V 1.0: vertex, fragment and compute shaders. Macros, include callbacks and automatic bindings work. Bindings and errors match glslang.
- Other source languages, targets and stages return an error. Optimization, debug info, warning and SPIR-V version options do nothing.
- spvc reflects resources, names, decorations, types and struct layouts as SPIRV-Cross does. Its GLSL backend writes desktop GLSL from vertex and fragment shaders, for OpenGL to compile.
- The GLSL puts push constants in a `std140` uniform block. Stage inputs and outputs have no locations, so stages link by name.
- GLSL ES output, other backends, compute shaders, storage buffers, storage images and separate images or samplers return an error.

## FreeType

`org.lwjgl.util.freetype` renders fonts in Java, so a program can draw text without native FreeType.

- `FT_New_Memory_Face` and `FT_New_Face` open TrueType and OpenType fonts and collections, with `glyf`, `CFF ` or `CFF2` outlines. CID-keyed CFF works. `CFF2` fonts use their default instance. They also open BDF and PCF fonts, gzipped or not.
- Embedded bitmaps load from `EBLC`/`EBDT`, `CBLC`/`CBDT`, `sbix` and Apple `bloc`/`bdat` tables. `FT_Set_Pixel_Sizes` picks a strike of the same size, and `FT_Select_Size` picks one by index. Color glyphs need `FT_LOAD_COLOR` and give premultiplied BGRA. Without it, they give gray. PNG images decode. JPEG and TIFF images return `FT_Err_Unknown_File_Format`, as in FreeType.
- `FT_Get_BDF_Charset_ID` and `FT_Get_BDF_Property` read BDF and PCF properties.
- `FT_Get_Glyph_Name` and `FT_Get_Name_Index` read `post` table and CFF charset names.
- Sizes, metrics, kerning and charmaps follow FreeType 2.14: scaled, then rounded to whole pixels unless `FT_LOAD_NO_HINTING` is set. The `kern` table gives kerning. `GPOS` does not.
- TrueType bytecode runs as in FreeType 2.14. The interpreter is v40 by default. The `truetype` module's `interpreter-version` property selects v35. Fonts on the tricky list are always hinted.
- FreeType uses its autohinter for `FT_LOAD_TARGET_LIGHT`, `FT_LOAD_FORCE_AUTOHINT` and TrueType fonts without bytecode. Flagon loads those glyphs unhinted, with grid-fitted metrics. CFF glyphs are also unhinted.
- Gray and mono glyphs match desktop FreeType bit for bit, hinted and unhinted. Mono glyphs keep the dropout control that the bytecode sets. LCD modes return `FT_Err_Cannot_Render_Glyph`.
- `FT_RENDER_MODE_SDF` renders signed distance fields from outlines and from bitmaps, as FreeType's `sdf` and `bsdf` modules do. `FT_Property_Set` and `FT_Property_Get` take their `spread`, `flip_sign`, `flip_y` and `overlaps` properties.
- `FT_GlyphSlot.outline()` gives the points, tags and contours. `FT_Outline_Decompose`, strokers and caches are absent.

## Audio

OpenAL 1.1 on Web Audio.

- Browsers start audio only after a user gesture. Flagon resumes audio on the first click or key press. Source states advance while audio waits, so game logic does not stall.
- Inverse, linear and exponential distance models map to `PannerNode`. Distances are clamped.
- Doppler changes the playback rate from the source and listener velocities.
- Streaming with `alSourceQueueBuffers` and `alSourceUnqueueBuffers` works.
- OpenAL is the LWJGL 2 and the LWJGL 3 form: `AL10`, `AL11`, `ALC10`, `ALC11`, and the LWJGL 3 `ALC`, `ALCCapabilities` and `ALCapabilities`. The capabilities report OpenAL 1.1 and no extension. The `Direct` functions of `AL_EXT_direct_context` throw `UnsupportedOperationException`. `ALC_SOFT_system_events` is not supported.
- `ALC10.alcGetCurrentContext()` returns the LWJGL 2 `ALCcontext`. Java cannot also declare the LWJGL 3 form, which returns a `long`.
- Not supported: capture (`ALC11`), cone outer gain, and unclamped distance models.

## Input

- Mouse Y is flipped to GL's bottom-left origin.
- Buttons map from the DOM order (left, middle, right) to the LWJGL order (left, right, middle).
- Wheel pixels add up into ticks of 120.
- `Mouse.setGrabbed(true)` and `GLFW_CURSOR_DISABLED` use Pointer Lock. The browser needs a click first.
- `Mouse.setCursorPosition` does nothing. Browsers do not move the cursor.
- The first touch point acts as the left mouse button. No multi-touch or on-screen keyboard.
- Keys map from `KeyboardEvent.code`, so the layout does not change key codes.
