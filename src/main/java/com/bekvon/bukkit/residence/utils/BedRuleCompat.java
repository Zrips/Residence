package com.bekvon.bukkit.residence.utils;

import java.lang.reflect.Method;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.bukkit.World;
import org.bukkit.World.Environment;

/**
 * 判斷「在此世界右鍵床是否會爆炸」的跨版本相容工具。
 * <p>
 * 1.21.11 以前：維度類型的 {@code bed_works} 為 false 時床會爆炸，{@link World#isBedWorks()} 可直接使用。
 * <p>
 * 1.21.11 起（含 26.x）：{@code bed_works} 改為環境屬性 {@code minecraft:bed_rule}，
 * Paper 的 {@link World#isBedWorks()} 實作變成 {@code !destroyOnUse && canSleep.test(level)}。
 * 主世界的 {@code can_sleep} 為 {@code when_dark}，白天會回傳 false，
 * 若沿用舊判斷會把「白天不能睡」誤判為「床會爆炸」。此處改讀 {@code BedRule.destroyOnUse()}
 * （1.21.11 名為 {@code explodes()}）。
 */
public final class BedRuleCompat {

    private static final Logger LOGGER = Logger.getLogger("Residence");

    /** 0 = 尚未初始化，1 = 新版 BedRule 反射可用，2 = 舊版（無 BedRule），3 = 新版但反射失敗 */
    private static volatile int mode = 0;
    private static Method getHandle;
    private static Method environmentAttributes;
    private static Method getDimensionValue;
    private static Object bedRuleAttribute;
    private static Method destroyOnUse;

    private BedRuleCompat() {
    }

    /**
     * @return 玩家在此世界使用床時，床是否會被摧毀（爆炸）
     */
    public static boolean willBedExplode(World world) {
        if (mode == 0) {
            init(world);
        }
        switch (mode) {
        case 1:
            try {
                Object level = getHandle.invoke(world);
                Object attributes = environmentAttributes.invoke(level);
                Object rule = getDimensionValue.invoke(attributes, bedRuleAttribute);
                return (Boolean) destroyOnUse.invoke(rule);
            } catch (Throwable e) {
                mode = 3;
                LOGGER.log(Level.WARNING, "[Residence] 讀取 bed_rule 失敗，改以維度類型判斷床爆炸", e);
                return fallback(world);
            }
        case 2:
            return !world.isBedWorks();
        default:
            return fallback(world);
        }
    }

    /** 反射不可用時的保守判斷：原版只有地獄與終界會讓床爆炸 */
    private static boolean fallback(World world) {
        return world.getEnvironment() != Environment.NORMAL;
    }

    private static synchronized void init(World world) {
        if (mode != 0) {
            return;
        }
        ClassLoader loader = world.getClass().getClassLoader();
        Class<?> attributesClass;
        try {
            attributesClass = Class.forName("net.minecraft.world.attribute.EnvironmentAttributes", false, loader);
        } catch (Throwable e) {
            // 舊版伺服器沒有環境屬性系統，isBedWorks() 語意正確
            mode = 2;
            return;
        }
        try {
            Class<?> attributeClass = Class.forName("net.minecraft.world.attribute.EnvironmentAttribute", false, loader);
            Class<?> bedRuleClass = Class.forName("net.minecraft.world.attribute.BedRule", false, loader);
            Method handle = world.getClass().getMethod("getHandle");
            Method attrs = handle.getReturnType().getMethod("environmentAttributes");
            Method value = attrs.getReturnType().getMethod("getDimensionValue", attributeClass);
            Object bedRule = attributesClass.getField("BED_RULE").get(null);
            Method destroy;
            try {
                // 26.x 起的名稱
                destroy = bedRuleClass.getMethod("destroyOnUse");
            } catch (NoSuchMethodException e) {
                // 1.21.11 的名稱
                destroy = bedRuleClass.getMethod("explodes");
            }
            getHandle = handle;
            environmentAttributes = attrs;
            getDimensionValue = value;
            bedRuleAttribute = bedRule;
            destroyOnUse = destroy;
            mode = 1;
        } catch (Throwable e) {
            mode = 3;
            LOGGER.log(Level.WARNING, "[Residence] 無法取得 bed_rule 反射，改以維度類型判斷床爆炸", e);
        }
    }
}
