package com.scarasol.zombiekit.client.screen;

import com.scarasol.zombiekit.item.armor.attachment.ArmorLoadout;
import com.scarasol.zombiekit.item.armor.attachment.ArmorLoadout.Entry;
import com.scarasol.zombiekit.item.armor.attachment.ArmorLoadout.Path;
import com.scarasol.zombiekit.network.ArmorAttachmentPacket;
import com.scarasol.zombiekit.network.NetworkHandler;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import com.scarasol.zombiekit.item.armor.Camouflage;
import com.scarasol.zombiekit.item.armor.TacticalArmor;
import com.scarasol.zombiekit.network.ArmorPaintPacket;
import org.joml.Quaternionf;
import java.util.*;

/** 穿戴预览、宿主槽和贴边弹窗使用同一份服务端同步的穿戴数据。 */
public class ArmorModificationScreen extends Screen {
    private static final ResourceLocation SLOTS = new ResourceLocation("zombiekit", "textures/screens/gui/armor_slots.png");
    private record Box(int x, int y, int w, int h) {
        boolean contains(double mx, double my) { return mx >= x && mx < x+w && my >= y && my < y+h; }
    }
    private record Cell(Entry entry, Box box, boolean locked) {}
    private record Choice(int index, Box box, boolean available) {}
    private final List<Cell> cells = new ArrayList<>();
    private final List<Choice> choices = new ArrayList<>();
    private Path selected;
    private Box popup;
    private float angle;
    private boolean dragging;
    private boolean painting;
    private EquipmentSlot paintSlot = EquipmentSlot.CHEST;
    private Camouflage sample;
    private ItemStack sampleHost = ItemStack.EMPTY;
    private final Map<Box, EquipmentSlot> garments = new LinkedHashMap<>();
    private final Map<Box, Camouflage> swatches = new LinkedHashMap<>();
    private Box confirm;
    private int paintScroll, maxPaintScroll;
    private static final List<EquipmentSlot> GARMENTS = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static final ResourceLocation SWATCHES = new ResourceLocation("zombiekit","textures/screens/gui/camouflage_swatches.png");
    private static final int GOLD = 0xffeac574;
    private static final float SLOT_LABEL_SCALE = 0.8F;
    private int scroll, maxScroll, choiceRow, maxChoiceRow;

