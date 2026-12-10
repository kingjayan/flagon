package org.lwjgl.stb;

import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryUtil;

// bilinear over 8-bit channels; the alpha placement of a layout does not matter for that
public class STBImageResize {
    public static final int STBIR_1CHANNEL = 1;
    public static final int STBIR_2CHANNEL = 2;
    public static final int STBIR_RGB = 3;
    public static final int STBIR_BGR = 0;
    public static final int STBIR_4CHANNEL = 5;
    public static final int STBIR_RGBA = 4;
    public static final int STBIR_BGRA = 6;
    public static final int STBIR_ARGB = 7;
    public static final int STBIR_ABGR = 8;
    public static final int STBIR_RA = 9;
    public static final int STBIR_AR = 10;
    public static final int STBIR_RGBA_PM = 11;
    public static final int STBIR_BGRA_PM = 12;
    public static final int STBIR_ARGB_PM = 13;
    public static final int STBIR_ABGR_PM = 14;
    public static final int STBIR_RA_PM = 15;
    public static final int STBIR_AR_PM = 16;
    public static final int STBIR_RGBA_NO_AW = 11;
    public static final int STBIR_BGRA_NO_AW = 12;
    public static final int STBIR_ARGB_NO_AW = 13;
    public static final int STBIR_ABGR_NO_AW = 14;
    public static final int STBIR_RA_NO_AW = 15;
    public static final int STBIR_AR_NO_AW = 16;
    public static final int STBIR_EDGE_CLAMP = 0;
    public static final int STBIR_EDGE_REFLECT = 1;
    public static final int STBIR_EDGE_WRAP = 2;
    public static final int STBIR_EDGE_ZERO = 3;
    public static final int STBIR_FILTER_DEFAULT = 0;
    public static final int STBIR_FILTER_BOX = 1;
    public static final int STBIR_FILTER_TRIANGLE = 2;
    public static final int STBIR_FILTER_CUBICBSPLINE = 3;
    public static final int STBIR_FILTER_CATMULLROM = 4;
    public static final int STBIR_FILTER_MITCHELL = 5;
    public static final int STBIR_FILTER_POINT_SAMPLE = 6;
    public static final int STBIR_FILTER_OTHER = 7;
    public static final int STBIR_TYPE_UINT8 = 0;
    public static final int STBIR_TYPE_UINT8_SRGB = 1;
    public static final int STBIR_TYPE_UINT8_SRGB_ALPHA = 2;
    public static final int STBIR_TYPE_UINT16 = 3;
    public static final int STBIR_TYPE_FLOAT = 4;
    public static final int STBIR_TYPE_HALF_FLOAT = 5;

    private STBImageResize() {
    }

    public static long nstbir_resize_uint8_linear(long input_pixels, int input_w, int input_h,
                                                  int input_stride_in_bytes, long output_pixels,
                                                  int output_w, int output_h,
                                                  int output_stride_in_bytes, int pixel_layout) {
        int channels = channels(pixel_layout);
        int inStride = input_stride_in_bytes == 0 ? input_w * channels : input_stride_in_bytes;
        int outStride = output_stride_in_bytes == 0 ? output_w * channels
                : output_stride_in_bytes;
        long target = output_pixels == MemoryUtil.NULL
                ? MemoryUtil.nmemAlloc((long) outStride * output_h) : output_pixels;
        ByteBuffer in = MemoryUtil.memByteBuffer(input_pixels, inStride * input_h);
        ByteBuffer out = MemoryUtil.memByteBuffer(target, outStride * output_h);
        for (int y = 0; y < output_h; y++) {
            float sourceY = Math.max(0f, (y + 0.5f) * input_h / output_h - 0.5f);
            int top = Math.min((int) sourceY, input_h - 1);
            int bottom = Math.min(top + 1, input_h - 1);
            float down = sourceY - top;
            for (int x = 0; x < output_w; x++) {
                float sourceX = Math.max(0f, (x + 0.5f) * input_w / output_w - 0.5f);
                int left = Math.min((int) sourceX, input_w - 1);
                int right = Math.min(left + 1, input_w - 1);
                float across = sourceX - left;
                for (int c = 0; c < channels; c++) {
                    float upper = mix(in.get(top * inStride + left * channels + c),
                            in.get(top * inStride + right * channels + c), across);
                    float lower = mix(in.get(bottom * inStride + left * channels + c),
                            in.get(bottom * inStride + right * channels + c), across);
                    out.put(y * outStride + x * channels + c,
                            (byte) Math.round(upper + (lower - upper) * down));
                }
            }
        }
        return target;
    }

    private static float mix(byte from, byte to, float amount) {
        int start = from & 0xFF;
        return start + ((to & 0xFF) - start) * amount;
    }

    private static int channels(int layout) {
        return switch (layout) {
            case STBIR_1CHANNEL -> 1;
            case STBIR_2CHANNEL, STBIR_RA, STBIR_AR, STBIR_RA_PM, STBIR_AR_PM -> 2;
            case STBIR_RGB, STBIR_BGR -> 3;
            default -> 4;
        };
    }
}
