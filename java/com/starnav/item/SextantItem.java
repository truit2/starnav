/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.network.chat.Component
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.stats.Stats
 *  net.minecraft.util.Mth
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.InteractionResultHolder
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.Item$Properties
 *  net.minecraft.world.item.Item$TooltipContext
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.ItemUtils
 *  net.minecraft.world.item.TooltipFlag
 *  net.minecraft.world.item.UseAnim
 *  net.minecraft.world.level.Level
 *  net.neoforged.neoforge.common.ItemAbilities
 *  net.neoforged.neoforge.common.ItemAbility
 */
package com.starnav.item;

import com.starnav.NavMath;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

public class SextantItem
extends Item {
    private static final int MIN_TICKS = 20;
    private static final int MAX_USE_TICKS = 200;
    private static final float HEADING_TOLERANCE_DEG = 35.0f;
    private static final Map<UUID, float[]> AIM_STATE = new HashMap<UUID, float[]>();

    public SextantItem(Item.Properties properties) {
        super(properties);
    }

    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.SPYGLASS;
    }

    public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
        return ability == ItemAbilities.SPYGLASS_SCOPE || super.canPerformAction(stack, ability);
    }

    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 200;
    }

    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.dimensionType().hasSkyLight()) {
            if (!level.isClientSide) {
                player.displayClientMessage((Component)Component.translatable((String)"starnav.sextant.no_sky"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (!NavMath.canSeeSky(level, player)) {
            if (!level.isClientSide) {
                player.displayClientMessage((Component)Component.translatable((String)"starnav.sextant.blocked"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (level.isRaining()) {
            if (!level.isClientSide) {
                player.displayClientMessage((Component)Component.translatable((String)"starnav.sextant.cloudy"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide) {
            AIM_STATE.put(player.getUUID(), new float[]{player.getXRot(), player.getYRot(), 0.0f});
        }
        player.playSound(SoundEvents.SPYGLASS_USE, 1.0f, 1.0f);
        player.awardStat(Stats.ITEM_USED.get(this));
        return ItemUtils.startUsingInstantly((Level)level, (Player)player, (InteractionHand)hand);
    }

    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
        if (level.isClientSide || !(entity instanceof Player)) {
            return;
        }
        Player player = (Player)entity;
        float[] state = AIM_STATE.get(player.getUUID());
        if (state == null) {
            return;
        }
        float pitch = player.getXRot();
        float yaw = player.getYRot();
        state[2] = state[2] + (Math.abs(pitch - state[0]) + Math.abs(Mth.degreesDifference((float)state[1], (float)yaw)));
        state[0] = pitch;
        state[1] = yaw;
    }

    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player) {
            Player player = (Player)entity;
            this.resolveMeasurement(player, level, 200);
        }
        return stack;
    }

    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (entity instanceof Player) {
            Player player = (Player)entity;
            this.resolveMeasurement(player, level, 200 - timeLeft);
        }
    }

    private void resolveMeasurement(Player player, Level level, int ticksHeld) {
        player.playSound(SoundEvents.SPYGLASS_STOP_USING, 1.0f, 1.0f);
        AIM_STATE.remove(player.getUUID());
        if (level.isClientSide) {
            return;
        }
        if (ticksHeld < 20) {
            player.displayClientMessage((Component)Component.translatable((String)"starnav.sextant.too_short"), true);
            return;
        }
        if (NavMath.isNight(level)) {
            double heading = NavMath.compassHeading(player.getYRot());
            double headingOff = NavMath.headingDiff(heading, 0.0);
            if (headingOff > 35.0) {
                player.displayClientMessage((Component)Component.translatable((String)"starnav.sextant.wrong_star"), true);
                player.getCooldowns().addCooldown((Item)this, 40);
                return;
            }
            if (NavMath.polarisAltitudeDeg(player.getZ()) <= 0.5) {
                player.displayClientMessage((Component)Component.translatable((String)"starnav.sextant.polaris_below_horizon"), true);
            }
        }
        player.getCooldowns().addCooldown((Item)this, 40);
    }

    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add((Component)Component.translatable((String)"item.starnav.sextant.tooltip"));
        tooltip.add((Component)Component.translatable((String)"item.starnav.sextant.tooltip2"));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

