# Packaging

A browser cannot load a JAR while a page runs. So the build links the application, its libraries and Flagon into one bundle first.

You can make a bundle in three ways:

- Put each program's JARs in a folder under `vendor/` and run `make app`. You write no build files.
- Write a bundle module: a Gradle module in this repository that applies the `flagon.bundle` plugin. Pick this for several programs, your own entry point or custom settings.
- Use your own project: a Gradle build outside this repository that applies the published `dev.jayanpatel.flagon.bundle` plugin. See [From your own project](#from-your-own-project).

## From vendor/

Each folder under `vendor/` that holds a JAR is one program, and the folder name becomes the bundle name:

```text
vendor/
  1.8.9/
    1.8.9.jar        the program
    deps/            its libraries
    assets/          files it reads by path
    defaults/        files it may change, such as options.txt
    preserve.txt
    reflect.txt
    apart.txt
    serial.txt
    bundle.properties
  my-tool/
    my-tool.jar      a program without libraries
```

1. Put the program's JAR in `vendor/<name>/` and its runtime libraries in `vendor/<name>/deps/`. Leave out the desktop LWJGL JARs and natives, because Flagon supplies `org.lwjgl.*`.
2. Run `make app` to build every program, or `make app APP=<name>` to build only one.
3. Run `make dev` and open `/play/?bundle=<name>`.

A name can use letters, digits, `.`, `_` and `-`. It cannot be `sandbox`, `pausing`, `example` or `wasi`.

The build then:

1. Merges the program's JARs in file name order, then the JARs in `deps/`. If two JARs hold the same class, the first one wins.
2. Finds the entry point from the `Main-Class` manifest header, or else from a class with a `main` method.
3. Writes a direct entry point, so tree shaking keeps the whole call graph.
4. Compiles the `<name>` bundle for every backend and lists it in `/flagon/apps.json`.

With `APP` set, the build makes only that program, and the site lists only that one. Other bundles keep their last build.

`BACKENDS` limits the build to some backends, for a faster edit loop: `make app APP=<name> BACKENDS=jspi`. It takes a comma list of `wasm`, `jspi` and `js`. Other backends keep their last build, and the build names them, because a browser may load those older bundles. `wasm` and `jspi` share one analysis, so both together cost little more than one.

`FAST_ANALYSIS=1` compiles about 2.5 times faster, and the bundle grows about 10%. It uses TeaVM's coarse call graph, like the `fastAnalysis` setting.

### Files beside the JARs

Every folder in `vendor/<name>/` except `deps/` ships with the bundle. The program reads these files by path from the working directory `/`, and it cannot change them. See [Shipped files](compatibility.md#shipped-files).

Files in `defaults/` are starting copies. On first start, `defaults/<path>` becomes a writable `/<path>`, unless the program already saved one. For 1.14 and later, `make minecraft` writes `defaults/options.txt` with render distance 8 and simulation distance 6.

### Glob lists

These files go in the program's folder.

Some libraries find their own classes by scanning the classpath. Log4j 2, for example, finds its pattern converters this way. List the packages such a library scans in `preserve.txt`.

If a library calls methods or reads fields by name, list its classes in `reflect.txt`. `make app` also reads the GraalVM reflection metadata that a JAR ships under `META-INF/native-image/`.

`apart.txt` lists resources that load after the program starts, outside the pack. A glob matches a resource name, or the name that a launcher asset index gives an object. Use it for files the program does not read at startup. A line that starts with `!` keeps its matches in the pack at any size.

`serial.txt` lists the `Serializable` classes that `ObjectOutputStream` and `ObjectInputStream` handle. Without this file, the build keeps the fields of every `Serializable` class. On a large program, that can use up the compiler's memory. An empty file keeps none, and `make minecraft` writes an empty one.

Each file takes one glob per line. `*` stops at a package boundary, but `**` does not. A line that starts with `#` is a comment.

`bundle.properties` sets `compilerMemory`, `fastAnalysis` and `webgpu` for the program, one `key=value` per line. For versions that need Java 17 or later, `make minecraft` sets `fastAnalysis=true` and `compilerMemory=8192`.

```text
# vendor/my-tool/reflect.txt
com.example.config.*
com.example.model.**
```

### Constructors

Some code gets a `Class` object without an instance, then calls `Class.newInstance` or `Constructor.newInstance`. So `make app` keeps the constructors of every class that the JARs name in one of these ways:

- A class literal, such as `Foo.class`.
- A string that holds a class name, as `Class.forName` takes it.
- A class name in a file under `META-INF/`, such as a service list.
- A type argument in a class's generic signature, as in a Gson `TypeToken` subclass.
- A field type of one of the classes above, because Gson constructs those.

If code finds a class only by a name it builds at run time, add that class to `reflect.txt`. `make app` logs how many constructors it keeps. It warns above 10,000 and stops above 50,000. To keep fewer, narrow the search to your packages:

```bash
./gradlew bundles "-Pflagon.app.reflect=com.example.**"
```

### Audio

`make app` re-encodes Ogg Vorbis files at quality 0 with `ffmpeg`. If the new file is less than 15% smaller, it keeps the original. Files of 256 KiB or more, such as music, load after the program starts, smallest first.

### Minecraft

`make minecraft` downloads any client version that Mojang lists into `vendor/<version>/`. It gets the client JAR, puts the libraries that can run in a browser in `deps/`, and stores the assets in the launcher's layout. It leaves out LWJGL, JInput and the platform natives, because Flagon replaces them.

It checks the SHA-1 of each file and skips files it already has, so a second run only fetches what is missing. It also deletes JARs that the version no longer lists. If the folder has no glob files, it writes the three of them. Languages other than English and the world preset images load after the game starts.

```bash
make minecraft MINECRAFT="1.8.9 1.12.2"
make app APP=1.8.9
```

If `.gitmodules` lists `vendor/<version>`, `make minecraft` fetches that submodule first, so the submodule's glob files take priority.

### Sharing a program

To share a program with other contributors, make it a Git submodule in `vendor/<name>/`. Its repository holds the program's folder: the JAR, `deps/` and the glob files. Git ignores `vendor/`, so add the submodule with `-f`:

```bash
git submodule add -f https://example.com/my-tool.git vendor/my-tool
```

Run `make vendor` to fetch every shared program, then run `make app`. Only share a program if its license lets you pass it on. Minecraft is not shared this way. Each contributor downloads it from Mojang.

## Bundle modules

A bundle module is a Gradle module that applies `flagon.bundle`. For a complete example, see `examples/bundle`.

### 1. Add the module

Add the module to `settings.gradle.kts`. Then add its path to `bundleProjects` in the root `build.gradle.kts`, so `make bundles` copies its output into the site.

```kotlin
// your-bundle/build.gradle.kts
plugins {
    id("flagon.bundle")
}

dependencies {
    implementation(project(":runtime"))
    implementation(project(":platform:browser"))
    implementation(project(":lwjgl:lwjgl2")) // or :lwjgl:lwjgl3, or both

    implementation("com.example:your-app:1.0.0") {
        exclude(group = "org.lwjgl")
    }
}

bundle {
    mainClass.set("com.example.BrowserMain")
    catalogClass.set("com.example.BrowserCatalog")
}
```

Keep the desktop LWJGL JARs off the bundle's classpath. They hide Flagon's `org.lwjgl.*` classes and break the build.

Then add the class libraries that the application needs:

| Module | What it adds |
| --- | --- |
| `:toolchain:jdk-shims` | Reroutes JDK calls that TeaVM lacks. Add it to every application bundle. |
| `:toolchain:jdk-classlib` | Java serialization, `java.lang.management`, `javax.xml.parsers`, `java.sql` dates and small stubs. |
| `:toolchain:concurrent-classlib` | `java.util.concurrent` on green threads. |
| `:toolchain:socket-classlib` | `java.net.Socket` and `InetAddress` through the socket proxy. |
| `:toolchain:http-classlib` | `java.net.http.HttpClient` through the page's `fetch`. |
| `:toolchain:nio-classlib` | `FileChannel`, `Selector` and the NIO channel types. |
| `:toolchain:awt-classlib` | `Graphics2D`, `java.awt.geom`, `BufferedImage`, `ImageIO` and the clipboard. |
| `:toolchain:crypto-classlib` | `MessageDigest`, `Mac`, `Cipher`, `Signature`, `KeyAgreement`, PBKDF2, RSA and EC keys. |
| `:toolchain:sound-classlib` | `javax.sound` types that report no device. |
| `:toolchain:reflect-policy` | `@Reflectable` and the reflection policy. |
| `:platform:web` | JSO bindings for WebCodecs, WebTransport, WebRTC, Web Bluetooth and WebUSB, and an IndexedDB store. See the [API reference](api.md). |

### 2. Write the entry point

The entry point registers each program and starts the runtime. Use method references, so the compiler can see the call graph.

```java
package com.example;

import dev.jayanpatel.flagon.platform.browser.BrowserPlatform;
import dev.jayanpatel.flagon.runtime.FlagonRuntime;
import dev.jayanpatel.flagon.runtime.MainProgram;
import dev.jayanpatel.flagon.runtime.ProgramRegistry;

public final class BrowserMain {
    public static void main(String[] arguments) {
        FlagonRuntime.boot(BrowserPlatform.create(arguments), registry());
    }

    public static ProgramRegistry registry() {
        return new ProgramRegistry()
                .register(new MainProgram("game", "the game", Game::main))
                .register(new MainProgram("editor", "the level editor", Editor::main));
    }
}
```

The page picks a program with `?program=`. If the page names none, the runtime runs the first one. The program gets the remaining arguments.

### 3. Write the catalog

The catalog tells the page which programs the bundle has. The build runs the catalog class on the JVM. It never runs in the page.

```java
public final class BrowserCatalog {
    public static void main(String[] arguments) throws IOException {
        ProgramCatalog.writeTo(BrowserMain.registry(), arguments[0]);
    }
}
```

### Settings

| Setting | Default | What it does |
| --- | --- | --- |
| `bundleName` | the module name without `bundle-` | The output file names. |
| `mainClass` | none | The entry point. Required. |
| `catalogClass` | none | Writes `<name>.catalog.json`. |
| `resourcesFrom` | the module's resources | The folder the resource pack is made from. |
| `reflectClasses` | empty | Globs of classes that keep their members. Same as `flagon.reflect.classes`. |
| `reflectProxies` | empty | Globs of interfaces that `Proxy.newProxyInstance` implements. |
| `reflectConverted` | empty | Classes that keep `valueOf(String)` and their `(String)` constructor, for option parsers. |
| `reflectSerializable` | `**` | Globs of the `Serializable` classes that Java serialization handles. A program in `vendor/` reads its `serial.txt`. |
| `compilerMemory` | 1024 | The TeaVM heap in MB. A program in `vendor/` gets 4096. |
| `fastAnalysis` | false | Uses TeaVM's coarse call graph, which suits large programs. Release builds then optimize less. |
| `vorbisQuality` | unset | Re-encodes Ogg Vorbis at this quality. When unset, the files stay as they are. |
| `apartFrom` | 0 | Resources of this size in bytes or larger load beside the pack. 0 keeps every resource in the pack. |
| `apart` | empty | Globs of resources that load beside the pack at any size. A program in `vendor/` reads its `apart.txt`. |
| `html` | `-Pflagon.html` | Also writes each build as one HTML file. |
| `webgpu` | false | Adds the WebGPU backend to the bundle. It draws with [WebGPU](compatibility.md#webgpu) if the browser has it and WebGL 2 if not, and runs [Vulkan](compatibility.md#vulkan) on WebGPU. |
| `preserve` | `-Pflagon.preserve` | Globs of classes that only a classpath scan names. A program in `vendor/` reads its `preserve.txt`. |
| `wasmOpt` | `-Pflagon.wasmOpt`, then the `PATH` | The binaryen `wasm-opt` that release builds run. In this repository, the one in `web/node_modules`. |
| `shrinkCoroutineWasm` | true | Runs `wasm-opt` on the coroutine WebAssembly in release builds. |
| `wasiMainClass` | `mainClass` | The entry point of the [WASI component](#wasi). |

### Gradle properties

| Property | What it does |
| --- | --- |
| `-Pflagon.release` | Makes a release build. It is optimized, obfuscated and shrunk with `wasm-opt`. |
| `-Pflagon.debug` | Keeps names in the WebAssembly and adds a source map and the Java sources. Skips `wasm-opt`. |
| `-Pflagon.html` | Also writes each build as one HTML file. |
| `-Pflagon.backends=list` | Builds only these backends: a comma list of `wasm`, `jspi` and `js`. Defaults to all. |
| `-Pflagon.fastAnalysis` | Sets `fastAnalysis` for every bundle. |
| `-Pflagon.preserve=globs` | Classes that only a classpath scan names. Defaults to `preserve.txt` for a program in `vendor/`. |
| `-Pflagon.app.reflect=globs` | Narrows the constructors `make app` keeps. |
| `-Pflagon.wasmOpt=path` | The `wasm-opt` that release builds run. Defaults to the one on `PATH`. |
| `-Pflagon.wasmTools=path` | The `wasm-tools` the `wasi` task runs. Defaults to the one on `PATH`. |
| `-Pflagon.wasmtime=path` | The `wasmtime` that `wasiTest` runs. Defaults to the one on `PATH`. |

## From your own project

Flagon publishes its modules and the `dev.jayanpatel.flagon.bundle` plugin to GitHub Packages. GitHub Packages needs a token with `read:packages`, even for public packages. Put it in `~/.gradle/gradle.properties` as `flagonUsername` and `flagonPassword`. For a complete project, see `examples/standalone`. `make standalone` builds it against the local Maven repository.

Run Gradle on JDK 25. The patched TeaVM and the Flagon build tools are Java 25 classes, and they run inside the Gradle JVM. Set `toolchainVersion=25` in `gradle/gradle-daemon-jvm.properties`.

```kotlin
// settings.gradle.kts
pluginManagement {
    repositories {
        maven("https://maven.pkg.github.com/KingJayan/flagon") {
            name = "flagon"
            credentials(PasswordCredentials::class)
        }
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        maven("https://maven.pkg.github.com/KingJayan/flagon") {
            name = "flagon"
            credentials(PasswordCredentials::class)
        }
        mavenCentral()
    }
}
```

```kotlin
// build.gradle.kts
import dev.jayanpatel.flagon.build.FlagonVersions

plugins {
    id("dev.jayanpatel.flagon.bundle") version "x.y.z" // a flagon release
}

dependencies {
    implementation("dev.jayanpatel.flagon:flagon:${FlagonVersions.flagon}")
}

bundle {
    mainClass.set("com.example.BrowserMain")
    catalogClass.set("com.example.BrowserCatalog")
}
```

`FlagonVersions.flagon` is the plugin's own version, so the modules always match the plugin. `dev.jayanpatel.flagon:flagon` holds the runtime, the platforms, LWJGL and the class libraries. The plugin adds `dev.jayanpatel.flagon:toolchain` and `dev.jayanpatel.flagon:teavm` on its own.

Write the entry point, the catalog and the settings as for a [bundle module](#bundle-modules). The build tasks are `bundle` and `bundleFast`.

## Output

Each bundle writes these files to `build/flagon/`. `make bundles` copies them to `web/public/flagon/`.

| File | What it holds |
| --- | --- |
| `wasm/<name>.wasm` | WebAssembly GC that pauses through a coroutine rewrite. |
| `jspi/<name>.wasm` | WebAssembly GC that pauses through JSPI. It is smaller and faster. |
| `wasm/<name>.wasm.map`, `wasm/src/` | The source map and the Java sources it points to, in `-Pflagon.debug` builds. The same for `jspi/`. |
| `js/<name>.js` | JavaScript, for browsers without WebAssembly GC. |
| `<name>.pack` | The resource pack: every non-class file, gzipped. |
| `<name>.files/` | Resources of `apartFrom` size or larger, or named in `apart.txt`, by SHA-256. |
| `html/<name>.<backend>.html` | With `html` set, one file that holds the loader, the code and the resources. The backend is `js`, `wasm` or `jspi`. It opens without a server, and `?program=<id>` picks the program. It has no workers and no TCP. |
| `<name>.catalog.json` | The program list, when `catalogClass` is set. |

Serve all of these files. The page picks a backend when it loads.

## WASI

The `wasi` task builds a bundle module as a WASI preview 2 component that holds no JavaScript. It needs [wasm-tools](https://github.com/bytecodealliance/wasm-tools). For a complete example, see `bundles/wasi`. `make wasi` builds it and runs its programs under wasmtime.

The entry point starts on `WasiPlatform` and exits with the status that `boot` returns:

```kotlin
dependencies {
    implementation(project(":runtime"))
    implementation(project(":platform:wasi"))
    implementation(project(":toolchain:jdk-shims"))
}

bundle {
    mainClass.set("com.example.ToolMain")
}
```

```java
public static void main(String[] arguments) {
    System.exit(FlagonRuntime.boot(WasiPlatform.create(arguments), registry()));
}
```

`./gradlew :your-bundle:wasi` writes `build/wasi/<name>.wasm`. Run it with the WebAssembly proposals it uses, and preopen a directory for `java.io`:

```bash
wasmtime run -W gc=y,function-references=y,exceptions=y --dir ./data::/ build/wasi/tool.wasm game --verbose
```

The first argument picks the program, as `?program=` does in a page. A static `@Export` method that takes and returns only primitives becomes a function of the component. You can call it without starting a program:

```java
@Export(name = "checksum")
public static long checksum(int seed) { ... }
```

```bash
wasmtime run -W gc=y,function-references=y,exceptions=y --invoke 'checksum(7)' build/wasi/tool.wasm
```

Export names are in kebab case. An export that takes or returns an object fails the build. So does a bundle that reaches browser code, and the error names the methods that reach it. See [WASI](compatibility.md#wasi) for what runs.

## Deploy

The output is static, so any static host can serve it. A program that opens sockets also needs the socket proxy.

### Socket proxy

A page cannot open TCP connections. So Flagon sends each socket over a WebSocket to `/__flagon/tcp` on the page's origin, and the proxy opens the TCP or TLS connection.

`make dev` includes a proxy that can reach only its own loopback ports. In production, serve the site and the proxy together:

```bash
make build-site
cd web && bun run proxy -- --root dist --host 0.0.0.0 --port 8080 \
  --token "$FLAGON_PROXY_TOKEN" \
  --allow game.example.com:25565
```

Open the page with `?proxytoken=<token>`. The socket sends the token as a `flagon.<base64url>` WebSocket subprotocol.

| Option | Default | What it does |
| --- | --- | --- |
| `--root` | `dist` | Sets the folder to serve. |
| `--host` | `127.0.0.1` | Sets the bind address. A non-loopback address needs `--token`. |
| `--port` | `8080` | Sets the port. |
| `--token` | none | Sets the token that each connection must send. |
| `--allow` | `localhost:*`, `127.0.0.1:*`, `[::1]:*` | Lists the destinations as `host:port`. `*` matches any port. Repeat the option or separate entries with commas. |
| `--origin` | the page's own origin | Adds origins that may connect. |
| `--allowed-host` | the bind address | Adds `Host` header values to accept. |
| `--tls-ca` | none | Adds trusted CA certificates (PEM) for TLS destinations. |

### Embedding

A host page loads a bundle and sets `window.__flagonHost` to get its events. See [Host bridge](architecture.md#host-bridge).

Once a WebAssembly bundle starts, its `@Export` methods are on `globalThis.__flagonExports`. They take and return numbers with no JavaScript in between, so `__flagonExports.add(40, 2)` calls Java directly.

A JavaScript bundle is an ES module. It exports `main`, the static `@JSExport` methods of the main class, and each class that has `@JSExport` members. `js/<name>.d.ts` declares them for TypeScript, along with the JSO interfaces they use:

```ts
import { greet } from './flagon/js/sandbox.js';

greet('flagon'); // "Hello, flagon!"
```

Do not put both `@Export` and `@JSExport` on one method. The WebAssembly bundle would export the name twice and fail to load.

## Stable API

Downstream code can rely on these. Anything else may change.

| Surface | What it is for |
| --- | --- |
| `org.lwjgl.*` | The LWJGL 2 and LWJGL 3 APIs that Flagon supports. |
| `FlagonRuntime.boot` | Starting the runtime. |
| `Program`, `ProgramRegistry`, `MainProgram`, `ProgramCatalog` | Registering programs. |
| `BrowserPlatform.create` | Making the browser platform. |
| `@Reflectable`, `flagon.reflect.*` | Choosing what reflection keeps. |
| `window.__flagonHost` | The bridge to the host page. |
| `dev.jayanpatel.flagon:flagon`, `dev.jayanpatel.flagon:toolchain`, `dev.jayanpatel.flagon:teavm` | The published artifacts. |
| `dev.jayanpatel.flagon.bundle` | The bundle plugin and its `bundle` settings. |
