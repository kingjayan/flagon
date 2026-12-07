package javax.script;

import java.io.Reader;

public interface ScriptEngine {
    Object eval(String script) throws ScriptException;

    Object eval(String script, Bindings bindings) throws ScriptException;

    Object eval(Reader script) throws ScriptException;

    void put(String key, Object value);

    Object get(String key);

    Bindings createBindings();

    ScriptEngineFactory getFactory();
}
