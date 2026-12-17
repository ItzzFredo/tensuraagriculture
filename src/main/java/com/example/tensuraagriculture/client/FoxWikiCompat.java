package com.example.tensuraagriculture.client;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Map;

import com.example.tensuraagriculture.TensuraAgriculture;
import com.example.tensuraagriculture.ore.OreSenseData;
import com.example.tensuraagriculture.skill.ProdigySkill;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

/**
 * Optional integration with foxablazeaqzl's Built-in Tensura Skill Wiki.
 *
 * The wiki keeps its skill descriptions in a single hardcoded resource
 * (foxablazeaqzl_wiki:wiki/skill_descriptions.json) with no extension
 * point, so we inject our entries into its parsed map reflectively once
 * the mod is present. Translation keys resolve through Minecraft's
 * language system, so the text lives in our own lang file and the wiki
 * mod can be absent entirely — in that case this class does nothing and
 * the skills simply show their default descriptions.
 */
public final class FoxWikiCompat {
    private static final String WIKI_MOD_ID = "foxablazeaqzl_wiki";
    private static final String DATA_CLASS = "com.foxablazeaqzl.wiki.client.FoxWikiData";
    private static final String ENTRY_CLASS = DATA_CLASS + "$Entry";

    private static boolean checked;
    private static boolean present;
    private static Field entriesField;
    private static Method loadMethod;
    private static Constructor<?> entryCtor;
    private static int ticks;

    private FoxWikiCompat() {}

    public static void clientTick() {
        if (!checked) {
            checked = true;
            present = ModList.get().isLoaded(WIKI_MOD_ID);
            if (present) {
                initReflection();
            }
        }
        if (!present || entriesField == null) {
            return;
        }
        // The wiki parses its JSON lazily and may rebuild it on resource
        // reloads, so re-assert our keys every couple of seconds.
        if (++ticks % 40 != 0) {
            return;
        }
        try {
            inject();
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Wiki internals changed or aren't ready yet; try again next poll.
        }
    }

    private static void initReflection() {
        try {
            Class<?> data = Class.forName(DATA_CLASS);
            entriesField = data.getDeclaredField("entries");
            entriesField.setAccessible(true);
            loadMethod = data.getDeclaredMethod("load");
            loadMethod.setAccessible(true);
            entryCtor = Class.forName(ENTRY_CLASS)
                    .getDeclaredConstructor(String.class, String.class);
            entryCtor.setAccessible(true);
        } catch (ReflectiveOperationException | RuntimeException e) {
            present = false;
        }
    }

    @SuppressWarnings("unchecked")
    private static void inject() throws ReflectiveOperationException {
        Map<String, Object> entries = (Map<String, Object>) entriesField.get(null);
        if (entries == null) {
            // Force the lazy parse so our keys are present before the
            // player ever opens the wiki screen.
            loadMethod.invoke(null);
            entries = (Map<String, Object>) entriesField.get(null);
            if (entries == null) {
                return;
            }
        }
        put(entries, OreSenseData.SKILL_ID, "ore_sense");
        put(entries, ProdigySkill.PRODIGY_ID, "prodigy");
    }

    private static void put(Map<String, Object> entries, ResourceLocation skillId, String path)
            throws ReflectiveOperationException {
        String nameKey = "tensuraagriculture.skill." + path;
        String descKey = "tensuraagriculture.wiki.skill." + path + ".description";
        Object entry = entryCtor.newInstance(nameKey, descKey);
        String rl = skillId.toString().toLowerCase(Locale.ROOT);
        String bare = skillId.getPath().toLowerCase(Locale.ROOT);
        String dotted = skillId.getNamespace() + "." + bare;
        entries.putIfAbsent(rl, entry);
        entries.putIfAbsent(bare, entry);
        entries.putIfAbsent(dotted, entry);
    }
}
