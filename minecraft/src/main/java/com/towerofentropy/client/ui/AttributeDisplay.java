package com.towerofentropy.client.ui;

public final class AttributeDisplay {
    public static String integer(double value) {
        return Long.toString(value>0 ? Math.max(1,Math.round(value)) : Math.round(value));
    }

    public static String modifier(double value) {
        long rounded=Math.round(value);
        return value>0 && rounded==0 ? "<1" : Long.toString(rounded);
    }
    private AttributeDisplay() {}
}
