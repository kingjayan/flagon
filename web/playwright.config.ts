import { defineConfig, devices } from '@playwright/test';

const chosen = process.argv.filter((arg) => arg.startsWith('--project'));
const servedRuns = chosen.length === 0 || chosen.some((arg) => arg.includes('served'));

export default defineConfig({
    testDir: './tests',
    timeout: 90_000,
    fullyParallel: true,
    forbidOnly: !!process.env.CI,
    retries: process.env.CI ? 1 : 0,
    // ci shards each project
    workers: process.env.CI ? '100%' : undefined,
    reporter: process.env.CI ? [['github'], ['blob']] : 'list',
    use: {
        baseURL: 'http://127.0.0.1:5273',
        trace: 'on-first-retry',
    },
    projects: [
        {
            name: 'bundles',
            testMatch: /.*\.setup\.ts/,
        },
        {
            name: 'chromium',
            dependencies: ['bundles'],
            // needs the webgpu project's browser flags
            testIgnore: '**/webgpu.spec.ts',
            use: {
                ...devices['Desktop Chrome'],
                launchOptions: {
                    args: ['--autoplay-policy=no-user-gesture-required', '--mute-audio'],
                },
            },
        },
        {
            name: 'firefox',
            dependencies: ['bundles'],
            // firefox runs only these
            testMatch: [
                '**/boot.spec.ts',
                '**/classloader.spec.ts',
                '**/concurrency.spec.ts',
                '**/coverage.spec.ts',
                '**/crypto.spec.ts',
                '**/docs.spec.ts',
                '**/files.spec.ts',
                '**/freetype.spec.ts',
                '**/graphics.spec.ts',
                '**/html.spec.ts',
                '**/http.spec.ts',
                '**/image.spec.ts',
                '**/jdkgaps.spec.ts',
                '**/landing.spec.ts',
                '**/liveness.spec.ts',
                '**/locale.spec.ts',
                '**/lwjgl3.spec.ts',
                '**/net.spec.ts',
                '**/pausing.spec.ts',
                '**/playground.spec.ts',
                '**/policy.spec.ts',
                '**/proxy.spec.ts',
                '**/resources.spec.ts',
                '**/serial.spec.ts',
                '**/shapes.spec.ts',
                '**/shutdownhook.spec.ts',
                '**/tls.spec.ts',
                '**/tunnel.spec.ts',
                '**/vulkan.spec.ts',
                '**/webapis.spec.ts',
                '**/workers.spec.ts',
            ],
            // FIREFOX=installed: real firefox, which has the optimizing wasm tier
            use: {
                ...devices['Desktop Firefox'],
                ...(process.env.FIREFOX === 'installed' ? { channel: 'moz-firefox' } : {}),
            },
        },
        {
            // the sandbox opts into webgpu; chromium exposes it with this flag
            name: 'webgpu',
            dependencies: ['bundles'],
            testMatch: [
                '**/webgpu.spec.ts',
                '**/glescoverage.spec.ts',
                '**/fixedfunction.spec.ts',
                '**/framebuffer.spec.ts',
                '**/gl33.spec.ts',
                '**/glcore.spec.ts',
                '**/gles.spec.ts',
                '**/halfshader.spec.ts',
                '**/render.spec.ts',
                '**/shaders.spec.ts',
                '**/texture.spec.ts',
                '**/core-profile.spec.ts',
                '**/lwjgl3.spec.ts',
                '**/vulkan.spec.ts',
            ],
            // ci's software adapter stalls long-running animated demos; real gpus run them
            testIgnore: process.env.CI
                ? ['**/render.spec.ts', '**/shaders.spec.ts', '**/texture.spec.ts']
                : [],
            // the full build: the headless shell's software adapter drops its instance
            use: {
                ...devices['Desktop Chrome'],
                channel: 'chromium',
                launchOptions: {
                    args: [
                        '--enable-unsafe-webgpu',
                        '--autoplay-policy=no-user-gesture-required',
                        '--mute-audio',
                        ...(process.platform === 'linux'
                            ? [
                                  '--enable-features=Vulkan',
                                  '--use-vulkan=swiftshader',
                                  '--use-webgpu-adapter=swiftshader',
                                  '--use-angle=swiftshader',
                                  '--ignore-gpu-blocklist',
                                  // the gpu compositor loses or stalls webgpu canvases here
                                  '--disable-gpu-compositing',
                              ]
                            : []),
                    ],
                },
            },
        },
        {
            name: 'served',
            dependencies: ['bundles'],
            testMatch: /(net|policy)\.spec\.ts/,
            use: { ...devices['Desktop Chrome'], baseURL: 'http://127.0.0.1:4273' },
        },
    ],
    webServer: [
        {
            command: process.env.CI ? 'bun run preview -- --port 5273' : 'bun run dev',
            url: 'http://127.0.0.1:5273',
            reuseExistingServer: !process.env.CI,
            timeout: 60_000,
        },
        ...(servedRuns
            ? [
                  {
                      // ci builds dist earlier
                      command:
                          (process.env.CI ? '' : 'bun run build && ') +
                          'bun run proxy -- --root dist --host 127.0.0.1 --port 4273 --probes',
                      url: 'http://127.0.0.1:4273',
                      reuseExistingServer: !process.env.CI,
                      timeout: 180_000,
                  },
              ]
            : []),
    ],
});
