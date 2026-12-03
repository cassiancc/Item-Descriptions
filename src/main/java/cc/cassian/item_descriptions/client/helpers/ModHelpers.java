package cc.cassian.item_descriptions.client.helpers;

import cc.cassian.asphodel.Platform;
import cc.cassian.asphodel.client.util.InputUtil;
import cc.cassian.asphodel.util.CommonUtils;
import cc.cassian.item_descriptions.client.DescriptionKey;
import cc.cassian.item_descriptions.client.ModClient;
import cc.cassian.item_descriptions.client.descriptions.*;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.*;
import net.minecraft.resources.Identifier;


import java.awt.*;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

import static cc.cassian.asphodel.client.util.TooltipWrapper.wrapTooltip;
import static cc.cassian.item_descriptions.client.ModClient.LOGGER;
import static cc.cassian.item_descriptions.client.ModClient.MOD_ID;

public class ModHelpers {
    public static final Identifier FABRIC_EVENT_PHASE = of("description_tooltip");

    public static Identifier of(String path) {
        return CommonUtils.id(MOD_ID, path);
    }

    /**
     * Check if ToolTipFix is installed and its wrapper should be used.
     */
    public static boolean useInternalWrapper() {
        //? if >26.3 {
        /*return false;
        *///?} else {
        return !Platform.INSTANCE.isModLoaded("tooltipfix");
        //?}
    }

    /**
     * Used in Config to change the tooltip's formatting.
     */
    public static Style getStyle(int colour) {
        return Style.EMPTY.withColor(colour).withItalic(ModClient.CONFIG.style.italics.value()).withBold(ModClient.CONFIG.style.bold.getDefaultValue());
    }

    /**
     * Used in Config to change the tooltip's formatting.
     */
    public static MutableComponent getHintText() {
        var sb = new StringBuilder();
        var config = ModClient.CONFIG;
        var shift = config.keybinds.displayWhenShiftIsHeld.value();
        var ctrl = config.keybinds.displayWhenCtrlIsHeld.value();
        var alt = config.keybinds.displayWhenAltIsHeld.value();
        if (config.hint.showKeybinds.value()) {
            if (ctrl) {
                var ctrlText = I18n.get("key.keyboard.ctrl");
                if (ModClient.CONFIG.hint.uppercase.value()) ctrlText = ctrlText.toUpperCase(Locale.ROOT);
                sb.append(ctrlText);
                if (shift || alt) sb.append("/");
            }
            if (alt) {
                var altText = I18n.get("key.keyboard.alt");
                if (ModClient.CONFIG.hint.uppercase.value()) altText = altText.toUpperCase(Locale.ROOT);
                sb.append(altText);
                if (shift) sb.append("/");
            }
            if (shift) {
                var shiftText = I18n.get("key.keyboard.shift");
                if (ModClient.CONFIG.hint.uppercase.value()) shiftText = shiftText.toUpperCase(Locale.ROOT);
                sb.append(shiftText);
            }
            sb.append(": ");
        }
        if (config.keybinds.invert.value())
            sb.append(I18n.get("hint.item_descriptions.hint_inverted"));
        else
            sb.append(I18n.get("hint.item_descriptions.hint"));
        return Component.literal(sb.toString());
    }

    /**
     * Check if a keybind is pressed and a tooltip should be displayed.
     */
    public static boolean tooltipKeyPressed() {
        var ctrl = InputUtil.hasControlDown();
        var alt = InputUtil.hasAltDown();
        var shift = InputUtil.hasShiftDown();
        if (ModClient.CONFIG.keybinds.displayWhenCtrlIsHeld.value() && ctrl) return checkKey(ctrl);
        else if (ModClient.CONFIG.keybinds.displayWhenShiftIsHeld.value() && shift) return checkKey(shift);
        else if (ModClient.CONFIG.keybinds.displayWhenAltIsHeld.value() && alt) return checkKey(alt);
        else return false;
    }

