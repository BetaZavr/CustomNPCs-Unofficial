package noppes.npcs.client.util;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;

import java.lang.reflect.Field;

public class GlCache {

    private static final Int2ObjectOpenHashMap<int[]> CASH_TEX_SIZES = new Int2ObjectOpenHashMap<>();
    private static Field textureState;
    private static Field textureName;
    private static Field activeTextureUnit;
    private static boolean init;

    private static boolean init() {
        if (!init) {
            init = true;
            textureState = find(GlStateManager.class, "field_179174_p", "textureState");
            activeTextureUnit = find(GlStateManager.class, "field_179162_o", "activeTextureUnit");
            for (Class<?> subClass : GlStateManager.class.getDeclaredClasses()) {
                if (subClass.getSimpleName().equals("TextureState")) { textureName = find(subClass, "field_179059_b", "textureName"); }
            }
        }
        return textureState != null && textureName != null && activeTextureUnit != null;
    }

    private static Field find(Class<?> owner, String... names) {
        for (String name : names) {
            try {
                Field field = owner.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            }
            catch (Exception ignored) { }
        }
        return null;
    }

    public static int boundTexture() {
        if (init()) {
            try { return (int) textureName.get(((Object[]) textureState.get(null))[(int) activeTextureUnit.get(null)]); }
            catch (Exception ignored) { }
        }
        return GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
    }

    public static void bindTexture(int id) { if (id >= 0) { GlStateManager.bindTexture(id); } }

    public static int[] boundTextureSize() {
        int id = boundTexture();
        if (id <= 0) { return querySize(); }
        int[] size = CASH_TEX_SIZES.get(id);
        if (size == null) { CASH_TEX_SIZES.put(id, size = querySize()); }
        return size;
    }

    public static void forget(int id) { CASH_TEX_SIZES.remove(id); }

    private static int[] querySize() {
        return new int[] { GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH),
                GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT) };
    }

}
