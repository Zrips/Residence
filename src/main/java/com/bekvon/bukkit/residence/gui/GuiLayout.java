package com.bekvon.bukkit.residence.gui;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;

import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.containers.lm;
import com.google.common.collect.HashMultimap;

import net.Zrips.CMILib.Colors.CMIChatColor;
import net.Zrips.CMILib.Enchants.CMIEnchantEnum;
import net.Zrips.CMILib.Items.CMIAsyncHead;
import net.Zrips.CMILib.Items.CMIItemStack;
import net.Zrips.CMILib.Version.Version;
import net.Zrips.CMILib.Version.Schedulers.CMIScheduler;

public class GuiLayout {

    public static final String FILE_NAME = "gui.yml";

    private static final Pattern SLOT_RANGE = Pattern.compile("(\\d{1,2})(?:\\s*-\\s*(\\d{1,2}))?");
    private static final int MAX_SLOTS = 54;

    private final YamlConfiguration config;
    private final Map<String, ItemStack> items = new ConcurrentHashMap<String, ItemStack>();

    public GuiLayout(Residence plugin) {
        config = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), FILE_NAME));

        for (String path : config.getKeys(true)) {
            if (config.isConfigurationSection(path))
                continue;
            String value = String.valueOf(config.get(path));
            if (path.endsWith(".Item"))
                loadItem(plugin, path, value);
            else if (path.endsWith(".ItemModel") || path.endsWith(".TooltipStyle"))
                validateKey(path, value);
            else if (path.endsWith(".Slot") || path.endsWith(".Slots"))
                parseSlots(config.get(path), MAX_SLOTS, path);
        }
    }

    private void loadItem(Residence plugin, String path, String value) {
        CMIItemStack item = CMIItemStack.deserialize(value, new CMIAsyncHead() {
            @Override
            public void afterAsyncUpdate(ItemStack head) {
                CMIScheduler.runTask(plugin, () -> items.put(value, head));
            }
        });
        if (item == null || !CMIItemStack.valid(item.getItemStack())) {
            warn(path, value);
            return;
        }
        items.putIfAbsent(value, item.getItemStack());
    }

    private static void validateKey(String path, String value) {
        if (Version.isCurrentEqualOrHigher(Version.v1_21_R2) && NamespacedKey.fromString(value) == null)
            warn(path, value);
    }

    private static void warn(String path, String value) {
        lm.consoleMessage("&cIncorrect value in " + FILE_NAME + " at " + path + ": " + value);
    }

    private Object get(String type, String path) {
        Object value = config.get(type + "." + path);
        return value != null ? value : config.get(path);
    }

    private Object get(String type, String key, List<String> paths) {
        for (String path : paths) {
            Object value = get(type, path + "." + key);
            if (value != null)
                return value;
        }
        return null;
    }

    public int getRows(String type, String page) {
        Object rows = get(type, page + ".Rows");
        return rows instanceof Number ? Math.max(1, Math.min(6, ((Number) rows).intValue())) : 6;
    }

    public String getTitle(String type, String page, String defaultTitle, Map<String, Object> variables) {
        Object title = get(type, page + ".Title");
        return title == null ? defaultTitle : replace(title.toString(), variables);
    }

    public boolean isEnabled(String type, String path) {
        return !Boolean.FALSE.equals(get(type, path + ".Enabled"));
    }

    public Set<String> getKeys(String type, String path) {
        Set<String> keys = new LinkedHashSet<String>();
        for (String one : Arrays.asList(type + "." + path, path)) {
            ConfigurationSection section = config.getConfigurationSection(one);
            if (section != null)
                keys.addAll(section.getKeys(false));
        }
        return keys;
    }

    public List<Integer> getSlots(String type, String path, int size, Integer... defaultSlots) {
        Object value = get(type, path);
        return parseSlots(value == null ? Arrays.asList(defaultSlots) : value, size, null);
    }

    private static List<Integer> parseSlots(Object value, int size, String warnPath) {
        Set<Integer> slots = new LinkedHashSet<Integer>();
        for (Object one : value instanceof List ? (List<?>) value : Arrays.asList(value.toString().split(","))) {
            String text = String.valueOf(one).trim();
            if (text.isEmpty() || text.equals("-1"))
                continue;
            Matcher matcher = SLOT_RANGE.matcher(text);
            int from = matcher.matches() ? Integer.parseInt(matcher.group(1)) : MAX_SLOTS;
            int to = from < MAX_SLOTS && matcher.group(2) != null ? Integer.parseInt(matcher.group(2)) : from;
            if (warnPath != null && (to >= MAX_SLOTS || to < from))
                warn(warnPath, text);
            for (int slot = from; slot <= to && slot < size; slot++) {
                slots.add(slot);
            }
        }
        return new ArrayList<Integer>(slots);
    }

    public int getPage(String type, String path) {
        Object page = get(type, path + ".Page");
        return page instanceof Number ? Math.max(1, ((Number) page).intValue()) : 1;
    }

    public ItemStack apply(String type, ItemStack defaultItem, Map<String, Object> variables, String... path) {
        List<String> paths = Arrays.asList(path);

        Object customItem = get(type, "Item", paths);
        ItemStack base = customItem == null ? null : items.get(customItem.toString());
        ItemStack item = (base == null ? defaultItem : base).clone();

        Object amount = get(type, "Amount", paths);
        if (amount instanceof Number)
            item.setAmount(Math.max(1, Math.min(99, ((Number) amount).intValue())));

        ItemMeta meta = item.getItemMeta();
        if (meta == null)
            return item;

        Enchantment glow = CMIEnchantEnum.LUCK_OF_THE_SEA.getEnchantment();
        ItemMeta defaultMeta = defaultItem.getItemMeta();

        if (base != null && defaultMeta != null) {
            if (defaultMeta.hasDisplayName())
                meta.setDisplayName(defaultMeta.getDisplayName());
            if (defaultMeta.hasLore())
                meta.setLore(defaultMeta.getLore());
            if (defaultMeta.hasEnchant(glow))
                meta.addEnchant(glow, 1, true);
            if (Version.isCurrentEqualOrHigher(Version.v1_20_R4))
                meta.setAttributeModifiers(HashMultimap.<Attribute, AttributeModifier>create());
        }

        Object name = get(type, "Name", paths);
        if (name != null)
            meta.setDisplayName(replace(name.toString(), variables));

        Object lore = get(type, "Lore", paths);
        if (lore != null)
            meta.setLore(replaceLore(lore instanceof List ? (List<?>) lore : Arrays.asList(lore), variables));

        Object glowing = get(type, "Glow", paths);
        if (Boolean.TRUE.equals(glowing))
            meta.addEnchant(glow, 1, true);
        else if (Boolean.FALSE.equals(glowing))
            meta.removeEnchant(glow);

        Object modelData = get(type, "CustomModelData", paths);
        if (modelData != null)
            setCustomModelData(meta, modelData instanceof List ? (List<?>) modelData : Arrays.asList(modelData));

        if (Version.isCurrentEqualOrHigher(Version.v1_20_R4) && Boolean.TRUE.equals(get(type, "HideTooltip", paths)))
            meta.setHideTooltip(true);

        if (Version.isCurrentEqualOrHigher(Version.v1_21_R2)) {
            Object itemModel = get(type, "ItemModel", paths);
            if (itemModel != null)
                meta.setItemModel(NamespacedKey.fromString(itemModel.toString()));
            Object tooltipStyle = get(type, "TooltipStyle", paths);
            if (tooltipStyle != null)
                meta.setTooltipStyle(NamespacedKey.fromString(tooltipStyle.toString()));
        }

        item.setItemMeta(meta);
        return item;
    }

    private static void setCustomModelData(ItemMeta meta, List<?> values) {
        if (Version.isCurrentEqualOrHigher(Version.v1_21_R3)) {
            List<Float> floats = new ArrayList<Float>();
            List<Boolean> flags = new ArrayList<Boolean>();
            List<String> strings = new ArrayList<String>();
            for (Object one : values) {
                if (one instanceof Number)
                    floats.add(((Number) one).floatValue());
                else if (one instanceof Boolean)
                    flags.add((Boolean) one);
                else
                    strings.add(String.valueOf(one));
            }
            CustomModelDataComponent component = meta.getCustomModelDataComponent();
            component.setFloats(floats);
            component.setFlags(flags);
            component.setStrings(strings);
            meta.setCustomModelDataComponent(component);
        } else if (Version.isCurrentEqualOrHigher(Version.v1_14_R1) && !values.isEmpty() && values.get(0) instanceof Number) {
            meta.setCustomModelData(((Number) values.get(0)).intValue());
        }
    }

    public static Map<String, Object> variables(Object... keysAndValues) {
        Map<String, Object> variables = new LinkedHashMap<String, Object>();
        for (int i = 0; i + 1 < keysAndValues.length; i += 2) {
            variables.put("[" + keysAndValues[i] + "]", keysAndValues[i + 1]);
        }
        return variables;
    }

    private static String replace(String text, Map<String, Object> variables) {
        text = CMIChatColor.translate(text);
        for (Entry<String, Object> one : variables.entrySet()) {
            if (!(one.getValue() instanceof List))
                text = text.replace(one.getKey(), String.valueOf(one.getValue()));
        }
        return text;
    }

    private static List<String> replaceLore(List<?> lines, Map<String, Object> variables) {
        List<String> lore = new ArrayList<String>();
        for (Object line : lines) {
            String text = String.valueOf(line);
            String listKey = null;
            for (Entry<String, Object> one : variables.entrySet()) {
                if (one.getValue() instanceof List && text.contains(one.getKey()))
                    listKey = one.getKey();
            }
            if (listKey == null) {
                lore.add(replace(text, variables));
                continue;
            }
            for (Object one : (List<?>) variables.get(listKey)) {
                lore.add(replace(text, variables).replace(listKey, String.valueOf(one)));
            }
        }
        return lore;
    }
}
