package dev.vexcontrol.compat;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/**
 * Every Minecraft-version-sensitive call lives here (1.21.9+ changed input and window APIs).
 * If a Minecraft update breaks compilation, fix it in this one file.
 */
public final class Mc {
    private Mc() {}

    public static MinecraftClient client() { return MinecraftClient.getInstance(); }

    /** Sends a chat command WITHOUT the leading slash. Returns false if not in a world. */
    public static boolean sendCommand(String commandWithoutSlash) {
        ClientPlayNetworkHandler h = client().getNetworkHandler();
        if (h == null) return false;
        h.sendChatCommand(commandWithoutSlash);
        return true;
    }

    /** Raw physical key state for custom (non-vanilla-registered) bindings. */
    public static boolean isDown(int glfwKey) {
        return InputUtil.isKeyPressed(client().getWindow(), glfwKey); // 1.21.9+: takes Window
    }

    public static String keyName(int glfwKey) {
        if (glfwKey == GLFW.GLFW_KEY_UNKNOWN) return "NONE";
        return InputUtil.Type.KEYSYM.createFromCode(glfwKey).getLocalizedText().getString();
    }

    public static boolean modLoaded(String id) { return FabricLoader.getInstance().isModLoaded(id); }
    public static String modVersion(String id) {
        return FabricLoader.getInstance().getModContainer(id)
            .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse(null);
    }
    public static java.nio.file.Path configDir() { return FabricLoader.getInstance().getConfigDir(); }

    // ---- Open-UI key (registered as a real vanilla keybind so it shows in Controls) ----
    private static net.minecraft.client.option.KeyBinding openKey;

    public static void registerOpenKey() {
        openKey = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(
            new net.minecraft.client.option.KeyBinding(
                "key.vexbotcontrol.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J,
                net.minecraft.client.option.KeyBinding.Category.create(
                    net.minecraft.util.Identifier.of("vexbotcontrol", "main"))));
    }

    public static boolean openKeyConsumePress() { return openKey != null && openKey.wasPressed(); }

    /** Name of a vanilla/other-mod keybind already using this key, or null. */
    public static String vanillaConflict(int glfwKey) {
        String t = InputUtil.Type.KEYSYM.createFromCode(glfwKey).getTranslationKey();
        for (net.minecraft.client.option.KeyBinding kb : client().options.allKeys) {
            if (kb != openKey && kb.getBoundKeyTranslationKey().equals(t)) return net.minecraft.client.resource.language.I18n.translate(kb.getId());
        }
        if (openKey != null && openKey.getBoundKeyTranslationKey().equals(t)) return "VexBot Control (open menu)";
        return null;
    }

    public static java.util.List<String> onlinePlayerNames() {
        ClientPlayNetworkHandler h = client().getNetworkHandler();
        java.util.List<String> out = new java.util.ArrayList<>();
        if (h != null) for (var e : h.getPlayerList()) out.add(e.getProfile().name());
        java.util.Collections.sort(out, String.CASE_INSENSITIVE_ORDER);
        return out;
    }

    public static String selfName() { return client().player == null ? "" : client().player.getName().getString(); }
    public static void chat(String msg) { if (client().player != null) client().player.sendMessage(net.minecraft.text.Text.literal("[VexControl] " + msg), false); }

    // ---- UI helpers (all version-sensitive: fix here if Minecraft changes them) ----
    public static void click() {
        client().getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(net.minecraft.sound.SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    public static void copy(String s) { client().keyboard.setClipboard(s); }

    /** Registers a 32x32 head image as a texture. Constructor is found by reflection (signature changed across versions). */
    public static net.minecraft.util.Identifier registerTexture(String path, net.minecraft.client.texture.NativeImage img) {
        net.minecraft.util.Identifier id = net.minecraft.util.Identifier.of("vexbotcontrol", "heads/" + path);
        net.minecraft.client.texture.NativeImageBackedTexture tex = null;
        try {
            for (var ctor : net.minecraft.client.texture.NativeImageBackedTexture.class.getDeclaredConstructors()) {
                Class<?>[] p = ctor.getParameterTypes();
                ctor.setAccessible(true);
                if (p.length == 1 && p[0] == net.minecraft.client.texture.NativeImage.class) { tex = (net.minecraft.client.texture.NativeImageBackedTexture) ctor.newInstance(img); break; }
                if (p.length == 2 && p[1] == net.minecraft.client.texture.NativeImage.class) {
                    Object first = p[0] == String.class ? (Object) "vexbotcontrol_head" : (Object) (java.util.function.Supplier<String>) () -> "vexbotcontrol_head";
                    tex = (net.minecraft.client.texture.NativeImageBackedTexture) ctor.newInstance(first, img); break;
                }
            }
        } catch (Exception e) { throw new IllegalStateException(e); }
        if (tex == null) throw new IllegalStateException("no usable NativeImageBackedTexture constructor");
        client().getTextureManager().registerTexture(id, tex);
        return id;
    }

    /** Draws a 32x32 texture scaled to size x size. */
    public static void drawTexture(net.minecraft.client.gui.DrawContext c, net.minecraft.util.Identifier id, int x, int y, int size) {
        c.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, size, size, 32, 32, 32, 32);
    }

    // ---- world queries (version-sensitive: fix here if Minecraft changes them) ----
    /** "overworld", "nether", "end", or the raw dimension id. Empty when not in a world. */
    public static String currentDimension() {
        var w = client().world;
        if (w == null) return "";
        var k = w.getRegistryKey();
        if (k == net.minecraft.world.World.OVERWORLD) return "overworld";
        if (k == net.minecraft.world.World.NETHER) return "nether";
        if (k == net.minecraft.world.World.END) return "end";
        return k.getValue().toString();
    }

    public static boolean insideWorldBorder(int x, int z) {
        var w = client().world;
        return w == null || w.getWorldBorder().contains(new net.minecraft.util.math.BlockPos(x, 0, z));
    }

    /** True if an Ender Dragon entity is currently loaded in the client world. */
    public static boolean dragonPresent() {
        var w = client().world;
        if (w == null) return false;
        for (net.minecraft.entity.Entity e : w.getEntities()) if (e instanceof net.minecraft.entity.boss.dragon.EnderDragonEntity) return true;
        return false;
    }
}
