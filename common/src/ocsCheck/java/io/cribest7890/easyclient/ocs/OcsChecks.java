package io.cribest7890.easyclient.ocs;

import io.cribest7890.easyclient.api.event.KeyInputEvent;

public final class OcsChecks {
    public static void main(String[] args) {
        OcsEngine engine = new OcsEngine(null, null);
        for (String op : new String[]{"key_down", "key_up"}) {
            var rule = engine.parse("keys", "on key if " + op + " 72 then cancel").rules().getFirst();
            for (int action = 0; action <= 2; action++) {
                for (int key : new int[]{71, 72}) {
                    var event = new KeyInputEvent(key, 0, action, 0);
                    boolean expected = key == 72 && action == (op.equals("key_up") ? 0 : 1);
                    if (rule.conditions().getFirst().test(event, null) != expected) throw new AssertionError(op);
                }
            }
        }
        engine.parse("syntax", "on tick then log \"# inside a string\" // outside\non tick if air < 100 and not burning then display_hud_text low\non tick if saturation <= 2 then log hungry");
        try {
            engine.parse("bad", "on tick if always and then log bad");
            throw new AssertionError("Accepted trailing and");
        } catch (IllegalArgumentException ex) {
            if (!ex.getMessage().contains("after 'and'")) throw ex;
        }
        System.out.println("OCS syntax and key press/release/repeat checks passed");
    }
}
