package fr.devsylone.fallenkingdom.commands.brigadier;

import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import fr.devsylone.fallenkingdom.utils.NMSUtils;
import fr.devsylone.fallenkingdom.version.tracker.InternalRegistry;
import org.bukkit.NamespacedKey;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public final class SerializableMinecraftArgumentType implements MinecraftArgumentType {

    private static final Class<?> SERIALIZABLE_ARGUMENT;
    private static final InternalRegistry<Object> ARGUMENT_TYPE_REGISTRY;
    private static final Method CODEC;
    private static final Method TO_BRIGADIER;

    static {
        try {
            SERIALIZABLE_ARGUMENT = NMSUtils.nmsClass("commands.arguments", "SerializableArgument");
            ARGUMENT_TYPE_REGISTRY = new InternalRegistry<>(NamespacedKey.minecraft("command_argument_type"));
            final Object sample = ARGUMENT_TYPE_REGISTRY.get(NamespacedKey.minecraft("entity"));
            if (sample == null) {
                throw new IllegalStateException("Could not find the entity serializable argument type");
            }
            CODEC = sample.getClass().getMethod("codec");
            TO_BRIGADIER = SERIALIZABLE_ARGUMENT.getMethod("toBrigadier");
        } catch (ReflectiveOperationException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    @Override
    public ArgumentType<?> blockState() {
        return construct("block_state", new JsonObject());
    }

    @Override
    public ArgumentType<?> resourceLocation() {
        return construct("resource_location", new JsonObject());
    }

    @Override
    public ArgumentType<?> entity(boolean singleResult, boolean playersOnly) {
        final JsonObject properties = new JsonObject();
        properties.addProperty("single_result", singleResult);
        properties.addProperty("players_only", playersOnly);
        return construct("entity", properties);
    }

    private static ArgumentType<?> construct(String key, JsonObject properties) {
        final NamespacedKey identifier = NamespacedKey.minecraft(key);
        try {
            final Object registeredType = ARGUMENT_TYPE_REGISTRY.get(identifier);
            if (registeredType == null) {
                throw new IllegalArgumentException("Unknown serializable argument type: " + identifier);
            }
            final MapCodec<?> mapCodec = (MapCodec<?>) CODEC.invoke(registeredType);
            final Object decodedArgument = mapCodec.codec()
                    .parse(JsonOps.INSTANCE, properties)
                    .getOrThrow(message -> new IllegalArgumentException(
                            "Could not decode properties for " + identifier + ": " + message));
            return (ArgumentType<?>) TO_BRIGADIER.invoke(decodedArgument);
        } catch (InvocationTargetException | IllegalAccessException e) {
            throw new IllegalStateException("Could not construct serializable argument type " + identifier, e);
        }
    }
}
