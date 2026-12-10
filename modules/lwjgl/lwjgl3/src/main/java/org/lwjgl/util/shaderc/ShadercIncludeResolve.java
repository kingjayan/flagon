package org.lwjgl.util.shaderc;

import org.lwjgl.system.Callback;

public abstract class ShadercIncludeResolve extends Callback implements ShadercIncludeResolveI {

    protected ShadercIncludeResolve() {
    }

    public static ShadercIncludeResolve create(ShadercIncludeResolveI delegate) {
        return delegate instanceof ShadercIncludeResolve already ? already
                : new ShadercIncludeResolve() {
                    @Override
                    public long invoke(long user_data, long requested_source, int type,
                                       long requesting_source, long include_depth) {
                        return delegate.invoke(user_data, requested_source, type,
                                requesting_source, include_depth);
                    }
                };
    }
}
