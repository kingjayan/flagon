package org.lwjgl.util.freetype;

import static org.lwjgl.util.freetype.FreeType.*;

import dev.jayanpatel.flagon.lwjgl.internal.SignedDistance;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

// module properties that FT_Property_Set keeps per library
final class Library {
    final Distance sdf = new Distance();
    final Distance bsdf = new Distance();

    static final class Distance {
        int spread = SignedDistance.DEFAULT_SPREAD;
        boolean flipSign;
        boolean flipY;
        boolean overlaps;
    }

    int set(String module, String property, ByteBuffer value) {
        Distance distance = distance(module);
        if (distance == null) {
            return FT_Err_Missing_Module;
        }
        ByteBuffer in = value.duplicate().order(ByteOrder.nativeOrder());
        switch (property) {
            case "spread" -> {
                int spread = in.getInt(in.position());
                if (spread < SignedDistance.MIN_SPREAD || spread > SignedDistance.MAX_SPREAD) {
                    return FT_Err_Invalid_Argument;
                }
                distance.spread = spread;
            }
            case "flip_sign" -> distance.flipSign = in.getInt(in.position()) != 0;
            case "flip_y" -> distance.flipY = in.getInt(in.position()) != 0;
            case "overlaps" -> distance.overlaps = in.get(in.position()) != 0;
            default -> {
                return FT_Err_Missing_Property;
            }
        }
        return FT_Err_Ok;
    }

    int get(String module, String property, ByteBuffer value) {
        Distance distance = distance(module);
        if (distance == null) {
            return FT_Err_Missing_Module;
        }
        ByteBuffer out = value.duplicate().order(ByteOrder.nativeOrder());
        switch (property) {
            case "spread" -> out.putInt(out.position(), distance.spread);
            case "flip_sign" -> out.putInt(out.position(), distance.flipSign ? 1 : 0);
            case "flip_y" -> out.putInt(out.position(), distance.flipY ? 1 : 0);
            case "overlaps" -> out.put(out.position(), (byte) (distance.overlaps ? 1 : 0));
            default -> {
                return FT_Err_Missing_Property;
            }
        }
        return FT_Err_Ok;
    }

    private Distance distance(String module) {
        return switch (module) {
            case "sdf" -> sdf;
            case "bsdf" -> bsdf;
            default -> null;
        };
    }
}
