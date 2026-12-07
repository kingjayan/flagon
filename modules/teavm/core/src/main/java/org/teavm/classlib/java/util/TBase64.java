/*
 *  Copyright 2023 ihromant.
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
package org.teavm.classlib.java.util;

import java.util.Arrays;
import org.teavm.classlib.impl.Base64Impl;

public final class TBase64 {
    private TBase64() {
    }

    public static Encoder getEncoder() {
        return new Encoder(Base64Impl.alphabet, true);
    }

    public static Encoder getUrlEncoder() {
        return new Encoder(Base64Impl.urlAlphabet, false);
    }

    public static Encoder getMimeEncoder() {
        return getMimeEncoder(76, new byte[] { '\r', '\n' });
    }

    public static Encoder getMimeEncoder(int lineLength, byte[] lineSeparator) {
        for (byte b : lineSeparator) {
            if (b == '=' || indexOf(Base64Impl.alphabet, b) >= 0) {
                throw new IllegalArgumentException("Illegal base64 line separator character 0x"
                        + Integer.toString(b & 0xFF, 16));
            }
        }
        return new Encoder(Base64Impl.alphabet, true, lineLength / 4 * 4, lineSeparator.clone());
    }

    private static int indexOf(byte[] alphabet, byte b) {
        for (int at = 0; at < alphabet.length; at++) {
            if (alphabet[at] == b) {
                return at;
            }
        }
        return -1;
    }

    public static class Encoder {
        private final byte[] mapping;
        private final boolean padding;
        private final int lineLength;
        private final byte[] separator;

        private Encoder(byte[] mapping, boolean padding) {
            this(mapping, padding, 0, null);
        }

        private Encoder(byte[] mapping, boolean padding, int lineLength, byte[] separator) {
            this.mapping = mapping;
            this.padding = padding;
            this.lineLength = lineLength;
            this.separator = separator;
        }

        public byte[] encode(byte[] src) {
            byte[] plain = Base64Impl.encode(src, mapping, padding);
            if (lineLength <= 0 || plain.length <= lineLength) {
                return plain;
            }
            int breaks = (plain.length - 1) / lineLength;
            byte[] lined = new byte[plain.length + breaks * separator.length];
            int to = 0;
            for (int from = 0; from < plain.length; from += lineLength) {
                if (from > 0) {
                    System.arraycopy(separator, 0, lined, to, separator.length);
                    to += separator.length;
                }
                int count = Math.min(lineLength, plain.length - from);
                System.arraycopy(plain, from, lined, to, count);
                to += count;
            }
            return lined;
        }

        public String encodeToString(byte[] src) {
            var bytes = encode(src);
            var chars = new char[bytes.length];
            for (var i = 0; i < bytes.length; ++i) {
                chars[i] = (char) (bytes[i] & 0xFF);
            }
            return new String(chars);
        }

        public Encoder withoutPadding() {
            return new Encoder(mapping, false, lineLength, separator);
        }
    }

    public static Decoder getDecoder() {
        return new Decoder(Base64Impl.reverse);
    }

    public static Decoder getUrlDecoder() {
        return new Decoder(Base64Impl.urlReverse);
    }

    public static Decoder getMimeDecoder() {
        return new Decoder(Base64Impl.reverse, true);
    }

    public static class Decoder {
        private final int[] mapping;
        private final boolean mime;

        private Decoder(int[] mapping) {
            this(mapping, false);
        }

        private Decoder(int[] mapping, boolean mime) {
            this.mapping = mapping;
            this.mime = mime;
        }

        public byte[] decode(byte[] src) {
            return Base64Impl.decode(mime ? alphabetOnly(src) : src, mapping);
        }

        // mime skips line breaks and anything else outside the alphabet
        private byte[] alphabetOnly(byte[] src) {
            byte[] kept = new byte[src.length];
            int n = 0;
            for (byte b : src) {
                if (b == '=' || mapping[b & 0xFF] >= 0) {
                    kept[n++] = b;
                }
            }
            return Arrays.copyOf(kept, n);
        }

        public byte[] decode(String src) {
            var bytes = new byte[src.length()];
            for (var i = 0; i < bytes.length; ++i) {
                bytes[i] = (byte) src.charAt(i);
            }
            return decode(bytes);
        }
    }
}
