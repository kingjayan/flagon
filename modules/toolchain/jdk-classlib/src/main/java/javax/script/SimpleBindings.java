package javax.script;

import java.util.HashMap;
import java.util.Map;

public class SimpleBindings extends HashMap<String, Object> implements Bindings {

    public SimpleBindings() {
    }

    public SimpleBindings(Map<String, Object> initial) {
        super(initial);
    }

    @Override
    public Object put(String name, Object value) {
        return super.put(name, value);
    }
}
