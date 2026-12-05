package com.scarasol.zombiekit.client.screen;

import com.scarasol.zombiekit.init.ZombieKitKeyMappings;
import com.scarasol.zombiekit.item.api.ArmorAttachment;
import com.scarasol.zombiekit.item.api.ArmorEffect;
import com.scarasol.zombiekit.item.armor.attachment.ArmorLoadout;
import com.scarasol.zombiekit.network.ArmorAttachmentPacket;
import com.scarasol.zombiekit.network.NetworkHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.List;

/** TUD 式空心轮盘，松键确认当前扇区。 */
public class ArmorWheelScreen extends Screen {
    private record Choice(ArmorLoadout.Entry entry, ArmorEffect.Action action) {}
    private final List<Choice> choices;
    private int selected = -1;
    private ArmorWheelScreen(List<Choice> choices) {
        super(Component.translatable("key.zombiekit.armor_wheel"));
        this.choices = choices;
    }
    public boolean isPauseScreen() { return false; }
    public static void onWheelPress(Minecraft minecraft) {
        var player = minecraft.player;
        if (player == null) return;
        List<Choice> choices = new ArrayList<>();
        for (var entry : ArmorLoadout.slots(player))
            if (entry.stack().getItem() instanceof ArmorAttachment part)
                for (var effect : part.getEffects(entry.stack()))
                    if (effect instanceof ArmorEffect.Action action && action.state(player,entry.stack()) != ArmorEffect.Action.State.HIDDEN)
                        choices.add(new Choice(entry,action));
        if (choices.size() == 1) {
            Choice choice = choices.get(0);
            if (choice.action.state(player, choice.entry.stack()) == ArmorEffect.Action.State.DISABLED) {
                var hint = choice.action.text(choice.entry.stack()).orElseGet(() ->
                        Component.translatable("armor.zombiekit.action_unavailable", choice.entry.stack().getHoverName()));
                player.displayClientMessage(hint, true);
            } else {
                activate(player, choice);
            }
        } else if (ZombieKitKeyMappings.ARMOR_WHEEL.isDown()) {
            minecraft.setScreen(new ArmorWheelScreen(choices));
        }
    }

    private static void activate(LocalPlayer player, Choice choice) {
        if (choice.action.state(player,choice.entry.stack()) == ArmorEffect.Action.State.ENABLED)
            NetworkHandler.PACKET_HANDLER.sendToServer(ArmorAttachmentPacket.create(player,choice.entry.path(),-1,choice.action.id()));
    }
    @Override
    public void render(GuiGraphics g,int mx,int my,float partial) {
        int cx=width/2, cy=height/2, outer=Math.min(90,Math.min(width,height)/2-16), inner=outer*28/90;
        if (choices.isEmpty()) {
            g.drawCenteredString(font,Component.translatable("armor.zombiekit.no_actions"),cx,cy,0xffffffff);
            return;
        }
        double dist=Math.hypot(mx-cx,my-cy);
        double tau=Math.PI*2, step=tau/choices.size();
        selected=dist<inner || dist>outer ? -1 : (int)(((Math.atan2(my-cy,mx-cx)+Math.PI/2+tau)%tau)/step);
        WheelMenuRender.drawWheel(g,cx,cy,outer,inner,choices.size(),selected,0xc11a1a1a,0xafa4a39b,0x80eeeeee,0.6f,1.2f);
        for (int i=0;i<choices.size();i++) {
            var c=choices.get(i);
            double angle=(i+0.5)*step-Math.PI/2;
            int x=cx+(int)(Math.cos(angle)*(outer+inner)/2)-8;
            int y=cy+(int)(Math.sin(angle)*(outer+inner)/2)-8;
            var icon=c.action.icon(c.entry.stack());
            boolean disabled = c.action.state(minecraft.player,c.entry.stack()) == ArmorEffect.Action.State.DISABLED;
            if (disabled) {
                g.flush();
                g.setColor(0.8F, 0.8F, 0.8F, 1.0F);
            }
            if (icon.isPresent()) g.blit(icon.get(),x,y,0,0,16,16,16,16);
            else g.renderItem(c.entry.stack(),x,y);
            if (disabled) {
                g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
                drawUnavailableBadge(g, x + 12, y + 11);
            }
            if (i==selected) c.action.text(c.entry.stack()).ifPresent(t->g.drawCenteredString(font,t,cx,cy+outer+4,0xffffffff));
        }
    }

    private static void drawUnavailableBadge(GuiGraphics g, int x, int y) {
        int rim = 0xff452724, red = 0xffb45549;
        g.fill(x + 2, y, x + 7, y + 9, 201, rim);
        g.fill(x, y + 2, x + 9, y + 7, 201, rim);
        g.fill(x + 1, y + 1, x + 8, y + 8, 201, rim);
        g.fill(x + 2, y + 1, x + 7, y + 8, 202, red);
        g.fill(x + 1, y + 2, x + 8, y + 7, 202, red);
        g.fill(x + 2, y + 4, x + 7, y + 5, 203, 0xfffff3dd);
    }

    @Override
    public boolean keyReleased(int key,int scan,int mods) {
        if (!ZombieKitKeyMappings.ARMOR_WHEEL.matches(key,scan)) return super.keyReleased(key,scan,mods);
        if (selected>=0 && selected<choices.size()) activate(minecraft.player,choices.get(selected));
        onClose();
        return true;
    }
}
