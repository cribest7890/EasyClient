package io.cribest7890.easyclient.ui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

final class KeybindConflicts {
    // A null target denotes a read-only Minecraft control.
    record Action<T>(String name, T target) {}
    record Group<T>(int key, List<Action<T>> actions) {}

    static final class Index<T> {
        private final Map<Integer, List<Action<T>>> byKey = new LinkedHashMap<>();

        void addClient(int key, String name, T target) {
            if (key > 0) byKey.computeIfAbsent(key, ignored -> new ArrayList<>()).add(new Action<>(name, target));
        }

        // Only look up game controls for keys actually used by EasyClient.
        List<Group<T>> groups(IntFunction<List<String>> gameControls) {
            List<Group<T>> result = new ArrayList<>();
            byKey.forEach((key, clientActions) -> {
                List<Action<T>> actions = new ArrayList<>(clientActions);
                for (String name : gameControls.apply(key)) actions.add(new Action<>(name, null));
                if (actions.size() > 1) result.add(new Group<>(key, List.copyOf(actions)));
            });
            return result;
        }
    }
}
