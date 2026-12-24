package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

/**
 * The keys every kit shares: a tap or a hold of attack, and five ability keys. They go to whichever kit
 * is {@link ClientKit#commanding} at the time, so a new spell needs no keys of its own.
 */
public final class SpellKeys {
    /** Ticks the button must stay down to count as held. */
    private static final int HELD = 7;
    private static final KeyMapping[] ABILITY = {key(1, GLFW.GLFW_KEY_G), key(2, GLFW.GLFW_KEY_H),
            key(3, GLFW.GLFW_KEY_Z), key(4, GLFW.GLFW_KEY_X), key(5, GLFW.GLFW_KEY_B)};

    private static ClientKit pressing;
    private static boolean sent;
    private static int down;

    private static KeyMapping key(int number, int code) {
        return new KeyMapping("key.atherium.spell_ability_" + number, InputConstants.Type.KEYSYM, code,
                "key.categories.atherium");
    }

    /** How the key for the i-th ability is shown. */
    static KeyMapping ability(int i) {
        return ABILITY[i];
    }

    static void register(RegisterKeyMappingsEvent event) {
        for (KeyMapping key : ABILITY) {
            event.register(key);
        }
    }

    /** While a kit commands, the attack button is its own and swings nothing. */
    static void attack(InputEvent.InteractionKeyMappingTriggered event) {
        var player = Minecraft.getInstance().player;
        ClientKit kit = player == null || !event.isAttack() || Cutscene.filming() ? null : ClientKits.commanding(player);
        if (kit == null) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        if (pressing == null) {
            pressing = kit;
            sent = false;
            down = 0;
        }
    }

    static void tick(Minecraft mc) {
        if (pressing != null) {
            if (!mc.options.keyAttack.isDown()) {
                if (!sent) {
                    pressing.attack(false);
                }
                pressing = null;
            } else if (++down >= HELD && !sent) {
                pressing.attack(true);
                sent = true;
            }
        }
        for (int i = 0; i < ABILITY.length; i++) {
            while (ABILITY[i].consumeClick()) {
                ClientKit kit = ClientKits.commanding(mc.player);
                if (kit != null) {
                    kit.ability(i);
                } else {
                    ClientKits.refused(mc.player);
                }
            }
        }
    }

    private SpellKeys() {}
}
