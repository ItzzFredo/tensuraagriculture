package com.example.tensuraagriculture.skill.prodigy;

import com.google.gson.JsonObject;

import net.minecraft.network.chat.Component;

public record ProdigyNode(String id, String branch, int cost, String[] requires,
        String name, String desc, String effectType, JsonObject params,
        int x, int y) {

    public Component nameComponent() {
        return Component.translatable("tensuraagriculture.prodigy_node." + id + ".name");
    }

    public Component descComponent() {
        return Component.translatable("tensuraagriculture.prodigy_node." + id + ".desc");
    }

    public boolean enabled() {
        return ProdigyTree.isEnabled(this);
    }
}