    public ArmorModificationScreen() { super(Component.translatable("armor.zombiekit.fitting")); }
    private Component name(ResourceLocation id) { return Component.translatable(id.toLanguageKey("armor")); }
    public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        var player = minecraft.player;
        if (player == null) return;
        g.fill(0, 0, width, height, 0xc20c1010);
        int panel = width / 2, margin = Math.max(8, (width - 440) / 2);
        int previewHeight = height - 21;
        int size = Math.min((previewHeight - 44) / 2, (panel - margin) / 2);
        int feet = (previewHeight + (int)(size * 1.8)) / 2;
        if (painting) refreshSample(player);
        renderPreview(g, player, (margin + panel) / 2, feet, size);
        g.drawString(font, title, margin, 8, 0xffeeeeee);
        command(g, tab(false), text("attachments"), !painting, true, mx, my);
        command(g, tab(true), text("paint"), painting, true, mx, my);
        cells.clear();
        choices.clear();
        popup = null;
        if (painting) {
            renderPaint(g, player, panel, mx, my);
            return;
        }
        var slots = ArmorLoadout.slots(player);
        var locks = ArmorLoadout.locks(slots);
        var groups = new LinkedHashMap<ResourceLocation, List<Entry>>();
        for (Entry entry : slots) if (entry.path().slots().size() == 1)
            groups.computeIfAbsent(entry.slot().partId(), ignored -> new ArrayList<>()).add(entry);
        int y = 22 - scroll;
        int rowHeight = 22 + font.lineHeight;
        g.enableScissor(panel - 6, 19, width, height - 3);
        for (var group : groups.entrySet()) {
            g.drawString(font, name(group.getKey()), panel, y, 0xffdddddd);
            y += font.lineHeight + 2;
            List<Entry> parents = group.getValue();
            int stride = slotStride(parents);
            int cols = Mth.clamp((width-panel-2)/stride,1,4);
            for (int start = 0; start < parents.size(); start += cols) {
                var row = parents.subList(start, Math.min(start + cols, parents.size()));
                for (int i = 0; i < row.size(); i++) addCell(row.get(i), panel + (stride-23)/2 + stride*i, y, locks);
                y += rowHeight;
                for (Entry parent : row) {
                    var children = slots.stream().filter(entry -> {
                        var path = entry.path();
                        return path.root() == parent.path().root() && path.slots().size() == 2 && path.slots().get(0).equals(parent.slot().slotId());
                    }).toList();
                    int childStride = slotStride(children);
                    int childCols = Mth.clamp((width-panel-10)/childStride,1,4);
                    for (int i = 0; i < children.size(); i++) {
                        int x = panel + 8 + (childStride-23)/2 + (i % childCols) * childStride;
                        if (i % childCols == 0) g.fill(x-5, y-3, x-4, y+10, 0xff929896);
                        g.fill(x-5,y+9,x,y+10,0xff929896);
                        addCell(children.get(i), x, y, locks);
                        if ((i+1) % childCols == 0 || i+1 == children.size()) y += rowHeight;
                    }
                }
            }
            y += 2;
        }
        maxScroll = Math.max(0, y + scroll - height + 4);
        scroll = Math.min(scroll, maxScroll);
        Cell active = null;
        for (Cell cell : cells) {
            boolean chosen = cell.entry.path().equals(selected);
            Box b = cell.box;
            boolean hovered = selected == null && b.contains(mx,my);
            drawSlot(g, b, cell.entry.stack().isEmpty(), cell.locked, chosen || hovered);
            if (!cell.entry.stack().isEmpty()) {
                if (chosen) {
                    int color = ArmorLoadout.exchange(player, selected, -1, false) ? 0xffeeeeee : 0xff777777;
                    g.fill(b.x+8,b.y+3,b.x+10,b.y+11,color);
                    g.fill(b.x+6,b.y+8,b.x+12,b.y+10,color);
                    g.fill(b.x+7,b.y+10,b.x+11,b.y+11,color);
                    g.fill(b.x+4,b.y+12,b.x+5,b.y+15,color);
                    g.fill(b.x+13,b.y+12,b.x+14,b.y+15,color);
                    g.fill(b.x+4,b.y+14,b.x+14,b.y+15,color);
                } else g.renderItem(cell.entry.stack(),b.x+1,b.y+1);
            }
            if (chosen && !cell.locked) {
                active = cell;
                g.renderOutline(b.x-1,b.y-1,20,20,0xffeac574);
            } else if (selected != null) g.fill(b.x,b.y,b.x+18,b.y+18,200,0x88000000);
            g.pose().pushPose();
            g.pose().translate(b.x+b.w/2, b.y+b.h+2, 0);
            g.pose().scale(SLOT_LABEL_SCALE, SLOT_LABEL_SCALE, 1);
            g.drawCenteredString(font,name(cell.entry.slot().slotId()),0,0,
                    chosen ? GOLD : cell.locked || selected != null ? 0xff929896 : 0xffc7ccc8);
            g.pose().popPose();
        }
        g.disableScissor();
        if (active != null) {
            drawAnchor(g,active,(margin+panel)/2,feet,size);
            g.pose().pushPose();
            g.pose().translate(0,0,300);
            drawPicker(g, active, mx, my);
            g.pose().popPose();
        }
        else selected = null;
        if (groups.isEmpty()) g.drawWordWrap(font, Component.translatable("armor.zombiekit.no_host"),panel,30,width-panel-8,0xffaaaaaa);
        if (popup == null || !popup.contains(mx,my)) {
            for (Cell cell : cells) if (my >= 19 && cell.box.contains(mx,my)) {
                var stack = cell.entry.stack();
                var label = name(cell.entry.slot().slotId()).copy().append(" / ").append(stack.isEmpty()
                        ? Component.translatable(cell.locked ? "armor.zombiekit.locked" : "armor.zombiekit.empty") : stack.getHoverName());
                if (cell.entry.path().equals(selected) && !stack.isEmpty())
                    label = Component.translatable(ArmorLoadout.exchange(player, selected, -1, false) ? "armor.zombiekit.remove" : "armor.zombiekit.full", stack.getHoverName());
                if (stack.isEmpty()) {
                    g.renderTooltip(font,label,mx,my);
                } else {
                    var lines = new ArrayList<>(getTooltipFromItem(minecraft, stack));
                    if (!lines.isEmpty()) lines.remove(0);
                    lines.add(0, label);
                    g.renderComponentTooltip(font,lines,mx,my);
                }
                break;
            }
        }
    }
    private void renderPreview(GuiGraphics graphics, LocalPlayer player, int x, int y, int size) {
        float bodyYaw = player.yBodyRot;
        float yaw = player.getYRot();
        float pitch = player.getXRot();
        float headYaw = player.yHeadRot;
        float previousHeadYaw = player.yHeadRotO;
        var armorInventory = player.getInventory().armor;
        ItemStack original = armorInventory.get(paintSlot.getIndex());
        boolean tryOn = painting && sample != null && original.getItem() instanceof TacticalArmor && sample != Camouflage.of(original);
        try {
            if (tryOn) {
                ItemStack preview = original.copy();
                sample.apply(preview);
                armorInventory.set(paintSlot.getIndex(), preview);
            }
            // 原版物品栏以 180 度为正面。拖动只旋转整个人物的预览矩阵。
            player.yBodyRot = player.yHeadRot = player.yHeadRotO = 180.0F;
            player.setYRot(180.0F);
            player.setXRot(0.0F);
            var rotation = new Quaternionf().rotateZ((float)Math.PI).rotateY((float)Math.toRadians(angle));
            InventoryScreen.renderEntityInInventory(graphics, x, y, size, rotation, null, player);
        } finally {
            if (tryOn) armorInventory.set(paintSlot.getIndex(), original);
            player.yBodyRot = bodyYaw;
            player.setYRot(yaw);
            player.setXRot(pitch);
            player.yHeadRot = headYaw;
            player.yHeadRotO = previousHeadYaw;
        }
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("armor.zombiekit." + key, args);
    }

    private int commandWidth() {
        return Math.min(82, (width / 2 - 14) / 2);
    }

    private Box tab(boolean paint) {
        int w = commandWidth();
        int center = (Math.max(8, (width - 440) / 2) + width / 2) / 2;
        return new Box(center + (paint ? 2 : -w-2), height-22, w, 18);
    }

    private void command(GuiGraphics g, Box box, Component label, boolean active, boolean enabled, int mx, int my) {
        boolean hover = enabled && box.contains(mx,my);
        g.fill(box.x,box.y,box.x+box.w,box.y+box.h,0xff29312f);
        g.renderOutline(box.x,box.y,box.w,box.h,!enabled ? 0xff555a57 : active || hover ? GOLD : 0xff939c98);
        g.drawCenteredString(font,label,box.x+box.w/2,box.y+(box.h-font.lineHeight)/2,
                !enabled ? 0xff858b86 : active || hover ? GOLD : 0xffdddddd);
    }

    private void refreshSample(LocalPlayer player) {
        if (!(player.getItemBySlot(paintSlot).getItem() instanceof TacticalArmor))
            for (var slot : GARMENTS) if (player.getItemBySlot(slot).getItem() instanceof TacticalArmor) {
                paintSlot = slot;
                break;
            }
        var host = player.getItemBySlot(paintSlot);
        if (!ItemStack.matches(sampleHost,host)) sampleHost = host.copy();
        if (sample == null && host.getItem() instanceof TacticalArmor) sample = Camouflage.of(host);
    }

    private boolean canSpray(LocalPlayer player) {
        return sample != null && !player.isSpectator() && sampleHost.getItem() instanceof TacticalArmor
                && ItemStack.matches(sampleHost, player.getItemBySlot(paintSlot))
                && sample != Camouflage.of(sampleHost) && sample.count(player) > 0;
    }

    private void renderPaint(GuiGraphics g, LocalPlayer player, int x, int mx, int my) {
        garments.clear();
        swatches.clear();
        confirm = null;
        int stride = 32;
        for (var color : Camouflage.values()) stride = Math.max(stride,font.width(color.label())+4);
        int cols = Mth.clamp((width-x-4)/stride,1,6);
        int rows = (Camouflage.values().length + cols-1)/cols;
        maxPaintScroll = sampleHost.isEmpty() ? 0 : Math.max(0,141 + rows*35-height);
        paintScroll = Mth.clamp(paintScroll,0,maxPaintScroll);
        int y = 10-paintScroll;
        g.drawString(font, text("paint"), x, y, 0xffeeeeee);
        y += 17;
        for (var slot : GARMENTS) {
            var host = player.getItemBySlot(slot);
            int sx = x + GARMENTS.indexOf(slot)*22;
            Box b = new Box(sx,y,18,18);
            boolean available = host.getItem() instanceof TacticalArmor;
            drawSlot(g,b,!available,false,available && (slot == paintSlot || b.contains(mx,my)));
            if (available) {
                g.renderItem(host,sx+1,y+1);
                garments.put(b,slot);
            } else g.fill(sx,y,sx+18,y+18,0x88000000);
        }
        y += 24;
        if (!(sampleHost.getItem() instanceof TacticalArmor)) {
            g.drawWordWrap(font,text("no_paint_host"),x,y,width-x-4,0xffaaaaaa);
            return;
        }
        Camouflage current = Camouflage.of(sampleHost);
        g.drawString(font,text("paint_target",text("piece."+paintSlot.getName()),current.label()),x,y,0xffdddddd);
        y += 18;
        g.drawString(font,text("patterns"),x,y,0xffa4afa8);
        y += 12;
        for (var color : Camouflage.values()) {
            int sx = x + color.ordinal()%cols*stride, sy = y + color.ordinal()/cols*35;
            Box b = new Box(sx,sy,30,20);
            swatches.put(b,color);
            g.fill(sx,sy,sx+30,sy+20,0xff29312f);
            g.blit(SWATCHES,sx+1,sy+1,color.ordinal()*28,0,28,18,168,18);
            g.renderOutline(sx,sy,30,20,color == sample || b.contains(mx,my) ? GOLD : 0xff939c98);
            int count = color.count(player);
            String number = String.valueOf(count);
            g.drawString(font,number,sx+28-font.width(number),sy+10,count>0 ? 0xffffffff : 0xffb6b6b6);
            if (color == current) g.drawString(font,"\u2713",sx+2,sy+1,0xffffffff);
            g.drawCenteredString(font,color.label(),sx+15,sy+22,color == sample ? GOLD : 0xffdddddd);
        }
        y += rows*35+3;
        g.drawString(font,text("sample",sample.label()),x,y,GOLD);
        y += 13;
        g.renderItem(new ItemStack(sample.dye()),x,y);
        g.drawString(font,text("cost",sample.dye().getDescription()),x+20,y+4,0xffdddddd);
        confirm = new Box(x,y+22,commandWidth(),18);
        command(g,confirm,text("confirm_paint"),true,canSpray(player),mx,my);
        for (var entry : garments.entrySet()) if (entry.getKey().contains(mx,my))
            g.renderTooltip(font,player.getItemBySlot(entry.getValue()).getHoverName(),mx,my);
    }

    private int slotStride(List<Entry> entries) {
        int widest = 18;
        for (Entry entry : entries) widest = Math.max(widest,Mth.ceil(font.width(name(entry.slot().slotId())) * SLOT_LABEL_SCALE));
        return widest + 5;
    }

    private void addCell(Entry e,int x,int y,Set<ResourceLocation> locks) {
        cells.add(new Cell(e,new Box(x,y,18,18),locks.contains(e.slot().slotId())));
    }
    /** 改装格使用薄框和半透明底，给空位和被锁位置各自的标记。 */
    private void drawSlot(GuiGraphics g, Box box, boolean empty, boolean locked, boolean focus) {
        int frame = locked ? 4 : (focus ? 2 : 0) + (empty ? 1 : 0);
        g.blit(SLOTS, box.x, box.y, frame*18, 0, 18, 18, 90, 18);
    }
    private void drawAnchor(GuiGraphics g, Cell cell, int center, int feet, int size) {
        ResourceLocation group = cell.entry.slot().partId();
        if (!group.getNamespace().equals("zombiekit")) return;
        double anchorY = switch (group.getPath()) {
            case "head" -> 1.67;
            case "torso" -> 1.20;
            case "upper_limbs" -> 1.28;
            case "lower_limbs" -> 0.43;
            default -> -1;
        };
        if (anchorY < 0) return;
        double yaw = Math.toRadians(angle);
        double side = group.getPath().equals("upper_limbs") ? .35 : 0;
        double x = center + size * (side * Math.cos(yaw) + .19 * Math.sin(yaw));
        double y = feet - size * anchorY;
        double dx = cell.box.x - 2 - x;
        double dy = cell.box.y + 9 - y;
        var pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.mulPose(new Quaternionf().rotationZ((float)Math.atan2(dy, dx)));
        pose.scale((float)Math.hypot(dx, dy), 1, 1);
        pose.translate(0, -.5, 0);
        g.fill(0, 0, 1, 1, 0x90959587);
        pose.popPose();
    }
    private void drawPicker(GuiGraphics g, Cell cell, int mx, int my) {
        var player = minecraft.player;
        List<Integer> candidates = new ArrayList<>();
        for (int i = 0; i < player.getInventory().items.size(); i++)
            if (cell.entry.slot().accepts().test(player.getInventory().getItem(i))) candidates.add(i);
        Box b = cell.box;
        int room = Math.max(b.x-3,width-b.x-21);
        int w = Math.min(132,room);
        int cols = Mth.clamp((w-8)/20,1,4);
        int rows = Math.max(1,(candidates.size()+cols-1)/cols);
        int visible = Math.min(rows,Math.max(1,(height-44)/20));
        maxChoiceRow = rows-visible;
        choiceRow = Mth.clamp(choiceRow,0,maxChoiceRow);
        int h = 32+visible*20;
        int x = b.x+20+w <= width ? b.x+20 : b.x-2-w;
        int y = Mth.clamp(b.y,1,Math.max(1,height-h-1));
        popup = new Box(x,y,w,h);
        g.fill(x,y,x+w,y+h,0xff242725);
        g.renderOutline(x,y,w,h,0xff898f87);
        Component breadcrumb = name(cell.entry.slot().slotId());
        if (cell.entry.path().slots().size() == 2) {
            var host = ArmorLoadout.child(player.getItemBySlot(selected.root()),selected.slots().get(0));
            breadcrumb = host.getHoverName().copy().append(" / ").append(breadcrumb);
        }
        g.drawString(font,font.plainSubstrByWidth(breadcrumb.getString(),w-20),x+4,y+4,0xffeeeeee);
        g.drawString(font,"\u00d7",x+w-11,y+3,0xffdddddd);
        Component current = cell.entry.stack().isEmpty() ? Component.translatable("armor.zombiekit.empty") :
                Component.translatable("armor.zombiekit.installed",cell.entry.stack().getHoverName());
        g.drawString(font,font.plainSubstrByWidth(current.getString(),w-8),x+4,y+16,0xffbcbeb9);
        if (candidates.isEmpty()) g.drawString(font,Component.translatable("armor.zombiekit.no_choices"),x+4,y+32,0xffaaaaaa);
        for (int j=choiceRow*cols; j<Math.min(candidates.size(),(choiceRow+visible)*cols); j++) {
            int index=candidates.get(j), sx=x+4+(j%cols)*20, sy=y+29+(j/cols-choiceRow)*20;
            var stack=player.getInventory().getItem(index);
            boolean ok=ArmorLoadout.exchange(player,selected,index,false);
            Box choice = new Box(sx,sy,18,18);
            choices.add(new Choice(index,choice,ok));
            drawSlot(g, choice, false, false, ok && choice.contains(mx,my));
            g.renderItem(stack,sx+1,sy+1);
            g.renderItemDecorations(font,stack,sx+1,sy+1);
            if (!ok) g.fill(sx,sy,sx+18,sy+18,200,0x99000000);
        }
        for (Choice choice : choices) if (choice.box.contains(mx,my)) {
            var stack = player.getInventory().getItem(choice.index);
            var lines = new ArrayList<>(getTooltipFromItem(minecraft,stack));
            if (!choice.available) lines.add(Component.translatable("armor.zombiekit.unavailable"));
            g.renderComponentTooltip(font,lines,mx,my);
        }
    }
    private void exchange(int index) {
        NetworkHandler.PACKET_HANDLER.sendToServer(ArmorAttachmentPacket.create(minecraft.player,selected,index,null));
        selected=null;
    }
    public boolean mouseClicked(double x,double y,int button) {
        if (button != 0) return false;
        if (popup != null && popup.contains(x,y)) {
            if (x >= popup.x+popup.w-15 && y < popup.y+15) selected=null;
            else for (Choice c : choices) if (c.available && c.box.contains(x,y)) { exchange(c.index); break; }
            return true;
        }
        if (selected != null) {
            for (Cell c : cells) if (c.entry.path().equals(selected) && c.box.contains(x,y)) {
                if (c.entry.stack().isEmpty()) selected=null;
                else if (ArmorLoadout.exchange(minecraft.player,selected,-1,false)) exchange(-1);
                return true;
            }
            selected=null;
            return true;
        }
        if (tab(false).contains(x,y) || tab(true).contains(x,y)) {
            boolean openPaint = tab(true).contains(x,y);
            if (openPaint && !painting) sample = null;
            painting = openPaint;
            return true;
        }
        if (painting && x >= width/2) {
            for (var entry : garments.entrySet()) if (entry.getKey().contains(x,y)) {
                paintSlot = entry.getValue();
                refreshSample(minecraft.player);
                return true;
            }
            for (var entry : swatches.entrySet()) if (entry.getKey().contains(x,y)) {
                sample = entry.getValue();
                return true;
            }
            if (confirm != null && confirm.contains(x,y) && canSpray(minecraft.player))
                NetworkHandler.PACKET_HANDLER.sendToServer(new ArmorPaintPacket(minecraft.player,paintSlot,sample));
            return true;
        }
        if (x < width/2) { dragging=true; return true; }
        for (Cell c : cells) if (y >= 19 && c.box.contains(x,y) && !c.locked) {
            selected=c.entry.path(); choiceRow=0; return true;
        }
        return false;
    }
    public boolean mouseDragged(double x,double y,int button,double dx,double dy) {
        if (!dragging || button!=0) return false;
        angle=(angle+(float)dx*2)%360;
        return true;
    }
    public boolean mouseReleased(double x,double y,int button) { dragging=false; return super.mouseReleased(x,y,button); }
    public boolean mouseScrolled(double x,double y,double delta) {
        if (painting) {
            if (x >= width/2) paintScroll = Mth.clamp(paintScroll-(int)Math.signum(delta)*20,0,maxPaintScroll);
            return true;
        }
        if (selected != null) choiceRow=Mth.clamp(choiceRow-(int)Math.signum(delta),0,maxChoiceRow);
        else scroll=Mth.clamp(scroll-(int)Math.signum(delta)*20,0,maxScroll);
        return true;
    }
    public boolean keyPressed(int key,int scan,int mods) {
        if (key==256 && selected!=null) { selected=null; return true; }
        return super.keyPressed(key,scan,mods);
    }
}
