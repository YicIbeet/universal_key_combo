import org.ibeet.universalkeycombo.client.KeyComboRules;

/**
 * Pure-Java truth table for the combo rules. Compiled and run by
 * tools/test_offline.py with JDK 17; no Minecraft classes are needed.
 */
public final class KeyComboRulesSelfTest {

    private static int passed;
    private static int total;

    private KeyComboRulesSelfTest() {
    }

    public static void main(String[] args) {
        check("left shift is standard", KeyComboRules.isStandardModifierCode(340));
        check("left control is standard", KeyComboRules.isStandardModifierCode(341));
        check("left alt is standard", KeyComboRules.isStandardModifierCode(342));
        check("right shift is standard", KeyComboRules.isStandardModifierCode(344));
        check("right control is standard", KeyComboRules.isStandardModifierCode(345));
        check("right alt is standard", KeyComboRules.isStandardModifierCode(346));
        check("J is not standard", !KeyComboRules.isStandardModifierCode(74));
        check("standard key cannot be custom modifier", !KeyComboRules.isUsableCustomModifierCode(340));
        check("J can be a custom modifier", KeyComboRules.isUsableCustomModifierCode(74));
        check("space can be a custom modifier", KeyComboRules.isUsableCustomModifierCode(32));
        check("mouse button cannot be a modifier", !KeyComboRules.isUsableCustomModifierCode(2));
        check("unknown key cannot be a modifier", !KeyComboRules.isUsableCustomModifierCode(-1));

        check("main key is not its own modifier",
                select(74, new int[]{74}, new boolean[]{true}, new boolean[]{true}) == -1);
        check("single held registered modifier wins",
                select(75, new int[]{74}, new boolean[]{true}, new boolean[]{true}) == 74);
        check("most recent held modifier wins",
                select(76, new int[]{74, 75}, new boolean[]{true, true}, new boolean[]{true, true}) == 75);
        check("unregistered newer key is ignored",
                select(75, new int[]{74, 87}, new boolean[]{true, true}, new boolean[]{true, false}) == 74);
        check("released modifier is ignored",
                select(76, new int[]{74, 75}, new boolean[]{true, false}, new boolean[]{true, true}) == 74);
        check("standard modifier is ignored by custom selection",
                select(76, new int[]{340}, new boolean[]{true}, new boolean[]{true}) == -1);
        check("empty press list", select(76, new int[0], new boolean[0], new boolean[0]) == -1);
        check("mismatched arrays",
                KeyComboRules.selectCustomModifier(76, new int[]{74}, new boolean[0], new boolean[]{true}) == -1);
        check("null arrays",
                KeyComboRules.selectCustomModifier(76, null, new boolean[0], new boolean[0]) == -1);

        String[] split = KeyComboRules.splitStoredValue("key.keyboard.k:key.keyboard.j");
        check("split custom value", split != null && split.length == 2
                && split[0].equals("key.keyboard.k") && split[1].equals("key.keyboard.j"));
        String[] standard = KeyComboRules.splitStoredValue("key.keyboard.k:CONTROL");
        check("split standard value", standard != null && standard.length == 2
                && standard[0].equals("key.keyboard.k") && standard[1].equals("CONTROL"));
        check("no colon is not a combo", KeyComboRules.splitStoredValue("key.keyboard.k") == null);
        check("more than one colon is invalid",
                KeyComboRules.splitStoredValue("key.keyboard.k:key.keyboard.j:x") == null);
        check("leading colon is invalid", KeyComboRules.splitStoredValue(":key.keyboard.j") == null);
        check("trailing colon is invalid", KeyComboRules.splitStoredValue("key.keyboard.k:") == null);
        check("build stored value",
                KeyComboRules.buildStoredValue("key.keyboard.k", "key.keyboard.j")
                        .equals("key.keyboard.k:key.keyboard.j"));
        check("standard tokens", KeyComboRules.isStandardModifierToken("CONTROL")
                && KeyComboRules.isStandardModifierToken("SHIFT")
                && KeyComboRules.isStandardModifierToken("ALT")
                && KeyComboRules.isStandardModifierToken("NONE"));
        check("key name is not a standard token", !KeyComboRules.isStandardModifierToken("key.keyboard.j"));

        System.out.printf("%d/%d PASS%n", passed, total);
        if (passed != total) {
            System.exit(1);
        }
    }

    private static int select(int mainKey, int[] pressed, boolean[] down, boolean[] registered) {
        return KeyComboRules.selectCustomModifier(mainKey, pressed, down, registered);
    }

    private static void check(String name, boolean condition) {
        total++;
        if (condition) {
            passed++;
        } else {
            System.out.println("FAIL " + name);
        }
    }
}
