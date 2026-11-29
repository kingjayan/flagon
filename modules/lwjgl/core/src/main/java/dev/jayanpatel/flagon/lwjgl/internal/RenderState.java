package dev.jayanpatel.flagon.lwjgl.internal;

public interface RenderState {
    float[] modelView();

    float[] projection();

    boolean isTextureEnabled(int unit);

    float[] textureMatrix(int unit);

    TextureEnvironment textureEnvironment();

    TextureGeneration textureGeneration();

    boolean isAlphaTestEnabled();

    float alphaTestThreshold();

    float red();

    float green();

    float blue();

    float alpha();

    float s(int unit);

    float t(int unit);

    float pointSize();

    Lighting lighting();

    int revision(int group);

    float normalX();

    float normalY();

    float normalZ();
}
