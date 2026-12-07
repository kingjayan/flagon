package javax.script;

public abstract class CompiledScript {
    public abstract Object eval(Bindings bindings) throws ScriptException;

    public abstract ScriptEngine getEngine();
}
