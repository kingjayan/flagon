package java.security;

import java.math.BigInteger;
import java.util.Locale;

public abstract class Signature {
    private final String algorithm;

    protected Signature(String algorithm) {
        this.algorithm = algorithm;
    }

    public static Signature getInstance(String algorithm) throws NoSuchAlgorithmException {
        String asked = algorithm.toUpperCase(Locale.ROOT).replace("-", "");
        int with = asked.indexOf("WITH");
        String digest = with < 0 ? "" : switch (asked.substring(0, with)) {
            case "SHA", "SHA1" -> "SHA-1";
            case "SHA256" -> "SHA-256";
            case "SHA384" -> "SHA-384";
            case "SHA512" -> "SHA-512";
            default -> "";
        };
        String key = with < 0 ? "" : asked.substring(with + 4);
        if (!digest.isEmpty() && key.equals("RSA")) {
            return new RsaSignature(algorithm, digest);
        }
        if (!digest.isEmpty() && key.equals("ECDSA")) {
            return new EcSignature(algorithm, digest);
        }
        throw new NoSuchAlgorithmException(algorithm + " is not written here; SHA1, SHA256,"
                + " SHA384 and SHA512 with RSA or ECDSA are");
    }

    public static Signature getInstance(String algorithm, String provider)
            throws NoSuchAlgorithmException {
        return getInstance(algorithm);
    }

    public final String getAlgorithm() {
        return algorithm;
    }

    public abstract void initVerify(PublicKey key) throws InvalidKeyException;

    public abstract void initSign(PrivateKey key) throws InvalidKeyException;

    protected SecureRandom appRandom;

    public final void initSign(PrivateKey key, SecureRandom random) throws InvalidKeyException {
        appRandom = random;
        initSign(key);
    }

    public abstract void update(byte[] bytes, int at, int count) throws SignatureException;

    public final void update(byte[] bytes) throws SignatureException {
        update(bytes, 0, bytes.length);
    }

    public final void update(byte value) throws SignatureException {
        update(new byte[] {value}, 0, 1);
    }

    public abstract boolean verify(byte[] signature) throws SignatureException;

    public abstract byte[] sign() throws SignatureException;

    private static final class RsaSignature extends Signature {
        private final String digestName;

        private MessageDigest digest;
        private Rsa.Public forVerify;
        private Rsa.Private forSign;

        RsaSignature(String algorithm, String digestName) {
            super(algorithm);
            this.digestName = digestName;
        }

        @Override
        public void initVerify(PublicKey key) throws InvalidKeyException {
            if (!(key instanceof Rsa.Public found)) {
                throw new InvalidKeyException("this signature takes an rsa public key");
            }
            forVerify = found;
            forSign = null;
            start();
        }

        @Override
        public void initSign(PrivateKey key) throws InvalidKeyException {
            if (!(key instanceof Rsa.Private found)) {
                throw new InvalidKeyException("this signature takes an rsa private key");
            }
            forSign = found;
            forVerify = null;
            start();
        }

        private void start() throws InvalidKeyException {
            try {
                digest = MessageDigest.getInstance(digestName);
            } catch (NoSuchAlgorithmException missing) {
                throw new InvalidKeyException(digestName + " is not written here", missing);
            }
        }

        @Override
        public void update(byte[] bytes, int at, int count) throws SignatureException {
            if (digest == null) {
                throw new SignatureException("this signature has no key yet");
            }
            digest.update(bytes, at, count);
        }

        @Override
        public boolean verify(byte[] signature) throws SignatureException {
            if (forVerify == null) {
                throw new SignatureException("this signature has no public key to check with");
            }
            int size = (forVerify.modulus().bitLength() + 7) / 8;
            BigInteger number = new BigInteger(1, signature);
            if (number.compareTo(forVerify.modulus()) >= 0) {
                return false;
            }
            byte[] opened = fixedLength(
                    Rsa.apply(number, forVerify.exponent(), forVerify.modulus()), size);
            return MessageDigest.isEqual(opened, padded(digest.digest(), size));
        }

