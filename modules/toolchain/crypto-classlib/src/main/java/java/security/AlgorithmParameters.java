package java.security;

import java.security.spec.AlgorithmParameterSpec;
import java.security.spec.InvalidParameterSpecException;

// parameters held as the spec they came from; there is no encoded form
public class AlgorithmParameters {
    private final String algorithm;
    private AlgorithmParameterSpec spec;

    private AlgorithmParameters(String algorithm) {
        this.algorithm = algorithm;
    }

    public static AlgorithmParameters getInstance(String algorithm) {
        return new AlgorithmParameters(algorithm);
    }

    public final String getAlgorithm() {
        return algorithm;
    }

    public final void init(AlgorithmParameterSpec spec) throws InvalidParameterSpecException {
        if (this.spec != null) {
            throw new InvalidParameterSpecException("already initialized");
        }
        this.spec = spec;
    }

    public final <T extends AlgorithmParameterSpec> T getParameterSpec(Class<T> type)
            throws InvalidParameterSpecException {
        if (!type.isInstance(spec)) {
            throw new InvalidParameterSpecException(algorithm + " parameters are not a "
                    + type.getName());
        }
        return type.cast(spec);
    }

    @Override
    public final String toString() {
        return spec == null ? null : algorithm + " " + spec;
    }
}
