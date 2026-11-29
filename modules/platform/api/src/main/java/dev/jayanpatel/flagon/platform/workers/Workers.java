package dev.jayanpatel.flagon.platform.workers;

import dev.jayanpatel.flagon.platform.UnsupportedCapabilityException;

public interface Workers {
    boolean isAvailable();

    Channel spawn(String program, String... arguments);

    Channel parent();

    static Workers unavailable(String reason) {
        return new Workers() {
            @Override
            public boolean isAvailable() {
                return false;
            }

            @Override
            public Channel spawn(String program, String... arguments) {
                throw new UnsupportedCapabilityException(reason);
            }

            @Override
            public Channel parent() {
                return null;
            }
        };
    }
}
