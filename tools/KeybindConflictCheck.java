package io.cribest7890.easyclient.ui;

import io.cribest7890.easyclient.api.setting.KeybindSetting;
import java.util.List;
import java.util.Map;

// Headless regression check: run with assertions enabled and common classes + Gson on the classpath.
public class KeybindConflictCheck {
    private static List<KeybindConflicts.Group<KeybindSetting>> scan(KeybindSetting... settings) {
        var index = new KeybindConflicts.Index<KeybindSetting>();
        for (var key : settings) index.addClient(key.get(), key.name(), key);
        var game = Map.of(32, List.of("Jump"), 65, List.of("Left", "Other game action"));
        return index.groups(code -> game.getOrDefault(code, List.of()));
    }

    public static void main(String[] args) {
        var a = new KeybindSetting("First action", "", 70);
        var b = new KeybindSetting("Second action", "", 70);
        var c = new KeybindSetting("Unassigned", "", -1);
        var d = new KeybindSetting("Also unassigned", "", -1);
        var duplicate = scan(a, b, c, d).getFirst();
        assert duplicate.key() == 70 && duplicate.actions().size() == 2;
        assert duplicate.actions().getFirst().target() == a;
        assert duplicate.actions().getLast().name().equals("Second action");
        duplicate.actions().getFirst().target().set(32);
        var mixed = scan(a, b, c, d);
        assert mixed.size() == 1 && mixed.getFirst().key() == 32;
        assert mixed.getFirst().actions().getLast().equals(new KeybindConflicts.Action<>("Jump", null));
        c.fromJson(a.toJson());
        assert scan(a, b, c, d).getFirst().actions().size() == 3;
        a.set(-1);
        c.fromJson(a.toJson());
        assert scan(a, b, c, d).isEmpty();
        System.out.println("Keybind conflict checks passed");
    }
}
