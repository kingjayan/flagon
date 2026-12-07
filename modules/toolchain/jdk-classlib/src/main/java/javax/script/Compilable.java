package javax.script;

public interface Compilable {
    CompiledScript compile(String script) throws ScriptException;
}
