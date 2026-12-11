import { test, expect } from '@playwright/test';
import { BACKENDS, open, watchForFailures } from './harness';

for (const backend of BACKENDS) {
    test.describe(`jdk gaps on ${backend}`, () => {
        test('reports mem ceiling', async ({ page }) => {
            const { failures } = watchForFailures(page);
            await open(page, backend, 'program=jdkgaps');

            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            const log = page.getByTestId('log');
            await expect(log).toContainText(/jdkgaps: the memory ceiling is \d+mb/);
            await expect(log).toContainText('jdkgaps: starting a process is refused by name');
            await expect(log).toContainText('jdkgaps: the java vendor is Flagon');
            await expect(log).toContainText('jdkgaps: loading a native library is refused by name');
            expect(failures).toEqual([]);
        });

        test('answers game calls', async ({ page }) => {
            await open(page, backend, 'program=jdkgaps');

            await expect(page.getByTestId('state')).toHaveText('exited', { timeout: 30_000 });
            const log = page.getByTestId('log');
            await expect(log).toContainText(
                'jdkgaps: the superclass of a string is class java.lang.Object',
            );
            await expect(log).toContainText('jdkgaps: rint and round give 2.0 -0.0 4.0 -2 0 -2');
            await expect(log).toContainText('jdkgaps: negated zeros are -0.0 -0.0');
            await expect(log).toContainText(
                'jdkgaps: an array list extends java.util.AbstractList<E>',
            );
            await expect(log).toContainText('jdkgaps: a string is anonymous false');
            await expect(log).toContainText('jdkgaps: punycode writes a name as xn--mnchen-3ya.de');
            await expect(log).toContainText('jdkgaps: writeBytes appends 3 bytes');
            await expect(log).toContainText(
                'jdkgaps: a replacement with an unmatched group gives %s and %2$s',
            );
            await expect(log).toContainText('jdkgaps: a block by its constant name strips mnchen');
            await expect(log).toContainText('jdkgaps: the sql day is 2026-01-02');
            await expect(log).toContainText('jdkgaps: uptime is at least 0ms true');
            await expect(log).toContainText('jdkgaps: a wrapped runnable answers null');
            await expect(log).toContainText('jdkgaps: a concurrent key set walks to key');
            await expect(log).toContainText(
                'jdkgaps: making a directory twice leaves a directory true',
            );
            await expect(log).toContainText('jdkgaps: a jar file system reads back zipped');
            await expect(log).toContainText('jdkgaps: a copy-on-write list filters to [kept]');
            await expect(log).toContainText('jdkgaps: an array of arrays is 2x3 holding 7');
            await expect(log).toContainText('jdkgaps: a catch for a failed class setup compiles');
            await expect(log).toContainText('jdkgaps: a catch for a missing class compiles');
            await expect(log).toContainText('jdkgaps: a failed class setup wraps setup');
            await expect(log).toContainText(
                'jdkgaps: four bytes make an ipv4 address true at 127.0.0.1',
            );
            await expect(log).toContainText(
                'jdkgaps: sixteen bytes make a loopback ipv6 address true',
            );
            await expect(log).toContainText(
                'jdkgaps: a connection through a named proxy opens true',
            );
            await expect(log).toContainText('jdkgaps: a missing stream fails where it is made');
            await expect(log).toContainText('jdkgaps: missing options fail where they are made');
            await expect(log).toContainText('jdkgaps: a lambda of a missing type is made true');
            await expect(log).toContainText(
                'jdkgaps: a reader on a missing class fails where it is made',
            );
            await expect(log).toContainText('jdkgaps: a probe for var handles finds none');
            await expect(log).toContainText("jdkgaps: a library's annotation reads console 0");
            await expect(log).toContainText(
                'jdkgaps: with nothing to take a deflater writes its header, 2 bytes, then 0, and an ' +
                    'inflater reads 0',
            );
            await expect(log).toContainText('jdkgaps: references to nothing read null and null');
            await expect(log).toContainText('jdkgaps: an empty select waits out its time true');
            await expect(log).toContainText(
                'jdkgaps: another thread wakes a select holding 0 keys',
            );
            await expect(log).toContainText('jdkgaps: a shutdown hook runs on exit');
        });
    });
}
