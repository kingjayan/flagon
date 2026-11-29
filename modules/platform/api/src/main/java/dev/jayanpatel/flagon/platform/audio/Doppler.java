package dev.jayanpatel.flagon.platform.audio;

public final class Doppler {
    public static final float DEFAULT_FACTOR = 1.0f;
    public static final float DEFAULT_SPEED_OF_SOUND = 343.3f;

    private Doppler() {
    }

    public static float shift(float[] sourcePosition, float[] sourceVelocity,
                              float[] listenerPosition, float[] listenerVelocity,
                              float factor, float speedOfSound) {
        if (factor <= 0.0f || speedOfSound <= 0.0f) {
            return 1.0f;
        }
        float x = listenerPosition[0] - sourcePosition[0];
        float y = listenerPosition[1] - sourcePosition[1];
        float z = listenerPosition[2] - sourcePosition[2];
        float distance = (float) Math.sqrt(x * x + y * y + z * z);
        if (distance == 0.0f) {
            return 1.0f;
        }
        float limit = speedOfSound / factor;
        float towards = Math.min(project(listenerVelocity, x, y, z, distance), limit);
        float away = Math.min(project(sourceVelocity, x, y, z, distance), limit);

        float numerator = speedOfSound - factor * towards;
        float denominator = speedOfSound - factor * away;
        if (denominator <= 0.0f) {
            return 1.0f;
        }
        return Math.max(numerator / denominator, 0.0f);
    }

    private static float project(float[] velocity, float x, float y, float z, float distance) {
        return (velocity[0] * x + velocity[1] * y + velocity[2] * z) / distance;
    }
}
