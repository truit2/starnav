package com.starnav.client;

import com.mojang.serialization.MapCodec;
import com.starnav.registry.ModItems;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;
import net.minecraft.world.level.storage.loot.LootContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.registries.*;
import java.util.Optional;

// Common-side events only; never mutate a player's saved stacks.
@EventBusSubscriber(modid="starnav", bus=EventBusSubscriber.Bus.MOD)
public final class CompassPolicy implements IGlobalLootModifier {
    private static final MapCodec<CompassPolicy> CODEC = MapCodec.unit(new CompassPolicy());
    @SubscribeEvent public static void register(RegisterEvent event) {
        event.register(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS,
            ResourceLocation.fromNamespaceAndPath("starnav","replace_compass"),()->CODEC);
    }
    @SubscribeEvent public static void hide(BuildCreativeModeTabContentsEvent event) {
        event.remove(Items.COMPASS.getDefaultInstance(), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
    }
    public MapCodec<? extends IGlobalLootModifier> codec() { return CODEC; }
    public ObjectArrayList<ItemStack> apply(ObjectArrayList<ItemStack> loot, LootContext context) {
        // Leave player and mob equipment drops intact.
        if(context.hasParam(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY)) return loot;
        for(int i=0;i<loot.size();i++) {
            ItemStack stack=loot.get(i);
            if(stack.is(Items.COMPASS)) loot.set(i,ModItems.MAGNETIZED_NEEDLE.toStack(stack.getCount()));
        }
        return loot;
    }
    @EventBusSubscriber(modid="starnav", bus=EventBusSubscriber.Bus.GAME)
    public static final class Trades {
        @SubscribeEvent public static void replace(VillagerTradesEvent event) {
            for(var pool:event.getTrades().values()) pool.replaceAll(listing -> (entity,random)->{
                MerchantOffer o=listing.getOffer(entity,random);
                if(o==null)return null;
                boolean a=o.getBaseCostA().is(Items.COMPASS), b=o.getCostB().is(Items.COMPASS), result=o.getResult().is(Items.COMPASS);
                if(!(a||b||result))return o;
                return new MerchantOffer(a?new ItemCost(ModItems.MAGNETIZED_NEEDLE,o.getBaseCostA().getCount()):o.getItemCostA(),
                    b?Optional.of(new ItemCost(ModItems.MAGNETIZED_NEEDLE,o.getCostB().getCount())):o.getItemCostB(),
                    result?ModItems.MAGNETIZED_NEEDLE.toStack(o.getResult().getCount()):o.getResult(),
                    o.getUses(),o.getMaxUses(),o.getXp(),o.getPriceMultiplier(),o.getDemand());
            });
        }
    }
}
