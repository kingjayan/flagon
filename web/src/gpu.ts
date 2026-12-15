type Gpu = any;
type Done = (result: unknown) => void;

export interface GpuHelper {
    available(): boolean;
    requestDevice(features: string, done: Done): void;
    lost(device: Gpu): boolean;
    limit(device: Gpu, name: string): number;
    info(device: Gpu, name: string): string;
    configure(context: Gpu, device: Gpu, format: string, alpha: boolean): void;
    createBuffer(device: Gpu, size: number, usage: number): Gpu;
    writeBuffer(
        queue: Gpu,
        buffer: Gpu,
        offset: number,
        data: Int8Array,
        start: number,
        size: number,
    ): void;
    createTexture(
        device: Gpu,
        format: string,
        dimension: string,
        width: number,
        height: number,
        layers: number,
        levels: number,
        samples: number,
        usage: number,
    ): Gpu;
    createView(
        texture: Gpu,
        format: string | null,
        dimension: string,
        baseLevel: number,
        levels: number,
        baseLayer: number,
        layers: number,
        aspect: string,
    ): Gpu;
    writeTexture(
        queue: Gpu,
        texture: Gpu,
        level: number,
        x: number,
        y: number,
        z: number,
        aspect: string,
        data: Int8Array,
        offset: number,
        bytesPerRow: number,
        rows: number,
        width: number,
        height: number,
        depth: number,
    ): void;
    createSampler(
        device: Gpu,
        u: string,
        v: string,
        w: string,
        mag: string,
        min: string,
        mip: string,
        lodMin: number,
        lodMax: number,
        compare: string | null,
        anisotropy: number,
    ): Gpu;
    createShaderModule(device: Gpu, code: string): Gpu;
    createBindGroupLayout(device: Gpu, entries: Gpu[]): Gpu;
    createPipelineLayout(device: Gpu, layout: Gpu): Gpu;
    createComputePipeline(device: Gpu, layout: Gpu, module: Gpu): Gpu;
    createRenderPipelineAsync(device: Gpu, descriptor: Gpu, done: (pipeline: Gpu) => void): void;
    createBindGroup(device: Gpu, layout: Gpu, entries: Gpu[]): Gpu;
    bindResource(entries: Gpu[], binding: number, resource: Gpu): void;
    bindBuffer(entries: Gpu[], binding: number, buffer: Gpu, offset: number, size: number): void;
    bindWholeBuffer(entries: Gpu[], binding: number, buffer: Gpu): void;
    createOcclusionQuerySet(device: Gpu, count: number): Gpu;
    submit(queue: Gpu, encoder: Gpu): void;
    setBindGroup(pass: Gpu, group: Gpu, first: number, second: number): void;
    setBlendConstant(pass: Gpu, r: number, g: number, b: number, a: number): void;
    copyTexture(
        encoder: Gpu,
        source: Gpu,
        sourceLevel: number,
        sx: number,
        sy: number,
        sz: number,
        target: Gpu,
        targetLevel: number,
        tx: number,
        ty: number,
        tz: number,
        width: number,
        height: number,
        depth: number,
    ): void;
    copyTextureToBuffer(
        encoder: Gpu,
        texture: Gpu,
        level: number,
        x: number,
        y: number,
        z: number,
        aspect: string,
        buffer: Gpu,
        offset: number,
        bytesPerRow: number,
        width: number,
        height: number,
    ): void;
    copyBufferToTexture(
        encoder: Gpu,
        buffer: Gpu,
        offset: number,
        bytesPerRow: number,
        rows: number,
        texture: Gpu,
        level: number,
        x: number,
        y: number,
        z: number,
        aspect: string,
        width: number,
        height: number,
        depth: number,
    ): void;
    create(device: Gpu, kind: string, descriptor: Gpu): Gpu;
    release(object: Gpu): void;
    writeTextureRange(
        queue: Gpu,
        destination: Gpu,
        data: Int8Array,
        start: number,
        size: number,
        layout: Gpu,
        width: number,
        height: number,
        depth: number,
    ): void;
    copyRegion(
        encoder: Gpu,
        kind: string,
        source: Gpu,
        target: Gpu,
        width: number,
        height: number,
        depth: number,
    ): void;
    setBindGroupOffsets(pass: Gpu, index: number, group: Gpu, offsets: Uint32Array): void;
    setVertexRange(pass: Gpu, slot: number, buffer: Gpu, offset: number, size: number): void;
    setIndexRange(pass: Gpu, buffer: Gpu, format: string, offset: number, size: number): void;
    drawFrom(pass: Gpu, buffer: Gpu, offset: number, indexed: boolean): void;
    whenDone(queue: Gpu, done: () => void): void;
    read(buffer: Gpu, size: number, done: Done): void;
    wantsFrame(): boolean;
    frame(width: number, height: number, row: number, data: Int8Array): void;
}

