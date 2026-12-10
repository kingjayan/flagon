package org.lwjgl.util.shaderc;

import org.lwjgl.system.Callback;

public abstract class ShadercIncludeResultRelease extends Callback
        implements ShadercIncludeResultReleaseI {

    protected ShadercIncludeResultRelease() {
    }

    public static ShadercIncludeResultRelease create(ShadercIncludeResultReleaseI delegate) {
        return delegate instanceof ShadercIncludeResultRelease already ? already
                : new ShadercIncludeResultRelease() {
                    @Override
                    public void invoke(long user_data, long include_result) {
                        delegate.invoke(user_data, include_result);
                    }
                };
    }
}
