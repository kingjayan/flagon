# Packaging

A browser cannot load a JAR at run time. The build links the application, its libraries and Flagon into one bundle ahead of time.

There are three ways to make a bundle:

- **`vendor/`**: put each program's JARs in a folder under `vendor/` and run `make app`. No build files.
- **A bundle module**: a Gradle module in this repository that applies the `flagon.bundle` plugin. Use it for several programs, your own entry point or custom settings.
- **Your own project**: a Gradle build outside this repository that applies the published `dev.jayanpatel.flagon.bundle` plugin. See [From your own project](#from-your-own-project).

## From vendor/

Each folder under `vendor/` that holds a JAR is a program. The folder name is the bundle name:

```text
vendor/
  1.8.9/
    1.8.9.jar        the program
    deps/            its libraries
    assets/          files it reads by path
    preserve.txt
    reflect.txt
    apart.txt
    serial.txt
    bundle.properties
  my-tool/
    my-tool.jar      a program without libraries
```

1. Put the program's JAR in `vendor/<name>/` and its runtime libraries in `vendor/<name>/deps/`. Leave out the desktop LWJGL JARs and natives: Flagon supplies `org.lwjgl.*`.
2. Run `make app` to build every program, or `make app APP=<name>` to build one.
3. Run `make dev` and open `/play/?bundle=<name>`.

A name uses letters, digits, `.`, `_` and `-`, and is not `sandbox`, `pausing`, `example` or `wasi`.

The build:

1. Merges the program's JARs in file name order, then the JARs in `deps/`. For a duplicate class, the first JAR wins.
2. Finds the entry point from the `Main-Class` manifest header, or from a class with a `main` method.
3. Writes a direct entry point, so the call graph survives tree shaking.
4. Compiles the `<name>` bundle for every backend and lists it in `/flagon/apps.json`.

`APP` limits the build to one program, so the site lists only that one.

`BACKENDS` limits the build to some backends, for a faster edit loop: `make app APP=<name> BACKENDS=jspi`. It takes a comma list of `wasm`, `jspi` and `js`. Other backends keep their last build.

`FAST_ANALYSIS=1` compiles about 2.5 times faster, and the bundle grows about 10%. It uses TeaVM's coarse call graph, like the `fastAnalysis` setting.

### Files beside the JARs

Folders in `vendor/<name>/` other than `deps/` ship with the bundle. The program reads their files by path from the working directory `/`. They are read-only. See [Shipped files](compatibility.md#shipped-files).

### Glob lists

These files sit in the program's folder.

Some libraries find their own classes by scanning the classpath. Log4j 2 finds its pattern converters this way. List the packages such a library scans in `preserve.txt`.

A library that calls methods or reads fields by name needs its classes in `reflect.txt`.

`apart.txt` lists resources that load after the program starts, outside the pack. A glob matches a resource name, or the name a launcher asset index gives an object. Use it for files the program does not read at startup.

`serial.txt` lists the `Serializable` classes that `ObjectOutputStream` and `ObjectInputStream` handle. Without the file, the build keeps the fields of every `Serializable` class, which can exhaust the compiler's memory on a large program. An empty file keeps none. `make minecraft` writes an empty one.

The files take one glob per line. `*` stops at a package boundary and `**` does not. A line that starts with `#` is a comment.

`bundle.properties` sets `compilerMemory` and `fastAnalysis` for the program, one `key=value` per line. `make minecraft` sets `fastAnalysis=true` and `compilerMemory=11264` for versions that need Java 17 or later.

```text
# vendor/my-tool/reflect.txt
com.example.config.*
com.example.model.**
```

### Constructors

`make app` keeps the constructors of the classes that the JARs can get a `Class` object of without an instance, so `Class.newInstance` and `Constructor.newInstance` work for them:

- a class literal, such as `Foo.class`;
- a string that holds a class name, as `Class.forName` takes it;
- a class name in a file under `META-INF/`, such as a service list;
- a type argument in a class's generic signature, as a Gson `TypeToken` subclass has;
- a field type of a class above, which Gson constructs.

A class found only by a name built at run time needs a line in `reflect.txt`. `make app` logs the count. It warns past 10,000 constructors and stops past 50,000. Narrow it to your packages:

```bash
./gradlew bundles "-Pflagon.app.reflect=com.example.**"
```

### Audio

`make app` re-encodes Ogg Vorbis files at quality 0 through `ffmpeg`. It keeps the original where the new file saves less than 15%. Files of 256 KiB or more, such as music, load after the program starts, smallest first.

### Minecraft

`make minecraft` downloads any client version Mojang lists into `vendor/<version>/`: the client JAR, the libraries that run in a browser into `deps/`, and the assets in the launcher's layout. It leaves out LWJGL, JInput and platform natives, which Flagon replaces. It checks each file's SHA-1 and skips files it already has, so a rerun only fetches what is missing, and removes JARs the version no longer lists. It writes the three glob files when the folder has none. Languages other than English and the world preset images load after the game starts.

```bash
make minecraft MINECRAFT="1.8.9 1.12.2"
make app APP=1.8.9
```

If `.gitmodules` lists `vendor/<version>`, `make minecraft` fetches that submodule first, so its glob files win.

### Sharing a program

A program other contributors test with is a Git submodule in `vendor/<name>/`. Its repository holds the program's folder: the JAR, `deps/` and the glob files. `vendor/` is ignored, so add it with `-f`:

```bash
git submodule add -f https://example.com/my-tool.git vendor/my-tool
```

Run `make vendor` to fetch every shared program, then `make app`. Share a program only if its license allows redistribution. Minecraft is not shared this way: each contributor downloads it from Mojang.

## Bundle modules

A bundle module is a Gradle module that applies `flagon.bundle`. `examples/bundle` is a complete example.

### 1. Add the module

Add the module to `settings.gradle.kts`, and add its path to `bundleProjects` in the root `build.gradle.kts` so `make bundles` copies its output into the site.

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

The desktop LWJGL JARs must not be on the bundle's classpath. They hide Flagon's `org.lwjgl.*` classes and break the build.

Add the class libraries the application needs:

| Module | Adds |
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

The entry point registers each program and boots the runtime. Use method references, so the compiler sees the call graph.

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

The page picks a program with `?program=`. With no program, the runtime runs the first one. The rest of the arguments go to the program.

### 3. Write the catalog

The catalog lists the bundle's programs for the page. The build runs the catalog class on the JVM, never in the page.

```java
public final class BrowserCatalog {
    public static void main(String[] arguments) throws IOException {
        ProgramCatalog.writeTo(BrowserMain.registry(), arguments[0]);
    }
}
```

### Settings

| Setting | Default | Use |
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
| `fastAnalysis` | false | Uses TeaVM's coarse call graph, which fits large programs. Release builds then optimize less. |
| `vorbisQuality` | unset | Re-encodes Ogg Vorbis at this quality. Unset keeps the files. |
| `apartFrom` | 0 | Resources this size in bytes or larger load beside the pack. 0 keeps all of them in it. |
| `apart` | empty | Globs of resources that load beside the pack at any size. A program in `vendor/` reads its `apart.txt`. |
| `html` | `-Pflagon.html` | Also writes each build as one HTML file. |
| `webgpu` | false | Draws with [WebGPU](compatibility.md#webgpu) where the browser has it, else WebGL 2, and runs [Vulkan](compatibility.md#vulkan) on WebGPU. Adds the backend to the bundle. |
| `preserve` | `-Pflagon.preserve` | Globs of classes that only a classpath scan names. A program in `vendor/` reads its `preserve.txt`. |
| `wasmOpt` | `-Pflagon.wasmOpt`, then the `PATH` | The binaryen `wasm-opt` that release builds run. In this repository, the one in `web/node_modules`. |
| `shrinkCoroutineWasm` | true | Runs `wasm-opt` on the coroutine WebAssembly in release builds. |
| `wasiMainClass` | `mainClass` | The entry point of the [WASI component](#wasi). |

### Gradle properties

| Property | Use |
| --- | --- |
| `-Pflagon.release` | Release build: optimized, obfuscated, shrunk with `wasm-opt`. |
| `-Pflagon.debug` | WebAssembly keeps its names and gets a source map and the Java sources. Skips `wasm-opt`. |
| `-Pflagon.html` | Also writes each build as one HTML file. |
| `-Pflagon.backends=list` | Builds only these backends: a comma list of `wasm`, `jspi` and `js`. Defaults to all. |
| `-Pflagon.fastAnalysis` | Sets `fastAnalysis` for every bundle. |
| `-Pflagon.preserve=globs` | Classes that only a classpath scan names. Defaults to `preserve.txt` for a program in `vendor/`. |
| `-Pflagon.app.reflect=globs` | Narrows the constructors `make app` keeps. |
| `-Pflagon.wasmOpt=path` | The `wasm-opt` that release builds run. Defaults to the one on `PATH`. |
| `-Pflagon.wasmTools=path` | The `wasm-tools` the `wasi` task runs. Defaults to the one on `PATH`. |
| `-Pflagon.wasmtime=path` | The `wasmtime` that `wasiTest` runs. Defaults to the one on `PATH`. |

## From your own project

Flagon publishes its modules and the `dev.jayanpatel.flagon.bundle` plugin to GitHub Packages. GitHub Packages needs a token with `read:packages`, also for public packages. Put it in `~/.gradle/gradle.properties` as `flagonUsername` and `flagonPassword`. `examples/standalone` is a complete project. `make standalone` builds it against the local Maven repository.

Run Gradle on JDK 25. The patched TeaVM and the Flagon build tools are Java 25 classes, and they run in the Gradle JVM. Set `toolchainVersion=25` in `gradle/gradle-daemon-jvm.properties`.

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

`FlagonVersions.flagon` is the plugin's version, so the modules match it. `dev.jayanpatel.flagon:flagon` holds the runtime, the platforms, LWJGL and the class libraries. The plugin adds `dev.jayanpatel.flagon:toolchain` and `dev.jayanpatel.flagon:teavm` itself.

The entry point, the catalog and the settings are the same as in a [bundle module](#bundle-modules). The tasks are `bundle` and `bundleFast`.

## Output

Each bundle writes these files to `build/flagon/`. `make bundles` copies them to `web/public/flagon/`.

| File | Contents |
| --- | --- |
| `wasm/<name>.wasm` | WebAssembly GC. Pauses with a coroutine rewrite. |
| `jspi/<name>.wasm` | WebAssembly GC. Pauses with JSPI, so it is smaller and faster. |
| `wasm/<name>.wasm.map`, `wasm/src/` | The source map and the Java sources it points to, in `-Pflagon.debug` builds. The same for `jspi/`. |
| `js/<name>.js` | JavaScript, for browsers without WebAssembly GC. |
| `<name>.pack` | The resource pack: every non-class file, gzipped. |
| `<name>.files/` | Resources of `apartFrom` size or larger, or named in `apart.txt`, by SHA-256. |
| `html/<name>.<backend>.html` | One file with the loader, the code and the resources, with `html` set. The backend is `js`, `wasm` or `jspi`. Opens without a server. `?program=<id>` picks the program. No workers or TCP. |
| `<name>.catalog.json` | The program list, when `catalogClass` is set. |

Serve all of them. The page picks the backend at load time.

## WASI

The `wasi` task builds a bundle module as a WASI preview 2 component, with no JavaScript in it. It needs [wasm-tools](https://github.com/bytecodealliance/wasm-tools). `bundles/wasi` is a complete example, and `make wasi` builds it and runs its programs under wasmtime.

The entry point boots on `WasiPlatform` and exits with the status `boot` returns:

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

The first argument picks the program, as `?program=` does in a page. A static method with `@Export` that takes and returns only primitives is a function of the component, which runs with no program started:

```java
@Export(name = "checksum")
public static long checksum(int seed) { ... }
```

```bash
wasmtime run -W gc=y,function-references=y,exceptions=y --invoke 'checksum(7)' build/wasi/tool.wasm
```

Export names are kebab case. An export that takes or returns an object fails the build. A bundle that reaches browser code also fails the build, which names the methods that reach it. See [WASI](compatibility.md#wasi) for what runs.

## Deploy

The output is static. Any static host serves it. A program that opens sockets also needs the socket proxy.

### Socket proxy

A page cannot open TCP connections. Flagon sends each socket over a WebSocket to `/__flagon/tcp` on the page's origin. The proxy opens the TCP or TLS connection.

`make dev` includes a proxy that reaches only its own loopback ports. For production, serve the site and the proxy together:

```bash
make build-site
cd web && bun run proxy -- --root dist --host 0.0.0.0 --port 8080 \
  --token "$FLAGON_PROXY_TOKEN" \
  --allow game.example.com:25565
```

Open the page with `?proxytoken=<token>`. The socket sends it as a `flagon.<base64url>` WebSocket subprotocol.

| Option | Default | Use |
| --- | --- | --- |
| `--root` | `dist` | The folder to serve. |
| `--host` | `127.0.0.1` | The bind address. A non-loopback address needs `--token`. |
| `--port` | `8080` | The port. |
| `--token` | none | The token each connection must send. |
| `--allow` | `localhost:*`, `127.0.0.1:*`, `[::1]:*` | Destinations as `host:port`. `*` matches any port. Repeat or separate with commas. |
| `--origin` | the page's own origin | Extra origins that may connect. |
| `--allowed-host` | the bind address | Extra `Host` header values to accept. |
| `--tls-ca` | none | Extra trusted CA certificates (PEM) for TLS destinations. |

### Embedding

A host page loads a bundle and sets `window.__flagonHost` to receive its events. See [Host bridge](architecture.md#host-bridge).

The `@Export` methods of a WebAssembly bundle are on `globalThis.__flagonExports` once it starts. They take and return numbers, with no JavaScript between, so `__flagonExports.add(40, 2)` calls Java directly.

A JavaScript bundle is an ES module. It exports `main`, the static `@JSExport` methods of the main class, and each class with `@JSExport` members. `js/<name>.d.ts` declares these for TypeScript, with the JSO interfaces they name:

```ts
import { greet } from './flagon/js/sandbox.js';

greet('flagon'); // "Hello, flagon!"
```

A method cannot have both `@Export` and `@JSExport`. The WebAssembly bundle would export its name twice and fail to load.

## Stable API

These are stable for downstream use. Everything else may change.

| Surface | Use |
| --- | --- |
| `org.lwjgl.*` | The LWJGL 2 and LWJGL 3 APIs Flagon supports. |
| `FlagonRuntime.boot` | Starts the runtime. |
| `Program`, `ProgramRegistry`, `MainProgram`, `ProgramCatalog` | Registers programs. |
| `BrowserPlatform.create` | Makes the browser platform. |
| `@Reflectable`, `flagon.reflect.*` | Controls what reflection keeps. |
| `window.__flagonHost` | The host page bridge. |
| `dev.jayanpatel.flagon:flagon`, `dev.jayanpatel.flagon:toolchain`, `dev.jayanpatel.flagon:teavm` | Published artifacts. |
| `dev.jayanpatel.flagon.bundle` | The bundle plugin and its `bundle` settings. |