export interface GpuFrame {
    width: number;
    height: number;
    row: number;
    data: Uint8Array;
}

declare global {
    var __flagonGpu: GpuHelper | undefined;
    var __flagonGraphics: string | undefined;
    var __flagonFrameWanted: boolean | undefined;
    var __flagonFrame: GpuFrame | undefined;
}

const LIMITS = [
    'maxStorageBuffersPerShaderStage',
    'maxUniformBuffersPerShaderStage',
    'maxInterStageShaderVariables',
    'maxColorAttachmentBytesPerSample',
    'maxTextureDimension2D',
    'maxTextureArrayLayers',
    'maxTextureDimension3D',
    'maxBufferSize',
    'maxStorageBufferBindingSize',
    'maxUniformBufferBindingSize',
    'maxVertexBuffers',
    'maxSampledTexturesPerShaderStage',
    'maxSamplersPerShaderStage',
    'maxBindingsPerBindGroup',
];

let reported = 0;

// a lost device rejects pending promises; device.lost already reports it
function ignore(): void {}

function gpu(): Gpu {
    return (navigator as Gpu).gpu;
}

async function open(features: string): Promise<Gpu> {
    const adapter = await gpu().requestAdapter({ powerPreference: 'high-performance' });
    if (!adapter) {
        return null;
    }
    const requiredFeatures = features.split(',').filter((name) => adapter.features.has(name));
    const requiredLimits: Record<string, number> = {};
    for (const name of LIMITS) {
        if (adapter.limits[name] !== undefined) {
            requiredLimits[name] = adapter.limits[name];
        }
    }
    const device = await adapter.requestDevice({ requiredFeatures, requiredLimits });
    device.flagonInfo = adapter.info ?? {};
    device.flagonErrors = 0;
    device.onuncapturederror = (event: Gpu) => {
        device.flagonErrors++;
        if (device.flagonErrors <= 20) {
            console.error(`webgpu: ${event.error.message}`);
        }
    };
    device.lost.then(() => {
        device.flagonLost = true;
    });
    return device;
}

