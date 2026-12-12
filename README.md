<div align="center">
  <img src="web/docs/images/flagon-banner-nobg.png" alt="Flagon" width="350" />
<p>
    <a href="#quickstart">Quickstart</a> &nbsp;•&nbsp;
    <a href="https://flagon-nu.vercel.app/docs/">Docs</a> &nbsp;•&nbsp;
    <a href="https://flagon-nu.vercel.app/playground/">Playground</a> &nbsp;•&nbsp;
    <a href="https://flagon-nu.vercel.app/">Demos</a>
  </p>

[![TeaVM](https://img.shields.io/badge/TeaVM-434c5e?style=flat-square&logo=webassembly&logoColor=eceff4)](https://teavm.org)
[![Bun](https://img.shields.io/badge/Bun-2e3440?style=flat-square&logo=bun&logoColor=eceff4)](https://bun.sh)
[![Java 25+](https://img.shields.io/badge/Java-25+-d08770?style=flat-square&logo=openjdk&logoColor=2e3440)](https://openjdk.org/)
[![License](https://img.shields.io/badge/License-MIT-4c566a?style=flat-square)](LICENSE)
</div>

##
Flagon compiles desktop Java bytecode into browser-native WebAssembly GC and JavaScript using TeaVM, reimplementing LWJGL 2 & 3, OpenGL, Vulkan, OpenAL, OPFS filesystem persistence, and socket networking over browser APIs.

## Status

Try the demos, read the docs, and explore our Java playground at [flagon-nu.vercel.app](https://flagon-nu.vercel.app). The playground actively compiles with javac and TeaVM in the browser.

Current target is semi-full Minecraft 1.8.9/26.3, right now singleplayer worlds are playable in Chromium and Firefox, but is slow and functionality is pre-beta. See [Threads](https://flagon-nu.vercel.app/docs/?page=compatibility#threads).

>[!IMPORTANT]
>Flagon is not affiliated with or endorsed by Mojang Studios or Microsoft. It does not distribute Minecraft or any proprietary third-party content. Users must independently supply their own JAR files and assets, and are responsible for ensuring they have the necessary rights to use them. Flagon is not intended to facilitate software piracy or copyright infringement.

**Future**:
- Playable 1.8.9 performance
- Equal functionality across 1.8.9, 1.12.x, 1.20.x, and modern versions
- Native modded Minecraft (packaged into bundle, FabricMC) by runtime classloading
- Flagon CLI on Homebrew/MacPorts
- **WebGPU** (WGSL) option
- 3.0: Opus, bgfx, EGL, **assimp** support
- Native C backend with executable outputs (jpackage wrapper instead of TeaVM?)
- extended support to other TeaVM gaps(true OS threads and locks, java.util.concurrent, JNI, FFM, AWT, Swing, JavaFX, ImageIO) and C interops(jemalloc, libffi)

## Quickstart

Requires **JDK 25+** and **[Bun](https://bun.sh)**. `make app` also needs `ffmpeg` for a JAR with Ogg Vorbis audio.

```bash
make setup   # Install dependencies
make bundles # Compile and output bundles
make dev     # Start dev server at http://127.0.0.1:5273
```

To test a standalone JAR without setup, drop it in `vendor/<name>/` and run `make app` (see [Packaging](https://flagon-nu.vercel.app/docs/?page=packaging#from-vendor)).

>[!NOTE]
>**Networking (`make serve`):** host static build with the WSS-to-TCP bridge (see [Socket proxy](https://flagon-nu.vercel.app/docs/?page=packaging#socket-proxy)).

## Testing

```bash
make test      # JVM unit tests
make browser   # Playwright tests (Chromium & Firefox on both backends)
make check     # Full CI run
```

## Comparison

| Project | Target Input | Graphics Pipeline | Sockets & Filesystem | License |
| --- | --- | --- | --- | --- |
| **Flagon** | Unmodified JAR | Reimplemented on WebGL2 (LWJGL 2 & 3) | OPFS persistence + Proxied TCP | MIT |
| **TeaVM** |  Unmodified Bytecode | None (core classlib only) | In-memory only | Apache 2.0 |
| **CheerpJ** | Unmodified JAR | JVM virtualization (no desktop LWJGL) | Emulated virtual FS | Proprietary |
| **Eaglercraft** | Forked 1.8/1.12 Source | Custom WebGL port (Minecraft only) | IndexedDB / Local | Contested |

## License

Licensed under [MIT](https://github.com/KingJayan/flagon/blob/main/LICENSE).