        @Override
        public byte[] sign() throws SignatureException {
            if (forSign == null) {
                throw new SignatureException("this signature has no private key to sign with");
            }
            int size = (forSign.modulus().bitLength() + 7) / 8;
            BigInteger number = new BigInteger(1, padded(digest.digest(), size));
            return fixedLength(Rsa.apply(number, forSign.exponent(), forSign.modulus()), size);
        }

        private byte[] padded(byte[] made, int size) throws SignatureException {
            byte[] named = Der.join(
                    Der.write(Der.SEQUENCE, Der.join(
                            Der.write(Der.OBJECT_ID, digestId()),
                            Der.write(Der.NULL, new byte[0]))),
                    Der.write(Der.OCTET_STRING, made));
            byte[] wrapped = Der.write(Der.SEQUENCE, named);
            if (wrapped.length > size - 11) {
                throw new SignatureException("this key is too small for a " + digestName
                        + " signature");
            }
            byte[] block = new byte[size];
            block[1] = 1;
            int padTo = size - wrapped.length - 1;
            java.util.Arrays.fill(block, 2, padTo, (byte) 0xFF);
            block[padTo] = 0;
            System.arraycopy(wrapped, 0, block, padTo + 1, wrapped.length);
            return block;
        }

        private byte[] digestId() {
            if ("SHA-1".equals(digestName)) {
                return new byte[] {0x2B, 0x0E, 0x03, 0x02, 0x1A};
            }
            byte last = switch (digestName) {
                case "SHA-384" -> 0x02;
                case "SHA-512" -> 0x03;
                default -> 0x01;
            };
            return new byte[] {0x60, (byte) 0x86, 0x48, 0x01, 0x65, 0x03, 0x04, 0x02, last};
        }

        private static byte[] fixedLength(BigInteger value, int size) {
            byte[] bytes = value.toByteArray();
            byte[] out = new byte[size];
            if (bytes.length >= size) {
                System.arraycopy(bytes, bytes.length - size, out, 0, size);
            } else {
                System.arraycopy(bytes, 0, out, size - bytes.length, bytes.length);
            }
            return out;
        }
    }

    private static final class EcSignature extends Signature {
        private final String digestName;

        private MessageDigest digest;
        private Ec.Public forVerify;
        private Ec.Private forSign;

        EcSignature(String algorithm, String digestName) {
            super(algorithm);
            this.digestName = digestName;
        }

        @Override
        public void initVerify(PublicKey key) throws InvalidKeyException {
            if (!(key instanceof Ec.Public found)) {
                throw new InvalidKeyException("this signature takes an ec public key");
            }
            forVerify = found;
            forSign = null;
            start();
        }

        @Override
        public void initSign(PrivateKey key) throws InvalidKeyException {
            if (!(key instanceof Ec.Private found)) {
                throw new InvalidKeyException("this signature takes an ec private key");
            }
            forSign = found;
            forVerify = null;
            if (appRandom == null) {
                appRandom = new SecureRandom();
            }
            start();
        }

        private void start() {
            try {
                digest = MessageDigest.getInstance(digestName);
            } catch (NoSuchAlgorithmException impossible) {
                throw new IllegalStateException(impossible);
            }
        }

        @Override
        public void update(byte[] bytes, int at, int count) throws SignatureException {
            if (digest == null) {
                throw new SignatureException("this signature has no key yet");
            }
            digest.update(bytes, at, count);
        }

        @Override
        public boolean verify(byte[] signature) throws SignatureException {
            if (forVerify == null) {
                throw new SignatureException("this signature has no public key to check with");
            }
            byte[] made = digest.digest();
            try {
                return Ec.verify(forVerify, made, signature);
            } catch (IllegalArgumentException unreadable) {
                throw new SignatureException("Invalid encoding for signature", unreadable);
            }
        }

        @Override
        public byte[] sign() throws SignatureException {
            if (forSign == null) {
                throw new SignatureException("this signature has no private key to sign with");
            }
            return Ec.sign(forSign, digest.digest(), appRandom);
        }
    }
}