function helper(): GpuHelper {
    return {
        available: () => typeof navigator !== 'undefined' && !!gpu(),
        requestDevice(features, done) {
            open(features).then(done, (error: unknown) => {
                console.warn(`webgpu: ${String(error)}`);
                done(null);
            });
        },
        lost: (device) => !!device.flagonLost,
        limit: (device, name) => device.limits[name] ?? 0,
        info: (device, name) => String(device.flagonInfo[name] ?? ''),
        configure(context, device, format, alpha) {
            context.configure({
                device,
                format,
                alphaMode: alpha ? 'premultiplied' : 'opaque',
                usage: 0x10,
            });
        },
        createBuffer: (device, size, usage) => device.createBuffer({ size, usage }),
        writeBuffer(queue, buffer, offset, data, start, size) {
            queue.writeBuffer(buffer, offset, data.buffer, data.byteOffset + start, size);
        },
        createTexture(device, format, dimension, width, height, layers, levels, samples, usage) {
            return device.createTexture({
                format,
                dimension,
                size: [width, height, layers],
                mipLevelCount: levels,
                sampleCount: samples,
                usage,
            });
        },
        createView(texture, format, dimension, baseLevel, levels, baseLayer, layers, aspect) {
            const descriptor: Record<string, unknown> = {
                dimension,
                baseMipLevel: baseLevel,
                mipLevelCount: levels,
                baseArrayLayer: baseLayer,
                arrayLayerCount: layers,
                aspect,
            };
            if (format) {
                descriptor.format = format;
            }
            return texture.createView(descriptor);
        },
        writeTexture(
            queue,
            texture,
            level,
            x,
            y,
            z,
            aspect,
            data,
            offset,
            bytesPerRow,
            rows,
            w,
            h,
            d,
        ) {
            queue.writeTexture(
                { texture, mipLevel: level, origin: [x, y, z], aspect },
                data,
                { offset, bytesPerRow, rowsPerImage: rows },
                [w, h, d],
            );
        },
        createSampler(device, u, v, w, mag, min, mip, lodMin, lodMax, compare, anisotropy) {
            const descriptor: Record<string, unknown> = {
                addressModeU: u,
                addressModeV: v,
                addressModeW: w,
                magFilter: mag,
                minFilter: min,
                mipmapFilter: mip,
                lodMinClamp: lodMin,
                lodMaxClamp: lodMax,
                maxAnisotropy: anisotropy,
            };
            if (compare) {
                descriptor.compare = compare;
            }
            return device.createSampler(descriptor);
        },
        createShaderModule(device, code) {
            const module = device.createShaderModule({ code });
            module.getCompilationInfo().then((info: Gpu) => {
                const error = info.messages.find((message: Gpu) => message.type === 'error');
                if (error && reported++ < 5) {
                    console.error(
                        `webgpu shader ${error.lineNum}:${error.linePos} ${error.message}\n${code}`,
                    );
                }
            }, ignore);
            return module;
        },
        createBindGroupLayout: (device, entries) => device.createBindGroupLayout({ entries }),
        createPipelineLayout: (device, layout) =>
            device.createPipelineLayout({ bindGroupLayouts: [layout] }),
        createComputePipeline: (device, layout, module) =>
            device.createComputePipeline({ layout, compute: { module, entryPoint: 'main' } }),
        createRenderPipelineAsync(device, descriptor, done) {
            device.createRenderPipelineAsync(descriptor).then(done, ignore);
        },
        createBindGroup: (device, layout, entries) => device.createBindGroup({ layout, entries }),
        bindResource(entries, binding, resource) {
            entries.push({ binding, resource });
        },
        bindBuffer(entries, binding, buffer, offset, size) {
            entries.push({ binding, resource: { buffer, offset, size } });
        },
        bindWholeBuffer(entries, binding, buffer) {
            entries.push({ binding, resource: { buffer } });
        },
        createOcclusionQuerySet: (device, count) =>
            device.createQuerySet({ type: 'occlusion', count }),
        submit(queue, encoder) {
            queue.submit([encoder.finish()]);
        },
        setBindGroup(pass, group, first, second) {
            pass.setBindGroup(0, group, [first, second]);
        },
        setBlendConstant(pass, r, g, b, a) {
            pass.setBlendConstant([r, g, b, a]);
        },
        copyTexture(encoder, source, sl, sx, sy, sz, target, tl, tx, ty, tz, w, h, d) {
            encoder.copyTextureToTexture(
                { texture: source, mipLevel: sl, origin: [sx, sy, sz] },
                { texture: target, mipLevel: tl, origin: [tx, ty, tz] },
                [w, h, d],
            );
        },
        copyTextureToBuffer(encoder, texture, level, x, y, z, aspect, buffer, offset, row, w, h) {
            encoder.copyTextureToBuffer(
                { texture, mipLevel: level, origin: [x, y, z], aspect },
                { buffer, offset, bytesPerRow: row, rowsPerImage: h },
                [w, h, 1],
            );
        },
        copyBufferToTexture(
            encoder,
            buffer,
            offset,
            row,
            rows,
            texture,
            level,
            x,
            y,
            z,
            aspect,
            w,
            h,
            d,
        ) {
            encoder.copyBufferToTexture(
                { buffer, offset, bytesPerRow: row, rowsPerImage: rows },
                { texture, mipLevel: level, origin: [x, y, z], aspect },
                [w, h, d],
            );
        },
        // the calls vulkan's driver makes beyond plain property access
        create: (device, kind, descriptor) => device[`create${kind}`](descriptor),
        release(object) {
            object.destroy?.();
        },
        writeTextureRange(queue, destination, data, start, size, layout, width, height, depth) {
            queue.writeTexture(destination, data.subarray(start, start + size), layout, [
                width,
                height,
                depth,
            ]);
        },
        copyRegion(encoder, kind, source, target, width, height, depth) {
            encoder[`copy${kind}`](source, target, [width, height, depth]);
        },
        setBindGroupOffsets(pass, index, group, offsets) {
            pass.setBindGroup(index, group, offsets, 0, offsets.length);
        },
        setVertexRange(pass, slot, buffer, offset, size) {
            if (size < 0) {
                pass.setVertexBuffer(slot, buffer, offset);
            } else {
                pass.setVertexBuffer(slot, buffer, offset, size);
            }
        },
        setIndexRange(pass, buffer, format, offset, size) {
            if (size < 0) {
                pass.setIndexBuffer(buffer, format, offset);
            } else {
                pass.setIndexBuffer(buffer, format, offset, size);
            }
        },
        drawFrom(pass, buffer, offset, indexed) {
            if (indexed) {
                pass.drawIndexedIndirect(buffer, offset);
            } else {
                pass.drawIndirect(buffer, offset);
            }
        },
        whenDone(queue, done) {
            queue.onSubmittedWorkDone().then(done);
        },
        read(buffer, size, done) {
            buffer.mapAsync(1, 0, size).then(
                () => {
                    const copy = new Int8Array(buffer.getMappedRange(0, size).slice(0));
                    buffer.unmap();
                    done(copy);
                },
                () => done(null),
            );
        },
        wantsFrame() {
            const wanted = globalThis.__flagonFrameWanted === true;
            globalThis.__flagonFrameWanted = false;
            return wanted;
        },
        frame(width, height, row, data) {
            globalThis.__flagonFrame = {
                width,
                height,
                row,
                data: new Uint8Array(data.buffer, data.byteOffset, data.length),
            };
        },
    };
}

export function installGpu(): void {
    globalThis.__flagonGpu ??= helper();
}
