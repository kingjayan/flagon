package org.teavm.classlib.java.net;

import java.io.IOException;
import java.util.jar.JarFile;

public abstract class TJarURLConnection extends TURLConnection {

    private final TURL jarFileURL;
    private final String entryName;

    protected TJarURLConnection(TURL url) throws TMalformedURLException {
        super(url);
        String spec = url.getFile();
        int separator = spec.indexOf("!/");
        if (separator < 0) {
            throw new TMalformedURLException("no !/ in spec");
        }
        jarFileURL = new TURL(spec.substring(0, separator));
        String entry = spec.substring(separator + 2);
        entryName = entry.isEmpty() ? null : entry;
    }

    public TURL getJarFileURL() {
        return jarFileURL;
    }

    public String getEntryName() {
        return entryName;
    }

    public abstract JarFile getJarFile() throws IOException;
}
