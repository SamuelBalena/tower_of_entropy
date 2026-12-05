package com.towerofentropy.client.ui;

final class AttributeDisplay {
    static String integer(float value) {
        if (value==0) return "0";
        return Integer.toString(value>0 ? Math.max(1,Math.round(value)) : Math.round(value));
    }
    private AttributeDisplay() {}
}
