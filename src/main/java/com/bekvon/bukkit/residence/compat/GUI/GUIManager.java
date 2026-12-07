package com.bekvon.bukkit.residence.compat.GUI;

import org.bukkit.event.inventory.ClickType;

public final class GUIManager {

    private GUIManager() {
    }

    public enum GUIClickType {
        Left,
        LeftShift,
        Right,
        RightShift,
        MiddleMouse,
        Q;

        public static GUIClickType fromBukkit(ClickType click) {
            if (click == null)
                return null;
            switch (click) {
            case LEFT:
                return Left;
            case SHIFT_LEFT:
                return LeftShift;
            case RIGHT:
                return Right;
            case SHIFT_RIGHT:
                return RightShift;
            case MIDDLE:
                return MiddleMouse;
            case DROP:
            case CONTROL_DROP:
                return Q;
            default:
                return null;
            }
        }
    }

    public enum GUIRows {
        r1(9),
        r2(18),
        r3(27),
        r4(36),
        r5(45),
        r6(54);

        private final int fields;

        GUIRows(int fields) {
            this.fields = fields;
        }

        public int getFields() {
            return fields;
        }
    }
}
