package javax.script;

import java.util.List;

// no engines, as on any jdk since nashorn left
public class ScriptEngineManager {
    private final Bindings global = new SimpleBindings();

    public ScriptEngineManager() {
    }

    public ScriptEngineManager(ClassLoader loader) {
    }

    public ScriptEngine getEngineByName(String name) {
        return null;
    }

    public ScriptEngine getEngineByExtension(String extension) {
        return null;
    }

    public ScriptEngine getEngineByMimeType(String type) {
        return null;
    }

    public List<ScriptEngineFactory> getEngineFactories() {
        return List.of();
    }

    public Bindings getBindings() {
        return global;
    }

    public void put(String key, Object value) {
        global.put(key, value);
    }

    public Object get(String key) {
        return global.get(key);
    }
}
