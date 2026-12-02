package dev.jayanpatel.flagon.platform.webgpu.glsl;

// wgsl that reads vertex attributes and indices from storage buffers, for layouts and
// primitive modes that webgpu vertex buffers cannot express
public final class Pull {
    // attribute buffers take slots 0..6, the index buffer slot 7
    public static final int SLOTS = 7;
    public static final int INDEX_SLOT = 7;
    public static final int FIRST_BINDING = 80;
    public static final int CONSTANT = 15;

    // draw.w flags
    public static final int INDEX_MASK = 3;
    public static final int ROTATE = 32;

    private Pull() {
    }

    static String bindings() {
        StringBuilder out = new StringBuilder();
        for (int slot = 0; slot <= INDEX_SLOT; slot++) {
            out.append("@group(0) @binding(").append(FIRST_BINDING + slot)
                    .append(") var<storage, read> gpu_pull").append(slot)
                    .append(": array<u32>;\n");
        }
        out.append("fn gpu_word(slot: u32, word: u32) -> u32 {\n  switch slot {\n");
        for (int slot = 0; slot < INDEX_SLOT; slot++) {
            out.append("    case ").append(slot).append("u: { return gpu_pull").append(slot)
                    .append("[word]; }\n");
        }
        out.append("    default: { return gpu_pull").append(INDEX_SLOT).append("[word]; }\n");
        return out.append("  }\n}\n").append(FUNCTIONS).toString();
    }

    private static final String FUNCTIONS = """
            fn gpu_bytes(slot: u32, address: u32, count: u32) -> u32 {
              let shift = (address & 3u) * 8u;
              var value = gpu_word(slot, address >> 2u) >> shift;
              if (shift + count * 8u > 32u) {
                value = value | (gpu_word(slot, (address >> 2u) + 1u) << (32u - shift));
              }
              if (count == 4u) { return value; }
              return value & ((1u << (count * 8u)) - 1u);
            }
            fn gpu_address(d: vec4<u32>, vertex: u32, instance: u32) -> u32 {
              return d.y + select(vertex, instance / max(d.w, 1u), d.w != 0u) * d.z;
            }
            fn gpu_raw(slot: u32, address: u32, kind: u32, c: u32) -> u32 {
              switch kind {
                case 0u, 1u: { return gpu_bytes(slot, address + c, 1u); }
                case 2u, 3u, 7u: { return gpu_bytes(slot, address + c * 2u, 2u); }
                default: { return gpu_bytes(slot, address + c * 4u, 4u); }
              }
            }
            fn gpu_fetch_f(location: u32, vertex: u32, instance: u32) -> vec4<f32> {
              let d = gpu_c.attributes[location];
              let slot = d.x & 255u;
              let format = d.x >> 8u;
              let kind = format & 15u;
              let size = (format >> 4u) & 7u;
              let normalized = (format & 128u) != 0u;
              if (kind == 15u) { return bitcast<vec4<f32>>(gpu_c.constants[location]); }
              let address = gpu_address(d, vertex, instance);
              if (kind == 9u || kind == 10u) {
                let p = gpu_bytes(slot, address, 4u);
                let parts = vec4<u32>(p & 1023u, (p >> 10u) & 1023u, (p >> 20u) & 1023u, p >> 30u);
                if (kind == 10u) {
                  let v = vec4<f32>(parts);
                  return select(v, v / vec4<f32>(1023.0, 1023.0, 1023.0, 3.0), normalized);
                }
                let shifts = vec4<u32>(22u, 22u, 22u, 30u);
                let v = vec4<f32>(bitcast<vec4<i32>>(parts << shifts) >> shifts);
                return select(v, max(v / vec4<f32>(511.0, 511.0, 511.0, 1.0), vec4<f32>(-1.0)),
                    normalized);
              }
              var r = vec4<f32>(0.0, 0.0, 0.0, 1.0);
              for (var c = 0u; c < size; c++) {
                let raw = gpu_raw(slot, address, kind, c);
                var v: f32;
                switch kind {
                  case 0u: {
                    let s = f32(bitcast<i32>(raw << 24u) >> 24u);
                    v = select(s, max(s / 127.0, -1.0), normalized);
                  }
                  case 1u: { v = select(f32(raw), f32(raw) / 255.0, normalized); }
                  case 2u: {
                    let s = f32(bitcast<i32>(raw << 16u) >> 16u);
                    v = select(s, max(s / 32767.0, -1.0), normalized);
                  }
                  case 3u: { v = select(f32(raw), f32(raw) / 65535.0, normalized); }
                  case 4u: {
                    let s = f32(bitcast<i32>(raw));
                    v = select(s, max(s / 2147483647.0, -1.0), normalized);
                  }
                  case 5u: { v = select(f32(raw), f32(raw) / 4294967295.0, normalized); }
                  case 7u: { v = unpack2x16float(raw).x; }
                  case 8u: { v = f32(bitcast<i32>(raw)) / 65536.0; }
                  default: { v = bitcast<f32>(raw); }
                }
                r[c] = v;
              }
              return r;
            }
            fn gpu_fetch_i(location: u32, vertex: u32, instance: u32) -> vec4<u32> {
              let d = gpu_c.attributes[location];
              let slot = d.x & 255u;
              let format = d.x >> 8u;
              let kind = format & 15u;
              let size = (format >> 4u) & 7u;
              if (kind == 15u) { return gpu_c.constants[location]; }
              let address = gpu_address(d, vertex, instance);
              var r = vec4<u32>(0u, 0u, 0u, 1u);
              for (var c = 0u; c < size; c++) {
                let raw = gpu_raw(slot, address, kind, c);
                switch kind {
                  case 0u: { r[c] = bitcast<u32>(bitcast<i32>(raw << 24u) >> 24u); }
                  case 2u: { r[c] = bitcast<u32>(bitcast<i32>(raw << 16u) >> 16u); }
                  default: { r[c] = raw; }
                }
              }
              return r;
            }
            // vertex id, instance id and point corner for a vertex of the converted draw
            fn gpu_locate(vi: u32, ii: u32) -> vec3<u32> {
              let mode = gpu_c.draw.x;
              let count = max(gpu_c.draw.z, 1u);
              let flags = gpu_c.draw.w;
              var s = 0u;
              var instance = ii;
              var corner = 0u;
              switch mode {
                case 0u: {
                  corner = vi;
                  s = ii % count;
                  instance = ii / count;
                }
                case 1u, 2u, 3u: {
                  let l = vi / 2u;
                  var k = vi % 2u;
                  if ((flags & 32u) != 0u) { k = 1u - k; }
                  if (mode == 1u) { s = 2u * l + k; }
                  else if (mode == 3u) { s = l + k; }
                  else { s = (l + k) % count; }
                }
                default: {
                  let t = vi / 3u;
                  var k = vi % 3u;
                  if ((flags & 32u) != 0u) { k = (k + 2u) % 3u; }
                  if (mode == 4u) { s = 3u * t + k; }
                  else if (mode == 5u) {
                    s = t + select(k, select(select(2u, 0u, k == 1u), 1u, k == 0u), (t & 1u) != 0u);
                  } else { s = select(t + k, 0u, k == 0u); }
                }
              }
              let indexType = flags & 3u;
              if (indexType == 0u) {
                return vec3<u32>(gpu_c.draw.y + s, instance, corner);
              }
              let size = select(select(4u, 2u, indexType == 2u), 1u, indexType == 1u);
              return vec3<u32>(gpu_bytes(7u, gpu_c.draw2.x + s * size, size), instance, corner);
            }
            """;
}
