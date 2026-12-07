package java.security;

import java.util.Set;

public interface AlgorithmConstraints {

    boolean permits(Set<CryptoPrimitive> primitives, Key key);
}