    /**
     * Check if a keybind is pressed. Contains the handling for if the key is inverted.
     */
    @SuppressWarnings({"DuplicateCondition", "ConstantValue"})
    public static boolean checkKey(boolean key) {
        boolean invert = ModClient.CONFIG.keybinds.invert.value();
        //If key is pressed, display the tooltip unless inverted.
        if (key) return !invert;
        //If key is not pressed, don't display the tooltip unless inverted.
        else if (!key) return invert;
        else return false;
    }

    public static String toTranslationKey(String string) {
        return string.toLowerCase().replaceAll("\"", "").replaceAll(" ", "_").replaceAll("[/:]", ".");
    }

    public static boolean hasTranslation(String key) {
        if (ModClient.CONFIG.developerOptions.showUntranslated.value()) return true;
        return Language.getInstance().has(key);
    }

    public static boolean checkTranslatableText(Component text, Predicate<TranslatableContents> predicate) {
        ComponentContents contents = null;
        if (text instanceof MutableComponent mutable) {
            if (mutable.getSiblings().stream().anyMatch(c -> checkTranslatableText(c, predicate))) {
                return true;
            }
            contents = mutable.getContents();
        }
        if (contents == null)
            return false;
        return contents instanceof TranslatableContents translatable && predicate.test(translatable);
    }

    public static void addHint(List<Component> lines) {
        lines.add(1, getHintText().setStyle(ModStyle.HINT));
    }

    /**
     * Create a custom multi-line tooltip.
     *
     * @param loreKey The translation key that will be translated and wrapped.
     */
    public static List<Component> createTooltip(Component name, DescriptionKey loreKey) {
        return createTooltip(name, loreKey.toString(), true);
    }

    /**
     * Create a custom multi-line tooltip.
     *
     * @param loreKey The translation key that will be translated and wrapped.
     */
    public static List<Component> createTooltip(Component name, String loreKey) {
        return createTooltip(name, loreKey, true);
    }

    /**
     * Create a custom, potentially multi-line tooltip.
     * @param loreKey The translation key that will be translated.
     * @param wrap Whether to use the built-in wrapper.
     */
    public static List<Component> createTooltip(Component name, String loreKey, boolean wrap) {
        return createTooltip(name, loreKey, wrap, ModStyle.ITEM_DESCRIPTIONS);
    }

    public static List<Component> createTooltip(Component name, Component text, boolean wrap) {
        if (!wrap || text.getString().isEmpty())
            return List.of(text);
        //Setup list to store (potentially multi-line) tooltip.
        ArrayList<Component> lines = new ArrayList<>();
        //Check if the key exists.
        //? if <26.4 {
        wrapTooltip(name, lines, List.of(text));
        //?} else {
        /*lines.add(text);
        *///?}
        return lines;
    }

    /**
     * Create a custom, potentially multi-line tooltip.
     *
     * @param loreKey The translation key that will be translated.
     * @param wrap    Whether to use the built-in wrapper.
     * @param style   How to style the text content
     */
    public static List<Component> createTooltip(Component name, String loreKey, boolean wrap, Style style) {
        //? if >=26.4 {
        /*return List.of(Component.translatable(loreKey));
        *///?} else {
        //Setup list to store (potentially multi-line) tooltip.
        ArrayList<Component> lines = new ArrayList<>();
        //Check if the key exists.
        if (!loreKey.isBlank()) {
            //Translate the lore key.
            String translatedKey = I18n.get(loreKey);
            //Check if the translated key exists.
            if (hasTranslation(loreKey)) {
                if (!wrap) {
                    if (!translatedKey.isBlank()) lines.add(Component.translatable(loreKey).setStyle(style));
                }
                else {
                    wrapTooltip(name, lines, List.of(Component.literal(translatedKey).setStyle(style)));
                }
            }
        }
        return lines;
        //?}
    }

