# Getting started

Flagon compiles desktop Java bytecode to WebAssembly GC and JavaScript before the page loads. Unmodified LWJGL 2 and LWJGL 3 programs then run in a browser tab, with no JVM in the page.

## Requirements

- JDK 25 or later.
- [Bun](https://bun.sh).
- `ffmpeg`, but only if a JAR ships Ogg Vorbis audio.
- A browser with WebAssembly GC: Chrome 119+, Firefox 120+ or Safari 18.2+. Other browsers get the JavaScript bundle.

## Build and run

```bash
make setup   # install web dependencies and Playwright browsers
make bundles # compile the bundles
make dev     # serve the site at http://127.0.0.1:5273
```

The site has four pages:

| Page | Path | What it does |
| --- | --- | --- |
| Home | `/` | Links to the other pages. A link with a query, such as `/?bundle=sandbox`, opens Demos. |
| Demos | `/demo/` | Runs the sample bundles. On a local server, it also lists every test program. |
| Playground | `/playground/` | Compiles and runs Java source in the browser. |
| Docs | `/docs/` | Shows this documentation. |

## Run your own JAR

1. Put the application JAR in `vendor/<name>/` and its runtime libraries in `vendor/<name>/deps/`.
2. Run `make app`.
3. Run `make dev` and open `/play/`.

[Packaging](packaging.md) lists the options.

## Page parameters

The Demos page and `/play/` read these query parameters:

| Parameter | Value | Default |
| --- | --- | --- |
| `bundle` | `sandbox`, `example` or a program in `vendor/` | On `/play/`, the first program. On Demos, `sandbox` on a local host and the first demo elsewhere. |
| `backend` | `wasm` or `js` | `wasm` if the browser has WebAssembly GC |
| `program` | a program id from the bundle's catalog | the first program |
| `arg` | one program argument; repeat it for more | none |
| `proxytoken` | the token of a [socket proxy](packaging.md#socket-proxy) | none |
| `view` | `all` shows every test program and `demos` shows only the demos. Demos page only. | `all` on a local or private host |

With `wasm`, the page loads the JSPI build if the browser has `WebAssembly.Suspending`. If not, it loads the coroutine build.

## Make targets

| Target | What it does |
| --- | --- |
| `make setup` | Installs web dependencies and Playwright browsers. |
| `make bundles` | Compiles every bundle. |
| `make fast` | Compiles only the WebAssembly bundles, which is quicker during development. |
| `make debug` | Compiles every bundle with WebAssembly source maps, so browser devtools can step through the Java sources. |
| `make bundles-release` | Compiles release bundles and checks them against their size budgets. |
| `make app` | Compiles each program in `vendor/<name>/` into the bundle `<name>`. Set `APP` to build only one, `BACKENDS` (`wasm`, `jspi`, `js`) to build only some backends, and `FAST_ANALYSIS=1` to compile faster. |
| `make vendor` | Fetches the programs listed as submodules in `.gitmodules`. |
| `make minecraft` | Downloads Minecraft versions from Mojang into `vendor/<version>/`. Set `MINECRAFT` to one or more versions. |
| `make playground` | Compiles javac and TeaVM to WebAssembly for the playground. |
| `make dev` | Starts the development server on port 5273. |
| `make serve` | Serves the built site together with the socket proxy. |
| `make build-site` | Builds the site for deployment. |
| `make test` | Runs the JVM unit tests. |
| `make browser` | Runs the Playwright tests in Chromium and Firefox. |
| `make lint`, `make typecheck` | Run the Java and web linters and the type checker. |
| `make check` | Runs the same checks as CI. |
| `make clean` | Deletes build and test output. |

`make help` prints the full list.

## Playground

The playground runs javac and TeaVM 0.17 in a Web Worker, so no server compiles your code. Each run has limits:

- 64 KB of source.
- 10 seconds of run time.
- 2,000 lines of output.

Your program runs in a second worker, and **Stop** ends it. The playground uses the stock TeaVM class library instead of Flagon's, so LWJGL is not available there.

## Next

- [Packaging](packaging.md): build a bundle and ship it.
- [Compatibility](compatibility.md): what works in a browser.
- [Architecture](architecture.md): how the build and the runtime fit together.
- [API reference](api.md): the public classes.
