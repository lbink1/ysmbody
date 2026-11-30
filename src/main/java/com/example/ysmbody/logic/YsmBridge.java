package com.example.ysmbody.logic;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Method;
import java.util.Optional;

public class YsmBridge {
    private static Class<?> ysmCapClass;
    private static Method getOptionalMethod;
    private static Method getModelIdMethod;
    private static Method getTextureIdMethod;
    private static Method setModelAndTexMethod;
    private static Method syncToClientMethod;
    private static boolean initialized = false;

    private static void init() {
        if (initialized) return;
        initialized = true;
        try {
            // YSM 2.6.5 Player Model Attachment class
            ysmCapClass = Class.forName("com.elfmcys.yesstevemodel.O0o0OoOOooOo0O0OOoo0Oo00");
            getOptionalMethod = ysmCapClass.getMethod("oOoo00O0o0oO0o0oO00OO0O0", Player.class);
            getModelIdMethod = ysmCapClass.getMethod("oOoo00O0o0oO0o0oO00OO0O0");
            getTextureIdMethod = ysmCapClass.getMethod("OO000o0ooOooooOOOOO0Ooo0");
            setModelAndTexMethod = ysmCapClass.getMethod("oOo0OO0O0o000OO0O000oo0o", String.class, String.class);
            syncToClientMethod = ysmCapClass.getMethod("oOoo00O0o0oO0o0oO00OO0O0", boolean.class);
        } catch (Throwable ignored) {
        }
    }

    public static String getCurrentYsmModelId(Player player) {
        init();
        if (getOptionalMethod != null && getModelIdMethod != null) {
            try {
                Optional<?> opt = (Optional<?>) getOptionalMethod.invoke(null, player);
                if (opt != null && opt.isPresent()) {
                    Object cap = opt.get();
                    String id = (String) getModelIdMethod.invoke(cap);
                    return id == null ? "" : id;
                }
            } catch (Throwable ignored) {
            }
        }
        return "";
    }

    public static String getCurrentYsmTextureId(Player player) {
        init();
        if (getOptionalMethod != null && getTextureIdMethod != null) {
            try {
                Optional<?> opt = (Optional<?>) getOptionalMethod.invoke(null, player);
                if (opt != null && opt.isPresent()) {
                    Object cap = opt.get();
                    String tex = (String) getTextureIdMethod.invoke(cap);
                    return (tex == null || tex.isBlank()) ? "-" : tex;
                }
            } catch (Throwable ignored) {
            }
        }
        return "-";
    }

    public static void applyModelToPlayer(ServerPlayer player, String modelId, String textureId) {
        if (modelId == null || modelId.isBlank()) return;
        String tex = (textureId == null || textureId.isBlank()) ? "-" : textureId;

        init();
        boolean appliedViaReflection = false;
        if (getOptionalMethod != null && setModelAndTexMethod != null && syncToClientMethod != null) {
            try {
                Optional<?> opt = (Optional<?>) getOptionalMethod.invoke(null, player);
                if (opt != null && opt.isPresent()) {
                    Object cap = opt.get();
                    if ("-".equals(tex)) {
                        String existingTex = (String) getTextureIdMethod.invoke(cap);
                        setModelAndTexMethod.invoke(cap, modelId, existingTex == null ? "" : existingTex);
                    } else {
                        setModelAndTexMethod.invoke(cap, modelId, tex);
                    }
                    syncToClientMethod.invoke(cap, true);
                    appliedViaReflection = true;
                }
            } catch (Throwable ignored) {
            }
        }

        // Always also run YSM's exact 4-argument command: /ysm model set <targets> <model_id> <texture_id> <ignore_auth>
        String safeModel = modelId.contains(" ") ? "\"" + modelId + "\"" : modelId;
        String safeTex = tex.contains(" ") ? "\"" + tex + "\"" : tex;
        String cmd = "ysm model set " + player.getGameProfile().getName() + " " + safeModel + " " + safeTex + " true";
        player.server.getCommands().performPrefixedCommand(
                player.server.createCommandSourceStack().withSuppressedOutput().withPermission(4),
                cmd
        );
    }
}
