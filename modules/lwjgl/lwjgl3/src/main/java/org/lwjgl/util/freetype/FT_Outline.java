package org.lwjgl.util.freetype;

import java.nio.ByteBuffer;
import java.nio.ShortBuffer;
import org.lwjgl.BufferUtils;

public class FT_Outline {
    private final Face face;

    FT_Outline(Face face) {
        this.face = face;
    }

    public short n_contours() {
        return (short) face.contours;
    }

    public short n_points() {
        return (short) face.points;
    }

    public FT_Vector.Buffer points() {
        FT_Vector.Buffer points = FT_Vector.create(face.points);
        for (int point = 0; point < face.points; point++) {
            points.get(point).set(face.x[point], face.y[point]);
        }
        return points;
    }

    public ByteBuffer tags() {
        ByteBuffer tags = BufferUtils.createByteBuffer(face.points);
        for (int point = 0; point < face.points; point++) {
            tags.put(point, face.tags[point]);
        }
        return tags;
    }

    public ShortBuffer contours() {
        ShortBuffer ends = BufferUtils.createShortBuffer(face.contours);
        for (int contour = 0; contour < face.contours; contour++) {
            ends.put(contour, face.ends[contour]);
        }
        return ends;
    }

    public int flags() {
        return face.outlineFlags;
    }
}
