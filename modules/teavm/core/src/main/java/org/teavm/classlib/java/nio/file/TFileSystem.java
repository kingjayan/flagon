/*
 *  Copyright 2025 Alexey Andreev.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package org.teavm.classlib.java.nio.file;

import java.io.Closeable;
import java.io.IOException;
import java.util.Set;
import java.util.regex.Pattern;
import org.teavm.classlib.java.nio.file.attribute.TUserPrincipalLookupService;
import org.teavm.classlib.java.nio.file.spi.TFileSystemProvider;

public abstract class TFileSystem implements Closeable {
    public abstract TPath getPath(String first, String... more);

    public abstract boolean isOpen();

    public abstract boolean isReadOnly();

    public abstract String getSeparator();

    public abstract Iterable<TPath> getRootDirectories();

    public abstract Set<String> supportedFileAttributeViews();

    public abstract TFileSystemProvider provider();

    public TPathMatcher getPathMatcher(String syntaxAndPattern) {
        return matcher(syntaxAndPattern);
    }

    public TWatchService newWatchService() throws IOException {
        throw new UnsupportedOperationException("a page watches no files");
    }

    public TUserPrincipalLookupService getUserPrincipalLookupService() {
        throw new UnsupportedOperationException("a page has no users");
    }

    // glob syntax to a regex
    private static TPathMatcher matcher(String syntaxAndPattern) {
        int colon = syntaxAndPattern.indexOf(':');
        if (colon <= 0) {
            throw new IllegalArgumentException(syntaxAndPattern);
        }
        String syntax = syntaxAndPattern.substring(0, colon);
        String pattern = syntaxAndPattern.substring(colon + 1);
        Pattern regex = switch (syntax.toLowerCase()) {
            case "glob" -> Pattern.compile(regex(pattern));
            case "regex" -> Pattern.compile(pattern);
            default -> throw new UnsupportedOperationException("Syntax '" + syntax + "' not recognized");
        };
        return path -> regex.matcher(path.toString()).matches();
    }

    private static String regex(String glob) {
        StringBuilder regex = new StringBuilder();
        boolean group = false;
        for (int at = 0; at < glob.length(); at++) {
            char c = glob.charAt(at);
            switch (c) {
                case '*' -> {
                    if (at + 1 < glob.length() && glob.charAt(at + 1) == '*') {
                        regex.append(".*");
                        at++;
                    } else {
                        regex.append("[^/]*");
                    }
                }
                case '?' -> regex.append("[^/]");
                case '{' -> {
                    regex.append("(?:");
                    group = true;
                }
                case '}' -> {
                    regex.append(')');
                    group = false;
                }
                case ',' -> regex.append(group ? "|" : ",");
                case '[' -> {
                    int end = glob.indexOf(']', at + 1);
                    if (end < 0) {
                        throw new IllegalArgumentException("Missing ']' in " + glob);
                    }
                    String set = glob.substring(at + 1, end);
                    regex.append('[').append(set.startsWith("!") ? "^" + set.substring(1) : set).append(']');
                    at = end;
                }
                case '\\' -> {
                    if (++at < glob.length()) {
                        regex.append(Pattern.quote(String.valueOf(glob.charAt(at))));
                    }
                }
                default -> regex.append(Character.isLetterOrDigit(c) ? String.valueOf(c)
                        : Pattern.quote(String.valueOf(c)));
            }
        }
        return regex.toString();
    }
}
