package javax.script;

import java.util.List;

public interface ScriptEngineFactory {
    String getEngineName();

    String getEngineVersion();

    String getLanguageName();

    String getLanguageVersion();

    List<String> getNames();

    Object getParameter(String key);

    ScriptEngine getScriptEngine();
}
