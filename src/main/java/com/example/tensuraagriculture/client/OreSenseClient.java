package com.example.tensuraagriculture.client;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.example.tensuraagriculture.network.OreSenseNetwork;

import io.github.manasmods.tensura.ability.SkillClientUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

public class OreSenseClient {
    private OreSenseClient() {}

    public static void init() {
        OreSenseClientState.init();
        // Show remaining pulse time above the XP bar while a search is active,
        // or a persistent "active" label while the toggled sense is running.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                net.neoforged.neoforge.client.event.RenderGuiEvent.Post.class, e -> {
                    if (!OreSenseClientState.isPulsing() && !OreSenseClientState.isPersistent()) {
                        return;
                    }
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.player == null) {
                        return;
                    }
                    Component text;
                    if (OreSenseClientState.isPulsing()) {
                        String seconds = String.format(java.util.Locale.ROOT, "%.1f",
                                OreSenseClientState.remainingTicks() / 20.0);
                        text = Component.translatable(
                                "tensuraagriculture.ore_sense.duration", seconds);
                    } else {
                        text = Component.translatable("tensuraagriculture.ore_sense.active");
                    }
                    int x = mc.getWindow().getGuiScaledWidth() / 2;
                    int y = mc.getWindow().getGuiScaledHeight() - 40;
                    e.getGuiGraphics().drawCenteredString(mc.font, text, x, y,
                            OreSenseClientState.isPulsing() ? 0xFFFFAA : 0xAAFFAA);
                });
        SkillClientUtils.XRAY_TYPES.add(player -> {
            if (!OreSenseClientState.isActive()
                    || player != Minecraft.getInstance().player) {
                return null;
            }
            return new SkillClientUtils.XrayType(OreSenseClientState::matches,
                    OreSenseClientState.radius(), 1.0f, 0.75f, 0.1f, 0.55f);
        });
    }

    public static void openScreen(List<String> discovered, List<String> selected,
            int pickLimit, boolean mastered) {
        Minecraft.getInstance().setScreen(
                new OreSenseScreen(discovered, selected, pickLimit, mastered));
    }

    private record Entry(String id, ItemStack icon, Component name) {}

    private static final class OreSenseScreen extends Screen {
        private static final int ROW_HEIGHT = 18;

        private final List<Entry> all = new ArrayList<>();
        private final Set<String> selected = new LinkedHashSet<>();
        private final int pickLimit;
        private final boolean mastered;

        private EditBox searchBox;
        private Button closeButton;
        private int scroll;
        private int listTop;
        private int listHeight;
        private int listWidth;

        OreSenseScreen(List<String> discovered, List<String> selectedIds,
                int pickLimit, boolean mastered) {
            super(Component.translatable("tensuraagriculture.skill.ore_sense"));
            this.pickLimit = pickLimit;
            this.mastered = mastered;
            for (String id : selectedIds) {
                this.selected.add(com.example.tensuraagriculture.ore.OreSenseData
                        .normalizeOreId(id));
            }
            // Group variants (e.g. iron_ore + deepslate_iron_ore) into one entry,
            // preferring the non-deepslate block for icon and name.
            java.util.Map<String, ResourceLocation> reps = new java.util.LinkedHashMap<>();
            for (String id : discovered) {
                ResourceLocation rl = ResourceLocation.tryParse(id);
                if (rl == null || !BuiltInRegistries.BLOCK.containsKey(rl)) {
                    continue;
                }
                String norm = com.example.tensuraagriculture.ore.OreSenseData.normalizeOreId(id);
                ResourceLocation cur = reps.get(norm);
                if (cur == null || (cur.getPath().startsWith("deepslate_")
                        && !rl.getPath().startsWith("deepslate_"))) {
                    reps.put(norm, rl);
                }
            }
            for (var e : reps.entrySet()) {
                var block = BuiltInRegistries.BLOCK.get(e.getValue());
                ItemStack icon = block.asItem() == Items.AIR
                        ? new ItemStack(Items.BARRIER)
                        : new ItemStack(block.asItem());
                all.add(new Entry(e.getKey(), icon,
                        Component.translatable(block.getDescriptionId())));
            }
            all.sort((a, b) -> a.name.getString().compareToIgnoreCase(b.name.getString()));
        }

        @Override
        protected void init() {
            int panelW = Math.min(220, this.width - 40);
            int panelH = Math.min(190, this.height - 40);
            int left = (this.width - panelW) / 2;
            int top = (this.height - panelH) / 2;

            int searchY = top + 16;
            this.searchBox = new EditBox(this.font, left + 8, searchY, panelW - 16, 12,
                    Component.translatable("screen.tensuraagriculture.ore_sense.search"));
            this.searchBox.setHint(Component.translatable("screen.tensuraagriculture.ore_sense.search"));
            this.searchBox.setMaxLength(64);
            this.addRenderableWidget(this.searchBox);

            this.listTop = searchY + 16;
            this.listHeight = panelH - (this.listTop - top) - 22;
            this.listWidth = panelW - 16;

            this.closeButton = Button.builder(
                    Component.translatable("gui.done"),
                    b -> onClose())
                    .bounds(left + panelW / 2 - 50, top + panelH - 18, 100, 16)
                    .build();
            this.addRenderableWidget(this.closeButton);
            this.setInitialFocus(this.searchBox);
        }

        private List<Entry> visibleEntries() {
            String filter = this.searchBox == null ? "" : this.searchBox.getValue().trim().toLowerCase();
            List<Entry> out = new ArrayList<>();
            for (Entry e : all) {
                if (filter.isEmpty()
                        || e.name.getString().toLowerCase().contains(filter)
                        || e.id.contains(filter)) {
                    out.add(e);
                }
            }
            return out;
        }

        @Override
        public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            super.renderBackground(graphics, mouseX, mouseY, partialTick);
            int panelW = Math.min(220, this.width - 40);
            int panelH = Math.min(190, this.height - 40);
            int left = (this.width - panelW) / 2;
            int top = (this.height - panelH) / 2;

            graphics.fill(left, top, left + panelW, top + panelH, 0xC0101015);
            graphics.renderOutline(left, top, panelW, panelH, 0xFF8B8B8B);
            graphics.drawCenteredString(this.font, this.title, this.width / 2, top + 5, 0xFFFFFF);

            List<Entry> visible = visibleEntries();
            int maxScroll = Math.max(0, visible.size() * ROW_HEIGHT - this.listHeight);
            this.scroll = Math.max(0, Math.min(this.scroll, maxScroll));

            graphics.enableScissor(left + 8, this.listTop, left + 8 + this.listWidth,
                    this.listTop + this.listHeight);
            int y = this.listTop - this.scroll;
            for (Entry e : visible) {
                if (y + ROW_HEIGHT > this.listTop && y < this.listTop + this.listHeight) {
                    boolean sel = this.selected.contains(e.id);
                    if (sel) {
                        graphics.fill(left + 8, y, left + 8 + this.listWidth, y + ROW_HEIGHT, 0xFF3A4A2A);
                    } else if (mouseX >= left + 8 && mouseX < left + 8 + this.listWidth
                            && mouseY >= y && mouseY < y + ROW_HEIGHT) {
                        graphics.fill(left + 8, y, left + 8 + this.listWidth, y + ROW_HEIGHT, 0xFF2A2A30);
                    }
                    graphics.renderItem(e.icon, left + 11, y + 1);
                    graphics.drawString(this.font, e.name, left + 30, y + 5, 0xE0E0E0, false);
                    if (sel) {
                        graphics.drawString(this.font, ">", left + 8 + this.listWidth - 10,
                                y + 5, 0x7CFC00, false);
                    }
                }
                y += ROW_HEIGHT;
            }
            graphics.disableScissor();

            if (!visible.isEmpty()) {
                int trackH = this.listHeight;
                int thumbH = Math.max(12, trackH * trackH / Math.max(1, visible.size() * ROW_HEIGHT));
                int thumbY = this.listTop + (trackH - thumbH) * this.scroll / Math.max(1, maxScroll);
                graphics.fill(left + 8 + this.listWidth, this.listTop,
                        left + 8 + this.listWidth + 4, this.listTop + trackH, 0xFF1A1A1E);
                graphics.fill(left + 8 + this.listWidth, thumbY,
                        left + 8 + this.listWidth + 4, thumbY + thumbH, 0xFF8B8B8B);
            }

            if (this.pickLimit >= 0) {
                graphics.drawString(this.font, Component.translatable(
                        "screen.tensuraagriculture.ore_sense.selected",
                        this.selected.size(), this.pickLimit),
                        left + 8, top + panelH - 26, 0xAAAAAA, false);
            } else {
                graphics.drawString(this.font, Component.translatable(
                        "screen.tensuraagriculture.ore_sense.selected_mastered",
                        this.selected.size()),
                        left + 8, top + panelH - 26, 0xAAAAAA, false);
            }
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            int panelW = Math.min(220, this.width - 40);
            int left = (this.width - panelW) / 2;
            int listRight = left + 8 + this.listWidth;
            if (button == 0 && mouseX >= left + 8 && mouseX < listRight
                    && mouseY >= this.listTop && mouseY < this.listTop + this.listHeight) {
                List<Entry> visible = visibleEntries();
                // scroll is in pixels; fold it into the Y position before
                // dividing into rows, not into the resulting row index.
                int index = (int) ((mouseY - this.listTop + this.scroll) / ROW_HEIGHT);
                if (index >= 0 && index < visible.size()) {
                    Entry e = visible.get(index);
                    String id = e.id;
                    if (this.selected.contains(id)) {
                        this.selected.remove(id);
                    } else if (this.mastered || this.pickLimit < 0
                            || this.selected.size() < this.pickLimit) {
                        this.selected.add(id);
                    } else {
                        return true;
                    }
                    return true;
                }
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }

        @Override
        public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
            List<Entry> visible = visibleEntries();
            int maxScroll = Math.max(0, visible.size() * ROW_HEIGHT - this.listHeight);
            this.scroll = Math.max(0, Math.min(maxScroll, this.scroll - (int) (scrollY * ROW_HEIGHT)));
            return true;
        }

        @Override
        public void onClose() {
            sendSelection();
            super.onClose();
        }

        private void sendSelection() {
            PacketDistributor.sendToServer(new OreSenseNetwork.SelectPayload(List.copyOf(this.selected)));
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
