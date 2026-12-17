import"./modulepreload-polyfill-B5Qt9EMX.js";const we=`# API reference

This page lists every public type in \`runtime\`, \`platform/api\`, \`platform/browser\`, \`platform/wasi\`, \`platform/web\` and \`@Reflectable\`. Only the [stable API](packaging.md#stable-api) is fixed: \`FlagonRuntime\`, the program types, \`BrowserPlatform.create\` and \`@Reflectable\`. Anything else may change between releases.

\`platform/api\` holds the host contracts and the targets of the build's JDK reroutes. Application code never calls the reroute targets directly. The build sends JDK calls to them.

## dev.jayanpatel.flagon.runtime

### ConsoleStreams

Routes \`System.out\` and \`System.err\` into the platform console, one line at a time.

\`\`\`java
class ConsoleStreams
    static void install(ConsoleSink console);
    static void restore();
\`\`\`

### FlagonRuntime

Starts a platform and runs one program. \`boot\` installs the platform, routes \`System.out\` and URLs, picks the program from the first argument, runs it and reports each phase to the host. It returns 0, or -1 if a phase throws.

\`\`\`java
class FlagonRuntime
    static final String PHASE_PLATFORM;
    static final String PHASE_SELECT;
    static final String PHASE_PROGRAM;
    static int boot(Platform platform, ProgramRegistry registry);
\`\`\`

### MainProgram

A \`Program\` that calls a \`main(String[])\` method reference.

\`\`\`java
class MainProgram implements Program
    MainProgram(String id, String description, Main main);
\`\`\`

### MainProgram.Main

A \`main(String[])\` method. Pass a method reference, so the compiler can keep the call graph.

\`\`\`java
interface MainProgram.Main
    void run(String[] arguments);
\`\`\`

### Program

One runnable program in a bundle.

\`\`\`java
interface Program
    String id();
    String description();
    void run(String[] arguments);
\`\`\`

### ProgramCatalog

Writes the registry as JSON for the page. The build runs it on the JVM.

\`\`\`java
class ProgramCatalog
    static String json(ProgramRegistry registry);
    static void writeTo(ProgramRegistry registry, String path);
\`\`\`

### ProgramRegistry

The programs in a bundle, in the order they were registered. The first one is the default.

\`\`\`java
class ProgramRegistry
    ProgramRegistry register(Program program);
    Program find(String id);
    List<Program> all();
    String ids();
    boolean isEmpty();
\`\`\`

## dev.jayanpatel.flagon.runtime.net

### NetworkSocket

The \`java.net.Socket\` implementation over the platform \`Network\`.

\`\`\`java
class NetworkSocket
    NetworkSocket();
    NetworkSocket(Network network);
    void connect(String host, int port, int timeoutMillis);
    boolean isConnected();
    boolean isClosed();
    boolean isInputShutdown();
    boolean isOutputShutdown();
    String host();
    int port();
    int getSoTimeout();
    void setSoTimeout(int millis); // records the read timeout, which reads here cannot act on
    InputStream inputStream();
    OutputStream outputStream();
    void shutdownInput();
    void shutdownOutput();
    void close();
\`\`\`

### NetworkUrls

Installs the \`URLStreamHandlerFactory\` that opens \`http\` and \`https\` URLs over the platform \`Network\`.

\`\`\`java
class NetworkUrls
    static void install(Network network, ConsoleSink console);
\`\`\`

## dev.jayanpatel.flagon.reflect

### Reflectable

Keeps the class's fields, methods, constructors and reflection metadata.

\`\`\`java
@interface Reflectable
\`\`\`

## dev.jayanpatel.flagon.platform

### Clock

Wall-clock and monotonic time.

\`\`\`java
interface Clock
    long currentTimeMillis();
    long nanoTime();
\`\`\`

### ConsoleSink

Where log lines go.

\`\`\`java
interface ConsoleSink
    void write(Level level, String message, Throwable error);
    default void debug(String message);
    default void info(String message);
    default void warn(String message);
    default void error(String message, Throwable error);
\`\`\`

### ConsoleSink.Level

A log level.

\`\`\`java
enum ConsoleSink.Level
    static final Level DEBUG;
    static final Level INFO;
    static final Level WARN;
    static final Level ERROR;
\`\`\`

### Names

Maps the small integer names that GL and AL hand out to objects. A freed name is reused before a new one is made.

\`\`\`java
class Names<T> implements Iterable<T>
    Names();
    int add(T object);
    void put(int name, T object); // puts an object under a name the caller chose, freeing any gap before it
    T get(int name);
    boolean has(int name);
    T remove(int name);
    int size(); // one past the highest name in use
    void clear();
\`\`\`

### Platform

The services a host gives the runtime. \`display\` opens the one display surface.

\`\`\`java
interface Platform
    String name();
    Clock clock();
    ConsoleSink console();
    RuntimeHost host();
    FileStore files();
    AudioDevice audio();
    Network network();
    default Fetch fetch(); // how java.net.http sends requests; refuses them by default.
    default Drawing drawing(); // the 2d canvas java.awt draws on; refuses by default.
    default Workers workers(); // bundle workers; refuses by default.
    default WebGpu webgpu(); // the WebGPU device Vulkan runs on; null by default.
    boolean hasDisplay();
    DisplaySurface display(int width, int height, String title); // opens the window or returns current.
\`\`\`

### Platforms

Holds the installed \`Platform\` for static LWJGL code.

\`\`\`java
class Platforms
    static void install(Platform platform);
    static Platform get();
    static boolean isInstalled();
    static void reset();
\`\`\`

### RuntimeHost

The page that runs the bundle. The runtime reports its phases here.

\`\`\`java
interface RuntimeHost
    String[] arguments();
    void catalog(String[] ids, String[] descriptions);
    void status(String phase, String detail);
    void ready();
    void exited(int code);
    void fatal(String phase, Throwable error); // terminal: no further callbacks follow.
\`\`\`

### UnsupportedCapabilityException

Thrown when the host has no way to do what was asked.

\`\`\`java
class UnsupportedCapabilityException extends RuntimeException
    UnsupportedCapabilityException(String message);
\`\`\`

## dev.jayanpatel.flagon.platform reroute targets

The build rewrites JDK calls into calls to these methods. For an instance method, the instance becomes the first argument.

### Arrays

\`java.lang.reflect.Array\` calls that TeaVM lacks. The build reroutes them here.

\`\`\`java
class Arrays
    static Object newInstance(Class<?> type, int length); // the one-level form, which the classlib does have, so this only hands it over
    static Object newInstance(Class<?> type, int[] lengths); // an array of arrays, built one level at a time, because the classlib makes only one level at a time.
    static boolean getBoolean(Object array, int index);
    static byte getByte(Object array, int index);
    static char getChar(Object array, int index);
    static short getShort(Object array, int index);
    static int getInt(Object array, int index);
    static long getLong(Object array, int index);
    static float getFloat(Object array, int index);
    static double getDouble(Object array, int index);
    static void setBoolean(Object array, int index, boolean value);
    static void setByte(Object array, int index, byte value);
    static void setChar(Object array, int index, char value);
    static void setShort(Object array, int index, short value);
    static void setInt(Object array, int index, int value);
    static void setLong(Object array, int index, long value);
    static void setFloat(Object array, int index, float value);
    static void setDouble(Object array, int index, double value);
\`\`\`

### Buffers

\`ByteBuffer.slice(index, length)\`, which TeaVM lacks.

\`\`\`java
class Buffers
    static ByteBuffer slice(ByteBuffer buffer, int index, int length);
\`\`\`

### Charsets

\`Charset.isSupported\` without the JDK provider lookup.

\`\`\`java
class Charsets
    static boolean isSupported(String name);
\`\`\`

### ClassLoaders

\`ClassLoader\` class and resource lookups, rerouted by the build.

\`\`\`java
class ClassLoaders
    static Class<?> loadClass(ClassLoader loader, String name);
    static InputStream getResourceAsStream(ClassLoader loader, String name);
    static Enumeration<URL> getResources(ClassLoader loader, String name);
    static URL getResource(ClassLoader loader, String name);
    static URL getSystemResource(String name);
    static Enumeration<URL> getSystemResources(String name);
\`\`\`

### Classes

\`Class\` reflection calls TeaVM lacks or answers wrongly, rerouted by the build.

\`\`\`java
class Classes
    static Method[] getDeclaredMethods(Class<?> type); // without the method the build adds to carry a class's own reflection data
    static Constructor<?>[] getDeclaredConstructors(Class<?> type); // without the constructor the build adds for java serialization
    static Constructor<?>[] getConstructors(Class<?> type);
    static Method[] getMethods(Class<?> type);
    static Type getGenericSuperclass(Class<?> type);
    static Type[] getGenericInterfaces(Class<?> type);
    static TypeVariable<?>[] getTypeParameters(Class<?> type);
    static boolean isRecord(Class<?> type);
    static boolean isSealed(Class<?> type);
    static Class<?>[] getPermittedSubclasses(Class<?> type);
    static Method getEnclosingMethod(Class<?> type);
    static Constructor<?> getEnclosingConstructor(Class<?> type);
    static <A extends Annotation> A getDeclaredAnnotation(Class<?> type, Class<A> asked);
    static <A extends Annotation> A[] getAnnotationsByType(Class<?> type, Class<A> asked);
    static <A extends Annotation> A[] getDeclaredAnnotationsByType(Class<?> type, Class<A> asked);
    static String getPackageName(Class<?> type);
    static Class<?> arrayType(Class<?> type);
    static Class<?> componentType(Class<?> type);
    static String descriptorString(Class<?> type);
    static boolean isSynthetic(Class<?> type);
    static boolean isHidden(Class<?> type);
    static Class<?> getNestHost(Class<?> type);
    static boolean isNestmateOf(Class<?> type, Class<?> other);
    static Object[] getSigners(Class<?> type);
    static ProtectionDomain getProtectionDomain(Class<?> type);
    static URL getResource(Class<?> type, String name);
    static InputStream getResourceAsStream(Class<?> type, String name);
    static boolean isAnonymousClass(Class<?> type);
\`\`\`

### Fields

Typed \`Field\` reads and writes, rerouted by the build. They widen as the JDK does.

\`\`\`java
class Fields
    static boolean getBoolean(Field field, Object holder);
    static byte getByte(Field field, Object holder);
    static char getChar(Field field, Object holder);
    static short getShort(Field field, Object holder);
    static int getInt(Field field, Object holder);
    static long getLong(Field field, Object holder);
    static float getFloat(Field field, Object holder);
    static double getDouble(Field field, Object holder);
    static void setBoolean(Field field, Object holder, boolean value);
    static void setByte(Field field, Object holder, byte value);
    static void setChar(Field field, Object holder, char value);
    static void setShort(Field field, Object holder, short value);
    static void setInt(Field field, Object holder, int value);
    static void setLong(Field field, Object holder, long value);
    static void setFloat(Field field, Object holder, float value);
    static void setDouble(Field field, Object holder, double value);
\`\`\`

### Files

File channels. \`Files.newByteChannel\` and \`getChannel\` calls go here.

\`\`\`java
class Files
    static SeekableByteChannel newByteChannel(Path path, OpenOption... options);
    static SeekableByteChannel newByteChannel(Path path, Set<? extends OpenOption> options, FileAttribute<?>... attributes);
    static FileChannel getChannel(FileInputStream stream); // throws: a page has no file handle to seek over
    static FileChannel getChannel(FileOutputStream stream); // throws
    static FileChannel getChannel(RandomAccessFile file); // throws
\`\`\`

### KeptClasses

The classes the build kept, for class path scans.

\`\`\`java
class KeptClasses
\`\`\`

### Maps

\`Collections\` map wrappers TeaVM lacks.

\`\`\`java
class Maps
    static <K, V> SortedMap<K, V> unmodifiableSortedMap(SortedMap<K, V> map);
\`\`\`

### Methods

\`Method\` calls TeaVM lacks, rerouted by the build.

\`\`\`java
class Methods
    static boolean isDefault(Method method); // teavm reports every interface method as abstract, so the build notes which have a body
    static Object getDefaultValue(Method method); // the default of an annotation member, as the build wrote it, or null
    static <A extends Annotation> A[] getAnnotationsByType(Method method, Class<A> asked);
    static <A extends Annotation> A[] getDeclaredAnnotationsByType(Method method, Class<A> asked);
\`\`\`

### Packages

\`Package\` manifest attributes. Each one returns \`null\`, because a bundle has no manifest.

\`\`\`java
class Packages
    static String getSpecificationTitle(Package of);
    static String getSpecificationVersion(Package of);
    static String getSpecificationVendor(Package of);
    static String getImplementationTitle(Package of);
    static String getImplementationVersion(Package of);
    static String getImplementationVendor(Package of);
\`\`\`

### Patterns

\`Pattern.asPredicate\` and \`asMatchPredicate\`, which TeaVM lacks.

\`\`\`java
class Patterns
    static Predicate<String> asPredicate(Pattern pattern);
    static Predicate<String> asMatchPredicate(Pattern pattern);
\`\`\`

### ReflectionWatch

Wraps member listings. If a class was not kept for reflection, it logs how to keep it.

\`\`\`java
class ReflectionWatch
    static Method[] declaredMethods(Class<?> type);
    static Method[] methods(Class<?> type);
    static Field[] declaredFields(Class<?> type);
    static Field[] fields(Class<?> type);
    static Constructor<?>[] declaredConstructors(Class<?> type);
    static Constructor<?>[] constructors(Class<?> type);
\`\`\`

### ResourceUrls

\`flagon:\` URLs for files in the resource pack.

\`\`\`java
class ResourceUrls
    static final String SCHEME;
    static URL of(String name);
\`\`\`

### Resources

The resource pack and the files kept beside it.

\`\`\`java
class Resources
    static Source of(byte[] bytes);
    static void clear(); // the pack is gone; every lookup finds nothing
    static void install(byte[] bytes);
    static void install(Source source);
    static void install(Source source, Fetcher apart);
    static boolean isShippedFile(String path); // whether the program shipped a file at this path beside its jars
    static boolean isShippedFolder(String path);
    static String[] listShipped(String path); // the names in a shipped folder, or an empty array when it is none
    static Set<String> apart(); // the hashes of the resources kept beside the pack
    static int count();
    static Set<String> names();
    static boolean has(String name);
    static byte[] read(String name);
    static int readInto(String name, byte[] into);
    static InputStream open(String name); // a resource kept apart is fetched on the first read, so opening one only checks it
    static int sizeOf(String name);
\`\`\`

### Resources.Source

The pack's bytes, read where they arrived.

\`\`\`java
interface Resources.Source
    int length();
    byte get(int at);
    void copy(int from, byte[] into, int to, int count);
\`\`\`

### Resources.Fetcher

Starts downloading a file kept beside the pack, by its SHA-256 name. It must return without waiting.

\`\`\`java
interface Resources.Fetcher
    byte[] fetch(String hash);
\`\`\`

### Runtimes

\`Runtime.maxMemory\` and \`Runtime.exec\`, rerouted by the build.

\`\`\`java
class Runtimes
    static long maxMemory(Runtime runtime);
    static Process exec(Runtime runtime, String command);
    static Process exec(Runtime runtime, String[] command);
    static Process exec(Runtime runtime, String command, String[] environment);
    static Process exec(Runtime runtime, String[] command, String[] environment);
    static Process exec(Runtime runtime, String command, String[] environment, File directory);
    static Process exec(Runtime runtime, String[] command, String[] environment, File directory);
\`\`\`

### ShutdownHooks

\`addShutdownHook\`, \`removeShutdownHook\`, \`exit\` and \`halt\`, rerouted by the build.

\`\`\`java
class ShutdownHooks
    static void add(Runtime runtime, Thread hook);
    static boolean remove(Runtime runtime, Thread hook);
    static void exit(Runtime runtime, int code);
    static void halt(Runtime runtime, int code);
    static void runAll();
    static void setLast(Task task); // runs after the hooks; reset keeps it
    static int pending();
    static void reset();
\`\`\`

### ShutdownHooks.Task

The step \`runAll\` takes last.

\`\`\`java
interface ShutdownHooks.Task
    void run();
\`\`\`

### Streams

\`ByteArrayOutputStream\` calls TeaVM lacks, rerouted by the build.

\`\`\`java
class Streams
    static void writeBytes(ByteArrayOutputStream stream, byte[] bytes);
\`\`\`

### Systems

\`System.exit\`, \`loadLibrary\` and \`load\`, rerouted by the build.

\`\`\`java
class Systems
    static void exit(int status);
    static void loadLibrary(String name);
    static void load(String path);
    static String mapLibraryName(String name);
\`\`\`

### Urls

\`URL.openConnection(Proxy)\`, rerouted by the build.

\`\`\`java
class Urls
    static URLConnection openConnection(URL url, Proxy proxy);
\`\`\`

### Uuids

\`UUID\` constructors and accessors TeaVM lacks.

\`\`\`java
class Uuids
    static UUID of(long high, long low);
    static UUID fromString(String text); // the jdk's reading: five dashed hex fields, each masked to its width
    static long getMostSignificantBits(UUID id);
    static long getLeastSignificantBits(UUID id);
    static int version(UUID id);
    static UUID nameUUIDFromBytes(byte[] name);
\`\`\`

## dev.jayanpatel.flagon.platform.audio

### Audio

PCM frame arithmetic for \`AudioDevice\` implementations.

\`\`\`java
class Audio
    static void requireWholeFrames(AudioFormat format, int length, int sampleRate);
    static void requireWholeFrames(AudioFormat format, int length);
    static int frames(AudioFormat format, int lengthInBytes);
    static double durationInSeconds(AudioFormat format, int lengthInBytes, int sampleRate);
    static float[] channelSamples(AudioFormat format, byte[] data, int length, int channel);
\`\`\`

### AudioDevice

A mixer, where sources play PCM buffers at positions in space. Buffers and sources are integer names.

\`\`\`java
interface AudioDevice
    int NO_BUFFER;
    int NO_SOURCE;
    String name();
    boolean isOutputLive();
    int createBuffer();
    void bufferData(int buffer, AudioFormat format, byte[] data, int length, int sampleRate);
    void deleteBuffer(int buffer);
    boolean isBuffer(int buffer);
    AudioFormat bufferFormat(int buffer);
    int bufferSampleRate(int buffer);
    int bufferSizeInBytes(int buffer);
    int createSource();
    void deleteSource(int source);
    boolean isSource(int source);
    void attachBuffer(int source, int buffer);
    int attachedBuffer(int source);
    void queueBuffers(int source, int[] buffers);
    int[] unqueueBuffers(int source, int count);
    int buffersQueued(int source);
    int buffersProcessed(int source);
    void play(int source);
    void pause(int source);
    void stop(int source);
    void rewind(int source);
    SourceState sourceState(int source);
    void setLooping(int source, boolean looping);
    boolean isLooping(int source);
    void setGain(int source, float gain);
    float gain(int source);
    void setPitch(int source, float pitch);
    float pitch(int source);
    void setSourceRelative(int source, boolean relative);
    boolean isSourceRelative(int source);
    void setSourcePosition(int source, float x, float y, float z);
    void setSourceVelocity(int source, float x, float y, float z);
    void sourcePosition(int source, float[] into);
    void sourceVelocity(int source, float[] into);
    void setDistanceModel(DistanceModel model);
    void setDopplerFactor(float factor);
    float dopplerFactor();
    void setSpeedOfSound(float speed);
    float speedOfSound();
    float dopplerShift(int source);
    DistanceModel distanceModel();
    void useSourceDistanceModels(boolean use);
    boolean usesSourceDistanceModels();
    void setSourceDistanceModel(int source, DistanceModel model);
    DistanceModel sourceDistanceModel(int source);
    void setSourceAttenuation(int source, float referenceDistance, float rolloffFactor, float maxDistance);
    float referenceDistance(int source);
    float rolloffFactor(int source);
    float maxDistance(int source);
    void setListenerGain(float gain);
    float listenerGain();
    void setListenerPosition(float x, float y, float z);
    void setListenerVelocity(float x, float y, float z);
    void listenerPosition(float[] into);
    void listenerVelocity(float[] into);
    void setListenerOrientation(float[] atThenUp);
    void listenerOrientation(float[] into);
    void shutdown();
\`\`\`

### AudioException

An audio request the device could not do.

\`\`\`java
class AudioException extends RuntimeException
    AudioException(String message);
    AudioException(String message, Throwable cause);
\`\`\`

### AudioFormat

The PCM layouts OpenAL buffers hold.

\`\`\`java
enum AudioFormat
    static final AudioFormat MONO_8;
    static final AudioFormat MONO_16;
    static final AudioFormat STEREO_8;
    static final AudioFormat STEREO_16;
    int channels();
    int bitsPerSample();
    int frameSizeInBytes();
\`\`\`

### DistanceModel

How a source's gain falls with distance.

\`\`\`java
enum DistanceModel
    static final DistanceModel NONE;
    static final DistanceModel INVERSE;
    static final DistanceModel INVERSE_CLAMPED;
    static final DistanceModel LINEAR;
    static final DistanceModel LINEAR_CLAMPED;
    static final DistanceModel EXPONENT;
    static final DistanceModel EXPONENT_CLAMPED;
\`\`\`

### Doppler

The Doppler pitch shift from the source and listener velocities, which Web Audio does not provide.

\`\`\`java
class Doppler
    static final float DEFAULT_FACTOR;
    static final float DEFAULT_SPEED_OF_SOUND;
    static float shift(float[] sourcePosition, float[] sourceVelocity, float[] listenerPosition, float[] listenerVelocity, float factor, float speedOfSound); // openal 1.1 measures both velocities along the line from the source to the listener and clamps each to the speed sound travels, so a source outrunning its own sound does not invert the shift.
\`\`\`

### SilentAudioDevice

An \`AudioDevice\` that plays nothing but keeps time, for tests and hosts without audio.

\`\`\`java
class SilentAudioDevice implements AudioDevice
    SilentAudioDevice(Clock clock);
\`\`\`

### SourceState

The state of a source: initial, playing, paused or stopped.

\`\`\`java
enum SourceState
    static final SourceState INITIAL;
    static final SourceState PLAYING;
    static final SourceState PAUSED;
    static final SourceState STOPPED;
\`\`\`

## dev.jayanpatel.flagon.platform.display

### DisplaySurface

A window with a graphics device and an input source.

\`\`\`java
interface DisplaySurface
    int width();
    int height();
    void setTitle(String title);
    void setSize(int width, int height); // resizes the drawable area; hosts that cannot honor the request keep their own size.
    boolean isFullscreen();
    boolean setFullscreen(boolean fullscreen);
    boolean isFocused();
    boolean isVisible();
    boolean isCloseRequested();
    void requestClose();
    GraphicsDevice graphics();
    InputSource input();
    void present(); // displays the current frame and returns when the next one should be drawn.
    default void waitForFrame(); // returns when the next frame is due, showing the last one again.
    void destroy();
\`\`\`

## dev.jayanpatel.flagon.platform.fs

### FilePaths

Absolute paths separated by \`/\`, resolved without a store.

\`\`\`java
class FilePaths
    static final String ROOT;
    static String normalize(String path);
    static String join(String path, String name);
    static String parent(String path);
    static String name(String path);
    static boolean isRoot(String path);
\`\`\`

### FilePart

Bytes at an offset of a file. The data must not change once handed over.

\`\`\`java
record FilePart(int offset, byte[] data)
\`\`\`

### FileStore

Files and directories by absolute path.

\`\`\`java
interface FileStore
    String name();
    boolean exists(String path);
    boolean isDirectory(String path);
    boolean isFile(String path);
    String[] list(String path);
    int size(String path);
    long lastModified(String path);
    byte[] read(String path);
    byte[] read(String path, int offset, int count); // fewer bytes past the end
    void write(String path, byte[] data); // replaces the file's contents, creating it if it does not exist.
    void write(String path, List<FilePart> parts, int length); // writes the parts in place, then ends the file at length
    boolean createFile(String path);
    boolean createDirectory(String path);
    boolean delete(String path);
    boolean move(String from, String to);
\`\`\`

### FileStoreException

A file operation the store could not do.

\`\`\`java
class FileStoreException extends RuntimeException
    FileStoreException(String message);
    FileStoreException(String message, Throwable cause);
\`\`\`

### MemoryFileStore

A \`FileStore\` in the heap.

\`\`\`java
class MemoryFileStore implements FileStore
    MemoryFileStore();
\`\`\`

### StoreFileSystem

Puts \`java.io.File\` and the file streams on a \`FileStore\`.

\`\`\`java
class StoreFileSystem implements VirtualFileSystem
    StoreFileSystem(FileStore store); // writes each close and flush to the store before returning
    static void install(FileStore store); // closes and flushes reach the store on a thread of their own
\`\`\`

## dev.jayanpatel.flagon.platform.graphics

### Argb

Converts \`0xAARRGGBB\` ints to RGBA bytes.

\`\`\`java
class Argb
    static byte[] spread(int[] argb, int count);
\`\`\`

### AttributeType

The component type of a vertex attribute.

\`\`\`java
enum AttributeType
    static final AttributeType BYTE;
    static final AttributeType UNSIGNED_BYTE;
    static final AttributeType SHORT;
    static final AttributeType UNSIGNED_SHORT;
    static final AttributeType INT;
    static final AttributeType UNSIGNED_INT;
    static final AttributeType FLOAT;
    int sizeInBytes();
\`\`\`

### BlendEquation

How blending combines source and destination.

\`\`\`java
enum BlendEquation
    static final BlendEquation ADD;
    static final BlendEquation SUBTRACT;
    static final BlendEquation REVERSE_SUBTRACT;
    static final BlendEquation MIN;
    static final BlendEquation MAX;
\`\`\`

### BlendFactor

A blend factor.

\`\`\`java
enum BlendFactor
    static final BlendFactor ZERO;
    static final BlendFactor ONE;
    static final BlendFactor SRC_COLOR;
    static final BlendFactor ONE_MINUS_SRC_COLOR;
    static final BlendFactor DST_COLOR;
    static final BlendFactor ONE_MINUS_DST_COLOR;
    static final BlendFactor SRC_ALPHA;
    static final BlendFactor ONE_MINUS_SRC_ALPHA;
    static final BlendFactor DST_ALPHA;
    static final BlendFactor ONE_MINUS_DST_ALPHA;
    static final BlendFactor CONSTANT_COLOR;
    static final BlendFactor ONE_MINUS_CONSTANT_COLOR;
    static final BlendFactor CONSTANT_ALPHA;
    static final BlendFactor ONE_MINUS_CONSTANT_ALPHA;
    static final BlendFactor SRC_ALPHA_SATURATE;
\`\`\`

### BufferTarget

What a buffer is bound as.

\`\`\`java
enum BufferTarget
    static final BufferTarget ARRAY;
    static final BufferTarget ELEMENT;
\`\`\`

### BufferUsage

How often a buffer's data changes.

\`\`\`java
enum BufferUsage
    static final BufferUsage STATIC;
    static final BufferUsage DYNAMIC;
    static final BufferUsage STREAM;
\`\`\`

### Canvas2D

A 2D canvas with the HTML canvas model: one current path, a transform, and state that \`save\` and \`restore\` stack. Colors are \`0xAARRGGBB\`, not premultiplied.

\`\`\`java
interface Canvas2D
    int width();
    int height();
    void put(int[] argb, int offset, int stride, int x, int y, int width, int height);
    void get(int[] argb, int offset, int stride, int x, int y, int width, int height);
    void save();
    void restore();
    void setTransform(double m00, double m10, double m01, double m11, double m02, double m12);
    void beginPath();
    void moveTo(double x, double y);
    void lineTo(double x, double y);
    void quadTo(double cx, double cy, double x, double y);
    void curveTo(double cx1, double cy1, double cx2, double cy2, double x, double y);
    void ellipse(double cx, double cy, double rx, double ry, double start, double end, boolean counterclockwise); // radians, clockwise
    void closePath();
    void clip(boolean evenOdd);
    void fill(boolean evenOdd);
    void stroke();
    void clearRect(double x, double y, double width, double height);
    void color(int argb);
    void line(double width, String cap, String join, double miterLimit, double[] dash, double dashPhase);
    void alpha(double alpha);
    void composite(String operation); // a canvas globalCompositeOperation
    void smoothing(boolean smooth);
    void font(String font); // a CSS font
    void fillText(String text, double x, double y);
    double[] measure(String text); // width, ascent and descent
    void drawImage(Canvas2D source, double sx, double sy, double sw, double sh, double dx, double dy, double dw, double dh);
\`\`\`

### CompareFunc

A depth, stencil or texture comparison.

\`\`\`java
enum CompareFunc
    static final CompareFunc NEVER;
    static final CompareFunc LESS;
    static final CompareFunc EQUAL;
    static final CompareFunc LESS_OR_EQUAL;
    static final CompareFunc GREATER;
    static final CompareFunc NOT_EQUAL;
    static final CompareFunc GREATER_OR_EQUAL;
    static final CompareFunc ALWAYS;
\`\`\`

### CullFace

Which faces culling removes.

\`\`\`java
enum CullFace
    static final CullFace FRONT;
    static final CullFace BACK;
    static final CullFace FRONT_AND_BACK;
\`\`\`

### Drawing

The host's 2D raster: the canvases \`java.awt\` draws on, and the image files \`javax.imageio\` decodes. \`decode\` pauses only the calling green thread.

\`\`\`java
interface Drawing
    boolean isAvailable();
    Canvas2D canvas(int width, int height); // a transparent canvas
    Decoded decode(byte[] file); // throws IOException when the host cannot read the file.
    static Drawing unavailable(String reason); // refuses every call with this reason.
\`\`\`

### Drawing.Decoded

A decoded image: one \`0xAARRGGBB\` int per pixel, row by row, not premultiplied.

\`\`\`java
record Drawing.Decoded(int width, int height, int[] argb)
\`\`\`

### EsContext

The same context driven as OpenGL ES 3.0, call for call. Values are GL ES enums, objects are integer names with 0 for none, and pixel and buffer data are native-order bytes. Framebuffer 0 and vertex array 0 are the device's defaults. LWJGL 3's \`GLES20\` and \`GLES30\` run on it.

\`\`\`java
interface EsContext
    void enable(int capability);
    void disable(int capability);
    boolean isEnabled(int capability);
    void activeTexture(int unit);
    void blendColor(float red, float green, float blue, float alpha);
    void blendEquation(int mode);
    void blendEquationSeparate(int rgb, int alpha);
    void blendFunc(int source, int destination);
    void blendFuncSeparate(int sourceRgb, int destinationRgb, int sourceAlpha, int destinationAlpha);
    void clear(int mask);
    void clearColor(float red, float green, float blue, float alpha);
    void clearDepth(float depth);
    void clearStencil(int stencil);
    void colorMask(boolean red, boolean green, boolean blue, boolean alpha);
    void cullFace(int mode);
    void frontFace(int mode);
    void depthFunc(int function);
    void depthMask(boolean flag);
    void depthRange(float near, float far);
    void hint(int target, int mode);
    void lineWidth(float width);
    void pixelStorei(int name, int value);
    void polygonOffset(float factor, float units);
    void sampleCoverage(float value, boolean invert);
    void scissor(int x, int y, int width, int height);
    void viewport(int x, int y, int width, int height);
    void stencilFuncSeparate(int face, int function, int reference, int mask);
    void stencilMaskSeparate(int face, int mask);
    void stencilOpSeparate(int face, int fail, int depthFail, int pass);
    int getError();
    void finish();
    void flush();
    double[] getParameter(int name);
    long getIndexedParameter(int target, int index);
    String getString(int name);
    String[] extensions();
    int createBuffer();
    void deleteBuffer(int buffer);
    boolean isBuffer(int buffer);
    void bindBuffer(int target, int buffer);
    void bindBufferBase(int target, int index, int buffer);
    void bindBufferRange(int target, int index, int buffer, long offset, long size);
    void bufferData(int target, long size, int usage);
    void bufferData(int target, ByteBuffer data, int usage);
    void bufferSubData(int target, long offset, ByteBuffer data);
    void getBufferSubData(int target, long offset, byte[] into);
    void copyBufferSubData(int readTarget, int writeTarget, long readOffset, long writeOffset, long size);
    long getBufferParameter(int target, int name);
    int createVertexArray();
    void deleteVertexArray(int array);
    boolean isVertexArray(int array);
    void bindVertexArray(int array);
    void enableVertexAttribArray(int index);
    void disableVertexAttribArray(int index);
    void vertexAttribPointer(int index, int size, int type, boolean normalized, int stride, long offset);
    void vertexAttribIPointer(int index, int size, int type, int stride, long offset);
    void vertexAttribDivisor(int index, int divisor);
    void vertexAttrib4f(int index, float x, float y, float z, float w);
    void vertexAttribI4i(int index, int x, int y, int z, int w);
    void vertexAttribI4ui(int index, int x, int y, int z, int w);
    double[] getVertexAttrib(int index, int name);
    long getVertexAttribOffset(int index, int name);
    void drawArrays(int mode, int first, int count);
    void drawElements(int mode, int count, int type, long offset);
    void drawArraysInstanced(int mode, int first, int count, int instances);
    void drawElementsInstanced(int mode, int count, int type, long offset, int instances);
    void drawRangeElements(int mode, int start, int end, int count, int type, long offset);
    int createTexture();
    void deleteTexture(int texture);
    boolean isTexture(int texture);
    void bindTexture(int target, int texture);
    void texImage2D(int target, int level, int internalFormat, int width, int height, int border, int format, int type, ByteBuffer data);
    void texImage2D(int target, int level, int internalFormat, int width, int height, int border, int format, int type, long offset);
    void texSubImage2D(int target, int level, int x, int y, int width, int height, int format, int type, ByteBuffer data);
    void texSubImage2D(int target, int level, int x, int y, int width, int height, int format, int type, long offset);
    void texImage3D(int target, int level, int internalFormat, int width, int height, int depth, int border, int format, int type, ByteBuffer data);
    void texImage3D(int target, int level, int internalFormat, int width, int height, int depth, int border, int format, int type, long offset);
    void texSubImage3D(int target, int level, int x, int y, int z, int width, int height, int depth, int format, int type, ByteBuffer data);
    void texSubImage3D(int target, int level, int x, int y, int z, int width, int height, int depth, int format, int type, long offset);
    void compressedTexImage2D(int target, int level, int internalFormat, int width, int height, int border, ByteBuffer data);
    void compressedTexImage2D(int target, int level, int internalFormat, int width, int height, int border, int size, long offset);
    void compressedTexSubImage2D(int target, int level, int x, int y, int width, int height, int format, ByteBuffer data);
    void compressedTexSubImage2D(int target, int level, int x, int y, int width, int height, int format, int size, long offset);
    void compressedTexImage3D(int target, int level, int internalFormat, int width, int height, int depth, int border, ByteBuffer data);
    void compressedTexImage3D(int target, int level, int internalFormat, int width, int height, int depth, int border, int size, long offset);
    void compressedTexSubImage3D(int target, int level, int x, int y, int z, int width, int height, int depth, int format, ByteBuffer data);
    void compressedTexSubImage3D(int target, int level, int x, int y, int z, int width, int height, int depth, int format, int size, long offset);
    void copyTexImage2D(int target, int level, int internalFormat, int x, int y, int width, int height, int border);
    void copyTexSubImage2D(int target, int level, int xOffset, int yOffset, int x, int y, int width, int height);
    void copyTexSubImage3D(int target, int level, int xOffset, int yOffset, int zOffset, int x, int y, int width, int height);
    void texStorage2D(int target, int levels, int internalFormat, int width, int height);
    void texStorage3D(int target, int levels, int internalFormat, int width, int height, int depth);
    void generateMipmap(int target);
    void texParameteri(int target, int name, int value);
    void texParameterf(int target, int name, float value);
    double getTexParameter(int target, int name);
    int createFramebuffer();
    void deleteFramebuffer(int framebuffer);
    boolean isFramebuffer(int framebuffer);
    void bindFramebuffer(int target, int framebuffer);
    int checkFramebufferStatus(int target);
    void framebufferTexture2D(int target, int attachment, int textureTarget, int texture, int level);
    void framebufferTextureLayer(int target, int attachment, int texture, int level, int layer);
    void framebufferRenderbuffer(int target, int attachment, int renderbufferTarget, int renderbuffer);
    int getFramebufferAttachmentParameter(int target, int attachment, int name);
    int createRenderbuffer();
    void deleteRenderbuffer(int renderbuffer);
    boolean isRenderbuffer(int renderbuffer);
    void bindRenderbuffer(int target, int renderbuffer);
    void renderbufferStorage(int target, int internalFormat, int width, int height);
    void renderbufferStorageMultisample(int target, int samples, int internalFormat, int width, int height);
    int getRenderbufferParameter(int target, int name);
    int[] getInternalformatParameter(int target, int internalFormat, int name);
    void blitFramebuffer(int sourceX0, int sourceY0, int sourceX1, int sourceY1, int targetX0, int targetY0, int targetX1, int targetY1, int mask, int filter);
    void drawBuffers(int[] buffers);
    void readBuffer(int source);
    void invalidateFramebuffer(int target, int[] attachments);
    void invalidateSubFramebuffer(int target, int[] attachments, int x, int y, int width, int height);
    void clearBufferiv(int buffer, int drawBuffer, int[] values);
    void clearBufferuiv(int buffer, int drawBuffer, int[] values);
    void clearBufferfv(int buffer, int drawBuffer, float[] values);
    void clearBufferfi(int buffer, int drawBuffer, float depth, int stencil);
    void readPixels(int x, int y, int width, int height, int format, int type, byte[] into);
    void readPixels(int x, int y, int width, int height, int format, int type, long offset);
    int createShader(int type);
    void deleteShader(int shader);
    boolean isShader(int shader);
    void shaderSource(int shader, String source);
    void compileShader(int shader);
    int getShaderParameter(int shader, int name);
    String getShaderInfoLog(int shader);
    String getShaderSource(int shader);
    int[] getShaderPrecisionFormat(int shaderType, int precisionType);
    int createProgram();
    void deleteProgram(int program);
    boolean isProgram(int program);
    void attachShader(int program, int shader);
    void detachShader(int program, int shader);
    int[] getAttachedShaders(int program);
    void bindAttribLocation(int program, int index, String name);
    void linkProgram(int program);
    void validateProgram(int program);
    void useProgram(int program);
    int getProgramParameter(int program, int name);
    String getProgramInfoLog(int program);
    int getAttribLocation(int program, String name);
    int getFragDataLocation(int program, String name);
    Variable getActiveAttrib(int program, int index);
    Variable getActiveUniform(int program, int index);
    int getUniformLocation(int program, String name);
    void uniform1f(int location, float x);
    void uniform2f(int location, float x, float y);
    void uniform3f(int location, float x, float y, float z);
    void uniform4f(int location, float x, float y, float z, float w);
    void uniform1i(int location, int x);
    void uniform2i(int location, int x, int y);
    void uniform3i(int location, int x, int y, int z);
    void uniform4i(int location, int x, int y, int z, int w);
    void uniform1ui(int location, int x);
    void uniform2ui(int location, int x, int y);
    void uniform3ui(int location, int x, int y, int z);
    void uniform4ui(int location, int x, int y, int z, int w);
    void uniformfv(int location, int components, float[] values);
    void uniformiv(int location, int components, int[] values);
    void uniformuiv(int location, int components, int[] values);
    void uniformMatrixfv(int location, int columns, int rows, boolean transpose, float[] values);
    double[] getUniform(int program, int location);
    int getUniformBlockIndex(int program, String name);
    int[] getActiveUniformBlockParameter(int program, int block, int name);
    String getActiveUniformBlockName(int program, int block);
    void uniformBlockBinding(int program, int block, int binding);
    int[] getUniformIndices(int program, String[] names);
    int[] getActiveUniforms(int program, int[] indices, int name);
    int createTransformFeedback();
    void deleteTransformFeedback(int feedback);
    boolean isTransformFeedback(int feedback);
    void bindTransformFeedback(int target, int feedback);
    void beginTransformFeedback(int mode);
    void endTransformFeedback();
    void pauseTransformFeedback();
    void resumeTransformFeedback();
    void transformFeedbackVaryings(int program, String[] varyings, int bufferMode);
    Variable getTransformFeedbackVarying(int program, int index);
    int createQuery();
    void deleteQuery(int query);
    boolean isQuery(int query);
    void beginQuery(int target, int query);
    void endQuery(int target);
    int getQuery(int target, int name);
    long getQueryParameter(int query, int name);
    int createSampler();
    void deleteSampler(int sampler);
    boolean isSampler(int sampler);
    void bindSampler(int unit, int sampler);
    void samplerParameteri(int sampler, int name, int value);
    void samplerParameterf(int sampler, int name, float value);
    double getSamplerParameter(int sampler, int name);
    int fenceSync(int condition, int flags);
    void deleteSync(int sync);
    boolean isSync(int sync);
    int clientWaitSync(int sync, int flags, long timeout);
    void waitSync(int sync, int flags, long timeout);
    int getSyncParameter(int sync, int name);
\`\`\`

### EsContext.Variable

An active attribute, uniform or transform feedback varying.

\`\`\`java
record Variable(String name, int size, int type)
\`\`\`

### FramebufferAttachment

Where an image attaches to a framebuffer.

\`\`\`java
enum FramebufferAttachment
    static final FramebufferAttachment COLOR;
    static final FramebufferAttachment DEPTH;
    static final FramebufferAttachment STENCIL;
    static final FramebufferAttachment DEPTH_STENCIL;
\`\`\`

### FramebufferStatus

Whether a framebuffer is complete.

\`\`\`java
enum FramebufferStatus
    static final FramebufferStatus COMPLETE;
    static final FramebufferStatus INCOMPLETE_ATTACHMENT;
    static final FramebufferStatus INCOMPLETE_MISSING_ATTACHMENT;
    static final FramebufferStatus INCOMPLETE_DIMENSIONS;
    static final FramebufferStatus UNSUPPORTED;
    static final FramebufferStatus UNKNOWN;
\`\`\`

### GraphicsDevice

The rendering contract, close to OpenGL ES 3.0. Objects are integer names.

\`\`\`java
interface GraphicsDevice
    int NO_BUFFER;
    int NO_VERTEX_ARRAY;
    int NO_TEXTURE;
    int NO_PROGRAM;
    int NO_FRAMEBUFFER;
    int NO_RENDERBUFFER;
    int NO_SHADER;
    int NO_UNIFORM;
    void viewport(int x, int y, int width, int height);
    void clearColor(float red, float green, float blue, float alpha);
    void clearDepth(double depth);
    void clear(boolean color, boolean depth, boolean stencil);
    void setDepthTest(boolean enabled);
    void setDepthWrite(boolean enabled);
    void setDepthFunc(CompareFunc func);
    void setBlend(boolean enabled);
    void setBlendFunc(BlendFactor source, BlendFactor destination);
    void setBlendFuncSeparate(BlendFactor sourceColor, BlendFactor destinationColor, BlendFactor sourceAlpha, BlendFactor destinationAlpha); // color and alpha blend
    void setBlendEquation(BlendEquation equation);
    void setBlendEquationSeparate(BlendEquation color, BlendEquation alpha);
    void setBlendColor(float red, float green, float blue, float alpha);
    void setCullFace(boolean enabled);
    void setCulledFaces(CullFace faces);
    void setFrontFace(Winding winding);
    void setScissorTest(boolean enabled);
    void setScissor(int x, int y, int width, int height);
    void setColorMask(boolean red, boolean green, boolean blue, boolean alpha);
    void setStencilTest(boolean enabled);
    void setStencilFunc(CompareFunc func, int reference, int mask);
    void setStencilOp(StencilOp stencilFail, StencilOp depthFail, StencilOp pass);
    void setStencilMask(int mask);
    void clearStencil(int value);
    void setPolygonOffsetFill(boolean enabled);
    void setPolygonOffset(float factor, float units);
    void setLineWidth(float width);
    int createBuffer();
    void deleteBuffer(int buffer);
    void bindBuffer(BufferTarget target, int buffer);
    void bufferData(BufferTarget target, int sizeInBytes, BufferUsage usage); // reserves ,sizeInBytes, of uninitialised storage, replacing any contents.
    void bufferData(BufferTarget target, ByteBuffer data, BufferUsage usage); // uploads \`data\` from its position to its limit, replacing the bound buffer's contents.
    void bufferData(BufferTarget target, float[] data, int length, BufferUsage usage); // uploads ,length, floats from ,data,, replacing the bound buffer's contents.
    void bufferData(BufferTarget target, int[] data, int length, BufferUsage usage); // uploads ,length, ints from ,data,, replacing the bound buffer's contents.
    void bufferSubData(BufferTarget target, int offsetInBytes, ByteBuffer data);
    void bufferSubData(BufferTarget target, int offsetInBytes, float[] data, int length);
    int createProgram(String vertexSource, String fragmentSource);
    default int startProgram(String vertexSource, String fragmentSource); // compiles in the background where the host can; call finishProgram before first use.
    default void finishProgram(int program); // throws ShaderException if the program failed.
    int createShader(ShaderStage stage);
    void shaderSource(int shader, String source);
    void compileShader(int shader);
    boolean isShaderCompiled(int shader);
    String shaderInfoLog(int shader);
    void deleteShader(int shader);
    boolean isShader(int shader);
    int createProgram();
    void attachShader(int program, int shader);
    void detachShader(int program, int shader);
    void bindAttributeLocation(int program, int location, String name);
    void linkProgram(int program);
    boolean isProgramLinked(int program);
    void validateProgram(int program);
    boolean isProgramValid(int program);
    String programInfoLog(int program);
    boolean isProgram(int program);
    void deleteProgram(int program);
    void useProgram(int program);
    int uniformLocation(int program, String name);
    void uniformMatrix4(int location, float[] matrix);
    void uniform1i(int location, int value);
    void uniform1f(int location, float value);
    void uniform2f(int location, float x, float y);
    void uniform3f(int location, float x, float y, float z);
    void uniform4f(int location, float x, float y, float z, float w);
    void uniform2i(int location, int x, int y);
    void uniform3i(int location, int x, int y, int z);
    void uniform4i(int location, int x, int y, int z, int w);
    void uniformFloats(int location, int components, float[] values, int count); // sets ,count, vectors of ,components, floats each, read from ,values,.
    void uniformInts(int location, int components, int[] values, int count); // sets ,count, vectors of ,components, ints each, read from ,values,.
    void uniformMatrices(int location, int size, boolean transpose, float[] values, int count); // sets ,count, square matrices of ,size,x,size, floats, column-major.
    void uniformMatrices(int location, int columns, int rows, boolean transpose, float[] values, int count); // matrices that need not be square
    void uniformUnsignedInts(int location, int components, int[] values, int count); // unsigned int vectors
    int attributeLocation(int program, String name);
    int maxAttributes();
    int createVertexArray();
    void bindVertexArray(int array);
    void deleteVertexArray(int array);
    void enableAttribute(int location);
    void disableAttribute(int location);
    void attributePointer(int location, int components, AttributeType type, boolean normalized, int strideInBytes, int offsetInBytes);
    void integerAttributePointer(int location, int components, AttributeType type, int strideInBytes, int offsetInBytes);
    void constantAttribute(int location, float x, float y, float z, float w);
    int createTexture();
    void deleteTexture(int texture);
    void activeTexture(int unit);
    void bindTexture(int unit, int texture);
    void textureImage(int level, int width, int height, ByteBuffer rgba);
    void textureSubImage(int level, int x, int y, int width, int height, ByteBuffer rgba);
    default void textureImageArgb(int level, int width, int height, int[] argb, int count); // the same upload from one 0xAARRGGBB int per pixel
    default void textureSubImageArgb(int level, int x, int y, int width, int height, int[] argb, int count);
    void generateMipmap();
    void setTextureBaseLevel(int level);
    void setTextureMaxLevel(int level);
    void setTextureMinLod(float lod);
    void setTextureMaxLod(float lod);
    void copyTextureSubImage(int x, int y, int framebufferX, int framebufferY, int width, int height);
    void setTextureMinFilter(TextureFilter filter);
    void setTextureMagFilter(TextureFilter filter);
    void setTextureWrapS(TextureWrap wrap);
    void setTextureWrapT(TextureWrap wrap);
    void drawArrays(Primitive primitive, int first, int count);
    void drawElements(Primitive primitive, int count, IndexType type, int offsetInBytes);
    void drawArraysInstanced(Primitive primitive, int first, int count, int instances);
    void drawElementsInstanced(Primitive primitive, int count, IndexType type, int offsetInBytes, int instances);
    void attributeDivisor(int location, int divisor);
    int createFramebuffer();
    void bindFramebuffer(int framebuffer);
    void deleteFramebuffer(int framebuffer);
    void framebufferTexture(FramebufferAttachment attachment, int texture, int level);
    void framebufferRenderbuffer(FramebufferAttachment attachment, int renderbuffer);
    FramebufferStatus framebufferStatus();
    int boundFramebuffer();
    int createRenderbuffer();
    void bindRenderbuffer(int renderbuffer);
    void deleteRenderbuffer(int renderbuffer);
    void renderbufferStorage(RenderbufferFormat format, int width, int height);
    void textureStorage(int level, int width, int height);
    byte[] readPixels(int x, int y, int width, int height);
    void finish();
    void flush();
    int width();
    int height();
    GraphicsError takeError();
    String information(GraphicsInfo information);
    int limit(GraphicsLimit limit);
    default EsContext es(); // the same context, driven as gl es 3.0
\`\`\`

### GraphicsError

A GL ES error.

\`\`\`java
enum GraphicsError
    static final GraphicsError NONE;
    static final GraphicsError INVALID_ENUM;
    static final GraphicsError INVALID_VALUE;
    static final GraphicsError INVALID_OPERATION;
    static final GraphicsError INVALID_FRAMEBUFFER_OPERATION;
    static final GraphicsError OUT_OF_MEMORY;
    static final GraphicsError CONTEXT_LOST;
\`\`\`

### GraphicsInfo

A string that describes the device.

\`\`\`java
enum GraphicsInfo
    static final GraphicsInfo VENDOR;
    static final GraphicsInfo RENDERER;
    static final GraphicsInfo VERSION;
    static final GraphicsInfo SHADING_LANGUAGE_VERSION;
    static final GraphicsInfo EXTENSIONS;
\`\`\`

### GraphicsLimit

A numeric limit of the device.

\`\`\`java
enum GraphicsLimit
    static final GraphicsLimit MAX_TEXTURE_SIZE;
    static final GraphicsLimit MAX_TEXTURE_UNITS;
    static final GraphicsLimit MAX_VERTEX_ATTRIBUTES;
    static final GraphicsLimit MAX_VERTEX_UNIFORM_COMPONENTS;
    static final GraphicsLimit MAX_FRAGMENT_UNIFORM_COMPONENTS;
    static final GraphicsLimit MAX_VARYING_COMPONENTS;
    static final GraphicsLimit MAX_VERTEX_TEXTURE_UNITS;
    static final GraphicsLimit MAX_COMBINED_TEXTURE_UNITS;
    static final GraphicsLimit MAX_ARRAY_TEXTURE_LAYERS;
\`\`\`

### IndexType

The width of one index.

\`\`\`java
enum IndexType
    static final IndexType UNSIGNED_BYTE;
    static final IndexType UNSIGNED_SHORT;
    static final IndexType UNSIGNED_INT;
    int sizeInBytes();
\`\`\`

### Png

Decodes PNG to 8-bit RGBA rows and encodes 8-bit pixels to PNG. \`java.awt\`, STB and FreeType share it. Errors throw \`IllegalStateException\`.

\`\`\`java
class Png
    final int width;
    final int height;
    final boolean alpha; // color type with alpha, or a tRNS chunk
    static int[] size(byte[] data, int at, int length); // width and height from the header
    static Png read(byte[] data, int at, int length); // reads the chunks; decode unpacks the pixels
    void decode(Rows rows); // rows top to bottom, interlaced or not
    byte[] rgba();
    static byte[] encode(ByteBuffer pixels, int width, int height, int channels, int stride);
\`\`\`

### Png.Rows

Takes one decoded row.

\`\`\`java
interface Png.Rows
    void row(int y, byte[] rgba, int offset); // width * 4 bytes from offset
\`\`\`

### Primitive

What a draw call assembles.

\`\`\`java
enum Primitive
    static final Primitive POINTS;
    static final Primitive LINES;
    static final Primitive LINE_STRIP;
    static final Primitive LINE_LOOP;
    static final Primitive TRIANGLES;
    static final Primitive TRIANGLE_STRIP;
    static final Primitive TRIANGLE_FAN;
\`\`\`

### RenderbufferFormat

The storage of a renderbuffer.

\`\`\`java
enum RenderbufferFormat
    static final RenderbufferFormat RGBA8;
    static final RenderbufferFormat DEPTH16;
    static final RenderbufferFormat DEPTH24;
    static final RenderbufferFormat DEPTH24_STENCIL8;
    static final RenderbufferFormat STENCIL8;
\`\`\`

### ShaderException

A shader that failed to compile or a program that failed to link. The message holds the log.

\`\`\`java
class ShaderException extends RuntimeException
    ShaderException(String message);
\`\`\`

### ShaderStage

A programmable stage.

\`\`\`java
enum ShaderStage
    static final ShaderStage VERTEX;
    static final ShaderStage FRAGMENT;
\`\`\`

### StateKey

A cache key of plain numbers. One scratch key does every lookup, and \`keep()\` copies it to store.

\`\`\`java
class StateKey
    StateKey();
    StateKey reset();
    StateKey add(int word);
    StateKey add(long value);
    StateKey add(float value);
    StateKey add(boolean value);
    StateKey add(int[] values);
    StateKey keep();
\`\`\`

### StencilOp

What the stencil test does to the stored value.

\`\`\`java
enum StencilOp
    static final StencilOp KEEP;
    static final StencilOp ZERO;
    static final StencilOp REPLACE;
    static final StencilOp INCREMENT;
    static final StencilOp INCREMENT_WRAP;
    static final StencilOp DECREMENT;
    static final StencilOp DECREMENT_WRAP;
    static final StencilOp INVERT;
\`\`\`

### TextureFilter

How a texture samples between texels and mipmap levels.

\`\`\`java
enum TextureFilter
    static final TextureFilter NEAREST;
    static final TextureFilter LINEAR;
    static final TextureFilter NEAREST_MIPMAP_NEAREST;
    static final TextureFilter LINEAR_MIPMAP_NEAREST;
    static final TextureFilter NEAREST_MIPMAP_LINEAR;
    static final TextureFilter LINEAR_MIPMAP_LINEAR;
\`\`\`

### TextureWrap

What a coordinate outside 0 to 1 samples.

\`\`\`java
enum TextureWrap
    static final TextureWrap REPEAT;
    static final TextureWrap CLAMP_TO_EDGE;
    static final TextureWrap MIRRORED_REPEAT;
\`\`\`

### WebGpu

The host's WebGPU device, for code that speaks WebGPU, such as the Vulkan driver in \`lwjgl/lwjgl3\`. Handles are opaque. Descriptors follow the WebGPU spec as maps, lists, strings, numbers, booleans and handles. \`waitIdle\` and \`read\` pause only the calling green thread.

\`\`\`java
interface WebGpu
    String canvasFormat();
    boolean hasFeature(String name);
    double limit(String name);
    String adapterInfo(String name); // vendor, architecture, device or description
    Object create(String kind, Map<String, ?> descriptor); // device.create<kind>, such as "Buffer"
    Object createView(Object texture, Map<String, ?> descriptor);
    void destroy(Object handle);
    void writeBuffer(Object buffer, long offset, ByteBuffer data);
    void writeTexture(Map<String, ?> destination, ByteBuffer data, Map<String, ?> layout, int width, int height, int depth);
    Object createEncoder();
    Object beginRenderPass(Object encoder, Map<String, ?> descriptor);
    Object beginComputePass(Object encoder);
    void end(Object pass);
    void submit(Object encoder); // finishes the encoder and submits it
    void copyBufferToBuffer(Object encoder, Object source, long sourceOffset, Object target, long targetOffset, long size);
    void copy(Object encoder, String kind, Map<String, ?> source, Map<String, ?> target, int width, int height, int depth); // kind is BufferToTexture, TextureToBuffer or TextureToTexture
    void clearBuffer(Object encoder, Object buffer, long offset, long size);
    void resolveQuerySet(Object encoder, Object set, int first, int count, Object buffer, long offset);
    void setPipeline(Object pass, Object pipeline);
    void setBindGroup(Object pass, int index, Object group, int[] dynamicOffsets);
    void setVertexBuffer(Object pass, int slot, Object buffer, long offset, long size); // a negative size binds the rest
    void setIndexBuffer(Object pass, Object buffer, String format, long offset, long size);
    void draw(Object pass, int vertices, int instances, int firstVertex, int firstInstance);
    void drawIndexed(Object pass, int indices, int instances, int firstIndex, int baseVertex, int firstInstance);
    void drawIndirect(Object pass, Object buffer, long offset, boolean indexed);
    void dispatch(Object pass, int x, int y, int z);
    void dispatchIndirect(Object pass, Object buffer, long offset);
    void setViewport(Object pass, float x, float y, float width, float height, float near, float far);
    void setScissor(Object pass, int x, int y, int width, int height);
    void setBlendConstant(Object pass, double red, double green, double blue, double alpha);
    void setStencilReference(Object pass, int reference);
    void beginOcclusionQuery(Object pass, int index);
    void endOcclusionQuery(Object pass);
    void whenDone(Runnable done); // runs when the work submitted so far finishes
    void waitIdle(); // pauses until the work submitted so far finishes
    byte[] read(Object buffer, int size); // pauses; the buffer has MAP_READ usage
    void present(Object view); // draws this view on the canvas at the display's next present
\`\`\`

### Winding

The vertex order of a front face.

\`\`\`java
enum Winding
    static final Winding CLOCKWISE;
    static final Winding COUNTER_CLOCKWISE;
\`\`\`

## dev.jayanpatel.flagon.platform.input

### InputSource

Keyboard and mouse state and event queues.

\`\`\`java
interface InputSource
    KeyEvent nextKeyEvent();
    boolean isKeyDown(int scancode);
    void setRepeatEvents(boolean enabled);
    boolean isRepeatEventsEnabled();
    MouseEvent nextMouseEvent();
    boolean isButtonDown(int button);
    int mouseX();
    int mouseY();
    int takeDeltaX();
    int takeDeltaY();
    int takeWheel();
    boolean isPointerInside();
    boolean isGrabbed();
    boolean setGrabbed(boolean grabbed);
    void reset();
\`\`\`

### KeyEvent

A key press or release.

\`\`\`java
class KeyEvent
    static final char NO_CHARACTER;
    KeyEvent(int key, char character, boolean pressed, boolean repeat, long nanos);
    int key();
    char character();
    boolean isPressed();
    boolean isRepeat();
    long nanos();
\`\`\`

### MouseEvent

A mouse button, move or wheel event.

\`\`\`java
class MouseEvent
    static final int NO_BUTTON;
    MouseEvent(int button, boolean pressed, int x, int y, int deltaX, int deltaY, int wheel, long nanos);
    int button();
    boolean isPressed();
    int x();
    int y();
    int deltaX();
    int deltaY();
    int wheel();
    long nanos();
\`\`\`

### Scancode

Key numbers, by physical position. Hosts report them and callers compare against them.

\`\`\`java
class Scancode
    static final int NONE;
    static final int COUNT;
    static final int ESCAPE;
    static final int NUMBER_1;
    static final int NUMBER_2;
    static final int NUMBER_3;
    static final int NUMBER_4;
    static final int NUMBER_5;
    static final int NUMBER_6;
    static final int NUMBER_7;
    static final int NUMBER_8;
    static final int NUMBER_9;
    static final int NUMBER_0;
    static final int MINUS;
    static final int EQUALS;
    static final int BACKSPACE;
    static final int TAB;
    static final int Q;
    static final int W;
    static final int E;
    static final int R;
    static final int T;
    static final int Y;
    static final int U;
    static final int I;
    static final int O;
    static final int P;
    static final int LEFT_BRACKET;
    static final int RIGHT_BRACKET;
    static final int RETURN;
    static final int LEFT_CONTROL;
    static final int A;
    static final int S;
    static final int D;
    static final int F;
    static final int G;
    static final int H;
    static final int J;
    static final int K;
    static final int L;
    static final int SEMICOLON;
    static final int APOSTROPHE;
    static final int GRAVE;
    static final int LEFT_SHIFT;
    static final int BACKSLASH;
    static final int Z;
    static final int X;
    static final int C;
    static final int V;
    static final int B;
    static final int N;
    static final int M;
    static final int COMMA;
    static final int PERIOD;
    static final int SLASH;
    static final int RIGHT_SHIFT;
    static final int NUMPAD_MULTIPLY;
    static final int LEFT_ALT;
    static final int SPACE;
    static final int CAPS_LOCK;
    static final int F1;
    static final int F2;
    static final int F3;
    static final int F4;
    static final int F5;
    static final int F6;
    static final int F7;
    static final int F8;
    static final int F9;
    static final int F10;
    static final int NUM_LOCK;
    static final int SCROLL_LOCK;
    static final int NUMPAD_7;
    static final int NUMPAD_8;
    static final int NUMPAD_9;
    static final int NUMPAD_SUBTRACT;
    static final int NUMPAD_4;
    static final int NUMPAD_5;
    static final int NUMPAD_6;
    static final int NUMPAD_ADD;
    static final int NUMPAD_1;
    static final int NUMPAD_2;
    static final int NUMPAD_3;
    static final int NUMPAD_0;
    static final int NUMPAD_DECIMAL;
    static final int F11;
    static final int F12;
    static final int F13;
    static final int F14;
    static final int F15;
    static final int NUMPAD_EQUALS;
    static final int NUMPAD_ENTER;
    static final int RIGHT_CONTROL;
    static final int NUMPAD_COMMA;
    static final int NUMPAD_DIVIDE;
    static final int PRINT_SCREEN;
    static final int RIGHT_ALT;
    static final int PAUSE;
    static final int HOME;
    static final int UP;
    static final int PAGE_UP;
    static final int LEFT;
    static final int RIGHT;
    static final int END;
    static final int DOWN;
    static final int PAGE_DOWN;
    static final int INSERT;
    static final int DELETE;
    static final int LEFT_META;
    static final int RIGHT_META;
    static final int APPS;
\`\`\`

## dev.jayanpatel.flagon.platform.net

### Connection

A two-way byte stream to one address.

\`\`\`java
interface Connection
    String host();
    int port();
    boolean isOpen();
    int available();
    int read(byte[] into, int offset, int length); // reads at least one byte, blocking until there is one.
    void write(byte[] data, int offset, int length); // may hold the bytes until flush
    void flush(); // sends held writes; does nothing by default
    void close(); // closes the connection; closing one already closed does nothing.
\`\`\`

### Fetch

Sends HTTP requests for \`java.net.http\`. \`send\` pauses only the calling green thread.

\`\`\`java
interface Fetch
    String name();
    boolean isAvailable();
    Response send(Request request); // throws TimedOut, or NetworkException when it fails.
    static Fetch unavailable(String reason); // refuses every request with this reason.
\`\`\`

### Fetch.Request

One request. A \`timeoutMillis\` of 0 waits with no limit. If \`followRedirects\` is false, a redirect fails.

\`\`\`java
record Fetch.Request(String method, String url, List<Map.Entry<String, String>> headers,
                     byte[] body, long timeoutMillis, boolean followRedirects)
\`\`\`

### Fetch.Response

The whole response. \`url\` is where it came from after redirects, and header names are lowercase.

\`\`\`java
record Fetch.Response(int status, String url, Map<String, List<String>> headers, byte[] body)
\`\`\`

### Fetch.TimedOut

No answer arrived within the request's timeout.

\`\`\`java
class Fetch.TimedOut extends NetworkException
    TimedOut(String message);
\`\`\`

### MemoryNetwork

A \`Network\` whose servers are objects in the heap. For tests.

\`\`\`java
class MemoryNetwork implements Network
    void serve(String host, int port, Service service);
    List<String> secured(); // what the tls handshake was asked for, in the order it was asked
    void refuse(String host, int port);
\`\`\`

### MemoryNetwork.Service

A server: one request in, one response out.

\`\`\`java
interface MemoryNetwork.Service
    byte[] answer(byte[] request);
\`\`\`

### Network

Opens connections.

\`\`\`java
interface Network
    String name();
    boolean isAvailable();
    Connection connect(String host, int port);
    default Connection connectSecure(String host, int port);
\`\`\`

### NetworkException

A connection that failed to open or failed while open.

\`\`\`java
class NetworkException extends RuntimeException
    NetworkException(String message);
    NetworkException(String message, Throwable cause);
\`\`\`

### UnavailableNetwork

The \`Network\` of a host that has no network. Every connect throws.

\`\`\`java
class UnavailableNetwork implements Network
    UnavailableNetwork(String reason);
\`\`\`

## dev.jayanpatel.flagon.platform.workers

Bundle workers. A worker is the running bundle started again in a Web Worker. It runs one catalog program and talks to its parent through messages.

\`\`\`java
Channel echo = Platforms.get().workers().spawn("worker-echo");
echo.send(new Message("frame", pixels));
Message answer = echo.receive();
echo.close();
\`\`\`

### Channel

One end of the channel between a bundle and a worker. Messages keep their order. \`receive\` pauses only the calling green thread.

\`\`\`java
interface Channel extends AutoCloseable
    void send(Message message);
    default void send(String text);
    default void send(byte[] data);
    Message receive(); // null once the other end has closed and every message is read.
    Message poll(); // null when none has arrived yet.
    boolean isOpen(); // false once the other end has closed or the worker has exited.
    void close(); // closing a spawned worker's channel stops the worker.
\`\`\`

### Message

Text, bytes or both. The bytes cross to the other thread as a copy in a transferred \`ArrayBuffer\`.

\`\`\`java
record Message(String text, byte[] data)
\`\`\`

### Workers

Starts workers and finds the parent. A worker has no display and no audio output. Its console lines show up in the parent's console, prefixed with the program id.

\`\`\`java
interface Workers
    boolean isAvailable();
    Channel spawn(String program, String... arguments); // runs this catalog program in a new worker.
    Channel parent(); // the spawning bundle's channel; null outside a worker.
    static Workers unavailable(String reason); // refuses every spawn with this reason.
\`\`\`

## dev.jayanpatel.flagon.platform.wasi

### WasiPlatform

The \`Platform\` of a [WASI component](packaging.md#wasi), with no display: stdio, clocks, arguments and files. \`create\` takes the arguments that \`main\` received. \`java.io\` works below the first preopened directory, as \`/\`, or in memory if there is none.

\`\`\`java
class WasiPlatform implements Platform
    static WasiPlatform create(String[] arguments);
\`\`\`

## dev.jayanpatel.flagon.platform.browser

### BrowserClock

\`Date.now()\` and \`performance.now()\`.

\`\`\`java
class BrowserClock implements Clock
\`\`\`

### BrowserConsole

Writes log lines to the host bridge, or to \`console\`.

\`\`\`java
class BrowserConsole implements ConsoleSink
\`\`\`

### BrowserPlatform

The browser \`Platform\`. \`create\` takes the arguments that \`main\` received.

\`\`\`java
class BrowserPlatform implements Platform
    static BrowserPlatform create(String[] arguments);
    Fetch fetch(); // a BrowserFetch.
\`\`\`

### BrowserRuntimeHost

The \`RuntimeHost\` over \`window.__flagonHost\`.

\`\`\`java
class BrowserRuntimeHost implements RuntimeHost
\`\`\`

### HostBridge

The JavaScript \`window.__flagonHost\` object. See [Host bridge](architecture.md#host-bridge).

\`\`\`java
interface HostBridge extends JSObject
    void log(String level, String text);
    void catalog(JSArray<JSString> ids, JSArray<JSString> descriptions);
    void status(String phase, String detail);
    void ready();
    void exited(int code);
    void fatal(String phase, String message, String stack);
\`\`\`

## dev.jayanpatel.flagon.platform.browser.audio

### WebAudioDevice

The \`AudioDevice\` on Web Audio. Each playing source has its own node graph.

\`\`\`java
class WebAudioDevice implements AudioDevice
    static WebAudioDevice createIfAvailable(ConsoleSink console);
\`\`\`

## dev.jayanpatel.flagon.platform.browser.display

### CanvasSurface

The \`DisplaySurface\` on the page's canvas.

\`\`\`java
class CanvasSurface implements DisplaySurface
    static final String CANVAS_ID;
    static CanvasSurface open(int width, int height, String title, Clock clock);
    static WebGpu webgpu(); // the device a canvas would draw with; null without WebGPU or with ?gpu=webgl
    boolean isDestroyed();
\`\`\`

### Frames

The frame loop. \`awaitNextFrame\` suspends the thread until the next \`requestAnimationFrame\`.

\`\`\`java
class Frames
    static void awaitNextFrame();
    static void skipFrame(); // waits the same, without counting a drawn frame.
\`\`\`

## dev.jayanpatel.flagon.platform.browser.fs

### OpfsFileStore

The \`FileStore\` on the Origin Private File System.

\`\`\`java
class OpfsFileStore implements FileStore
    static OpfsFileStore createIfAvailable();
\`\`\`

## dev.jayanpatel.flagon.platform.browser.graphics

### BrowserDrawing

The \`Drawing\` over \`OffscreenCanvas\`. It decodes with \`createImageBitmap\`, through \`self.__flagonImages\`.

\`\`\`java
class BrowserDrawing implements Drawing
\`\`\`

### GpuBackend

An optional graphics backend for a canvas that has no context yet. If \`open\` returns null, the canvas uses WebGL 2 instead.

\`\`\`java
interface GpuBackend
    ScreenDevice open(JSObject canvas);
    WebGpu webgpu(); // the same device as the platform's WebGpu, or null
\`\`\`

### GpuBackends

The backends a bundle links in. \`webgpu()\` returns null unless the bundle sets \`webgpu = true\`.

\`\`\`java
class GpuBackends
    static GpuBackend webgpu();
\`\`\`

### ScreenDevice

A \`GraphicsDevice\` that draws into an offscreen back buffer and shows it on present.

\`\`\`java
interface ScreenDevice extends GraphicsDevice
    void resizeScreen(); // sizes the back buffer to the canvas; call after the canvas changes size
    void presentScreen(); // shows the finished frame on the canvas
\`\`\`

### WebGL2

The JSO binding of \`WebGL2RenderingContext\`. Its methods mirror the [WebGL 2 API](https://developer.mozilla.org/docs/Web/API/WebGL2RenderingContext).

\`\`\`java
interface WebGL2 extends JSObject
\`\`\`

### WebGLGraphicsDevice

The \`ScreenDevice\` on WebGL 2.

\`\`\`java
class WebGLGraphicsDevice implements ScreenDevice
    WebGLGraphicsDevice(WebGL2 gl);
\`\`\`

## dev.jayanpatel.flagon.platform.browser.js

### JsArrays

Converts between Java arrays and JavaScript typed arrays.

\`\`\`java
class JsArrays
    static byte[] bytesOf(Int8Array values);
    static Int8Array bytes(byte[] values, int length);
    static Int8Array bytes(ByteBuffer values); // position to limit; a direct buffer is a view, so use it before memory grows.
    static Float32Array floats(float[] values, int length);
    static Int32Array ints(int[] values, int length);
    static Uint32Array unsignedInts(int[] values, int length);
    static Uint8Array rgba(int[] argb, int count); // valid until the next call.
\`\`\`

## dev.jayanpatel.flagon.platform.browser.net

### BrowserFetch

The \`Fetch\` over the page's \`fetch\`, through \`window.__flagonFetch\`. The page's CORS rules apply.

\`\`\`java
class BrowserFetch implements Fetch
\`\`\`

### ProxyNetwork

The \`Network\` over WebSockets to the socket proxy.

\`\`\`java
class ProxyNetwork implements Network
    static ProxyNetwork createIfAvailable();
\`\`\`

## dev.jayanpatel.flagon.platform.browser.workers

### BrowserWorkers

The \`Workers\` over Web Workers, through \`self.__flagonWorkers\`. A worker loads the same bundle URL as the page.

\`\`\`java
class BrowserWorkers implements Workers
\`\`\`

## dev.jayanpatel.flagon.web

\`platform/web\` holds JSO bindings for the web APIs that TeaVM's \`jso-apis\` lacks, plus an IndexedDB store. Add it to any bundle that uses them.

Each binding tells you whether the browser has its API, through \`isSupported()\` or a \`get()\` that returns null. A method that returns a \`JSPromise\` does not wait. Use \`Promises.await\` to wait for it.

\`\`\`java
RTCPeerConnection peer = new RTCPeerConnection();
RTCSessionDescriptionInit offer = Promises.await(peer.createOffer());
\`\`\`

### Promises

Waits for a promise. The Java thread parks, and the page keeps running.

\`\`\`java
final class Promises
    static <T> T await(JSPromise<T> promise); // the value; throws WebException when it rejects
\`\`\`

### WebException

What a web API rejected with.

\`\`\`java
class WebException extends RuntimeException
    WebException(String name, String message);
    String name(); // the DOMException name, such as NotFoundError or SecurityError
    static RuntimeException of(Object error); // the exception for a rejection value
\`\`\`

## dev.jayanpatel.flagon.web.indexeddb

### IndexedDb

An IndexedDB database. Each call parks the Java thread until the browser answers.

\`\`\`java
final class IndexedDb implements AutoCloseable
    static boolean isSupported();
    static IndexedDb open(String name, int version, String... stores); // makes the stores it lacks
    static IndexedDb open(String name, int version, Upgrade upgrade); // an exception from upgrade aborts it and is thrown here
    static void delete(String name); // once every other connection closes
    String name();
    int version();
    String[] stores();
    Store store(String name); // throws WebException NotFoundError
    void close();
\`\`\`

The database closes itself if another tab opens a newer version.

### IndexedDb.Upgrade

Changes the stores when the database is new or older than the version that \`open\` asks for.

\`\`\`java
interface Upgrade
    void upgrade(Schema schema, int from, int to); // from is 0 for a new database
\`\`\`

### Schema

The stores of a database during its upgrade.

\`\`\`java
final class Schema
    boolean has(String store);
    String[] stores();
    void create(String store);
    void delete(String store);
    void clear(String store);
\`\`\`

### Store

One object store. Its keys are strings, and its values are bytes or strings. Each call is its own transaction, and a write returns once it commits.

\`\`\`java
final class Store
    String name();
    byte[] get(String key); // null when missing; throws IllegalStateException for a string
    String getString(String key); // null when missing; throws IllegalStateException for bytes
    void put(String key, byte[] value);
    void put(String key, String value);
    boolean has(String key);
    void delete(String key);
    List<String> keys(); // in IndexedDB order
    int size();
    void clear();
\`\`\`

## Web API bindings

The members of these types mirror the web APIs and use the same names. Dictionaries have a static \`create\` for their required members, and \`@JSProperty\` setters for the rest.

| Package | API | Types |
| --- | --- | --- |
| \`dev.jayanpatel.flagon.web.codecs\` | [WebCodecs](https://developer.mozilla.org/docs/Web/API/WebCodecs_API) | \`VideoEncoder\`, \`VideoDecoder\`, \`AudioEncoder\`, \`AudioDecoder\`, \`VideoFrame\`, \`AudioData\`, \`EncodedVideoChunk\`, \`EncodedAudioChunk\`, \`VideoEncoderConfig\`, \`VideoDecoderConfig\`, \`AudioEncoderConfig\`, \`AudioDecoderConfig\`, \`VideoEncoderInit\`, \`VideoDecoderInit\`, \`AudioEncoderInit\`, \`AudioDecoderInit\`, \`VideoEncoderEncodeOptions\`, \`VideoFrameInit\`, \`VideoFrameBufferInit\`, \`AudioDataInit\`, \`AudioDataCopyToOptions\`, \`EncodedChunkInit\`, \`CodecSupport\`, \`EncodedVideoChunkOutputCallback\`, \`EncodedAudioChunkOutputCallback\`, \`VideoFrameOutputCallback\`, \`AudioDataOutputCallback\`, \`WebCodecsErrorCallback\` |
| \`dev.jayanpatel.flagon.web.transport\` | [WebTransport](https://developer.mozilla.org/docs/Web/API/WebTransport_API) | \`WebTransport\`, \`WebTransportBidirectionalStream\`, \`WebTransportDatagramDuplexStream\`, \`WebTransportOptions\`, \`WebTransportHash\`, \`WebTransportCloseInfo\` |
| \`dev.jayanpatel.flagon.web.streams\` | [Streams](https://developer.mozilla.org/docs/Web/API/Streams_API) | \`WritableStream\`, \`WritableStreamDefaultWriter\`. TeaVM's \`org.teavm.jso.streams\` has the readable side. |
| \`dev.jayanpatel.flagon.web.rtc\` | [WebRTC](https://developer.mozilla.org/docs/Web/API/WebRTC_API) | \`RTCPeerConnection\`, \`RTCDataChannel\`, \`RTCConfiguration\`, \`RTCIceServer\`, \`RTCDataChannelInit\`, \`RTCSessionDescriptionInit\`, \`RTCIceCandidateInit\`, \`RTCPeerConnectionIceEvent\`, \`RTCDataChannelEvent\` |
| \`dev.jayanpatel.flagon.web.bluetooth\` | [Web Bluetooth](https://developer.mozilla.org/docs/Web/API/Web_Bluetooth_API) | \`Bluetooth\`, \`RequestDeviceOptions\`, \`BluetoothLEScanFilter\`, \`BluetoothDevice\`, \`BluetoothRemoteGATTServer\`, \`BluetoothRemoteGATTService\`, \`BluetoothRemoteGATTCharacteristic\`, \`BluetoothCharacteristicProperties\` |
| \`dev.jayanpatel.flagon.web.usb\` | [WebUSB](https://developer.mozilla.org/docs/Web/API/WebUSB_API) | \`USB\`, \`USBDevice\`, \`USBConfiguration\`, \`USBDeviceRequestOptions\`, \`USBDeviceFilter\`, \`USBControlTransferParameters\`, \`USBInTransferResult\`, \`USBOutTransferResult\`, \`USBConnectionEvent\` |

\`Bluetooth.requestDevice\` and \`USB.requestDevice\` show a device chooser. Call them from a click or key press. Otherwise they reject with \`SecurityError\`.
`,ke="# Architecture\n\nThis page explains how Flagon compiles a program and runs it in a page.\n\n## Layers\n\nEach layer talks only to the layer below it.\n\n```text\napplication JAR, unmodified\n        │  compiled ahead of time\nlwjgl/lwjgl2 · lwjgl/lwjgl3     org.lwjgl.* APIs\n        │\nlwjgl/core                        GL and AL state, fixed-function pipeline, GLSL translator, fonts\n        │\nplatform/api                      host contracts: graphics, audio, files, input, network, clock\n        │\nplatform/browser                  WebGL 2, Web Audio, OPFS, DOM events, WebSocket tunnel\nplatform/webgpu                   optional WebGPU graphics, GLSL to WGSL, the device Vulkan uses\nplatform/wasi                     headless: WASI preview 1 files, clocks, args and stdio\n```\n\n### Rules\n\n1. Only `platform/browser` and its optional `platform/webgpu` use browser APIs, and only `platform/wasi` uses WASI. No other module names `window`, `document` or WebGL.\n2. `lwjgl/core` and the LWJGL layers use only `platform/api`. So their tests run on a desktop JVM with recording and in-memory devices: `RecordingGraphicsDevice`, `SilentAudioDevice`, `MemoryFileStore` and `MemoryNetwork`.\n3. LWJGL calls are static, such as `Display.create()` and `GL11.glClear()`. At boot, the runtime puts the active `Platform` in `Platforms`, and static code reads it from there.\n\n## Modules\n\nThe Gradle modules are in `modules/`. For example, the project `:platform:api` is the folder `modules/platform/api`.\n\n### Runtime\n\n| Module | What it does |\n| --- | --- |\n| `platform/api` | Defines the host contracts: `Platform`, `GraphicsDevice`, `EsContext`, `DisplaySurface`, `AudioDevice`, `FileStore`, `InputSource`, `Network`, `Clock` and `RuntimeHost`. It also holds the targets of the JDK reroutes. |\n| `platform/browser` | Implements `platform/api` in the browser. |\n| `platform/webgpu` | Adds an optional WebGPU `EsContext` and its GLSL ES to WGSL compiler. It also hands the same device to `lwjgl/lwjgl3` as a `WebGpu`. See [WebGPU](compatibility.md#webgpu). |\n| `platform/wasi` | Implements `platform/api` over WASI with no display, for a [WASI component](packaging.md#wasi). |\n| `runtime` | Starts a platform, picks a program, runs it and reports to the host. It installs `System.out`, the URL handlers and shutdown hooks. |\n| `lwjgl/core` | Holds the GL and AL state machines, immediate mode, display lists, the fixed-function shader generator, the GLSL translator and the TrueType rasterizer. It has no `org.lwjgl` classes. |\n| `lwjgl/lwjgl2` | Provides the LWJGL 2 API. |\n| `lwjgl/lwjgl3` | Provides the LWJGL 3 API, the shader compilers and the Vulkan driver over `WebGpu` with its SPIR-V to WGSL compiler. A build step writes `org.lwjgl.vulkan` from the real LWJGL jar. |\n\n### Class libraries\n\nEach one adds JDK classes that TeaVM does not have.\n\n| Module | What it adds |\n| --- | --- |\n| `toolchain/jdk-classlib` | Java serialization, `RecordComponent`, `Parameter`, `java.lang.management`, `javax.xml.parsers` with a DOM, `java.sql` dates, `javax.naming`, `Collator` and small stubs. |\n| `toolchain/time-classlib` | `java.time`, with locale data and zone rules from the page's `Intl`. |\n| `toolchain/concurrent-classlib` | `java.util.concurrent` executors, futures, locks and queues on green threads. |\n| `toolchain/socket-classlib` | `java.net` sockets and addresses over the socket proxy. |\n| `toolchain/http-classlib` | `java.net.http` over the page's `fetch`. |\n| `toolchain/nio-classlib` | `FileChannel`, `Selector` and the channel types. |\n| `toolchain/awt-classlib` | `Graphics2D` on an `OffscreenCanvas`, `java.awt.geom`, `BufferedImage`, `ImageIO` and an in-page clipboard. |\n| `toolchain/crypto-classlib` | Digests, HMAC, PBKDF2, AES, RSA, EC keys, ECDSA and ECDH. |\n| `toolchain/sound-classlib` | `javax.sound` types with no devices. |\n\n### Build tools\n\n| Module | What it does |\n| --- | --- |\n| `toolchain/jdk-shims` | Holds TeaVM class transformers. They send JDK calls that TeaVM lacks to `platform/api`. They also write the class-file facts that TeaVM drops into each reflectable class: generic signatures, record components, parameter names and the default `serialVersionUID`. |\n| `toolchain/reflect-policy` | Holds `@Reflectable` and the compiler plugin that decides which classes keep their members. |\n| `toolchain/app-entry` | Reads the JARs of a program in `vendor/<name>/` and writes its bundle's entry point. |\n| `toolchain/classfile` | Reads constant pools, to tell whether a classpath has every class and method that a class names. |\n| `toolchain/resource-pack` | Writes `<bundle>.pack` and `<bundle>.files/`, and re-encodes Vorbis. |\n| `toolchain/js-types` | Writes `js/<bundle>.d.ts` from the class files of a bundle's `@JSExport` methods and the JSO types they name. |\n| `teavm/core` | Rebuilds `teavm-core` 0.17.0 with fixes to the compiler and the class library. `java.text` and `Locale` read locale data from the page's `Intl` instead of CLDR data in the bundle. |\n| `teavm/jso` | Rebuilds `teavm-jso-impl` 0.17.0, so a simple `@JSBody` compiles to backend operations instead of text. |\n| `teavm` | Builds `teavm/core` and `teavm/jso` into `dev.jayanpatel.flagon:teavm` before the main build. The TeaVM plugin loads it instead of the stock JARs. |\n| `artifacts/flagon` | Publishes the runtime, the platforms, LWJGL and the class libraries as `dev.jayanpatel.flagon:flagon`. |\n| `artifacts/toolchain` | Publishes the bundle tools and the TeaVM plugins as `dev.jayanpatel.flagon:toolchain`. |\n| `build-logic` | Holds the Gradle convention plugins. `flagon.bundle` applies the published `dev.jayanpatel.flagon.bundle` from `build-logic/bundle-plugin`. |\n\n### Bundles and examples\n\n| Module | What it holds |\n| --- | --- |\n| `bundles/sandbox` | The self-tests that the browser tests run, and the LWJGL demos. |\n| `bundles/pausing` | A program that pauses during class setup, for the coroutine backend. |\n| `bundles/wasi` | Headless programs and exports for the WASI component, which `make wasi` runs under wasmtime. |\n| `examples/app`, `examples/thirdparty` | Sample LWJGL 2 programs and LWJGL's own LWJGL 3 sample, built against the real LWJGL. |\n| `examples/bundle` | The `example` bundle of those programs. |\n| `examples/standalone` | A separate build that applies `dev.jayanpatel.flagon.bundle` from the local Maven repository. `make standalone` builds it. |\n| `bundles/app` | The build of each program in `vendor/<name>/`, as the project `:vendor:<name>`. |\n| `web/playground` | A separate build that compiles javac and TeaVM 0.17 to WebAssembly for the playground. |\n| `web` | The site, the bundle loader, the socket proxy and the Playwright tests. |\n\n## Build pipeline\n\nTeaVM compiles the bytecode before the page loads. The page has no JVM, no class loader and no JIT.\n\n```text\nbytecode (.class, .jar)\n  │\n  ├─ jdk-shims         reroute JDK calls, write reflection data\n  ├─ reflect-policy    choose what reflection keeps\n  ▼\nTeaVM (patched 0.17.0)\n  ├─ reachability      remove code nothing calls\n  ├─ async transform   let threads pause\n  │\n  ├─► wasm/<name>.wasm   WebAssembly GC, coroutine pauses\n  ├─► jspi/<name>.wasm   WebAssembly GC, JSPI pauses\n  ├─► js/<name>.js       JavaScript\n  └─► wasi/<name>.wasm   WASI preview 2 component, by the wasi task\nresources ─► <name>.pack, <name>.files/\n```\n\n### Backends\n\nWebAssembly GC keeps Java objects and arrays in the GC heap. When data goes to a browser API, such as a WebGL upload, `JsArrays` copies it out.\n\nJSPI runs the same program without the coroutine rewrite. `WebAssembly.Suspending` parks the whole stack, so the code is smaller and faster.\n\nIn the JavaScript backend, Java arrays are typed arrays, so they go to browser APIs without a copy.\n\nWASI is the coroutine build with `flagon.wasi` set. Each JavaScript import that TeaVM would make becomes Java over WASI preview 1, and the module exports the heap's memory. `wasm-tools` embeds the WIT world of the `@Export` methods, and wasmtime's adapter turns preview 1 into preview 2.\n\n### Pausing\n\nBrowser APIs are asynchronous, but Java code expects calls to block. TeaVM finds every method that can reach an asynchronous call and rewrites it to save and restore its frame. A virtual call counts as asynchronous if any override can pause. So one override that pauses makes every caller of that method pausable, and the coroutine bundle grows. The JSPI backend skips this rewrite.\n\n## Subsystems\n\n### Graphics\n\n- `GLState` tracks the whole GL state and applies only the differences before each draw.\n- `glUseProgram` switches between the fixed-function shaders and the application's shaders.\n- Immediate mode, client arrays and display lists go into stream buffers.\n- `FixedFunctionPipeline` makes one shader for each mix of lighting, texturing, fog and alpha test in use.\n- `GlslTranslator` parses desktop GLSL 1.10 to 3.30 and writes GLSL ES 1.00 or 3.00.\n- GL ES calls skip `GLState` and go to the device's `EsContext`. In the browser, it runs on the same WebGL 2 context.\n- `platform/webgpu` is an optional second `EsContext` on WebGPU. A Java compiler turns GLSL ES into WGSL, and the context records each frame's passes into one command encoder. A bundle with `webgpu = true` links it in through a TeaVM plugin. The page tries WebGPU first and uses WebGL 2 if it fails.\n- Vulkan runs in `lwjgl/lwjgl3` on the `WebGpu` that `Platform.webgpu()` returns. The canvas draws with this same device. Command buffers record in Java and play back into one encoder for each submit. Each pipeline compiles its SPIR-V to WGSL for its layout and keeps one WebGPU pipeline for each mix of dynamic state. `vkQueuePresentKHR` draws the swapchain image into the canvas's back buffer.\n- shaderc and spvc share the SPIR-V code in `lwjgl/lwjgl3`. The `glsl` package compiles Vulkan GLSL to SPIR-V. `Reflection` reads resources and layouts, and `Decompiler` writes GLSL 330 from SPIR-V, so a SPIR-V renderer can run on OpenGL.\n\n### Threads\n\n`concurrent-classlib` runs Java threads as green threads on the page's one thread. A thread pauses at I/O, `Thread.sleep`, `Object.wait`, a monitor or lock that another thread holds, and the end of each frame. Code that never pauses blocks the page until it returns.\n\n### Files\n\n`OpfsFileStore` keeps the files in OPFS. `StoreFileSystem` in `platform/api` runs `java.io` on any `FileStore`. It keeps the file tree in memory and replays changes to the store on a writer thread, so no caller waits for a write. Exit waits up to 10 s for queued changes to land. An open file holds the 64 KiB blocks the program touched, and `flush` and `close` write back only the changed ranges. `Opfs` writes ranges through a sync access handle in a worker. In `rwd` and `rws` modes, `RandomAccessFile` writes each change straight to the store.\n\n### Audio\n\n`WebAudioDevice` maps OpenAL buffers and sources to Web Audio nodes, and `ALState` holds the OpenAL state. Each source gets a `PannerNode`. Web Audio removed its own Doppler effect, so Flagon sets the playback rate instead.\n\n### Network\n\n`ProxyNetwork` opens one WebSocket to the socket proxy for each connection, and `NetworkSocket` gives `java.net.Socket` its stream. For `https` URLs, the proxy makes the TLS connection, through a `URLStreamHandlerFactory` that the runtime installs.\n\n### Input\n\nDOM events go into bounded queues, and `Frames.awaitNextFrame()` empties them once per frame. Keys come from `KeyboardEvent.code`. Mouse Y is flipped to match GL's origin.\n\n## Reflection policy\n\nThe compiler removes members that no code calls directly. These settings keep them:\n\n| Need | Setting | What it keeps |\n| --- | --- | --- |\n| Class identity | none | `getClass`, `isInstance`, `cast`, `forName` for kept classes. |\n| Members of a class | `@Reflectable`, `flagon.reflect.classes` | Fields, methods, constructors and their metadata. |\n| Members in `vendor/` | `vendor/<name>/reflect.txt` | Adds its globs to `flagon.reflect.classes`. |\n| Proxies | `flagon.reflect.proxies` | A proxy class made at compile time. |\n| Constructors in `vendor/` | `META-INF/flagon/constructed.txt` | Constructors of the classes the JARs name by a literal, a string, a resource or a field type. `-Pflagon.app.reflect` narrows them. |\n| Classpath scans | `flagon.preserve`, `vendor/<name>/preserve.txt` | Classes that only a scan names. |\n| Metadata in `vendor/` | `META-INF/native-image/**/reflect-config.json` | The members it lists. `make app` writes them to `META-INF/flagon/reflected.txt`. |\n| Log4j plugins in `vendor/` | `@Plugin` | The class and its static factories, in `META-INF/flagon/preserved.txt`. |\n| Serialization | `Serializable`, `flagon.reflect.serializable`, `vendor/<name>/serial.txt` | Fields, the serial methods and a constructor that skips the serializable ones. An enum keeps none, because it is stored by name. |\n\nThe page has no bytecode, so transform the JARs before the build.\n\n## Host bridge\n\nThe page sets `window.__flagonHost` before it starts a bundle, and the runtime reports to it:\n\n```ts\ninterface HostBridge {\n  log(level: string, text: string): void;\n  catalog(ids: string[], descriptions: string[]): void;\n  status(phase: string, detail: string): void;\n  ready(): void;\n  exited(code: number): void;\n  fatal(phase: string, message: string, stack: string): void;\n}\n```\n\n| Call | When |\n| --- | --- |\n| `log` | Each console line. `level` is `DEBUG`, `INFO`, `WARN` or `ERROR`. |\n| `catalog` | At boot, with the list of the bundle's programs. |\n| `status` | At each phase: `platform`, `select` and `program`. |\n| `ready` | Just before the program's `main`. |\n| `exited` | When the program ends or calls `System.exit`. |\n| `fatal` | When a phase throws. |\n\nIf `window.__flagonHost` is not set, the runtime writes to `console`.\n",Se="# Compatibility\n\nThis page lists what desktop Java and LWJGL code can do in a browser. CI runs the self-tests on every backend in Chromium and Firefox.\n\n## Backends\n\nEvery build makes three bundles, and the page picks one when it loads.\n\n| Backend | Browsers | Notes |\n| --- | --- | --- |\n| WebAssembly GC with JSPI | Chrome 137+ | Pauses the WebAssembly stack. It is the smallest and fastest. |\n| WebAssembly GC | Chrome 119+, Firefox 120+, Safari 18.2+ | Pauses through a coroutine rewrite. |\n| JavaScript | All others | Java arrays are typed arrays. |\n\nEvery bundle compiles in TeaVM's strict mode. So a null dereference throws `NullPointerException`, and a bad index throws `ArrayIndexOutOfBoundsException`.\n\n## Platform services\n\n| Area | Browser API | Behavior |\n| --- | --- | --- |\n| Wall clock | `Date.now()` | Millisecond resolution. |\n| Monotonic clock | `performance.now()` | The browser clamps the resolution. |\n| `System.out`, `System.err` | `console` | Line-buffered, and also sent to the host page. |\n| Files | Origin Private File System | Kept for each origin across visits. See [Files](#files). |\n| Threads | none | Green threads that share one core. See [Threads](#threads). |\n| Bundle workers | Web Workers | `dev.jayanpatel.flagon.platform.workers` runs a catalog program on another core and sends it messages. See [Threads](#threads). |\n| Sockets, HTTP | WebSocket | Through the socket proxy. See [Networking](#networking). |\n| `java.net.http` | `fetch` | The page's CORS rules apply. See [Networking](#networking). |\n| Graphics | WebGL 2, or optionally WebGPU | Desktop GL 1.1 to 3.3, plus Vulkan 1.3 on WebGPU. See [OpenGL](#opengl), [WebGPU](#webgpu) and [Vulkan](#vulkan). |\n| Audio | Web Audio | OpenAL 1.1. See [Audio](#audio). |\n| Input | DOM events, Pointer Lock | Keyboard, mouse, wheel and one touch point. |\n| Web APIs | WebCodecs, WebTransport, WebRTC, Web Bluetooth, WebUSB, IndexedDB | Bindings in `platform/web`. Firefox has no Web Bluetooth or WebUSB, so there `get()` returns null. See the [API reference](api.md#web-api-bindings). |\n\n## Java runtime\n\n### Not supported\n\n- Loading classes at run time. The page has no bytecode, so `ClassLoader.defineClass` cannot work, and neither can runtime ASM or the Mixin, Forge and Fabric loaders. Transform the JARs before the build.\n- Processes and native code. `Runtime.exec`, `System.loadLibrary` and `System.load` throw `UnsupportedOperationException`.\n- Method handle combinators and var handles. `Lookup.findStatic`, `findVirtual`, `findConstructor` and `unreflect` work for members that keep [reflection](#reflection) data, and `invoke`, `invokeExact` and `invokeWithArguments` call them. Combinators such as `insertArguments`, and `VarHandle` access, throw `UnsupportedOperationException`. `Class.forName` does not find `MethodHandle`, `MethodHandles` or `VarHandle`, so libraries that check for them use their fallback.\n- Listening sockets and UDP. `ServerSocket`, `DatagramSocket` and `MulticastSocket` throw.\n- Parallel CPU work on shared memory. Threads take turns on one core. A bundle worker runs on another core, but it shares no heap and talks only through messages.\n\n### Reflection\n\nThe compiler removes every member that code does not call directly. By default, this still works:\n\n- `Class.forName`, `isInstance`, `getSuperclass`, `getInterfaces` and `cast` work for every kept class.\n- `getDeclaredFields`, `getDeclaredMethods`, `getDeclaredConstructors` and their public forms return empty arrays instead of throwing.\n- `isRecord`, `getPackageName`, `arrayType`, `componentType`, `descriptorString`, `getAnnotationsByType` and `isAnonymousClass` work.\n- Typed `Field` and `Array` reads and writes, such as `getInt` and `setLong`, widen values as the JVM does.\n- Subclasses of Guava `TypeCapture`, Gson `TypeToken`, Jackson `TypeReference` and Netty's typed handlers, such as `MessageToByteEncoder`, keep their generic superclass.\n\nTo keep a class's fields, methods and constructors, opt it in. Either annotate it with `@Reflectable` from `toolchain/reflect-policy`, or name it in `reflectClasses` for a bundle module or in the program's `reflect.txt` in `vendor/<name>/`.\n\nAn opted-in class also keeps:\n\n- Its generic superclass, interfaces and type variable bounds.\n- Its record components and permitted subclasses.\n- Its enclosing method or constructor, if the enclosing class is opted in too.\n- Annotation member defaults and `Method.isDefault`.\n- Parameter names if the class was compiled with `-parameters`. If not, the names are `arg0`, `arg1` and so on.\n\nThese settings keep more:\n\n| Setting | What it keeps |\n| --- | --- |\n| `reflectProxies` | A proxy class for each matching interface, for `Proxy.newProxyInstance`. |\n| `reflectConverted` | `valueOf(String)` and the `(String)` constructor, which option parsers call. |\n| `flagon.preserve`, `vendor/<name>/preserve.txt` | Classes that only a classpath scan names. |\n| GraalVM `reflect-config.json` or `reachability-metadata.json` in a JAR | The classes, fields, methods and constructors it lists. `make app` skips JDK classes and entries with a condition. |\n| Log4j `@Plugin` | The class by name and its static methods, for Log4j versions with no GraalVM metadata. |\n\nIf a reflective call needs a removed member, the log names the class to opt in.\n\n### Serialization\n\n`ObjectOutputStream` and `ObjectInputStream` use the JVM's stream format, protocol version 2. For the same objects, the browser writes the same bytes as the JVM, and it reads streams that the JVM wrote.\n\nThe build keeps every `Serializable` class of yours and can find it by name. To keep fewer, use `reflectSerializable` or `vendor/<name>/serial.txt`, but leave out only classes that no stream holds. The build computes the default `serialVersionUID` from the class file.\n\nThese features work: `writeObject`, `readObject`, `readObjectNoData`, `writeReplace`, `readResolve`, `Externalizable`, records, enums, arrays, `serialPersistentFields`, `putFields`, `readFields` and `registerValidation`.\n\nThese JDK classes serialize: boxed primitives, `String`, `ArrayList`, `LinkedList`, `ArrayDeque`, `HashMap`, `LinkedHashMap`, `HashSet`, `LinkedHashSet`, `TreeMap`, `TreeSet`, `Date`, `UUID`, `List.of`, `Set.of`, `Map.of`, the empty, singleton and unmodifiable wrappers from `Collections`, `StackTraceElement`, and `Throwable` with its common subclasses. Other JDK classes throw `NotSerializableException`.\n\nSome limits remain. Proxy classes do not serialize. `HashMap` writes a bucket count based on its size, not its history. A `LinkedHashMap` in access order reads back in insertion order.\n\n### Resources\n\nThe build puts every non-class file from the JARs into `<bundle>.pack`, gzipped. The page streams the pack along with the bundle and keeps it in Cache Storage.\n\n- `getResourceAsStream` reads from the pack. `Class.getResourceAsStream` looks up a relative name next to the class.\n- `getResource` returns a `flagon:` URL for a file in the pack, and `null` for other names. `openStream` on the URL reads the file. `Path.of(url.toURI())` gives a path in a read-only file system over the pack.\n- `getResources` returns at most one URL. A bundle holds one copy of each name, taken from the first JAR. The exceptions are `META-INF/services` lists and Log4j `Log4j2Plugins.dat` caches: the build merges these from every JAR into one file.\n- Files of `apartFrom` size or larger, and files named in `vendor/<name>/apart.txt`, load in the background after the program starts, smallest first. Reading one before it arrives throws `IOException`. Reads never wait, because the reader may hold a lock. The page keeps up to 64 MiB of them in memory and the rest in Cache Storage. A file read before it is back in memory throws too. On later visits, cached files read in the first minute of the last visit are ready before the program starts.\n\n### JDK shims\n\nThese JDK calls behave differently in a browser:\n\n| API | Behavior |\n| --- | --- |\n| `Runtime.maxMemory()` | 512 MB. |\n| `Runtime.availableProcessors()` | The browser's `navigator.hardwareConcurrency`. |\n| `System.exit`, `Runtime.exit` | Run the shutdown hooks, then stop the program. |\n| `Runtime.halt` | Stops the program without running the hooks. |\n| Shutdown hooks | Run on exit, but not when the tab closes or reloads. |\n| `ManagementFactory` | Reports uptime, start time and heap use from the runtime. |\n| `new UUID(long, long)`, `UUID.fromString` | Work. |\n| `Class.isAnonymousClass` | Returns true if the name after the last `$` is all digits. |\n| `FileChannel.open`, `Files.newByteChannel` | Seek, read and write the file. `map` throws. Every lock is granted. |\n| `getChannel` on file streams and `RandomAccessFile` | Throws `UnsupportedCapabilityException`. |\n| `Charset.isSupported` | Returns true for the charsets that TeaVM includes. |\n| `HexFormat` | Works. |\n| Static initializers | As on the JVM, a class's static initializer first initializes its superclass, and an exception from it throws `ExceptionInInitializerError`. |\n\n### Class libraries\n\n| Area | Supported | Not supported |\n| --- | --- | --- |\n| `java.security`, `javax.crypto` | `MessageDigest` MD5, SHA-1, SHA-256, SHA-384 and SHA-512. `Mac` HMAC over each. `SecretKeyFactory` `PBKDF2WithHmac*`. `Cipher` `AES/CFB8/NoPadding` and `RSA/ECB/PKCS1Padding`. `Signature` SHA-1 and SHA-2 with RSA or ECDSA. `KeyAgreement` ECDH. RSA and EC (secp256r1, secp384r1, secp521r1) keys from `KeyPairGenerator` and `KeyFactory`, with X.509 and PKCS#8 encodings. `KeyGenerator` AES. | Other algorithms throw `NoSuchAlgorithmException`. No `KeyStore`. EC math is not constant-time. |\n| `java.awt`, `java.awt.geom` | `Graphics2D` on a `BufferedImage`, drawn on an `OffscreenCanvas`, with shapes, text, transforms, clips, `BasicStroke` and `AlphaComposite`. Java draws opaque fills, thin straight lines and unscaled copies itself, so they match the JDK pixel for pixel. Logical fonts map to the browser's `sans-serif`, `serif` and `monospace`. The `geom` shapes, `Path2D` and `AffineTransform` work. | Aliased canvas drawing, since shapes and text are always antialiased. Paints other than `Color`. `Area`, `Arc2D`, `GlyphVector` and XOR mode. Windows. |\n| `java.awt.image`, `javax.imageio` | `BufferedImage` with the integer, byte and gray types. `ImageIO` reads PNG in Java, and JPEG, GIF, BMP and WebP with the browser. It writes PNG. | Writing other formats. `ImageReader` and `ImageWriter`. |\n| `java.awt.datatransfer` | A clipboard inside the page. | The system clipboard. |\n| `java.nio.channels` | `FileChannel`. `Selector.open()` with no keys, where `select` waits for its timeout or `wakeup`. That is enough for a Netty event loop to run tasks and local channels. | `SocketChannel`, `ServerSocketChannel`, `DatagramChannel`. |\n| `java.nio.file` | The `jar` provider opens and creates zip files as file systems. The `flagon` provider reads the resource pack. A zip file loads into memory and is written back on `close()`. | Symbolic links, file stores, watch services. |\n| `javax.sound.midi` | The types. | Any device. `MidiSystem` throws `MidiUnavailableException`. |\n| `javax.xml.parsers`, `org.w3c.dom` | `DocumentBuilder` parses XML into a DOM. | Schema validation, XSLT. |\n| `java.sql` | `Date`, `Time`, `Timestamp`. | JDBC. |\n| `java.text`, `java.util.Locale` | `NumberFormat`, `DecimalFormat`, `DateFormat`, `SimpleDateFormat`, `DateFormatSymbols`, `Collator`, and locale and currency names, using the page's `Intl` data for each locale. | `RuleBasedCollator`, `BreakIterator`, `Normalizer`. A `CollationKey` compares correctly, but its bytes do not sort. |\n| `java.time` | `LocalDate`, `LocalTime`, `LocalDateTime`, `Instant`, `Duration`, `Period`, `ZonedDateTime`, `OffsetDateTime`, `Year`, `YearMonth`, `Clock`, and `ZoneId` with the page's zone rules. `DateTimeFormatter` with the ISO formats, patterns and localized styles. The `ChronoField` and `ChronoUnit` fields and units, and `TemporalAdjusters`. | Other calendars, week fields, `MonthDay`, `OffsetTime`, `DateTimeFormatterBuilder`, `ZoneId.getAvailableZoneIds`. |\n| `javax.naming` | The types. | Every lookup throws `NameNotFoundException`. |\n\n## Files\n\n`java.io` works on the Origin Private File System (OPFS).\n\n- In a private window, or if OPFS refuses access, files stay in memory for the session.\n- Only the first look at a folder and the first read of a file wait for OPFS. After that, up to 8 MiB of recently used files of 64 KiB or less stay in memory.\n- Writes, deletes and renames return right away, and a background thread applies them to OPFS in order. A rename moves the file in OPFS without copying it.\n- A failed save stays in memory and retries. The error goes to the console.\n- A file of 64 KiB or less loads when it opens. Larger files load in blocks as a program reads them.\n- A save writes only the changed ranges of a large file. A worker writes them in place, or the browser copies the file first if it has no sync access handles.\n- Streams write on `flush()` and `close()`.\n- `RandomAccessFile` writes on `close()`, or on every write in `rwd` and `rws` modes.\n- Changes from another tab on the same origin show up after a reload.\n\n### Shipped files\n\nFolders next to the JARs, such as `vendor/<name>/assets/`, ship as read-only files under `/`.\n\n- Reading them never touches OPFS.\n- A program can add files to a shipped folder, but it cannot replace a shipped file.\n- A file that loads after start opens right away, but reads throw `IOException` until it arrives.\n\n## Networking\n\nEach socket goes over a WebSocket to the socket proxy, and the proxy opens the TCP or TLS connection.\n\n```text\ngreen thread  ──WebSocket──>  socket proxy  ──TCP/TLS──>  server\n```\n\n| API | Behavior |\n| --- | --- |\n| `Socket` | Works through the proxy. Small writes are held until `flush()`, a read, or the end of the current task, then sent as one message. |\n| `URL`, `HttpURLConnection` | Work through the proxy. |\n| `HttpsURLConnection` | The proxy makes the TLS connection, so casts to `javax.net.ssl.HttpsURLConnection` and certificate pinning do not work. |\n| `Socket.setSoTimeout` | Stores the value, but reads still wait for data. |\n| `InetAddress.getByName` | Returns an unresolved address, and the proxy resolves the name. |\n| `ServerSocket` | Throws, because a page cannot listen. |\n| `DatagramSocket`, `MulticastSocket` | Throw, because the transport carries only streams. |\n\nTo run a proxy, see [Socket proxy](packaging.md#socket-proxy).\n\n### java.net.http\n\n`HttpClient` sends each request with the page's `fetch` instead of the socket proxy. `send` pauses the calling green thread. `sendAsync` runs `send` on the client's executor, or on a new thread if it has none.\n\n| API | Behavior |\n| --- | --- |\n| Cross-origin requests | The server must allow them with CORS headers. |\n| `Redirect.NEVER`, the default | A redirect throws `IOException`, because the browser hides where it points. Use `NORMAL` or `ALWAYS` to follow it. |\n| Request headers | The browser drops the ones it forbids, such as `Cookie`. |\n| `timeout`, `connectTimeout` | Cover the wait for the response headers only. |\n| Response bodies | Arrive in full before a body handler sees them, so `ofInputStream` reads from memory. |\n| `version()` of a response | Always `HTTP_1_1`, since the browser does not say. |\n| Cookies, proxies, TLS settings | The browser handles them. The builder has no `cookieHandler`, `proxy`, `sslContext` or `sslParameters`. |\n| `close`, `shutdownNow` | Stop new requests, but requests already sent still finish. |\n| `WebSocket` | Not supported. |\n\n## Threads\n\nJava threads are green threads on the page's single thread. You get concurrency, but no parallelism. Workers on a cross-origin isolated page can share linear memory and atomics. They cannot share WebAssembly GC objects, though, and every Java object is one. So no two threads ever run at once. A thread yields when it waits, and code that never waits blocks the page until it returns. The shell logs a warning if the page stays blocked for more than 1 s.\n\nFor parallel work, `Platforms.get().workers().spawn(program)` starts the bundle again in a Web Worker and runs that catalog program there. The two sides send text and bytes over a `Channel`. A worker has no display and no audio output. See [the API reference](api.md#devjayanpatelflagonplatformworkers).\n\n| API | Behavior |\n| --- | --- |\n| `Thread.sleep`, `Object.wait`, `notify` | Pause the green thread and yield. |\n| `synchronized` | Pauses the thread while another thread holds the monitor. |\n| `Executors.newFixedThreadPool(n)` | Makes `n` green threads that share one queue. |\n| `Executors.newCachedThreadPool()` | Makes a fixed pool of `availableProcessors()` threads. |\n| `Executors.newWorkStealingPool()` | Makes a `ForkJoinPool`. |\n| `ScheduledThreadPoolExecutor` | Works. |\n| `ExecutorService.close()` | Works in try-with-resources, although an executor is not an `AutoCloseable`. |\n| `ForkJoinPool`, `RecursiveTask`, `RecursiveAction`, `CountedCompleter` | Work, with `commonPool()`. If a worker joins a task that no thread has started, it runs the task itself. A worker that runs tasks back to back gives other threads a turn after 50 ms. |\n| `CompletableFuture` | The whole `CompletionStage` API, plus `orTimeout`, `completeOnTimeout` and `delayedExecutor`. Failures are wrapped in `CompletionException`, as on the JVM. |\n| `ReentrantLock`, `Condition`, `Semaphore`, `CountDownLatch` | Pause the thread while it is blocked. |\n| `CyclicBarrier`, `Phaser`, `Exchanger` | Work, with timeouts and tiered phasers. |\n| `ReentrantReadWriteLock` | Works. Taking the write lock while holding the read lock throws `IllegalStateException`. |\n| `StampedLock` | Works, with optimistic reads and stamp conversion. |\n| `ConcurrentHashMap`, `ConcurrentSkipListMap`, `ConcurrentSkipListSet`, atomics | Work. Iterators over the skip-list types walk a snapshot. |\n| `ConcurrentLinkedQueue`, `LinkedBlockingQueue`, `PriorityBlockingQueue`, `DelayQueue` | Work. |\n\nThe `java.util.concurrent` self-test prints the same output in the browser as on the JVM.\n\n## WASI\n\nA [WASI component](packaging.md#wasi) runs without a display in a WASI preview 2 host. wasmtime 51 or later runs it with `-W gc=y,function-references=y,exceptions=y`.\n\n| Area | Behavior |\n| --- | --- |\n| Arguments | The first one picks the program, and the program gets the rest. |\n| `System.out`, `System.err` | Write to stdout and stderr as UTF-8. |\n| Clocks, `Thread.sleep` | Use WASI clocks. If every thread sleeps, the component blocks. |\n| Threads | Green threads on one core, as in a page. |\n| Files | `java.io` works under the first preopened directory, which becomes `/`. With no preopened directory, files stay in memory until exit. |\n| Exit status | `System.exit` runs the shutdown hooks. Preview 2 only reports success or failure, so any status other than 0 exits with 1. |\n| `@Export` methods | Become functions of the component. They take and return only primitives. |\n| Exceptions | Print their class and message, without a stack trace. |\n| Sockets | A connection throws `NetworkException`. |\n| Display, `java.net.http`, `java.awt` drawing, bundle workers | Throw `UnsupportedCapabilityException`. `ImageIO` throws `IOException`. |\n| Audio | Plays with no sound. |\n| Locale data | Every locale uses en-US, and every zone is UTC. |\n\n## LWJGL\n\n| Module | What it provides |\n| --- | --- |\n| `lwjgl/lwjgl2` | `Display`, `GL11` to `GL21` and `GL11C` to `GL21C`, the common ARB and EXT extensions, `Keyboard`, `Mouse`, OpenAL, `BufferUtils`, `GLU`, `util.vector` and `WaveData`. |\n| `lwjgl/lwjgl3` | `GLFW` with its callbacks, `GL30` to `GL33` and `GL30C` to `GL33C`, `GLES20`, `GLES30`, `GLES`, `GLESCapabilities`, `MemoryUtil`, `MemoryStack`, `PointerBuffer`, FreeType, SDL3, STB, shaderc, SPIRV-Cross, and Vulkan 1.3 with `KHRSurface`, `KHRSwapchain`, `GLFWVulkan`, `SDLVulkan` and VMA. |\n\n`lwjgl/lwjgl3` includes `lwjgl/lwjgl2`. If LWJGL 2 and LWJGL 3 both have a class with the same name, it lives in `lwjgl/lwjgl2` and has both forms. For example, `ALC10` takes either an `ALCdevice` or a `long` handle, and `GL20` has both `glUniformMatrix4` and `glUniformMatrix4fv`.\n\nThe GL classes inherit in a single chain: `GL11C`, `GL11`, `GL12C`, `GL12` and so on up to `GL33`. As in LWJGL 3, each class can reach the calls of the versions before it, so `GL33.glClear` works.\n\n### Display\n\n- `Display.update()` and `glfwSwapBuffers()` copy the frame to the canvas, then wait for `requestAnimationFrame`. Drawing goes to a back buffer, so a half-drawn frame never shows.\n- `Display.sync(fps)` waits between frames to hold the rate.\n- `Display.setIcon` and `glfwSetWindowPos` do nothing, because the page controls the tab icon and the canvas position.\n\n### SDL3\n\n- `org.lwjgl.sdl` windows share the canvas, and the newest window gets input. `SDL_PollEvent` returns window, keyboard, text, mouse and wheel events.\n- `SDL_ShowMessageBox` writes to stderr and picks the first button. `SDL_OpenURL` fails. The clipboard holds text, and only inside the page.\n\n### STB\n\n- `stbi_load_from_memory` reads PNG. Other formats fail, and `stbi_failure_reason` says why.\n- `stbir_resize_uint8_linear` resizes with bilinear filtering, and `stbi_write_png_to_func` writes PNG.\n\n## OpenGL\n\nFlagon runs desktop GL 1.1 to 3.3 on WebGL 2.\n\n| Feature | Support | Details |\n| --- | --- | --- |\n| Immediate mode | Yes | Each `glBegin`/`glEnd` block goes after the previous one in a stream buffer, so a draw never waits for the one before it. |\n| `GL_QUADS` | Unindexed only | Drawn as pairs of triangles. Indexed quads throw, because Flagon does not rewrite the caller's index buffer. |\n| Client arrays | Yes | Copied into buffers before the draw. Arrays interleaved in one buffer share one upload. Indices in client memory also go through a buffer. |\n| Display lists | Yes | `glGenLists`, `glNewList`, `glCallList` and `glDeleteLists`. The blocks of a list share one buffer for each vertex layout. |\n| Lighting | Yes | 8 lights in eye space. Lighting is one-sided, so back faces use the front material. `glColorMaterial` can track any one material. |\n| Matrix stacks | Yes | `GL_MODELVIEW`, `GL_PROJECTION`, and one `GL_TEXTURE` stack for each unit. |\n| Texture environment | Yes | `GL_MODULATE`, `GL_REPLACE`, `GL_ADD`, `GL_DECAL`, `GL_BLEND`, and `GL_COMBINE` without `GL_DOT3`. |\n| Texture coordinate generation | Partly | Object linear, eye linear and sphere map for S, T, R and Q. `GL_NORMAL_MAP` and `GL_REFLECTION_MAP` throw. |\n| Flat shading | Yes | Uses the last vertex's color, as GL does. |\n| Fog, alpha test | Yes | Handled in the generated shaders. |\n| Logic ops | No effect | WebGL has no logic op stage. Flagon keeps the state, but draws use `GL_COPY`. |\n| Seamless cube maps, program point size, debug output | Fixed | WebGL has no switch for them. Flagon keeps the state, but cube maps are always seamless, `gl_PointSize` always applies, and no debug messages come. |\n| Polygon modes | `GL_FILL` only | No wireframe or point mode. |\n| Textures | Yes | `GL_TEXTURE_2D` and cube maps. Byte color formats convert to RGBA, and other formats must be valid in OpenGL ES 3.0. `GL_TEXTURE_COMPARE_MODE` works on depth textures. `GL_TEXTURE_LOD_BIAS` has no effect. |\n| Texture buffers | Yes | `glTexBuffer` copies the buffer into a 2D texture, so call it again after the buffer changes. |\n| Mipmaps | Yes | Made with `glGenerateMipmap`. Every minification filter works. |\n| Framebuffers | Yes | Several colour attachments with `glDrawBuffers`, `glReadBuffer`, `glBlitFramebuffer` and `glClearBuffer`. `gl_FragData` becomes an output array. |\n| Uniform blocks, samplers | Yes | |\n| Queries, fences | Yes | `glGetQueryObjectui(GL_QUERY_RESULT)` and `glClientWaitSync` let the page keep running until WebGL answers, which happens between frames. |\n| Buffer mapping | A copy | `glMapBuffer` and `glMapBufferRange` return a copy. Writes reach the buffer at `glFlushMappedBufferRange` or `glUnmapBuffer`. |\n| GLSL 1.10 to 3.30 | Translated | See [Shaders](#shaders). |\n| GLSL above 3.30 | No | Throws `UnsupportedOperationException`. |\n\n### Shaders\n\nThe translator rewrites desktop GLSL for WebGL 2:\n\n- A shader with `#version` becomes GLSL ES 3.00, and one without becomes GLSL ES 1.00.\n- A fragment output array that takes a variable index becomes a plain array, copied to the output after `main`.\n- Names that ES 3.00 reserves, such as `sample`, get a `flagon_` prefix.\n- Integer literals in float math become float literals.\n- A constant uniform initializer is set after the program links.\n- Fixed-function built-ins work. The matrices, such as `gl_ModelViewMatrix`, become uniforms, and `gl_Vertex`, `gl_Color`, `gl_Normal` and `gl_MultiTexCoord*` become attributes.\n- If a program has only one stage, Flagon generates the other one.\n\n## OpenGL ES\n\nLWJGL 3's `GLES20` and `GLES30` provide GL ES 2.0 and 3.0. WebGL 2 is GL ES 3.0, so each call goes straight to it.\n\n- Shaders in GLSL ES 1.00 and 3.00 compile as written.\n- `GLESCapabilities` reports GL ES 3.0 and the WebGL 2 extensions it maps, such as `GL_EXT_color_buffer_float`. GL ES 3.1 and 3.2 are not available.\n- Client arrays and client indices are copied into buffers before each draw. With no buffer bound, a `long` pointer is an address.\n- `glMapBufferRange` returns a copy. Writes reach the buffer at `glFlushMappedBufferRange` or `glUnmapBuffer`.\n- `glGetQueryObjectui(GL_QUERY_RESULT)` and `glClientWaitSync` let the page keep running until WebGL answers. WebGL only answers between frames.\n- Shader and program binaries are not supported. `glShaderBinary` and `glProgramBinary` raise `GL_INVALID_ENUM`.\n- A program can use GL ES or desktop GL, but not both.\n\n## WebGPU\n\nA bundle built with `webgpu = true` draws with WebGPU if the browser has it, and with WebGL 2 if not. To force WebGL 2, open the page with `?gpu=webgl`. WebGPU follows the same GL ES 3.0 contract as WebGL 2, so desktop GL and GL ES programs need no changes.\n\n- GLSL ES 1.00 and 3.00 compile to WGSL in Java, at `glCompileShader` and `glLinkProgram`. Compile and link errors go to the info logs, as on WebGL.\n- Triangle fans, line loops, byte indices, wide points and vertex formats that WebGPU lacks all work. A draw that needs them reads its vertices from storage buffers in the vertex shader.\n- Transform feedback runs as a compute pass, and occlusion queries use WebGPU occlusion query sets.\n- Integer textures, shadow samplers, texture arrays, 3D textures, multiple render targets, `glBlitFramebuffer`, `glCopyTexImage2D` and `glGenerateMipmap` work.\n- Reads such as `glReadPixels`, `glGetBufferSubData` and `GL_QUERY_RESULT` let the page keep running until the GPU answers, as on WebGL.\n\nThese gaps remain:\n\n- On shadow samplers, `textureLod` and `textureGrad` sample level 0 or use the implicit level.\n- Strips that read their vertices from storage buffers ignore primitive restart.\n- Each stage can have at most 10 uniform blocks.\n- A struct that holds a sampler cannot be a function parameter.\n- `glCopyTexImage2D` cannot write snorm or `GL_RGB9_E5` textures.\n\n## Vulkan\n\nA bundle built with `webgpu = true` runs Vulkan 1.3 on WebGPU. Without a WebGPU device, or with `?gpu=webgl`, `org.lwjgl.vulkan` acts like a loader with no driver. `glfwVulkanSupported()` returns false and `vkCreateInstance` returns `VK_ERROR_INCOMPATIBLE_DRIVER`, so the program can fall back to OpenGL.\n\n- `VK10` to `VK13`, `KHRSurface`, `KHRSwapchain` and their structs match LWJGL 3.4.3, including the `KHR` and `EXT` aliases of core structs and `VkPhysicalDeviceMultiDrawPropertiesEXT`. The build writes them from the real jar. Structs keep the C layout in memory, so `pNext` chains, `create(address)` and `SIZEOF` work.\n- There is one physical device with one queue for graphics, compute and transfer. The instance extensions are `VK_KHR_surface`, `VK_KHR_get_physical_device_properties2` and `VK_KHR_portability_enumeration`. The device extension is `VK_KHR_swapchain`. There are no layers.\n- `glfwCreateWindowSurface` makes a surface on the page's canvas. The swapchain has 2 or 3 images and uses FIFO presentation. `vkQueuePresentKHR` shows the image at the next animation frame, and returns `VK_SUBOPTIMAL_KHR` after the canvas changes size.\n- When a pipeline is made, Java compiles its SPIR-V to WGSL. This covers vertex, fragment and compute shaders, `GLSL.std.450`, push constants, specialization constants, atomics and input attachments.\n- Command buffers record in Java and play back into WebGPU at `vkQueueSubmit`. Render passes with subpasses and resolve attachments, dynamic rendering, dynamic state, copies, blits, clears, occlusion queries, secondary command buffers, fences, events and timeline semaphores all work. Barriers and image layouts do nothing.\n- Memory type 0 is device-local. Types 1 to 3 are host-visible and coherent. Host writes to mapped memory reach the GPU at the next submit. GPU writes to host-visible buffers come back once a fence, `vkQueueWaitIdle` or `vkDeviceWaitIdle` reports the work as done.\n- `vkWaitForFences`, `vkQueueWaitIdle` and `VK_QUERY_RESULT_WAIT_BIT` let the page keep running until the GPU answers.\n\nThese gaps remain:\n\n- No geometry or tessellation shaders, sparse resources, texel buffers, descriptor arrays, wide lines, non-fill polygon modes, depth bounds, triangle fans or pipeline statistics. `VkPhysicalDeviceFeatures` reports them as false.\n- Push constants use a bind group of their own, so a pipeline layout can have at most `maxBindGroups` minus 1 sets, which is usually 3.\n- Image views do not swizzle components. A view with a swizzle logs a warning once.\n- Reading a depth image through `sampler2D` without compare fails.\n- Timestamps read 0. `vkCmdDispatchBase` starts at group 0. `vkCmdDrawIndirectCount` reads its count from host memory.\n- Clip and cull distances, `gl_PointSize`, `gl_BaseVertex` and `gl_DrawID` have no effect.\n- `vkGetInstanceProcAddr` and `vkGetDeviceProcAddr` return `NULL`.\n\n### VMA\n\n- `org.lwjgl.util.vma` allocates through `org.lwjgl.vulkan`. Allocators, buffers, images, mapping and memory type queries work. Pools, budgets and defragmentation are not available.\n- Each allocation gets its own `VkDeviceMemory`. `VMA_MEMORY_USAGE_AUTO` picks device-local memory, unless a host access flag asks for host-visible memory.\n\n## Shader compilers\n\n`org.lwjgl.util.shaderc` and `org.lwjgl.util.spvc` run in Java, so a program can compile and reflect shaders without native libraries.\n\n- shaderc compiles Vulkan GLSL vertex, fragment and compute shaders to SPIR-V 1.0. Macros, include callbacks and automatic bindings work, and bindings and errors match glslang.\n- Other source languages, targets and stages return an error. The options for optimization, debug info, warnings and SPIR-V version do nothing.\n- spvc reflects resources, names, decorations, types and struct layouts the same way SPIRV-Cross does. Its GLSL backend turns vertex and fragment shaders into desktop GLSL for OpenGL to compile.\n- This GLSL puts push constants in a `std140` uniform block. Stage inputs and outputs have no locations, so stages link by name.\n- GLSL ES output, other backends, compute shaders, storage buffers, storage images and separate images or samplers return an error.\n\n## FreeType\n\n`org.lwjgl.util.freetype` renders fonts in Java, so a program can draw text without native FreeType.\n\n- `FT_New_Memory_Face` and `FT_New_Face` open TrueType and OpenType fonts and collections with `glyf`, `CFF ` or `CFF2` outlines. CID-keyed CFF works, and `CFF2` fonts use their default instance. They also open BDF and PCF fonts, gzipped or not.\n- Embedded bitmaps load from `EBLC`/`EBDT`, `CBLC`/`CBDT`, `sbix` and Apple `bloc`/`bdat` tables. `FT_Set_Pixel_Sizes` picks a strike of the same size, and `FT_Select_Size` picks one by index. Color glyphs need `FT_LOAD_COLOR` and give premultiplied BGRA. Without that flag, they come out gray. PNG images decode. JPEG and TIFF images return `FT_Err_Unknown_File_Format`, as in FreeType.\n- `FT_Get_BDF_Charset_ID` and `FT_Get_BDF_Property` read BDF and PCF properties.\n- `FT_Get_Glyph_Name` and `FT_Get_Name_Index` read `post` table and CFF charset names.\n- Sizes, metrics, kerning and charmaps follow FreeType 2.14. They are scaled, then rounded to whole pixels unless `FT_LOAD_NO_HINTING` is set. Kerning comes from the `kern` table, not from `GPOS`.\n- TrueType bytecode runs as in FreeType 2.14. The interpreter is v40 by default, and the `truetype` module's `interpreter-version` property selects v35. Fonts on the tricky list are always hinted.\n- FreeType uses its autohinter for `FT_LOAD_TARGET_LIGHT`, `FT_LOAD_FORCE_AUTOHINT` and TrueType fonts without bytecode. Flagon loads those glyphs without hinting, but with grid-fitted metrics. CFF glyphs are not hinted either.\n- Gray and mono glyphs match desktop FreeType bit for bit, hinted and unhinted. Mono glyphs keep the dropout control that the bytecode sets. LCD modes return `FT_Err_Cannot_Render_Glyph`.\n- `FT_RENDER_MODE_SDF` renders signed distance fields from outlines and bitmaps, as FreeType's `sdf` and `bsdf` modules do. `FT_Property_Set` and `FT_Property_Get` accept their `spread`, `flip_sign`, `flip_y` and `overlaps` properties.\n- `FT_GlyphSlot.outline()` gives the points, tags and contours. `FT_Outline_Decompose`, strokers and caches are not available.\n\n## Audio\n\nFlagon runs OpenAL 1.1 on Web Audio.\n\n- Browsers only start audio after a user gesture, so Flagon resumes audio on the first click or key press. Source states still advance while audio waits, so game logic does not stall.\n- The inverse, linear and exponential distance models map to `PannerNode`, with clamped distances.\n- Doppler changes the playback rate based on the source and listener velocities.\n- Streaming with `alSourceQueueBuffers` and `alSourceUnqueueBuffers` works.\n- OpenAL comes in both the LWJGL 2 and the LWJGL 3 form: `AL10`, `AL11`, `ALC10` and `ALC11`, plus the LWJGL 3 `ALC`, `ALCCapabilities` and `ALCapabilities`. The capabilities report OpenAL 1.1 with `AL_EXT_LINEAR_DISTANCE`, `AL_EXT_EXPONENT_DISTANCE` and `AL_EXT_source_distance_model`. The `Direct` functions of `AL_EXT_direct_context` throw `UnsupportedOperationException`, and `ALC_SOFT_system_events` is not supported.\n- `ALC10.alcGetCurrentContext()` returns the LWJGL 2 `ALCcontext`. Java cannot also declare the LWJGL 3 form, which returns a `long`.\n- Capture (`ALC11`), cone outer gain and unclamped distance models are not supported.\n\n## Input\n\n- Mouse Y is flipped to match GL's bottom-left origin.\n- Buttons are reordered from the DOM order (left, middle, right) to the LWJGL order (left, right, middle).\n- Wheel pixels add up into ticks of 120.\n- `Mouse.setGrabbed(true)` and `GLFW_CURSOR_DISABLED` use Pointer Lock, which needs a click first.\n- `Mouse.setCursorPosition` does nothing, because browsers do not let pages move the cursor.\n- The first touch point acts as the left mouse button. There is no multi-touch and no on-screen keyboard.\n- Keys come from `KeyboardEvent.code`, so the keyboard layout does not change key codes.\n",xe='# Packaging\n\nA browser cannot load a JAR while a page runs. So the build links the application, its libraries and Flagon into one bundle first.\n\nYou can make a bundle in three ways:\n\n- Put each program\'s JARs in a folder under `vendor/` and run `make app`. You write no build files.\n- Write a bundle module: a Gradle module in this repository that applies the `flagon.bundle` plugin. Pick this for several programs, your own entry point or custom settings.\n- Use your own project: a Gradle build outside this repository that applies the published `dev.jayanpatel.flagon.bundle` plugin. See [From your own project](#from-your-own-project).\n\n## From vendor/\n\nEach folder under `vendor/` that holds a JAR is one program, and the folder name becomes the bundle name:\n\n```text\nvendor/\n  1.8.9/\n    1.8.9.jar        the program\n    deps/            its libraries\n    assets/          files it reads by path\n    preserve.txt\n    reflect.txt\n    apart.txt\n    serial.txt\n    bundle.properties\n  my-tool/\n    my-tool.jar      a program without libraries\n```\n\n1. Put the program\'s JAR in `vendor/<name>/` and its runtime libraries in `vendor/<name>/deps/`. Leave out the desktop LWJGL JARs and natives, because Flagon supplies `org.lwjgl.*`.\n2. Run `make app` to build every program, or `make app APP=<name>` to build only one.\n3. Run `make dev` and open `/play/?bundle=<name>`.\n\nA name can use letters, digits, `.`, `_` and `-`. It cannot be `sandbox`, `pausing`, `example` or `wasi`.\n\nThe build then:\n\n1. Merges the program\'s JARs in file name order, then the JARs in `deps/`. If two JARs hold the same class, the first one wins.\n2. Finds the entry point from the `Main-Class` manifest header, or else from a class with a `main` method.\n3. Writes a direct entry point, so tree shaking keeps the whole call graph.\n4. Compiles the `<name>` bundle for every backend and lists it in `/flagon/apps.json`.\n\nWith `APP` set, the build makes only that program, and the site lists only that one.\n\n`BACKENDS` limits the build to some backends, for a faster edit loop: `make app APP=<name> BACKENDS=jspi`. It takes a comma list of `wasm`, `jspi` and `js`. Other backends keep their last build, and the build names them, because a browser may load those older bundles. `wasm` and `jspi` share one analysis, so both together cost little more than one.\n\n`FAST_ANALYSIS=1` compiles about 2.5 times faster, and the bundle grows about 10%. It uses TeaVM\'s coarse call graph, like the `fastAnalysis` setting.\n\n### Files beside the JARs\n\nEvery folder in `vendor/<name>/` except `deps/` ships with the bundle. The program reads these files by path from the working directory `/`, and it cannot change them. See [Shipped files](compatibility.md#shipped-files).\n\n### Glob lists\n\nThese files go in the program\'s folder.\n\nSome libraries find their own classes by scanning the classpath. Log4j 2, for example, finds its pattern converters this way. List the packages such a library scans in `preserve.txt`.\n\nIf a library calls methods or reads fields by name, list its classes in `reflect.txt`. `make app` also reads the GraalVM reflection metadata that a JAR ships under `META-INF/native-image/`.\n\n`apart.txt` lists resources that load after the program starts, outside the pack. A glob matches a resource name, or the name that a launcher asset index gives an object. Use it for files the program does not read at startup. A line that starts with `!` keeps its matches in the pack at any size.\n\n`serial.txt` lists the `Serializable` classes that `ObjectOutputStream` and `ObjectInputStream` handle. Without this file, the build keeps the fields of every `Serializable` class. On a large program, that can use up the compiler\'s memory. An empty file keeps none, and `make minecraft` writes an empty one.\n\nEach file takes one glob per line. `*` stops at a package boundary, but `**` does not. A line that starts with `#` is a comment.\n\n`bundle.properties` sets `compilerMemory`, `fastAnalysis` and `webgpu` for the program, one `key=value` per line. For versions that need Java 17 or later, `make minecraft` sets `fastAnalysis=true` and `compilerMemory=8192`.\n\n```text\n# vendor/my-tool/reflect.txt\ncom.example.config.*\ncom.example.model.**\n```\n\n### Constructors\n\nSome code gets a `Class` object without an instance, then calls `Class.newInstance` or `Constructor.newInstance`. So `make app` keeps the constructors of every class that the JARs name in one of these ways:\n\n- A class literal, such as `Foo.class`.\n- A string that holds a class name, as `Class.forName` takes it.\n- A class name in a file under `META-INF/`, such as a service list.\n- A type argument in a class\'s generic signature, as in a Gson `TypeToken` subclass.\n- A field type of one of the classes above, because Gson constructs those.\n\nIf code finds a class only by a name it builds at run time, add that class to `reflect.txt`. `make app` logs how many constructors it keeps. It warns above 10,000 and stops above 50,000. To keep fewer, narrow the search to your packages:\n\n```bash\n./gradlew bundles "-Pflagon.app.reflect=com.example.**"\n```\n\n### Audio\n\n`make app` re-encodes Ogg Vorbis files at quality 0 with `ffmpeg`. If the new file is less than 15% smaller, it keeps the original. Files of 256 KiB or more, such as music, load after the program starts, smallest first.\n\n### Minecraft\n\n`make minecraft` downloads any client version that Mojang lists into `vendor/<version>/`. It gets the client JAR, puts the libraries that can run in a browser in `deps/`, and stores the assets in the launcher\'s layout. It leaves out LWJGL, JInput and the platform natives, because Flagon replaces them.\n\nIt checks the SHA-1 of each file and skips files it already has, so a second run only fetches what is missing. It also deletes JARs that the version no longer lists. If the folder has no glob files, it writes the three of them. Languages other than English and the world preset images load after the game starts.\n\n```bash\nmake minecraft MINECRAFT="1.8.9 1.12.2"\nmake app APP=1.8.9\n```\n\nIf `.gitmodules` lists `vendor/<version>`, `make minecraft` fetches that submodule first, so the submodule\'s glob files take priority.\n\n### Sharing a program\n\nTo share a program with other contributors, make it a Git submodule in `vendor/<name>/`. Its repository holds the program\'s folder: the JAR, `deps/` and the glob files. Git ignores `vendor/`, so add the submodule with `-f`:\n\n```bash\ngit submodule add -f https://example.com/my-tool.git vendor/my-tool\n```\n\nRun `make vendor` to fetch every shared program, then run `make app`. Only share a program if its license lets you pass it on. Minecraft is not shared this way. Each contributor downloads it from Mojang.\n\n## Bundle modules\n\nA bundle module is a Gradle module that applies `flagon.bundle`. For a complete example, see `examples/bundle`.\n\n### 1. Add the module\n\nAdd the module to `settings.gradle.kts`. Then add its path to `bundleProjects` in the root `build.gradle.kts`, so `make bundles` copies its output into the site.\n\n```kotlin\n// your-bundle/build.gradle.kts\nplugins {\n    id("flagon.bundle")\n}\n\ndependencies {\n    implementation(project(":runtime"))\n    implementation(project(":platform:browser"))\n    implementation(project(":lwjgl:lwjgl2")) // or :lwjgl:lwjgl3, or both\n\n    implementation("com.example:your-app:1.0.0") {\n        exclude(group = "org.lwjgl")\n    }\n}\n\nbundle {\n    mainClass.set("com.example.BrowserMain")\n    catalogClass.set("com.example.BrowserCatalog")\n}\n```\n\nKeep the desktop LWJGL JARs off the bundle\'s classpath. They hide Flagon\'s `org.lwjgl.*` classes and break the build.\n\nThen add the class libraries that the application needs:\n\n| Module | What it adds |\n| --- | --- |\n| `:toolchain:jdk-shims` | Reroutes JDK calls that TeaVM lacks. Add it to every application bundle. |\n| `:toolchain:jdk-classlib` | Java serialization, `java.lang.management`, `javax.xml.parsers`, `java.sql` dates and small stubs. |\n| `:toolchain:concurrent-classlib` | `java.util.concurrent` on green threads. |\n| `:toolchain:socket-classlib` | `java.net.Socket` and `InetAddress` through the socket proxy. |\n| `:toolchain:http-classlib` | `java.net.http.HttpClient` through the page\'s `fetch`. |\n| `:toolchain:nio-classlib` | `FileChannel`, `Selector` and the NIO channel types. |\n| `:toolchain:awt-classlib` | `Graphics2D`, `java.awt.geom`, `BufferedImage`, `ImageIO` and the clipboard. |\n| `:toolchain:crypto-classlib` | `MessageDigest`, `Mac`, `Cipher`, `Signature`, `KeyAgreement`, PBKDF2, RSA and EC keys. |\n| `:toolchain:sound-classlib` | `javax.sound` types that report no device. |\n| `:toolchain:reflect-policy` | `@Reflectable` and the reflection policy. |\n| `:platform:web` | JSO bindings for WebCodecs, WebTransport, WebRTC, Web Bluetooth and WebUSB, and an IndexedDB store. See the [API reference](api.md). |\n\n### 2. Write the entry point\n\nThe entry point registers each program and starts the runtime. Use method references, so the compiler can see the call graph.\n\n```java\npackage com.example;\n\nimport dev.jayanpatel.flagon.platform.browser.BrowserPlatform;\nimport dev.jayanpatel.flagon.runtime.FlagonRuntime;\nimport dev.jayanpatel.flagon.runtime.MainProgram;\nimport dev.jayanpatel.flagon.runtime.ProgramRegistry;\n\npublic final class BrowserMain {\n    public static void main(String[] arguments) {\n        FlagonRuntime.boot(BrowserPlatform.create(arguments), registry());\n    }\n\n    public static ProgramRegistry registry() {\n        return new ProgramRegistry()\n                .register(new MainProgram("game", "the game", Game::main))\n                .register(new MainProgram("editor", "the level editor", Editor::main));\n    }\n}\n```\n\nThe page picks a program with `?program=`. If the page names none, the runtime runs the first one. The program gets the remaining arguments.\n\n### 3. Write the catalog\n\nThe catalog tells the page which programs the bundle has. The build runs the catalog class on the JVM. It never runs in the page.\n\n```java\npublic final class BrowserCatalog {\n    public static void main(String[] arguments) throws IOException {\n        ProgramCatalog.writeTo(BrowserMain.registry(), arguments[0]);\n    }\n}\n```\n\n### Settings\n\n| Setting | Default | What it does |\n| --- | --- | --- |\n| `bundleName` | the module name without `bundle-` | The output file names. |\n| `mainClass` | none | The entry point. Required. |\n| `catalogClass` | none | Writes `<name>.catalog.json`. |\n| `resourcesFrom` | the module\'s resources | The folder the resource pack is made from. |\n| `reflectClasses` | empty | Globs of classes that keep their members. Same as `flagon.reflect.classes`. |\n| `reflectProxies` | empty | Globs of interfaces that `Proxy.newProxyInstance` implements. |\n| `reflectConverted` | empty | Classes that keep `valueOf(String)` and their `(String)` constructor, for option parsers. |\n| `reflectSerializable` | `**` | Globs of the `Serializable` classes that Java serialization handles. A program in `vendor/` reads its `serial.txt`. |\n| `compilerMemory` | 1024 | The TeaVM heap in MB. A program in `vendor/` gets 4096. |\n| `fastAnalysis` | false | Uses TeaVM\'s coarse call graph, which suits large programs. Release builds then optimize less. |\n| `vorbisQuality` | unset | Re-encodes Ogg Vorbis at this quality. When unset, the files stay as they are. |\n| `apartFrom` | 0 | Resources of this size in bytes or larger load beside the pack. 0 keeps every resource in the pack. |\n| `apart` | empty | Globs of resources that load beside the pack at any size. A program in `vendor/` reads its `apart.txt`. |\n| `html` | `-Pflagon.html` | Also writes each build as one HTML file. |\n| `webgpu` | false | Adds the WebGPU backend to the bundle. It draws with [WebGPU](compatibility.md#webgpu) if the browser has it and WebGL 2 if not, and runs [Vulkan](compatibility.md#vulkan) on WebGPU. |\n| `preserve` | `-Pflagon.preserve` | Globs of classes that only a classpath scan names. A program in `vendor/` reads its `preserve.txt`. |\n| `wasmOpt` | `-Pflagon.wasmOpt`, then the `PATH` | The binaryen `wasm-opt` that release builds run. In this repository, the one in `web/node_modules`. |\n| `shrinkCoroutineWasm` | true | Runs `wasm-opt` on the coroutine WebAssembly in release builds. |\n| `wasiMainClass` | `mainClass` | The entry point of the [WASI component](#wasi). |\n\n### Gradle properties\n\n| Property | What it does |\n| --- | --- |\n| `-Pflagon.release` | Makes a release build. It is optimized, obfuscated and shrunk with `wasm-opt`. |\n| `-Pflagon.debug` | Keeps names in the WebAssembly and adds a source map and the Java sources. Skips `wasm-opt`. |\n| `-Pflagon.html` | Also writes each build as one HTML file. |\n| `-Pflagon.backends=list` | Builds only these backends: a comma list of `wasm`, `jspi` and `js`. Defaults to all. |\n| `-Pflagon.fastAnalysis` | Sets `fastAnalysis` for every bundle. |\n| `-Pflagon.preserve=globs` | Classes that only a classpath scan names. Defaults to `preserve.txt` for a program in `vendor/`. |\n| `-Pflagon.app.reflect=globs` | Narrows the constructors `make app` keeps. |\n| `-Pflagon.wasmOpt=path` | The `wasm-opt` that release builds run. Defaults to the one on `PATH`. |\n| `-Pflagon.wasmTools=path` | The `wasm-tools` the `wasi` task runs. Defaults to the one on `PATH`. |\n| `-Pflagon.wasmtime=path` | The `wasmtime` that `wasiTest` runs. Defaults to the one on `PATH`. |\n\n## From your own project\n\nFlagon publishes its modules and the `dev.jayanpatel.flagon.bundle` plugin to GitHub Packages. GitHub Packages needs a token with `read:packages`, even for public packages. Put it in `~/.gradle/gradle.properties` as `flagonUsername` and `flagonPassword`. For a complete project, see `examples/standalone`. `make standalone` builds it against the local Maven repository.\n\nRun Gradle on JDK 25. The patched TeaVM and the Flagon build tools are Java 25 classes, and they run inside the Gradle JVM. Set `toolchainVersion=25` in `gradle/gradle-daemon-jvm.properties`.\n\n```kotlin\n// settings.gradle.kts\npluginManagement {\n    repositories {\n        maven("https://maven.pkg.github.com/KingJayan/flagon") {\n            name = "flagon"\n            credentials(PasswordCredentials::class)\n        }\n        gradlePluginPortal()\n    }\n}\n\ndependencyResolutionManagement {\n    repositories {\n        maven("https://maven.pkg.github.com/KingJayan/flagon") {\n            name = "flagon"\n            credentials(PasswordCredentials::class)\n        }\n        mavenCentral()\n    }\n}\n```\n\n```kotlin\n// build.gradle.kts\nimport dev.jayanpatel.flagon.build.FlagonVersions\n\nplugins {\n    id("dev.jayanpatel.flagon.bundle") version "x.y.z" // a flagon release\n}\n\ndependencies {\n    implementation("dev.jayanpatel.flagon:flagon:${FlagonVersions.flagon}")\n}\n\nbundle {\n    mainClass.set("com.example.BrowserMain")\n    catalogClass.set("com.example.BrowserCatalog")\n}\n```\n\n`FlagonVersions.flagon` is the plugin\'s own version, so the modules always match the plugin. `dev.jayanpatel.flagon:flagon` holds the runtime, the platforms, LWJGL and the class libraries. The plugin adds `dev.jayanpatel.flagon:toolchain` and `dev.jayanpatel.flagon:teavm` on its own.\n\nWrite the entry point, the catalog and the settings as for a [bundle module](#bundle-modules). The build tasks are `bundle` and `bundleFast`.\n\n## Output\n\nEach bundle writes these files to `build/flagon/`. `make bundles` copies them to `web/public/flagon/`.\n\n| File | What it holds |\n| --- | --- |\n| `wasm/<name>.wasm` | WebAssembly GC that pauses through a coroutine rewrite. |\n| `jspi/<name>.wasm` | WebAssembly GC that pauses through JSPI. It is smaller and faster. |\n| `wasm/<name>.wasm.map`, `wasm/src/` | The source map and the Java sources it points to, in `-Pflagon.debug` builds. The same for `jspi/`. |\n| `js/<name>.js` | JavaScript, for browsers without WebAssembly GC. |\n| `<name>.pack` | The resource pack: every non-class file, gzipped. |\n| `<name>.files/` | Resources of `apartFrom` size or larger, or named in `apart.txt`, by SHA-256. |\n| `html/<name>.<backend>.html` | With `html` set, one file that holds the loader, the code and the resources. The backend is `js`, `wasm` or `jspi`. It opens without a server, and `?program=<id>` picks the program. It has no workers and no TCP. |\n| `<name>.catalog.json` | The program list, when `catalogClass` is set. |\n\nServe all of these files. The page picks a backend when it loads.\n\n## WASI\n\nThe `wasi` task builds a bundle module as a WASI preview 2 component that holds no JavaScript. It needs [wasm-tools](https://github.com/bytecodealliance/wasm-tools). For a complete example, see `bundles/wasi`. `make wasi` builds it and runs its programs under wasmtime.\n\nThe entry point starts on `WasiPlatform` and exits with the status that `boot` returns:\n\n```kotlin\ndependencies {\n    implementation(project(":runtime"))\n    implementation(project(":platform:wasi"))\n    implementation(project(":toolchain:jdk-shims"))\n}\n\nbundle {\n    mainClass.set("com.example.ToolMain")\n}\n```\n\n```java\npublic static void main(String[] arguments) {\n    System.exit(FlagonRuntime.boot(WasiPlatform.create(arguments), registry()));\n}\n```\n\n`./gradlew :your-bundle:wasi` writes `build/wasi/<name>.wasm`. Run it with the WebAssembly proposals it uses, and preopen a directory for `java.io`:\n\n```bash\nwasmtime run -W gc=y,function-references=y,exceptions=y --dir ./data::/ build/wasi/tool.wasm game --verbose\n```\n\nThe first argument picks the program, as `?program=` does in a page. A static `@Export` method that takes and returns only primitives becomes a function of the component. You can call it without starting a program:\n\n```java\n@Export(name = "checksum")\npublic static long checksum(int seed) { ... }\n```\n\n```bash\nwasmtime run -W gc=y,function-references=y,exceptions=y --invoke \'checksum(7)\' build/wasi/tool.wasm\n```\n\nExport names are in kebab case. An export that takes or returns an object fails the build. So does a bundle that reaches browser code, and the error names the methods that reach it. See [WASI](compatibility.md#wasi) for what runs.\n\n## Deploy\n\nThe output is static, so any static host can serve it. A program that opens sockets also needs the socket proxy.\n\n### Socket proxy\n\nA page cannot open TCP connections. So Flagon sends each socket over a WebSocket to `/__flagon/tcp` on the page\'s origin, and the proxy opens the TCP or TLS connection.\n\n`make dev` includes a proxy that can reach only its own loopback ports. In production, serve the site and the proxy together:\n\n```bash\nmake build-site\ncd web && bun run proxy -- --root dist --host 0.0.0.0 --port 8080 \\\n  --token "$FLAGON_PROXY_TOKEN" \\\n  --allow game.example.com:25565\n```\n\nOpen the page with `?proxytoken=<token>`. The socket sends the token as a `flagon.<base64url>` WebSocket subprotocol.\n\n| Option | Default | What it does |\n| --- | --- | --- |\n| `--root` | `dist` | Sets the folder to serve. |\n| `--host` | `127.0.0.1` | Sets the bind address. A non-loopback address needs `--token`. |\n| `--port` | `8080` | Sets the port. |\n| `--token` | none | Sets the token that each connection must send. |\n| `--allow` | `localhost:*`, `127.0.0.1:*`, `[::1]:*` | Lists the destinations as `host:port`. `*` matches any port. Repeat the option or separate entries with commas. |\n| `--origin` | the page\'s own origin | Adds origins that may connect. |\n| `--allowed-host` | the bind address | Adds `Host` header values to accept. |\n| `--tls-ca` | none | Adds trusted CA certificates (PEM) for TLS destinations. |\n\n### Embedding\n\nA host page loads a bundle and sets `window.__flagonHost` to get its events. See [Host bridge](architecture.md#host-bridge).\n\nOnce a WebAssembly bundle starts, its `@Export` methods are on `globalThis.__flagonExports`. They take and return numbers with no JavaScript in between, so `__flagonExports.add(40, 2)` calls Java directly.\n\nA JavaScript bundle is an ES module. It exports `main`, the static `@JSExport` methods of the main class, and each class that has `@JSExport` members. `js/<name>.d.ts` declares them for TypeScript, along with the JSO interfaces they use:\n\n```ts\nimport { greet } from \'./flagon/js/sandbox.js\';\n\ngreet(\'flagon\'); // "Hello, flagon!"\n```\n\nDo not put both `@Export` and `@JSExport` on one method. The WebAssembly bundle would export the name twice and fail to load.\n\n## Stable API\n\nDownstream code can rely on these. Anything else may change.\n\n| Surface | What it is for |\n| --- | --- |\n| `org.lwjgl.*` | The LWJGL 2 and LWJGL 3 APIs that Flagon supports. |\n| `FlagonRuntime.boot` | Starting the runtime. |\n| `Program`, `ProgramRegistry`, `MainProgram`, `ProgramCatalog` | Registering programs. |\n| `BrowserPlatform.create` | Making the browser platform. |\n| `@Reflectable`, `flagon.reflect.*` | Choosing what reflection keeps. |\n| `window.__flagonHost` | The bridge to the host page. |\n| `dev.jayanpatel.flagon:flagon`, `dev.jayanpatel.flagon:toolchain`, `dev.jayanpatel.flagon:teavm` | The published artifacts. |\n| `dev.jayanpatel.flagon.bundle` | The bundle plugin and its `bundle` settings. |\n',Te="# Getting started\n\nFlagon compiles desktop Java bytecode to WebAssembly GC and JavaScript before the page loads. Unmodified LWJGL 2 and LWJGL 3 programs then run in a browser tab, with no JVM in the page.\n\n## Requirements\n\n- JDK 25 or later.\n- [Bun](https://bun.sh).\n- `ffmpeg`, but only if a JAR ships Ogg Vorbis audio.\n- A browser with WebAssembly GC: Chrome 119+, Firefox 120+ or Safari 18.2+. Other browsers get the JavaScript bundle.\n\n## Build and run\n\n```bash\nmake setup   # install web dependencies and Playwright browsers\nmake bundles # compile the bundles\nmake dev     # serve the site at http://127.0.0.1:5273\n```\n\nThe site has four pages:\n\n| Page | Path | What it does |\n| --- | --- | --- |\n| Home | `/` | Links to the other pages. A link with a query, such as `/?bundle=sandbox`, opens Demos. |\n| Demos | `/demo/` | Runs the sample bundles. On a local server, it also lists every test program. |\n| Playground | `/playground/` | Compiles and runs Java source in the browser. |\n| Docs | `/docs/` | Shows this documentation. |\n\n## Run your own JAR\n\n1. Put the application JAR in `vendor/<name>/` and its runtime libraries in `vendor/<name>/deps/`.\n2. Run `make app`.\n3. Run `make dev` and open `/play/`.\n\n[Packaging](packaging.md) lists the options.\n\n## Page parameters\n\nThe Demos page and `/play/` read these query parameters:\n\n| Parameter | Value | Default |\n| --- | --- | --- |\n| `bundle` | `sandbox`, `example` or a program in `vendor/` | On `/play/`, the first program. On Demos, `sandbox` on a local host and the first demo elsewhere. |\n| `backend` | `wasm` or `js` | `wasm` if the browser has WebAssembly GC |\n| `program` | a program id from the bundle's catalog | the first program |\n| `arg` | one program argument; repeat it for more | none |\n| `proxytoken` | the token of a [socket proxy](packaging.md#socket-proxy) | none |\n| `view` | `all` shows every test program and `demos` shows only the demos. Demos page only. | `all` on a local or private host |\n\nWith `wasm`, the page loads the JSPI build if the browser has `WebAssembly.Suspending`. If not, it loads the coroutine build.\n\n## Make targets\n\n| Target | What it does |\n| --- | --- |\n| `make setup` | Installs web dependencies and Playwright browsers. |\n| `make bundles` | Compiles every bundle. |\n| `make fast` | Compiles only the WebAssembly bundles, which is quicker during development. |\n| `make debug` | Compiles every bundle with WebAssembly source maps, so browser devtools can step through the Java sources. |\n| `make bundles-release` | Compiles release bundles and checks them against their size budgets. |\n| `make app` | Compiles each program in `vendor/<name>/` into the bundle `<name>`. Set `APP` to build only one, `BACKENDS` (`wasm`, `jspi`, `js`) to build only some backends, and `FAST_ANALYSIS=1` to compile faster. |\n| `make vendor` | Fetches the programs listed as submodules in `.gitmodules`. |\n| `make minecraft` | Downloads Minecraft versions from Mojang into `vendor/<version>/`. Set `MINECRAFT` to one or more versions. |\n| `make playground` | Compiles javac and TeaVM to WebAssembly for the playground. |\n| `make dev` | Starts the development server on port 5273. |\n| `make serve` | Serves the built site together with the socket proxy. |\n| `make build-site` | Builds the site for deployment. |\n| `make test` | Runs the JVM unit tests. |\n| `make browser` | Runs the Playwright tests in Chromium and Firefox. |\n| `make lint`, `make typecheck` | Run the Java and web linters and the type checker. |\n| `make check` | Runs the same checks as CI. |\n| `make clean` | Deletes build and test output. |\n\n`make help` prints the full list.\n\n## Playground\n\nThe playground runs javac and TeaVM 0.17 in a Web Worker, so no server compiles your code. Each run has limits:\n\n- 64 KB of source.\n- 10 seconds of run time.\n- 2,000 lines of output.\n\nYour program runs in a second worker, and **Stop** ends it. The playground uses the stock TeaVM class library instead of Flagon's, so LWJGL is not available there.\n\n## Next\n\n- [Packaging](packaging.md): build a bundle and ship it.\n- [Compatibility](compatibility.md): what works in a browser.\n- [Architecture](architecture.md): how the build and the runtime fit together.\n- [API reference](api.md): the public classes.\n";function U(){return{async:!1,breaks:!1,extensions:null,gfm:!0,hooks:null,pedantic:!1,renderer:null,silent:!1,tokenizer:null,walkTokens:null}}var x=U();function oe(n){x=n}var C={exec:()=>null};function u(n,e=""){let t=typeof n=="string"?n:n.source;const i={replace:(a,s)=>{let r=typeof s=="string"?s:s.source;return r=r.replace(b.caret,"$1"),t=t.replace(a,r),i},getRegex:()=>new RegExp(t,e)};return i}var b={codeRemoveIndent:/^(?: {1,4}| {0,3}\t)/gm,outputLinkReplace:/\\([\[\]])/g,indentCodeCompensation:/^(\s+)(?:```)/,beginningSpace:/^\s+/,endingHash:/#$/,startingSpaceChar:/^ /,endingSpaceChar:/ $/,nonSpaceChar:/[^ ]/,newLineCharGlobal:/\n/g,tabCharGlobal:/\t/g,multipleSpaceGlobal:/\s+/g,blankLine:/^[ \t]*$/,doubleBlankLine:/\n[ \t]*\n[ \t]*$/,blockquoteStart:/^ {0,3}>/,blockquoteSetextReplace:/\n {0,3}((?:=+|-+) *)(?=\n|$)/g,blockquoteSetextReplace2:/^ {0,3}>[ \t]?/gm,listReplaceTabs:/^\t+/,listReplaceNesting:/^ {1,4}(?=( {4})*[^ ])/g,listIsTask:/^\[[ xX]\] /,listReplaceTask:/^\[[ xX]\] +/,anyLine:/\n.*\n/,hrefBrackets:/^<(.*)>$/,tableDelimiter:/[:|]/,tableAlignChars:/^\||\| *$/g,tableRowBlankLine:/\n[ \t]*$/,tableAlignRight:/^ *-+: *$/,tableAlignCenter:/^ *:-+: *$/,tableAlignLeft:/^ *:-+ *$/,startATag:/^<a /i,endATag:/^<\/a>/i,startPreScriptTag:/^<(pre|code|kbd|script)(\s|>)/i,endPreScriptTag:/^<\/(pre|code|kbd|script)(\s|>)/i,startAngleBracket:/^</,endAngleBracket:/>$/,pedanticHrefTitle:/^([^'"]*[^\s])\s+(['"])(.*)\2/,unicodeAlphaNumeric:/[\p{L}\p{N}]/u,escapeTest:/[&<>"']/,escapeReplace:/[&<>"']/g,escapeTestNoEncode:/[<>"']|&(?!(#\d{1,7}|#[Xx][a-fA-F0-9]{1,6}|\w+);)/,escapeReplaceNoEncode:/[<>"']|&(?!(#\d{1,7}|#[Xx][a-fA-F0-9]{1,6}|\w+);)/g,unescapeTest:/&(#(?:\d+)|(?:#x[0-9A-Fa-f]+)|(?:\w+));?/ig,caret:/(^|[^\[])\^/g,percentDecode:/%25/g,findPipe:/\|/g,splitPipe:/ \|/,slashPipe:/\\\|/g,carriageReturn:/\r\n|\r/g,spaceLine:/^ +$/gm,notSpaceStart:/^\S*/,endingNewline:/\n$/,listItemRegex:n=>new RegExp(`^( {0,3}${n})((?:[	 ][^\\n]*)?(?:\\n|$))`),nextBulletRegex:n=>new RegExp(`^ {0,${Math.min(3,n-1)}}(?:[*+-]|\\d{1,9}[.)])((?:[ 	][^\\n]*)?(?:\\n|$))`),hrRegex:n=>new RegExp(`^ {0,${Math.min(3,n-1)}}((?:- *){3,}|(?:_ *){3,}|(?:\\* *){3,})(?:\\n+|$)`),fencesBeginRegex:n=>new RegExp(`^ {0,${Math.min(3,n-1)}}(?:\`\`\`|~~~)`),headingBeginRegex:n=>new RegExp(`^ {0,${Math.min(3,n-1)}}#`),htmlBeginRegex:n=>new RegExp(`^ {0,${Math.min(3,n-1)}}<(?:[a-z].*>|!--)`,"i")},Ae=/^(?:[ \t]*(?:\n|$))+/,Re=/^((?: {4}| {0,3}\t)[^\n]+(?:\n(?:[ \t]*(?:\n|$))*)?)+/,Ce=/^ {0,3}(`{3,}(?=[^`\n]*(?:\n|$))|~{3,})([^\n]*)(?:\n|$)(?:|([\s\S]*?)(?:\n|$))(?: {0,3}\1[~`]* *(?=\n|$)|$)/,P=/^ {0,3}((?:-[\t ]*){3,}|(?:_[ \t]*){3,}|(?:\*[ \t]*){3,})(?:\n+|$)/,Pe=/^ {0,3}(#{1,6})(?=\s|$)(.*)(?:\n+|$)/,z=/(?:[*+-]|\d{1,9}[.)])/,le=/^(?!bull |blockCode|fences|blockquote|heading|html|table)((?:.|\n(?!\s*?\n|bull |blockCode|fences|blockquote|heading|html|table))+?)\n {0,3}(=+|-+) *(?:\n+|$)/,ce=u(le).replace(/bull/g,z).replace(/blockCode/g,/(?: {4}| {0,3}\t)/).replace(/fences/g,/ {0,3}(?:`{3,}|~{3,})/).replace(/blockquote/g,/ {0,3}>/).replace(/heading/g,/ {0,3}#{1,6}/).replace(/html/g,/ {0,3}<[^\n>]+>\n/).replace(/\|table/g,"").getRegex(),Ee=u(le).replace(/bull/g,z).replace(/blockCode/g,/(?: {4}| {0,3}\t)/).replace(/fences/g,/ {0,3}(?:`{3,}|~{3,})/).replace(/blockquote/g,/ {0,3}>/).replace(/heading/g,/ {0,3}#{1,6}/).replace(/html/g,/ {0,3}<[^\n>]+>\n/).replace(/table/g,/ {0,3}\|?(?:[:\- ]*\|)+[\:\- ]*\n/).getRegex(),V=/^([^\n]+(?:\n(?!hr|heading|lheading|blockquote|fences|list|html|table| +\n)[^\n]+)*)/,Le=/^[^\n]+/,J=/(?!\s*\])(?:\\.|[^\[\]\\])+/,Ie=u(/^ {0,3}\[(label)\]: *(?:\n[ \t]*)?([^<\s][^\s]*|<.*?>)(?:(?: +(?:\n[ \t]*)?| *\n[ \t]*)(title))? *(?:\n+|$)/).replace("label",J).replace("title",/(?:"(?:\\"?|[^"\\])*"|'[^'\n]*(?:\n[^'\n]+)*\n?'|\([^()]*\))/).getRegex(),Fe=u(/^( {0,3}bull)([ \t][^\n]+?)?(?:\n|$)/).replace(/bull/g,z).getRegex(),B="address|article|aside|base|basefont|blockquote|body|caption|center|col|colgroup|dd|details|dialog|dir|div|dl|dt|fieldset|figcaption|figure|footer|form|frame|frameset|h[1-6]|head|header|hr|html|iframe|legend|li|link|main|menu|menuitem|meta|nav|noframes|ol|optgroup|option|p|param|search|section|summary|table|tbody|td|tfoot|th|thead|title|tr|track|ul",H=/<!--(?:-?>|[\s\S]*?(?:-->|$))/,je=u("^ {0,3}(?:<(script|pre|style|textarea)[\\s>][\\s\\S]*?(?:</\\1>[^\\n]*\\n+|$)|comment[^\\n]*(\\n+|$)|<\\?[\\s\\S]*?(?:\\?>\\n*|$)|<![A-Z][\\s\\S]*?(?:>\\n*|$)|<!\\[CDATA\\[[\\s\\S]*?(?:\\]\\]>\\n*|$)|</?(tag)(?: +|\\n|/?>)[\\s\\S]*?(?:(?:\\n[ 	]*)+\\n|$)|<(?!script|pre|style|textarea)([a-z][\\w-]*)(?:attribute)*? */?>(?=[ \\t]*(?:\\n|$))[\\s\\S]*?(?:(?:\\n[ 	]*)+\\n|$)|</(?!script|pre|style|textarea)[a-z][\\w-]*\\s*>(?=[ \\t]*(?:\\n|$))[\\s\\S]*?(?:(?:\\n[ 	]*)+\\n|$))","i").replace("comment",H).replace("tag",B).replace("attribute",/ +[a-zA-Z:_][\w.:-]*(?: *= *"[^"\n]*"| *= *'[^'\n]*'| *= *[^\s"'=<>`]+)?/).getRegex(),de=u(V).replace("hr",P).replace("heading"," {0,3}#{1,6}(?:\\s|$)").replace("|lheading","").replace("|table","").replace("blockquote"," {0,3}>").replace("fences"," {0,3}(?:`{3,}(?=[^`\\n]*\\n)|~{3,})[^\\n]*\\n").replace("list"," {0,3}(?:[*+-]|1[.)]) ").replace("html","</?(?:tag)(?: +|\\n|/?>)|<(?:script|pre|style|textarea|!--)").replace("tag",B).getRegex(),Be=u(/^( {0,3}> ?(paragraph|[^\n]*)(?:\n|$))+/).replace("paragraph",de).getRegex(),$={blockquote:Be,code:Re,def:Ie,fences:Ce,heading:Pe,hr:P,html:je,lheading:ce,list:Fe,newline:Ae,paragraph:de,table:C,text:Le},te=u("^ *([^\\n ].*)\\n {0,3}((?:\\| *)?:?-+:? *(?:\\| *:?-+:? *)*(?:\\| *)?)(?:\\n((?:(?! *\\n|hr|heading|blockquote|code|fences|list|html).*(?:\\n|$))*)\\n*|$)").replace("hr",P).replace("heading"," {0,3}#{1,6}(?:\\s|$)").replace("blockquote"," {0,3}>").replace("code","(?: {4}| {0,3}	)[^\\n]").replace("fences"," {0,3}(?:`{3,}(?=[^`\\n]*\\n)|~{3,})[^\\n]*\\n").replace("list"," {0,3}(?:[*+-]|1[.)]) ").replace("html","</?(?:tag)(?: +|\\n|/?>)|<(?:script|pre|style|textarea|!--)").replace("tag",B).getRegex(),Oe={...$,lheading:Ee,table:te,paragraph:u(V).replace("hr",P).replace("heading"," {0,3}#{1,6}(?:\\s|$)").replace("|lheading","").replace("table",te).replace("blockquote"," {0,3}>").replace("fences"," {0,3}(?:`{3,}(?=[^`\\n]*\\n)|~{3,})[^\\n]*\\n").replace("list"," {0,3}(?:[*+-]|1[.)]) ").replace("html","</?(?:tag)(?: +|\\n|/?>)|<(?:script|pre|style|textarea|!--)").replace("tag",B).getRegex()},_e={...$,html:u(`^ *(?:comment *(?:\\n|\\s*$)|<(tag)[\\s\\S]+?</\\1> *(?:\\n{2,}|\\s*$)|<tag(?:"[^"]*"|'[^']*'|\\s[^'"/>\\s]*)*?/?> *(?:\\n{2,}|\\s*$))`).replace("comment",H).replace(/tag/g,"(?!(?:a|em|strong|small|s|cite|q|dfn|abbr|data|time|code|var|samp|kbd|sub|sup|i|b|u|mark|ruby|rt|rp|bdi|bdo|span|br|wbr|ins|del|img)\\b)\\w+(?!:|[^\\w\\s@]*@)\\b").getRegex(),def:/^ *\[([^\]]+)\]: *<?([^\s>]+)>?(?: +(["(][^\n]+[")]))? *(?:\n+|$)/,heading:/^(#{1,6})(.*)(?:\n+|$)/,fences:C,lheading:/^(.+?)\n {0,3}(=+|-+) *(?:\n+|$)/,paragraph:u(V).replace("hr",P).replace("heading",` *#{1,6} *[^
]`).replace("lheading",ce).replace("|table","").replace("blockquote"," {0,3}>").replace("|fences","").replace("|list","").replace("|html","").replace("|tag","").getRegex()},De=/^\\([!"#$%&'()*+,\-./:;<=>?@\[\]\\^_`{|}~])/,Me=/^(`+)([^`]|[^`][\s\S]*?[^`])\1(?!`)/,he=/^( {2,}|\\)\n(?!\s*$)/,Ge=/^(`+|[^`])(?:(?= {2,}\n)|[\s\S]*?(?:(?=[\\<!\[`*_]|\b_|$)|[^ ](?= {2,}\n)))/,O=/[\p{P}\p{S}]/u,q=/[\s\p{P}\p{S}]/u,ue=/[^\s\p{P}\p{S}]/u,We=u(/^((?![*_])punctSpace)/,"u").replace(/punctSpace/g,q).getRegex(),pe=/(?!~)[\p{P}\p{S}]/u,Ne=/(?!~)[\s\p{P}\p{S}]/u,Ue=/(?:[^\s\p{P}\p{S}]|~)/u,ze=/\[[^[\]]*?\]\((?:\\.|[^\\\(\)]|\((?:\\.|[^\\\(\)])*\))*\)|`[^`]*?`|<[^<>]*?>/g,fe=/^(?:\*+(?:((?!\*)punct)|[^\s*]))|^_+(?:((?!_)punct)|([^\s_]))/,Ve=u(fe,"u").replace(/punct/g,O).getRegex(),Je=u(fe,"u").replace(/punct/g,pe).getRegex(),me="^[^_*]*?__[^_*]*?\\*[^_*]*?(?=__)|[^*]+(?=[^*])|(?!\\*)punct(\\*+)(?=[\\s]|$)|notPunctSpace(\\*+)(?!\\*)(?=punctSpace|$)|(?!\\*)punctSpace(\\*+)(?=notPunctSpace)|[\\s](\\*+)(?!\\*)(?=punct)|(?!\\*)punct(\\*+)(?!\\*)(?=punct)|notPunctSpace(\\*+)(?=notPunctSpace)",He=u(me,"gu").replace(/notPunctSpace/g,ue).replace(/punctSpace/g,q).replace(/punct/g,O).getRegex(),$e=u(me,"gu").replace(/notPunctSpace/g,Ue).replace(/punctSpace/g,Ne).replace(/punct/g,pe).getRegex(),qe=u("^[^_*]*?\\*\\*[^_*]*?_[^_*]*?(?=\\*\\*)|[^_]+(?=[^_])|(?!_)punct(_+)(?=[\\s]|$)|notPunctSpace(_+)(?!_)(?=punctSpace|$)|(?!_)punctSpace(_+)(?=notPunctSpace)|[\\s](_+)(?!_)(?=punct)|(?!_)punct(_+)(?!_)(?=punct)","gu").replace(/notPunctSpace/g,ue).replace(/punctSpace/g,q).replace(/punct/g,O).getRegex(),Ke=u(/\\(punct)/,"gu").replace(/punct/g,O).getRegex(),Xe=u(/^<(scheme:[^\s\x00-\x1f<>]*|email)>/).replace("scheme",/[a-zA-Z][a-zA-Z0-9+.-]{1,31}/).replace("email",/[a-zA-Z0-9.!#$%&'*+/=?^_`{|}~-]+(@)[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(?:\.[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)+(?![-_])/).getRegex(),Ye=u(H).replace("(?:-->|$)","-->").getRegex(),Qe=u("^comment|^</[a-zA-Z][\\w:-]*\\s*>|^<[a-zA-Z][\\w-]*(?:attribute)*?\\s*/?>|^<\\?[\\s\\S]*?\\?>|^<![a-zA-Z]+\\s[\\s\\S]*?>|^<!\\[CDATA\\[[\\s\\S]*?\\]\\]>").replace("comment",Ye).replace("attribute",/\s+[a-zA-Z:_][\w.:-]*(?:\s*=\s*"[^"]*"|\s*=\s*'[^']*'|\s*=\s*[^\s"'=<>`]+)?/).getRegex(),I=/(?:\[(?:\\.|[^\[\]\\])*\]|\\.|`[^`]*`|[^\[\]\\`])*?/,Ze=u(/^!?\[(label)\]\(\s*(href)(?:(?:[ \t]*(?:\n[ \t]*)?)(title))?\s*\)/).replace("label",I).replace("href",/<(?:\\.|[^\n<>\\])+>|[^ \t\n\x00-\x1f]*/).replace("title",/"(?:\\"?|[^"\\])*"|'(?:\\'?|[^'\\])*'|\((?:\\\)?|[^)\\])*\)/).getRegex(),ge=u(/^!?\[(label)\]\[(ref)\]/).replace("label",I).replace("ref",J).getRegex(),be=u(/^!?\[(ref)\](?:\[\])?/).replace("ref",J).getRegex(),et=u("reflink|nolink(?!\\()","g").replace("reflink",ge).replace("nolink",be).getRegex(),K={_backpedal:C,anyPunctuation:Ke,autolink:Xe,blockSkip:ze,br:he,code:Me,del:C,emStrongLDelim:Ve,emStrongRDelimAst:He,emStrongRDelimUnd:qe,escape:De,link:Ze,nolink:be,punctuation:We,reflink:ge,reflinkSearch:et,tag:Qe,text:Ge,url:C},tt={...K,link:u(/^!?\[(label)\]\((.*?)\)/).replace("label",I).getRegex(),reflink:u(/^!?\[(label)\]\s*\[([^\]]*)\]/).replace("label",I).getRegex()},M={...K,emStrongRDelimAst:$e,emStrongLDelim:Je,url:u(/^((?:ftp|https?):\/\/|www\.)(?:[a-zA-Z0-9\-]+\.?)+[^\s<]*|^email/,"i").replace("email",/[A-Za-z0-9._+-]+(@)[a-zA-Z0-9-_]+(?:\.[a-zA-Z0-9-_]*[a-zA-Z0-9])+(?![-_])/).getRegex(),_backpedal:/(?:[^?!.,:;*_'"~()&]+|\([^)]*\)|&(?![a-zA-Z0-9]+;$)|[?!.,:;*_'"~)]+(?!$))+/,del:/^(~~?)(?=[^\s~])((?:\\.|[^\\])*?(?:\\.|[^\s~\\]))\1(?=[^~]|$)/,text:/^([`~]+|[^`~])(?:(?= {2,}\n)|(?=[a-zA-Z0-9.!#$%&'*+\/=?_`{\|}~-]+@)|[\s\S]*?(?:(?=[\\<!\[`*~_]|\b_|https?:\/\/|ftp:\/\/|www\.|$)|[^ ](?= {2,}\n)|[^a-zA-Z0-9.!#$%&'*+\/=?_`{\|}~-](?=[a-zA-Z0-9.!#$%&'*+\/=?_`{\|}~-]+@)))/},nt={...M,br:u(he).replace("{2,}","*").getRegex(),text:u(M.text).replace("\\b_","\\b_| {2,}\\n").replace(/\{2,\}/g,"*").getRegex()},E={normal:$,gfm:Oe,pedantic:_e},A={normal:K,gfm:M,breaks:nt,pedantic:tt},at={"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"},ne=n=>at[n];function y(n,e){if(e){if(b.escapeTest.test(n))return n.replace(b.escapeReplace,ne)}else if(b.escapeTestNoEncode.test(n))return n.replace(b.escapeReplaceNoEncode,ne);return n}function ae(n){try{n=encodeURI(n).replace(b.percentDecode,"%")}catch{return null}return n}function ie(n,e){const t=n.replace(b.findPipe,(s,r,o)=>{let c=!1,l=r;for(;--l>=0&&o[l]==="\\";)c=!c;return c?"|":" |"}),i=t.split(b.splitPipe);let a=0;if(i[0].trim()||i.shift(),i.length>0&&!i.at(-1)?.trim()&&i.pop(),e)if(i.length>e)i.splice(e);else for(;i.length<e;)i.push("");for(;a<i.length;a++)i[a]=i[a].trim().replace(b.slashPipe,"|");return i}function R(n,e,t){const i=n.length;if(i===0)return"";let a=0;for(;a<i&&n.charAt(i-a-1)===e;)a++;return n.slice(0,i-a)}function it(n,e){if(n.indexOf(e[1])===-1)return-1;let t=0;for(let i=0;i<n.length;i++)if(n[i]==="\\")i++;else if(n[i]===e[0])t++;else if(n[i]===e[1]&&(t--,t<0))return i;return t>0?-2:-1}function se(n,e,t,i,a){const s=e.href,r=e.title||null,o=n[1].replace(a.other.outputLinkReplace,"$1");i.state.inLink=!0;const c={type:n[0].charAt(0)==="!"?"image":"link",raw:t,href:s,title:r,text:o,tokens:i.inlineTokens(o)};return i.state.inLink=!1,c}function st(n,e,t){const i=n.match(t.other.indentCodeCompensation);if(i===null)return e;const a=i[1];return e.split(`
`).map(s=>{const r=s.match(t.other.beginningSpace);if(r===null)return s;const[o]=r;return o.length>=a.length?s.slice(a.length):s}).join(`
`)}var F=class{options;rules;lexer;constructor(n){this.options=n||x}space(n){const e=this.rules.block.newline.exec(n);if(e&&e[0].length>0)return{type:"space",raw:e[0]}}code(n){const e=this.rules.block.code.exec(n);if(e){const t=e[0].replace(this.rules.other.codeRemoveIndent,"");return{type:"code",raw:e[0],codeBlockStyle:"indented",text:this.options.pedantic?t:R(t,`
`)}}}fences(n){const e=this.rules.block.fences.exec(n);if(e){const t=e[0],i=st(t,e[3]||"",this.rules);return{type:"code",raw:t,lang:e[2]?e[2].trim().replace(this.rules.inline.anyPunctuation,"$1"):e[2],text:i}}}heading(n){const e=this.rules.block.heading.exec(n);if(e){let t=e[2].trim();if(this.rules.other.endingHash.test(t)){const i=R(t,"#");(this.options.pedantic||!i||this.rules.other.endingSpaceChar.test(i))&&(t=i.trim())}return{type:"heading",raw:e[0],depth:e[1].length,text:t,tokens:this.lexer.inline(t)}}}hr(n){const e=this.rules.block.hr.exec(n);if(e)return{type:"hr",raw:R(e[0],`
`)}}blockquote(n){const e=this.rules.block.blockquote.exec(n);if(e){let t=R(e[0],`
`).split(`
`),i="",a="";const s=[];for(;t.length>0;){let r=!1;const o=[];let c;for(c=0;c<t.length;c++)if(this.rules.other.blockquoteStart.test(t[c]))o.push(t[c]),r=!0;else if(!r)o.push(t[c]);else break;t=t.slice(c);const l=o.join(`
`),d=l.replace(this.rules.other.blockquoteSetextReplace,`
    $1`).replace(this.rules.other.blockquoteSetextReplace2,"");i=i?`${i}
${l}`:l,a=a?`${a}
${d}`:d;const m=this.lexer.state.top;if(this.lexer.state.top=!0,this.lexer.blockTokens(d,s,!0),this.lexer.state.top=m,t.length===0)break;const h=s.at(-1);if(h?.type==="code")break;if(h?.type==="blockquote"){const g=h,f=g.raw+`
`+t.join(`
`),v=this.blockquote(f);s[s.length-1]=v,i=i.substring(0,i.length-g.raw.length)+v.raw,a=a.substring(0,a.length-g.text.length)+v.text;break}else if(h?.type==="list"){const g=h,f=g.raw+`
`+t.join(`
`),v=this.list(f);s[s.length-1]=v,i=i.substring(0,i.length-h.raw.length)+v.raw,a=a.substring(0,a.length-g.raw.length)+v.raw,t=f.substring(s.at(-1).raw.length).split(`
`);continue}}return{type:"blockquote",raw:i,tokens:s,text:a}}}list(n){let e=this.rules.block.list.exec(n);if(e){let t=e[1].trim();const i=t.length>1,a={type:"list",raw:"",ordered:i,start:i?+t.slice(0,-1):"",loose:!1,items:[]};t=i?`\\d{1,9}\\${t.slice(-1)}`:`\\${t}`,this.options.pedantic&&(t=i?t:"[*+-]");const s=this.rules.other.listItemRegex(t);let r=!1;for(;n;){let c=!1,l="",d="";if(!(e=s.exec(n))||this.rules.block.hr.test(n))break;l=e[0],n=n.substring(l.length);let m=e[2].split(`
`,1)[0].replace(this.rules.other.listReplaceTabs,_=>" ".repeat(3*_.length)),h=n.split(`
`,1)[0],g=!m.trim(),f=0;if(this.options.pedantic?(f=2,d=m.trimStart()):g?f=e[1].length+1:(f=e[2].search(this.rules.other.nonSpaceChar),f=f>4?1:f,d=m.slice(f),f+=e[1].length),g&&this.rules.other.blankLine.test(h)&&(l+=h+`
`,n=n.substring(h.length+1),c=!0),!c){const _=this.rules.other.nextBulletRegex(f),Q=this.rules.other.hrRegex(f),Z=this.rules.other.fencesBeginRegex(f),ee=this.rules.other.headingBeginRegex(f),ye=this.rules.other.htmlBeginRegex(f);for(;n;){const D=n.split(`
`,1)[0];let T;if(h=D,this.options.pedantic?(h=h.replace(this.rules.other.listReplaceNesting,"  "),T=h):T=h.replace(this.rules.other.tabCharGlobal,"    "),Z.test(h)||ee.test(h)||ye.test(h)||_.test(h)||Q.test(h))break;if(T.search(this.rules.other.nonSpaceChar)>=f||!h.trim())d+=`
`+T.slice(f);else{if(g||m.replace(this.rules.other.tabCharGlobal,"    ").search(this.rules.other.nonSpaceChar)>=4||Z.test(m)||ee.test(m)||Q.test(m))break;d+=`
`+h}!g&&!h.trim()&&(g=!0),l+=D+`
`,n=n.substring(D.length+1),m=T.slice(f)}}a.loose||(r?a.loose=!0:this.rules.other.doubleBlankLine.test(l)&&(r=!0));let v=null,Y;this.options.gfm&&(v=this.rules.other.listIsTask.exec(d),v&&(Y=v[0]!=="[ ] ",d=d.replace(this.rules.other.listReplaceTask,""))),a.items.push({type:"list_item",raw:l,task:!!v,checked:Y,loose:!1,text:d,tokens:[]}),a.raw+=l}const o=a.items.at(-1);if(o)o.raw=o.raw.trimEnd(),o.text=o.text.trimEnd();else return;a.raw=a.raw.trimEnd();for(let c=0;c<a.items.length;c++)if(this.lexer.state.top=!1,a.items[c].tokens=this.lexer.blockTokens(a.items[c].text,[]),!a.loose){const l=a.items[c].tokens.filter(m=>m.type==="space"),d=l.length>0&&l.some(m=>this.rules.other.anyLine.test(m.raw));a.loose=d}if(a.loose)for(let c=0;c<a.items.length;c++)a.items[c].loose=!0;return a}}html(n){const e=this.rules.block.html.exec(n);if(e)return{type:"html",block:!0,raw:e[0],pre:e[1]==="pre"||e[1]==="script"||e[1]==="style",text:e[0]}}def(n){const e=this.rules.block.def.exec(n);if(e){const t=e[1].toLowerCase().replace(this.rules.other.multipleSpaceGlobal," "),i=e[2]?e[2].replace(this.rules.other.hrefBrackets,"$1").replace(this.rules.inline.anyPunctuation,"$1"):"",a=e[3]?e[3].substring(1,e[3].length-1).replace(this.rules.inline.anyPunctuation,"$1"):e[3];return{type:"def",tag:t,raw:e[0],href:i,title:a}}}table(n){const e=this.rules.block.table.exec(n);if(!e||!this.rules.other.tableDelimiter.test(e[2]))return;const t=ie(e[1]),i=e[2].replace(this.rules.other.tableAlignChars,"").split("|"),a=e[3]?.trim()?e[3].replace(this.rules.other.tableRowBlankLine,"").split(`
`):[],s={type:"table",raw:e[0],header:[],align:[],rows:[]};if(t.length===i.length){for(const r of i)this.rules.other.tableAlignRight.test(r)?s.align.push("right"):this.rules.other.tableAlignCenter.test(r)?s.align.push("center"):this.rules.other.tableAlignLeft.test(r)?s.align.push("left"):s.align.push(null);for(let r=0;r<t.length;r++)s.header.push({text:t[r],tokens:this.lexer.inline(t[r]),header:!0,align:s.align[r]});for(const r of a)s.rows.push(ie(r,s.header.length).map((o,c)=>({text:o,tokens:this.lexer.inline(o),header:!1,align:s.align[c]})));return s}}lheading(n){const e=this.rules.block.lheading.exec(n);if(e)return{type:"heading",raw:e[0],depth:e[2].charAt(0)==="="?1:2,text:e[1],tokens:this.lexer.inline(e[1])}}paragraph(n){const e=this.rules.block.paragraph.exec(n);if(e){const t=e[1].charAt(e[1].length-1)===`
`?e[1].slice(0,-1):e[1];return{type:"paragraph",raw:e[0],text:t,tokens:this.lexer.inline(t)}}}text(n){const e=this.rules.block.text.exec(n);if(e)return{type:"text",raw:e[0],text:e[0],tokens:this.lexer.inline(e[0])}}escape(n){const e=this.rules.inline.escape.exec(n);if(e)return{type:"escape",raw:e[0],text:e[1]}}tag(n){const e=this.rules.inline.tag.exec(n);if(e)return!this.lexer.state.inLink&&this.rules.other.startATag.test(e[0])?this.lexer.state.inLink=!0:this.lexer.state.inLink&&this.rules.other.endATag.test(e[0])&&(this.lexer.state.inLink=!1),!this.lexer.state.inRawBlock&&this.rules.other.startPreScriptTag.test(e[0])?this.lexer.state.inRawBlock=!0:this.lexer.state.inRawBlock&&this.rules.other.endPreScriptTag.test(e[0])&&(this.lexer.state.inRawBlock=!1),{type:"html",raw:e[0],inLink:this.lexer.state.inLink,inRawBlock:this.lexer.state.inRawBlock,block:!1,text:e[0]}}link(n){const e=this.rules.inline.link.exec(n);if(e){const t=e[2].trim();if(!this.options.pedantic&&this.rules.other.startAngleBracket.test(t)){if(!this.rules.other.endAngleBracket.test(t))return;const s=R(t.slice(0,-1),"\\");if((t.length-s.length)%2===0)return}else{const s=it(e[2],"()");if(s===-2)return;if(s>-1){const o=(e[0].indexOf("!")===0?5:4)+e[1].length+s;e[2]=e[2].substring(0,s),e[0]=e[0].substring(0,o).trim(),e[3]=""}}let i=e[2],a="";if(this.options.pedantic){const s=this.rules.other.pedanticHrefTitle.exec(i);s&&(i=s[1],a=s[3])}else a=e[3]?e[3].slice(1,-1):"";return i=i.trim(),this.rules.other.startAngleBracket.test(i)&&(this.options.pedantic&&!this.rules.other.endAngleBracket.test(t)?i=i.slice(1):i=i.slice(1,-1)),se(e,{href:i&&i.replace(this.rules.inline.anyPunctuation,"$1"),title:a&&a.replace(this.rules.inline.anyPunctuation,"$1")},e[0],this.lexer,this.rules)}}reflink(n,e){let t;if((t=this.rules.inline.reflink.exec(n))||(t=this.rules.inline.nolink.exec(n))){const i=(t[2]||t[1]).replace(this.rules.other.multipleSpaceGlobal," "),a=e[i.toLowerCase()];if(!a){const s=t[0].charAt(0);return{type:"text",raw:s,text:s}}return se(t,a,t[0],this.lexer,this.rules)}}emStrong(n,e,t=""){let i=this.rules.inline.emStrongLDelim.exec(n);if(!i||i[3]&&t.match(this.rules.other.unicodeAlphaNumeric))return;if(!(i[1]||i[2]||"")||!t||this.rules.inline.punctuation.exec(t)){const s=[...i[0]].length-1;let r,o,c=s,l=0;const d=i[0][0]==="*"?this.rules.inline.emStrongRDelimAst:this.rules.inline.emStrongRDelimUnd;for(d.lastIndex=0,e=e.slice(-1*n.length+s);(i=d.exec(e))!=null;){if(r=i[1]||i[2]||i[3]||i[4]||i[5]||i[6],!r)continue;if(o=[...r].length,i[3]||i[4]){c+=o;continue}else if((i[5]||i[6])&&s%3&&!((s+o)%3)){l+=o;continue}if(c-=o,c>0)continue;o=Math.min(o,o+c+l);const m=[...i[0]][0].length,h=n.slice(0,s+i.index+m+o);if(Math.min(s,o)%2){const f=h.slice(1,-1);return{type:"em",raw:h,text:f,tokens:this.lexer.inlineTokens(f)}}const g=h.slice(2,-2);return{type:"strong",raw:h,text:g,tokens:this.lexer.inlineTokens(g)}}}}codespan(n){const e=this.rules.inline.code.exec(n);if(e){let t=e[2].replace(this.rules.other.newLineCharGlobal," ");const i=this.rules.other.nonSpaceChar.test(t),a=this.rules.other.startingSpaceChar.test(t)&&this.rules.other.endingSpaceChar.test(t);return i&&a&&(t=t.substring(1,t.length-1)),{type:"codespan",raw:e[0],text:t}}}br(n){const e=this.rules.inline.br.exec(n);if(e)return{type:"br",raw:e[0]}}del(n){const e=this.rules.inline.del.exec(n);if(e)return{type:"del",raw:e[0],text:e[2],tokens:this.lexer.inlineTokens(e[2])}}autolink(n){const e=this.rules.inline.autolink.exec(n);if(e){let t,i;return e[2]==="@"?(t=e[1],i="mailto:"+t):(t=e[1],i=t),{type:"link",raw:e[0],text:t,href:i,tokens:[{type:"text",raw:t,text:t}]}}}url(n){let e;if(e=this.rules.inline.url.exec(n)){let t,i;if(e[2]==="@")t=e[0],i="mailto:"+t;else{let a;do a=e[0],e[0]=this.rules.inline._backpedal.exec(e[0])?.[0]??"";while(a!==e[0]);t=e[0],e[1]==="www."?i="http://"+e[0]:i=e[0]}return{type:"link",raw:e[0],text:t,href:i,tokens:[{type:"text",raw:t,text:t}]}}}inlineText(n){const e=this.rules.inline.text.exec(n);if(e){const t=this.lexer.state.inRawBlock;return{type:"text",raw:e[0],text:e[0],escaped:t}}}},w=class G{tokens;options;state;tokenizer;inlineQueue;constructor(e){this.tokens=[],this.tokens.links=Object.create(null),this.options=e||x,this.options.tokenizer=this.options.tokenizer||new F,this.tokenizer=this.options.tokenizer,this.tokenizer.options=this.options,this.tokenizer.lexer=this,this.inlineQueue=[],this.state={inLink:!1,inRawBlock:!1,top:!0};const t={other:b,block:E.normal,inline:A.normal};this.options.pedantic?(t.block=E.pedantic,t.inline=A.pedantic):this.options.gfm&&(t.block=E.gfm,this.options.breaks?t.inline=A.breaks:t.inline=A.gfm),this.tokenizer.rules=t}static get rules(){return{block:E,inline:A}}static lex(e,t){return new G(t).lex(e)}static lexInline(e,t){return new G(t).inlineTokens(e)}lex(e){e=e.replace(b.carriageReturn,`
`),this.blockTokens(e,this.tokens);for(let t=0;t<this.inlineQueue.length;t++){const i=this.inlineQueue[t];this.inlineTokens(i.src,i.tokens)}return this.inlineQueue=[],this.tokens}blockTokens(e,t=[],i=!1){for(this.options.pedantic&&(e=e.replace(b.tabCharGlobal,"    ").replace(b.spaceLine,""));e;){let a;if(this.options.extensions?.block?.some(r=>(a=r.call({lexer:this},e,t))?(e=e.substring(a.raw.length),t.push(a),!0):!1))continue;if(a=this.tokenizer.space(e)){e=e.substring(a.raw.length);const r=t.at(-1);a.raw.length===1&&r!==void 0?r.raw+=`
`:t.push(a);continue}if(a=this.tokenizer.code(e)){e=e.substring(a.raw.length);const r=t.at(-1);r?.type==="paragraph"||r?.type==="text"?(r.raw+=`
`+a.raw,r.text+=`
`+a.text,this.inlineQueue.at(-1).src=r.text):t.push(a);continue}if(a=this.tokenizer.fences(e)){e=e.substring(a.raw.length),t.push(a);continue}if(a=this.tokenizer.heading(e)){e=e.substring(a.raw.length),t.push(a);continue}if(a=this.tokenizer.hr(e)){e=e.substring(a.raw.length),t.push(a);continue}if(a=this.tokenizer.blockquote(e)){e=e.substring(a.raw.length),t.push(a);continue}if(a=this.tokenizer.list(e)){e=e.substring(a.raw.length),t.push(a);continue}if(a=this.tokenizer.html(e)){e=e.substring(a.raw.length),t.push(a);continue}if(a=this.tokenizer.def(e)){e=e.substring(a.raw.length);const r=t.at(-1);r?.type==="paragraph"||r?.type==="text"?(r.raw+=`
`+a.raw,r.text+=`
`+a.raw,this.inlineQueue.at(-1).src=r.text):this.tokens.links[a.tag]||(this.tokens.links[a.tag]={href:a.href,title:a.title});continue}if(a=this.tokenizer.table(e)){e=e.substring(a.raw.length),t.push(a);continue}if(a=this.tokenizer.lheading(e)){e=e.substring(a.raw.length),t.push(a);continue}let s=e;if(this.options.extensions?.startBlock){let r=1/0;const o=e.slice(1);let c;this.options.extensions.startBlock.forEach(l=>{c=l.call({lexer:this},o),typeof c=="number"&&c>=0&&(r=Math.min(r,c))}),r<1/0&&r>=0&&(s=e.substring(0,r+1))}if(this.state.top&&(a=this.tokenizer.paragraph(s))){const r=t.at(-1);i&&r?.type==="paragraph"?(r.raw+=`
`+a.raw,r.text+=`
`+a.text,this.inlineQueue.pop(),this.inlineQueue.at(-1).src=r.text):t.push(a),i=s.length!==e.length,e=e.substring(a.raw.length);continue}if(a=this.tokenizer.text(e)){e=e.substring(a.raw.length);const r=t.at(-1);r?.type==="text"?(r.raw+=`
`+a.raw,r.text+=`
`+a.text,this.inlineQueue.pop(),this.inlineQueue.at(-1).src=r.text):t.push(a);continue}if(e){const r="Infinite loop on byte: "+e.charCodeAt(0);if(this.options.silent){console.error(r);break}else throw new Error(r)}}return this.state.top=!0,t}inline(e,t=[]){return this.inlineQueue.push({src:e,tokens:t}),t}inlineTokens(e,t=[]){let i=e,a=null;if(this.tokens.links){const o=Object.keys(this.tokens.links);if(o.length>0)for(;(a=this.tokenizer.rules.inline.reflinkSearch.exec(i))!=null;)o.includes(a[0].slice(a[0].lastIndexOf("[")+1,-1))&&(i=i.slice(0,a.index)+"["+"a".repeat(a[0].length-2)+"]"+i.slice(this.tokenizer.rules.inline.reflinkSearch.lastIndex))}for(;(a=this.tokenizer.rules.inline.anyPunctuation.exec(i))!=null;)i=i.slice(0,a.index)+"++"+i.slice(this.tokenizer.rules.inline.anyPunctuation.lastIndex);for(;(a=this.tokenizer.rules.inline.blockSkip.exec(i))!=null;)i=i.slice(0,a.index)+"["+"a".repeat(a[0].length-2)+"]"+i.slice(this.tokenizer.rules.inline.blockSkip.lastIndex);let s=!1,r="";for(;e;){s||(r=""),s=!1;let o;if(this.options.extensions?.inline?.some(l=>(o=l.call({lexer:this},e,t))?(e=e.substring(o.raw.length),t.push(o),!0):!1))continue;if(o=this.tokenizer.escape(e)){e=e.substring(o.raw.length),t.push(o);continue}if(o=this.tokenizer.tag(e)){e=e.substring(o.raw.length),t.push(o);continue}if(o=this.tokenizer.link(e)){e=e.substring(o.raw.length),t.push(o);continue}if(o=this.tokenizer.reflink(e,this.tokens.links)){e=e.substring(o.raw.length);const l=t.at(-1);o.type==="text"&&l?.type==="text"?(l.raw+=o.raw,l.text+=o.text):t.push(o);continue}if(o=this.tokenizer.emStrong(e,i,r)){e=e.substring(o.raw.length),t.push(o);continue}if(o=this.tokenizer.codespan(e)){e=e.substring(o.raw.length),t.push(o);continue}if(o=this.tokenizer.br(e)){e=e.substring(o.raw.length),t.push(o);continue}if(o=this.tokenizer.del(e)){e=e.substring(o.raw.length),t.push(o);continue}if(o=this.tokenizer.autolink(e)){e=e.substring(o.raw.length),t.push(o);continue}if(!this.state.inLink&&(o=this.tokenizer.url(e))){e=e.substring(o.raw.length),t.push(o);continue}let c=e;if(this.options.extensions?.startInline){let l=1/0;const d=e.slice(1);let m;this.options.extensions.startInline.forEach(h=>{m=h.call({lexer:this},d),typeof m=="number"&&m>=0&&(l=Math.min(l,m))}),l<1/0&&l>=0&&(c=e.substring(0,l+1))}if(o=this.tokenizer.inlineText(c)){e=e.substring(o.raw.length),o.raw.slice(-1)!=="_"&&(r=o.raw.slice(-1)),s=!0;const l=t.at(-1);l?.type==="text"?(l.raw+=o.raw,l.text+=o.text):t.push(o);continue}if(e){const l="Infinite loop on byte: "+e.charCodeAt(0);if(this.options.silent){console.error(l);break}else throw new Error(l)}}return t}},j=class{options;parser;constructor(n){this.options=n||x}space(n){return""}code({text:n,lang:e,escaped:t}){const i=(e||"").match(b.notSpaceStart)?.[0],a=n.replace(b.endingNewline,"")+`
`;return i?'<pre><code class="language-'+y(i)+'">'+(t?a:y(a,!0))+`</code></pre>
`:"<pre><code>"+(t?a:y(a,!0))+`</code></pre>
`}blockquote({tokens:n}){return`<blockquote>
${this.parser.parse(n)}</blockquote>
`}html({text:n}){return n}heading({tokens:n,depth:e}){return`<h${e}>${this.parser.parseInline(n)}</h${e}>
`}hr(n){return`<hr>
`}list(n){const e=n.ordered,t=n.start;let i="";for(let r=0;r<n.items.length;r++){const o=n.items[r];i+=this.listitem(o)}const a=e?"ol":"ul",s=e&&t!==1?' start="'+t+'"':"";return"<"+a+s+`>
`+i+"</"+a+`>
`}listitem(n){let e="";if(n.task){const t=this.checkbox({checked:!!n.checked});n.loose?n.tokens[0]?.type==="paragraph"?(n.tokens[0].text=t+" "+n.tokens[0].text,n.tokens[0].tokens&&n.tokens[0].tokens.length>0&&n.tokens[0].tokens[0].type==="text"&&(n.tokens[0].tokens[0].text=t+" "+y(n.tokens[0].tokens[0].text),n.tokens[0].tokens[0].escaped=!0)):n.tokens.unshift({type:"text",raw:t+" ",text:t+" ",escaped:!0}):e+=t+" "}return e+=this.parser.parse(n.tokens,!!n.loose),`<li>${e}</li>
`}checkbox({checked:n}){return"<input "+(n?'checked="" ':"")+'disabled="" type="checkbox">'}paragraph({tokens:n}){return`<p>${this.parser.parseInline(n)}</p>
`}table(n){let e="",t="";for(let a=0;a<n.header.length;a++)t+=this.tablecell(n.header[a]);e+=this.tablerow({text:t});let i="";for(let a=0;a<n.rows.length;a++){const s=n.rows[a];t="";for(let r=0;r<s.length;r++)t+=this.tablecell(s[r]);i+=this.tablerow({text:t})}return i&&(i=`<tbody>${i}</tbody>`),`<table>
<thead>
`+e+`</thead>
`+i+`</table>
`}tablerow({text:n}){return`<tr>
${n}</tr>
`}tablecell(n){const e=this.parser.parseInline(n.tokens),t=n.header?"th":"td";return(n.align?`<${t} align="${n.align}">`:`<${t}>`)+e+`</${t}>
`}strong({tokens:n}){return`<strong>${this.parser.parseInline(n)}</strong>`}em({tokens:n}){return`<em>${this.parser.parseInline(n)}</em>`}codespan({text:n}){return`<code>${y(n,!0)}</code>`}br(n){return"<br>"}del({tokens:n}){return`<del>${this.parser.parseInline(n)}</del>`}link({href:n,title:e,tokens:t}){const i=this.parser.parseInline(t),a=ae(n);if(a===null)return i;n=a;let s='<a href="'+n+'"';return e&&(s+=' title="'+y(e)+'"'),s+=">"+i+"</a>",s}image({href:n,title:e,text:t,tokens:i}){i&&(t=this.parser.parseInline(i,this.parser.textRenderer));const a=ae(n);if(a===null)return y(t);n=a;let s=`<img src="${n}" alt="${t}"`;return e&&(s+=` title="${y(e)}"`),s+=">",s}text(n){return"tokens"in n&&n.tokens?this.parser.parseInline(n.tokens):"escaped"in n&&n.escaped?n.text:y(n.text)}},X=class{strong({text:n}){return n}em({text:n}){return n}codespan({text:n}){return n}del({text:n}){return n}html({text:n}){return n}text({text:n}){return n}link({text:n}){return""+n}image({text:n}){return""+n}br(){return""}},k=class W{options;renderer;textRenderer;constructor(e){this.options=e||x,this.options.renderer=this.options.renderer||new j,this.renderer=this.options.renderer,this.renderer.options=this.options,this.renderer.parser=this,this.textRenderer=new X}static parse(e,t){return new W(t).parse(e)}static parseInline(e,t){return new W(t).parseInline(e)}parse(e,t=!0){let i="";for(let a=0;a<e.length;a++){const s=e[a];if(this.options.extensions?.renderers?.[s.type]){const o=s,c=this.options.extensions.renderers[o.type].call({parser:this},o);if(c!==!1||!["space","hr","heading","code","table","blockquote","list","html","paragraph","text"].includes(o.type)){i+=c||"";continue}}const r=s;switch(r.type){case"space":{i+=this.renderer.space(r);continue}case"hr":{i+=this.renderer.hr(r);continue}case"heading":{i+=this.renderer.heading(r);continue}case"code":{i+=this.renderer.code(r);continue}case"table":{i+=this.renderer.table(r);continue}case"blockquote":{i+=this.renderer.blockquote(r);continue}case"list":{i+=this.renderer.list(r);continue}case"html":{i+=this.renderer.html(r);continue}case"paragraph":{i+=this.renderer.paragraph(r);continue}case"text":{let o=r,c=this.renderer.text(o);for(;a+1<e.length&&e[a+1].type==="text";)o=e[++a],c+=`
`+this.renderer.text(o);t?i+=this.renderer.paragraph({type:"paragraph",raw:c,text:c,tokens:[{type:"text",raw:c,text:c,escaped:!0}]}):i+=c;continue}default:{const o='Token with "'+r.type+'" type was not found.';if(this.options.silent)return console.error(o),"";throw new Error(o)}}}return i}parseInline(e,t=this.renderer){let i="";for(let a=0;a<e.length;a++){const s=e[a];if(this.options.extensions?.renderers?.[s.type]){const o=this.options.extensions.renderers[s.type].call({parser:this},s);if(o!==!1||!["escape","html","link","image","strong","em","codespan","br","del","text"].includes(s.type)){i+=o||"";continue}}const r=s;switch(r.type){case"escape":{i+=t.text(r);break}case"html":{i+=t.html(r);break}case"link":{i+=t.link(r);break}case"image":{i+=t.image(r);break}case"strong":{i+=t.strong(r);break}case"em":{i+=t.em(r);break}case"codespan":{i+=t.codespan(r);break}case"br":{i+=t.br(r);break}case"del":{i+=t.del(r);break}case"text":{i+=t.text(r);break}default:{const o='Token with "'+r.type+'" type was not found.';if(this.options.silent)return console.error(o),"";throw new Error(o)}}}return i}},L=class{options;block;constructor(n){this.options=n||x}static passThroughHooks=new Set(["preprocess","postprocess","processAllTokens"]);preprocess(n){return n}postprocess(n){return n}processAllTokens(n){return n}provideLexer(){return this.block?w.lex:w.lexInline}provideParser(){return this.block?k.parse:k.parseInline}},rt=class{defaults=U();options=this.setOptions;parse=this.parseMarkdown(!0);parseInline=this.parseMarkdown(!1);Parser=k;Renderer=j;TextRenderer=X;Lexer=w;Tokenizer=F;Hooks=L;constructor(...n){this.use(...n)}walkTokens(n,e){let t=[];for(const i of n)switch(t=t.concat(e.call(this,i)),i.type){case"table":{const a=i;for(const s of a.header)t=t.concat(this.walkTokens(s.tokens,e));for(const s of a.rows)for(const r of s)t=t.concat(this.walkTokens(r.tokens,e));break}case"list":{const a=i;t=t.concat(this.walkTokens(a.items,e));break}default:{const a=i;this.defaults.extensions?.childTokens?.[a.type]?this.defaults.extensions.childTokens[a.type].forEach(s=>{const r=a[s].flat(1/0);t=t.concat(this.walkTokens(r,e))}):a.tokens&&(t=t.concat(this.walkTokens(a.tokens,e)))}}return t}use(...n){const e=this.defaults.extensions||{renderers:{},childTokens:{}};return n.forEach(t=>{const i={...t};if(i.async=this.defaults.async||i.async||!1,t.extensions&&(t.extensions.forEach(a=>{if(!a.name)throw new Error("extension name required");if("renderer"in a){const s=e.renderers[a.name];s?e.renderers[a.name]=function(...r){let o=a.renderer.apply(this,r);return o===!1&&(o=s.apply(this,r)),o}:e.renderers[a.name]=a.renderer}if("tokenizer"in a){if(!a.level||a.level!=="block"&&a.level!=="inline")throw new Error("extension level must be 'block' or 'inline'");const s=e[a.level];s?s.unshift(a.tokenizer):e[a.level]=[a.tokenizer],a.start&&(a.level==="block"?e.startBlock?e.startBlock.push(a.start):e.startBlock=[a.start]:a.level==="inline"&&(e.startInline?e.startInline.push(a.start):e.startInline=[a.start]))}"childTokens"in a&&a.childTokens&&(e.childTokens[a.name]=a.childTokens)}),i.extensions=e),t.renderer){const a=this.defaults.renderer||new j(this.defaults);for(const s in t.renderer){if(!(s in a))throw new Error(`renderer '${s}' does not exist`);if(["options","parser"].includes(s))continue;const r=s,o=t.renderer[r],c=a[r];a[r]=(...l)=>{let d=o.apply(a,l);return d===!1&&(d=c.apply(a,l)),d||""}}i.renderer=a}if(t.tokenizer){const a=this.defaults.tokenizer||new F(this.defaults);for(const s in t.tokenizer){if(!(s in a))throw new Error(`tokenizer '${s}' does not exist`);if(["options","rules","lexer"].includes(s))continue;const r=s,o=t.tokenizer[r],c=a[r];a[r]=(...l)=>{let d=o.apply(a,l);return d===!1&&(d=c.apply(a,l)),d}}i.tokenizer=a}if(t.hooks){const a=this.defaults.hooks||new L;for(const s in t.hooks){if(!(s in a))throw new Error(`hook '${s}' does not exist`);if(["options","block"].includes(s))continue;const r=s,o=t.hooks[r],c=a[r];L.passThroughHooks.has(s)?a[r]=l=>{if(this.defaults.async)return Promise.resolve(o.call(a,l)).then(m=>c.call(a,m));const d=o.call(a,l);return c.call(a,d)}:a[r]=(...l)=>{let d=o.apply(a,l);return d===!1&&(d=c.apply(a,l)),d}}i.hooks=a}if(t.walkTokens){const a=this.defaults.walkTokens,s=t.walkTokens;i.walkTokens=function(r){let o=[];return o.push(s.call(this,r)),a&&(o=o.concat(a.call(this,r))),o}}this.defaults={...this.defaults,...i}}),this}setOptions(n){return this.defaults={...this.defaults,...n},this}lexer(n,e){return w.lex(n,e??this.defaults)}parser(n,e){return k.parse(n,e??this.defaults)}parseMarkdown(n){return(t,i)=>{const a={...i},s={...this.defaults,...a},r=this.onError(!!s.silent,!!s.async);if(this.defaults.async===!0&&a.async===!1)return r(new Error("marked(): The async option was set to true by an extension. Remove async: false from the parse options object to return a Promise."));if(typeof t>"u"||t===null)return r(new Error("marked(): input parameter is undefined or null"));if(typeof t!="string")return r(new Error("marked(): input parameter is of type "+Object.prototype.toString.call(t)+", string expected"));s.hooks&&(s.hooks.options=s,s.hooks.block=n);const o=s.hooks?s.hooks.provideLexer():n?w.lex:w.lexInline,c=s.hooks?s.hooks.provideParser():n?k.parse:k.parseInline;if(s.async)return Promise.resolve(s.hooks?s.hooks.preprocess(t):t).then(l=>o(l,s)).then(l=>s.hooks?s.hooks.processAllTokens(l):l).then(l=>s.walkTokens?Promise.all(this.walkTokens(l,s.walkTokens)).then(()=>l):l).then(l=>c(l,s)).then(l=>s.hooks?s.hooks.postprocess(l):l).catch(r);try{s.hooks&&(t=s.hooks.preprocess(t));let l=o(t,s);s.hooks&&(l=s.hooks.processAllTokens(l)),s.walkTokens&&this.walkTokens(l,s.walkTokens);let d=c(l,s);return s.hooks&&(d=s.hooks.postprocess(d)),d}catch(l){return r(l)}}}onError(n,e){return t=>{if(t.message+=`
Please report this to https://github.com/markedjs/marked.`,n){const i="<p>An error occurred:</p><pre>"+y(t.message+"",!0)+"</pre>";return e?Promise.resolve(i):i}if(e)return Promise.reject(t);throw t}}},S=new rt;function p(n,e){return S.parse(n,e)}p.options=p.setOptions=function(n){return S.setOptions(n),p.defaults=S.defaults,oe(p.defaults),p};p.getDefaults=U;p.defaults=x;p.use=function(...n){return S.use(...n),p.defaults=S.defaults,oe(p.defaults),p};p.walkTokens=function(n,e){return S.walkTokens(n,e)};p.parseInline=S.parseInline;p.Parser=k;p.parser=k.parse;p.Renderer=j;p.TextRenderer=X;p.Lexer=w;p.lexer=w.lex;p.Tokenizer=F;p.Hooks=L;p.parse=p;p.options;p.setOptions;p.use;p.walkTokens;p.parseInline;k.parse;w.lex;const N=[{id:"start",title:"Getting started"},{id:"packaging",title:"Packaging"},{id:"compatibility",title:"Compatibility"},{id:"architecture",title:"Architecture"},{id:"api",title:"API reference"}],ot=Object.assign({"../docs/api.md":we,"../docs/architecture.md":ke,"../docs/compatibility.md":Se,"../docs/packaging.md":xe,"../docs/start.md":Te});function lt(n){return n.toLowerCase().replace(/<[^>]+>/g,"").replace(/[^\p{L}\p{N}\s-]/gu,"").trim().replace(/\s+/g,"-")}function ve(n,e=""){return`?page=${n}${e?`#${e}`:""}`}function ct(n){const e=new Map;for(const t of n.querySelectorAll("h1, h2, h3, h4")){const i=lt(t.textContent??""),a=e.get(i)??0;e.set(i,a+1),t.id=a?`${i}-${a}`:i}}function dt(n){for(const e of n.querySelectorAll("a[href]")){const t=e.getAttribute("href").match(/^([\w-]+)\.md(?:#(.*))?$/);t&&(e.href=ve(t[1],t[2]))}}function ht(n){for(const e of n.querySelectorAll("table")){const t=document.createElement("div");t.className="table",e.replaceWith(t),t.append(e)}}function re(n,e){const t=document.createElement("li"),i=document.createElement("a");return i.href=n,i.textContent=e,t.append(i),t}function ut(n,e){const t=document.getElementById("pages");for(const i of N){const a=re(ve(i.id),i.title);if(i===n){a.firstElementChild.setAttribute("aria-current","page");const s=document.createElement("ul");for(const r of e.querySelectorAll("h2"))s.append(re(`#${r.id}`,r.textContent));a.append(s)}t.append(a)}}function pt(){const n=new URLSearchParams(location.search).get("page"),e=N.find(i=>i.id===n)??N[0],t=document.getElementById("doc");t.innerHTML=p.parse(ot[`../docs/${e.id}.md`]??"",{async:!1}),document.title=`${e.title} · Flagon docs`,ct(t),dt(t),ht(t),ut(e,t),location.hash&&document.getElementById(decodeURIComponent(location.hash.slice(1)))?.scrollIntoView()}pt();
//# sourceMappingURL=docs-Dv7M3rfp.js.map
