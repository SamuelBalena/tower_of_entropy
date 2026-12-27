package com.towerofentropy.rpg;

import com.mojang.logging.LogUtils;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.server.IntegratedServer;
import org.lwjgl.glfw.GLFW;

public final class ClassSelectionQa {
    private static final int[][] SIZES={{1280,720,3},{1366,768,2},{1600,900,3},{1920,1080,4}};
    private static int tick;
    private static boolean started;
    private static volatile boolean verified;

    private ClassSelectionQa() {}

    public static void tick(Minecraft mc,IntegratedServer server) {
        if (!started && (mc.screen==null || !mc.screen.getClass().getSimpleName().equals("ClassSelectionScreen"))) return;
        started=true;
        int now=++tick;
        if (now==1) GLFW.glfwSetWindowAttrib(mc.getWindow().getWindow(),GLFW.GLFW_DECORATED,GLFW.GLFW_FALSE);
        for (int i=0;i<SIZES.length;i++) {
            int[] size=SIZES[i];
            if(now==3+20*i) {
                mc.options.guiScale().set(size[2]);
                GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),size[0],size[1]);
                mc.resizeDisplay();
            }
            if(now==14+20*i && mc.screen!=null) {
                var controls=mc.screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast).toList();
                var archer=controls.get(1);
                var confirm=controls.get(3);
                if(i==0) {
                    require("confirm_disabled",!confirm.active);
                    require("select_by_click",mc.screen.mouseClicked(archer.getX()+10,archer.getY()+8,0)
                            && confirm.active && com.towerofentropy.client.ui.ClientRpg.role()==null);
                } else require("selection_retained_after_resize",confirm.active);
                int w=mc.getWindow().getWidth(), h=mc.getWindow().getHeight();
                LogUtils.getLogger().info("TOE_CLASS_QA framebuffer={}x{} gui={}x{} requested={}x{} scale={}",
                        w,h,mc.screen.width,mc.screen.height,size[0],size[1],size[2]);
            }
            if (now==17+20*i && mc.screen!=null) {
                int w=mc.getWindow().getWidth(), h=mc.getWindow().getHeight();
                Screenshot.grab(mc.gameDirectory,"class-selection-"+w+"x"+h+".png",mc.getMainRenderTarget(),message->{});
            }
        }
        if(now==90 && mc.screen!=null) {
            var confirm=mc.screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast).toList().get(3);
            require("confirm_by_click",mc.screen.mouseClicked(confirm.getX()+10,confirm.getY()+8,0) && !confirm.active);
        }
        if(now==106) {
            require("synced_archer",com.towerofentropy.client.ui.ClientRpg.role()==RpgData.Role.ARCHER && mc.screen==null);
            UUID id=mc.player.getUUID();
            server.execute(()->{
                var player=server.getPlayerList().getPlayer(id);
                require("server_archer",RpgData.role(RpgData.data(player))==RpgData.Role.ARCHER);
                require("starter_bow",player.getInventory().getItem(com.towerofentropy.inventory.QuickSlots.WEAPON).is(net.minecraft.world.item.Items.BOW));
                verified=true;
            });
        }
        if(now>=107 && verified) {
            LogUtils.getLogger().info("TOE_CLASS_QA COMPLETE");
            mc.stop();
        }
    }

    private static void require(String name,boolean ok) {
        LogUtils.getLogger().info("TOE_CLASS_QA {} {}",name,ok?"PASS":"FAIL");
        if(!ok) throw new IllegalStateException(name);
    }
}
