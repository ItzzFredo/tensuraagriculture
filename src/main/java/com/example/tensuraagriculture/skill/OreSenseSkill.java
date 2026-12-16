package com.example.tensuraagriculture.skill;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.network.OreSenseNetwork;
import com.example.tensuraagriculture.ore.OreSenseData;

import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.skill.Skill;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

public class OreSenseSkill extends Skill {
    public OreSenseSkill() {
        super(SkillType.EXTRA);
    }

    @Override
    public boolean checkAcquiringRequirement(net.minecraft.world.entity.player.Player player, double magicule) {
        // Shown grayed out in the skill menu until the player has mined enough ores.
        return Config.oreSenseEnabled() && OreSenseData.hasMetOreRequirement(player);
    }

    @Override
    public double getMagiculeCost(net.minecraft.world.entity.LivingEntity entity,
            ManasSkillInstance instance, int mode) {
        return Config.oreSensePulseMagiculeCost();
    }

    private static boolean mastered(ManasSkillInstance instance) {
        return instance.getMastery() >= instance.getMaxMastery();
    }

    @Override
    public int nextMode(LivingEntity entity, ManasSkillInstance instance, int mode, boolean reverse) {
        int modes = getModes(instance);
        if (modes <= 1) {
            return 0;
        }
        int next = reverse ? mode - 1 : mode + 1;
        if (next < 0) {
            next = modes - 1;
        } else if (next >= modes) {
            next = 0;
        }
        return next;
    }

    @Override
    public int getModes(ManasSkillInstance instance) {
        // Always two modes: 0 = ore selection GUI, 1 = search. Once mastered
        // mode 1 acts as the toggle instead of a pulse. Keeping the mode
        // count stable avoids a stale mode index (and its cooldown) after
        // mastery is reached.
        return 2;
    }

    @Override
    public String getModeId(ManasSkillInstance instance, int mode) {
        if (mode == 0) {
            return "select";
        }
        return mastered(instance) ? "toggle" : "search";
    }

    @Override
    public net.minecraft.network.chat.Component getModeName(ManasSkillInstance instance, int mode) {
        return net.minecraft.network.chat.Component.translatable(
                "tensuraagriculture.skill.ore_sense.mode." + getModeId(instance, mode));
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (!(entity instanceof ServerPlayer player) || !Config.oreSenseEnabled()) {
            return;
        }
        if (mode == 0) {
            OreSenseNetwork.sendOpenScreen(player);
        } else if (!instance.isMastered(player)) {
            OreSenseNetwork.activatePulse(player, instance);
        } else {
            // Sense mode: pressing the key toggles the persistent sense.
            boolean on = !instance.isToggled();
            instance.setToggled(on);
            if (on) {
                instance.onToggleOn(player);
            } else {
                instance.onToggleOff(player);
            }
            instance.markDirty();
        }
    }

    @Override
    public boolean canBeToggled(ManasSkillInstance instance, LivingEntity entity) {
        // Toggling is handled by pressing the key in Sense mode; the
        // skill-wide toggle option stays disabled.
        return false;
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return Config.oreSenseEnabled() && instance.isToggled();
    }

    @Override
    public void onToggleOn(ManasSkillInstance instance, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            OreSenseNetwork.sendState(player, OreSenseNetwork.MODE_PERSISTENT, -1);
        }
    }

    @Override
    public void onToggleOff(ManasSkillInstance instance, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            OreSenseNetwork.sendState(player, OreSenseNetwork.MODE_OFF, 0);
        }
    }

    @Override
    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player) || player.level().isClientSide()
                || !Config.oreSenseEnabled()) {
            return;
        }
        var tag = instance.getOrCreateTag();
        int ticks = tag.getInt("ore_sense_ticks") + 1;
        tag.putInt("ore_sense_ticks", ticks);

        // Mastery accrues while the sense stays toggled on.
        if (ticks % BASE_CONFIG.Mastery.masteryActivateTime == 0) {
            instance.addMasteryPoint(player);
        }

        // Periodically rescan surroundings; mastery scales with rarity of ores found.
        if (ticks % Config.oreSenseScanIntervalTicks() == 0) {
            OreSenseData.grantScanMastery(player);
        }

        if (ticks % 20 == 0) {
            double magicule = OreSenseData.getMagicule(player);
            double drain = Config.oreSenseToggleMagiculePerSecond();
            if (magicule < drain) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("tensura.skill.lack_magicule.toggled_off"));
                instance.setToggled(false);
                instance.onToggleOff(player);
                instance.markDirty();
                OreSenseNetwork.sendState(player, OreSenseNetwork.MODE_OFF, 0);
                return;
            }
            OreSenseData.setMagicule(player, magicule - drain);

            // Periodically resend so the client picks up mastery-scaled range.
            if (ticks % 100 == 0) {
                OreSenseNetwork.sendState(player, OreSenseNetwork.MODE_PERSISTENT, -1);
            }
        }
    }
}
