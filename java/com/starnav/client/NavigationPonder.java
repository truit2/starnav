package com.starnav.client;

import com.starnav.registry.ModItems;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.registration.*;
import net.createmod.ponder.api.scene.*;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid="starnav", bus=EventBusSubscriber.Bus.MOD, value=Dist.CLIENT)
public final class NavigationPonder implements PonderPlugin {
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        PonderIndex.addPlugin(new NavigationPonder());
    }
    public String getModId() { return "starnav"; }
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> registry) {
        for (String id : new String[]{"sextant","mariners_compass","astrolabe","chronometer","sundial","hand_drawn_map"}) {
            registry.addStoryBoard(ResourceLocation.fromNamespaceAndPath(getModId(),id),id,(s,u)->teach(id,s,u));
        }
    }
    static void teach(String id, SceneBuilder s, SceneBuildingUtil u) {
        s.title(id,id);
        s.configureBasePlate(0,0,7);
        s.showBasePlate(); s.idle(8);
        s.world().showSection(u.select().layer(1),Direction.DOWN); s.idle(7);
        s.world().showSection(u.select().layersFrom(2),Direction.DOWN); s.idle(10);
        ItemStack item = switch(id) {
            case "sextant" -> ModItems.SEXTANT.toStack();
            case "mariners_compass" -> ModItems.MARINERS_COMPASS.toStack();
            case "astrolabe" -> ModItems.ASTROLABE.toStack();
            case "chronometer" -> ModItems.CHRONOMETER.toStack();
            case "hand_drawn_map" -> ModItems.HAND_DRAWN_MAP.toStack();
            default -> ModItems.SUNDIAL.toStack();
        };
        Vec3 origin = new Vec3(3.5,2.4,3.5), north = new Vec3(3.5,2.4,.5), star = new Vec3(3.5,5.5,.5);
        s.world().createItemEntity(new Vec3(3.5,3.2,3.5),new Vec3(0,0,0),item);
        s.idle(10);
        for(int n=0;n<3;n++) {
            if(n!=0) {s.rotateCameraY(n==1?35:-35);s.idle(25);}
            Vec3 end = switch(id) {
                case "sextant" -> n==0?north:star;
                case "astrolabe" -> n==0?star:new Vec3(6.5,1.1,n==1?1.5:4.5);
                case "mariners_compass" -> n==0?north:n==1?new Vec3(6.5,2.4,3.5):new Vec3(6.5,2.4,.5);
                case "hand_drawn_map" -> new Vec3(1.5+n*2,1.2,n==1?5.5:1.5);
                default -> new Vec3(.5+3*n,n==1?6:4,3.5);
            };
            s.overlay().showLine(PonderPalette.OUTPUT,origin,end,110);
            if(id.equals("sextant") && n>0) s.overlay().showLine(PonderPalette.INPUT,origin,north,110);
            if(id.equals("sundial") && n!=1) s.overlay().showBigLine(PonderPalette.BLACK,new Vec3(3.5,1.1,3.5),new Vec3(n==0?6:.9,1.1,3.5),110);
            if(id.equals("astrolabe") && n>0) s.overlay().showLine(PonderPalette.INPUT,new Vec3(.5,1.1,n==1?1.5:4.5),end,110);
            if(id.equals("chronometer") && n==1) s.world().createItemEntity(new Vec3(4.5,2.6,3.5),new Vec3(0,0,0),ModItems.SUNDIAL.toStack());
            if(id.equals("hand_drawn_map") && n==2) s.overlay().showLine(PonderPalette.INPUT,new Vec3(1.5,1.2,1.5),new Vec3(3.5,1.2,5.5),110);
            s.overlay().showText(110).text(id+" step "+(n+1)).pointAt(n==0?origin:end).attachKeyFrame();
            s.idle(118);
        }
        s.markAsFinished();
    }
}
