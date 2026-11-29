package dev.jayanpatel.flagon.platform.graphics;

public interface Canvas2D {
    int width();

    int height();

    void put(int[] argb, int offset, int stride, int x, int y, int width, int height);

    void get(int[] argb, int offset, int stride, int x, int y, int width, int height);

    void save();

    void restore();

    void setTransform(double m00, double m10, double m01, double m11, double m02, double m12);

    void beginPath();

    void moveTo(double x, double y);

    void lineTo(double x, double y);

    void quadTo(double cx, double cy, double x, double y);

    void curveTo(double cx1, double cy1, double cx2, double cy2, double x, double y);

    void ellipse(double cx, double cy, double rx, double ry, double start, double end,
                 boolean counterclockwise);

    void closePath();

    void clip(boolean evenOdd);

    void fill(boolean evenOdd);

    void stroke();

    void clearRect(double x, double y, double width, double height);

    void color(int argb);

    void line(double width, String cap, String join, double miterLimit, double[] dash,
              double dashPhase);

    void alpha(double alpha);

    void composite(String operation);

    void smoothing(boolean smooth);

    void font(String font);

    void fillText(String text, double x, double y);

    double[] measure(String text);

    void drawImage(Canvas2D source, double sx, double sy, double sw, double sh,
                   double dx, double dy, double dw, double dh);
}
