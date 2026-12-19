package client.aura;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.text.Text;

import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/** Friends are never targeted by KillAura. Commands: /aura friend add|remove <name>, /aura friend list */
public class Friends {
    private static final Set<String> friends = new TreeSet<>();

    public static boolean isFriend(String name) { return friends.contains(name.toLowerCase(Locale.ROOT)); }

    public static void init() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("aura").then(ClientCommandManager.literal("friend")
                .then(ClientCommandManager.literal("add").then(ClientCommandManager.argument("name", StringArgumentType.word())
                    .executes(c -> {
                        String n = StringArgumentType.getString(c, "name");
                        friends.add(n.toLowerCase(Locale.ROOT));
                        c.getSource().sendFeedback(Text.literal("Friend added: " + n));
                        return 1;
                    })))
                .then(ClientCommandManager.literal("remove").then(ClientCommandManager.argument("name", StringArgumentType.word())
                    .executes(c -> {
                        String n = StringArgumentType.getString(c, "name");
                        friends.remove(n.toLowerCase(Locale.ROOT));
                        c.getSource().sendFeedback(Text.literal("Friend removed: " + n));
                        return 1;
                    })))
                .then(ClientCommandManager.literal("list").executes(c -> {
                    c.getSource().sendFeedback(Text.literal("Friends: " + (friends.isEmpty() ? "none" : String.join(", ", friends))));
                    return 1;
                })))));
    }
}
