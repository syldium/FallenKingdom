package fr.devsylone.fallenkingdom.commands.brigadier;

import com.mojang.brigadier.arguments.ArgumentType;
import fr.devsylone.fallenkingdom.utils.NMSUtils;

public interface MinecraftArgumentType {

    MinecraftArgumentType INSTANCE = Provider.INSTANCE;

    ArgumentType<?> blockState();

    ArgumentType<?> resourceLocation();

    ArgumentType<?> entity(boolean singleResult, boolean playersOnly);

    class Provider {
        static final MinecraftArgumentType INSTANCE = create();

        static MinecraftArgumentType create() {
            if (NMSUtils.nmsOptionalClass("commands.arguments", "SerializableArgument").isPresent()) {
                return new SerializableMinecraftArgumentType();
            }
            return new LegacyMinecraftArgumentType();
        }
    }
}
