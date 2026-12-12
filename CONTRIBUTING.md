# Contributing

## Setup

Requires JDK 25+ and [Bun](https://bun.sh). also requires `ffmpeg` for building JARs with Ogg Vorbis audio.

```bash
make setup    # web deps and Playwright browsers
make bundles  # compile all bundles
make dev      # site at http://127.0.0.1:5273
```

Read [Architecture](https://flagon-nu.vercel.app/docs/?page=architecture) before a large change. The other pages under [web/docs/](https://flagon-nu.vercel.app/docs) are the user docs.

## Builds

All builds write to `web/public/flagon/`, builds are cached.

| Command | Output | Use | CI |
| --- | --- | --- | --- |
| `make fast` | WebAssembly, dev | quickest loop | none |
| `make bundles` | WebAssembly + JavaScript, dev | default | pull requests, about 1 min cached |
| `make debug` | `bundles` + WebAssembly source maps | browser devtools | none |
| `make bundles-release` | `bundles` + `wasm-opt`, size budgets | classlib, shim or sandbox changes | `main`, about 2.5 min cached |

## Change

1. Open an issue first for any sort of feature request, refactor, or fix.
2. Branch from an up-to-date `main`.
3. Make sure to add tests paired with your change, as follows:
   - JVM logic: a JUnit test in the module.
   - Browser behavior: a program in `modules/bundles/sandbox` and a spec in `web/tests/`. To run a spec in Firefox, add it to the Firefox `testMatch` in `web/playwright.config.ts`.
4. Update `web/docs/` when behavior or API changes; enforced by `ApiReferenceTest`.

## Check

| Command | Checks |
| --- | --- |
| `make test` | JVM unit tests |
| `make browser` | Playwright tests in Chromium and Firefox (WASM and JS) |
| `make lint`, `make typecheck` | Java style, web lint, types |
| `make bundles-release` | Release bundles over `modules/toolchain/size-budget.txt` |
| `make check` | CI |

Notes:
- Run `make bundles-release` before you change class libraries, shims, or the sandbox
- Failing size budgets block the deploy
- Playwright's Firefox has no optimizing WebAssembly compiler, so its timings are 5-9x too slow for `make browser`
- Keep all files in `vendor/` gitignored. You can share programs as submodules there, and run `make vendor` to fetch them from `.gitmodules`.
- To test Minecraft, run `make minecraft MINECRAFT=<version>`, and it'll download the game directly from Mojang

## Commits and PRs

- Title: describes the change, short and lowercase. For example, `fix ci` or `add lwjgl 3 openal`; [Conventional Commit](https://www.conventionalcommits.org/en/v1.0.0/) style is *optional*, but in general the title should be fairly descriptive but brief.
- Body: `Closes #123.` for each issue it closes
- Split commits for diversified changes
- Keep one change per PR
- PRs will be squash-merged into main

## Writing

Docs, comments, issues and commit messages must be short, [ASD-STE100 Simplified Technical English](https://www.asd-ste100.org/), using concrete verbs. Remove filler and repeated information. Comments only where code is not obvious, avoiding JavaDoc.

## License

The repo and all contributions are licensed under the [MIT License](LICENSE).