    private static <T, V> void addMissingTranslations(Registry<T> registry, Map<String, Map<String, String>> namespaces, Function<T, V> valueTransform, Function<V, DescriptionKey> descGetter, Function<V, List<Component>> potentialKeys) {
        if (registry == null) {
            LOGGER.error("Registry is null!");
			return;
        }
        for (ResourceKey<T> key : registry.registryKeySet()) {
            //~ if >=1.21.2 'get('->'getValue('
            V value = valueTransform.apply(registry.getValue(key));
            DescriptionKey description = descGetter.apply(value);
            List<String> keys = new ArrayList<>(potentialKeys.apply(value).stream().map(Component::getString).toList());
            var id = key.asphodel$identifier();
            if (description.isEmpty()) {
                LOGGER.warn("[Item Descriptions] Couldn't get lore key for {}: {}!", registry.getAny().get(), id);
            } else if (keys.stream().noneMatch(elementId -> Language.getInstance().has(elementId))) {
                keys.remove(description.asLoreTranslation());
                if (value instanceof ItemStack stack) keys.remove(ItemDescriptions.getModdedNameMatch(stack).asLoreTranslation()); // Ugly
                namespaces.computeIfAbsent(id.getNamespace(), k -> new TreeMap<>()).compute(value instanceof Block || value instanceof Item ? description.asLoreTranslation() : description.asDescriptionTranslation(), (k, v) -> Objects.requireNonNullElse(v, " ??? ") + String.join(", ", keys));
            }
        }
    }

    public interface RegistryGetter {
        <E> Optional<? extends Registry<E>> get(ResourceKey<? extends Registry<? extends E>> key);
    }

    @SuppressWarnings("unchecked")
    public static void generateMissingTranslations(RegistryGetter registryGetter) {
        ModClient.LOGGER.info("[Item Descriptions] Creating missing translations files");
        File folder = getMissingTranslationsPath();
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        Map<String, Map<String, String>> namespaces = new HashMap<>();
        addMissingTranslations(BuiltInRegistries.ENTITY_TYPE, namespaces, Function.identity(), EntityDescriptions::getDescriptionKey, TagHelpers::findAllPotentialKeys);
        addMissingTranslations(BuiltInRegistries.ITEM, namespaces, Item::getDefaultInstance, ItemDescriptions::getDescriptionKey, TagHelpers::findAllPotentialKeys);
        //? fabric
        addMissingTranslations(registryGetter.get(Registries.ENCHANTMENT).orElse(null), namespaces, Function.identity(), EnchantmentDescriptions::getDescriptionKey, TagHelpers::findAllPotentialKeys);
        addMissingTranslations(BuiltInRegistries.BLOCK, namespaces, Block::defaultBlockState, BlockDescriptions::getDescriptionKey, TagHelpers::findAllPotentialKeys); // Blocks will overwrite items
        addMissingTranslations(BuiltInRegistries.MOB_EFFECT, namespaces, Function.identity(), EffectDescriptions::getDescriptionKey, TagHelpers::findAllPotentialKeys);
        Map<String, String> combined = new TreeMap<>();
        namespaces.values().forEach(combined::putAll);
        namespaces.put(ModClient.MOD_ID, combined);
        for (Map.Entry<String, Map<String, String>> entry : namespaces.entrySet()) {
            String namespace = entry.getKey();
            Map<String, String> map = entry.getValue();
            Path namespacePath = folder.toPath().resolve("assets").resolve(namespace).resolve("lang");
            namespacePath.toFile().mkdirs();
            try (FileWriter writer = new FileWriter(namespacePath.resolve("en_us.json").toFile())) {
                gson.toJson(map, writer);
            } catch (IOException e) {
                ModClient.LOGGER.error("[Item Descriptions] Failed to write missing descriptions file", e);
            }
        }
    }

    static File getMissingTranslationsPath() {
        Path savePath = Platform.INSTANCE.getGameDir().resolve("data").resolve(ModClient.MOD_ID).resolve("missing");
        return savePath.toFile();
    }
}
