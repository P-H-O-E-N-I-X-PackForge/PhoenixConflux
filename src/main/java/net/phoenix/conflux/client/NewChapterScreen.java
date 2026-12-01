package net.phoenix.conflux.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.phoenix.conflux.ConfluxDataType;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The settings of a whole research tree (a "chapter"): its title, where it is filed, which discipline it belongs to or is
 * locked to, what opens it, and what leaving the discipline costs. Used to create a chapter and to edit one.
 */
@OnlyIn(Dist.CLIENT)
public final class NewChapterScreen extends FitScreen {

    /**
     * @param discipline    the discipline this is the MAIN tree of ("discipline" in the file)
     * @param requires      the only discipline that can use this tree ("requires_discipline")
     * @param milestones    comma separated milestones, any of which opens the tree ("requires_milestones")
     * @param milestoneHint shown while the tree is closed ("milestone_hint")
     * @param switchCost    {@code type=amount, type=amount}: what leaving the discipline costs ("switch_cost")
     * @param namespace     the namespace of a new tree's id; ignored when editing
     */
    public record Result(String title, String group, String discipline, String requires, String description, int order,
                         String namespace, String milestones, String milestoneHint, String switchCost) {

        public Result withGroup(String newGroup) {
            return new Result(title, newGroup, discipline, requires, description, order, namespace, milestones,
                    milestoneHint, switchCost);
        }

        public static Result blank(String group, String namespace) {
            return new Result("", group, "", "", "", 0, namespace, "", "", "");
        }

        /** The comma separated milestones as a list. */
        public List<String> milestoneList() {
            List<String> out = new ArrayList<>();
            for (String part : milestones.split(",")) {
                String t = part.trim();
                if (!t.isEmpty()) out.add(t);
            }
            return out;
        }

        /** The switch cost as JSON, or null if there is none. Unknown data types and bad numbers are skipped. */
        public JsonObject switchCostJson() {
            JsonObject out = new JsonObject();
            for (String part : switchCost.split(",")) {
                String[] kv = part.split("=");
                if (kv.length != 2) continue;
                String key = kv[0].trim().toLowerCase();
                boolean known = false;
                for (ConfluxDataType t : ConfluxDataType.values()) known |= t.id().equals(key);
                if (!known) continue;
                try {
                    long amount = Long.parseLong(kv[1].trim());
                    if (amount > 0) out.addProperty(key, amount);
                } catch (NumberFormatException ignored) {}
            }
            return out.size() == 0 ? null : out;
        }

        public static String formatSwitchCost(java.util.Map<ConfluxDataType, Long> cost) {
            StringBuilder sb = new StringBuilder();
            cost.forEach((t, v) -> {
                if (sb.length() > 0) sb.append(", ");
                sb.append(t.id()).append('=').append(v);
            });
            return sb.toString();
        }

        /** Writes every tree-level field into the tree's JSON, removing the ones that are empty. */
        public void applyTo(JsonObject json, boolean includeTitleAndGroup) {
            if (includeTitleAndGroup) {
                json.addProperty("title", title);
                json.addProperty("group", group);
            }
            json.addProperty("description", description);
            put(json, "discipline", discipline);
            put(json, "requires_discipline", requires);
            put(json, "milestone_hint", milestoneHint);
            if (order == 0) json.remove("order");
            else json.addProperty("order", order);
            List<String> list = milestoneList();
            if (list.isEmpty()) json.remove("requires_milestones");
            else {
                JsonArray arr = new JsonArray();
                list.forEach(arr::add);
                json.add("requires_milestones", arr);
            }
            JsonObject sc = switchCostJson();
            if (sc == null) json.remove("switch_cost");
            else json.add("switch_cost", sc);
        }

        private static void put(JsonObject json, String key, String value) {
            if (value.isEmpty()) json.remove(key);
            else json.addProperty(key, value);
        }
    }

    private static final int HEADER_H = 32;
    private static final int FOOTER_H = 32;
    private static final int MARGIN = 14;
    private static final int MAX_W = 520;
    private static final int FIELD_H = 16;
    private static final int SEC_H = 18;

    private enum Section {

        BASIC("Basics"),
        DISCIPLINE("Discipline"),
        OPENING("What opens it"),
        LEAVING("Leaving the discipline (abandonment cost)");

        final String label;

        Section(String label) {
            this.label = label;
        }
    }

    private record Rect(int x, int y, int w, int h) {

        boolean has(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private record Pencil(Rect rect, EditBox box, String heading) {}

    private final Screen parent;
    private final Consumer<Result> onDone;
    private final boolean editing;
    private final Result initial;

    private final EditBox title, group, namespace, discipline, requires, milestones, hint, description, order;
    private final java.util.Map<ConfluxDataType, EditBox> leaving = new java.util.EnumMap<>(ConfluxDataType.class);
    private final List<EditBox> allBoxes = new ArrayList<>();
    private final java.util.Set<Section> collapsed = java.util.EnumSet.noneOf(Section.class);
    private final java.util.Map<Section, Rect> headers = new java.util.EnumMap<>(Section.class);
    private final List<Pencil> pencils = new ArrayList<>();

    private int scroll = 0;
    private int contentH = 0;

    public NewChapterScreen(Screen parent, boolean editing, Result initial, Consumer<Result> onDone) {
        super(Component.literal(editing ? "Edit chapter" : "New chapter"), 380, 240);
        this.parent = parent;
        this.editing = editing;
        this.initial = initial;
        this.onDone = onDone;
        var font = Minecraft.getInstance().font;

        title = box(font, initial.title(), "chapter title");
        group = box(font, initial.group(), "category, such as Discipline/Tier 1");
        namespace = box(font, initial.namespace(), "mypack");
        order = box(font, initial.order() == 0 ? "" : String.valueOf(initial.order()), "0");
        order.setFilter(s -> s.matches("-?[0-9]*"));
        description = box(font, initial.description(), "what the chapter is about");
        discipline = box(font, initial.discipline(), "discipline id: makes this that discipline's main tree");
        requires = box(font, initial.requires(), "discipline id: only that discipline can research it");
        milestones = box(font, initial.milestones(), "milestone names, separated by commas; any one opens the tree");
        hint = box(font, initial.milestoneHint(), "shown while the tree is closed");

        java.util.Map<String, Long> have = new java.util.HashMap<>();
        for (String part : initial.switchCost().split(",")) {
            String[] kv = part.split("=");
            if (kv.length != 2) continue;
            try {
                have.put(kv[0].trim().toLowerCase(), Long.parseLong(kv[1].trim()));
            } catch (NumberFormatException ignored) {}
        }
        for (ConfluxDataType type : ConfluxDataType.values()) {
            if (!type.isAvailable()) continue;
            long v = have.getOrDefault(type.id(), 0L);
            EditBox b = box(font, v == 0 ? "" : String.valueOf(v), "0");
            b.setFilter(s -> s.matches("[0-9]*"));
            leaving.put(type, b);
        }
        if (have.isEmpty()) collapsed.add(Section.LEAVING);
        if (initial.milestones().isBlank() && initial.milestoneHint().isBlank()) collapsed.add(Section.OPENING);
    }

    private EditBox box(net.minecraft.client.gui.Font font, String value, String hintText) {
        EditBox b = new EditBox(font, 0, 0, 100, FIELD_H, Component.empty());
        b.setMaxLength(512);
        b.setHint(Component.literal(hintText));
        b.setValue(value);
        b.moveCursorToStart(false);
        allBoxes.add(b);
        return b;
    }

    @Override
    protected void init() {
        fit();
        for (EditBox b : allBoxes) addRenderableWidget(b);
        setInitialFocus(title);
    }

    private int accent() {
        return ConfluxTheme.accent();
    }

    private int colW() {
        return Math.min(MAX_W, vw - MARGIN * 2);
    }

    private int colX() {
        return (vw - colW()) / 2;
    }

    private int viewTop() {
        return HEADER_H + 1;
    }

    private int viewBottom() {
        return vh - FOOTER_H - 1;
    }

    private Result read() {
        int o = 0;
        try {
            o = Integer.parseInt(order.getValue().trim());
        } catch (NumberFormatException ignored) {}
        StringBuilder cost = new StringBuilder();
        leaving.forEach((type, b) -> {
            String v = b.getValue().trim();
            if (v.isEmpty() || v.equals("0")) return;
            if (cost.length() > 0) cost.append(", ");
            cost.append(type.id()).append('=').append(v);
        });
        String ns = editing ? initial.namespace() : namespace.getValue().trim().toLowerCase();
        return new Result(title.getValue().trim(), group.getValue().trim(), discipline.getValue().trim(),
                requires.getValue().trim(), description.getValue(), o, ns, milestones.getValue().trim(),
                hint.getValue().trim(), cost.toString());
    }

    private void place(EditBox box, int x, int y, int w, int top, int bottom) {
        boolean inView = y + FIELD_H > top && y < bottom;
        box.setX(x);
        box.setY(y);
        box.setWidth(w);
        box.visible = inView;
        box.active = inView;
    }

    private int field(GuiGraphics g, String label, EditBox box, int x, int y, int w, int top, int bottom) {
        if (label != null) {
            g.drawString(font, "§7" + label, x + 4, y, 0xFFFFFF, false);
            y += 10;
        }
        place(box, x, y, w, top, bottom);
        return y + FIELD_H + 8;
    }

    private int pencilField(GuiGraphics g, String label, EditBox box, String heading, int x, int y, int w, int top,
                            int bottom, int mx, int my) {
        g.drawString(font, "§7" + label, x + 4, y, 0xFFFFFF, false);
        y += 10;
        place(box, x, y, w - 24, top, bottom);
        Rect pencil = new Rect(x + w - 20, y, 20, FIELD_H);
        boolean hov = pencil.has(mx, my) && y + FIELD_H > top && y < bottom;
        g.fill(pencil.x(), pencil.y(), pencil.x() + pencil.w(), pencil.y() + pencil.h(), hov ? 0xFF22223A : 0xFF14142A);
        g.renderOutline(pencil.x(), pencil.y(), pencil.w(), pencil.h(), hov ? accent() : ConfluxTheme.BORDER);
        g.drawCenteredString(font, hov ? "§e✎" : "§7✎", pencil.x() + 10, pencil.y() + 4, 0xFFFFFF);
        pencils.add(new Pencil(pencil, box, heading));
        return y + FIELD_H + 8;
    }

    private int sectionHeader(GuiGraphics g, Section s, int x, int y, int w, int mx, int my, int accent) {
        Rect r = new Rect(x, y, w, SEC_H);
        headers.put(s, r);
        boolean hov = r.has(mx, my) && my >= viewTop() && my < viewBottom();
        g.fill(x, y, x + w, y + SEC_H, hov ? 0xFF20202E : 0xFF1A1A26);
        g.fill(x, y, x + 2, y + SEC_H, accent);
        g.drawString(font, (collapsed.contains(s) ? "§7▸ " : "§f▾ ") + s.label, x + 8, y + 5, 0xFFFFFF, false);
        return y + SEC_H + 6;
    }

    private void button(GuiGraphics g, Rect r, String label, int mx, int my, int base, int hover, boolean enabled) {
        boolean hov = enabled && r.has(mx, my);
        g.fill(r.x(), r.y(), r.x() + r.w(), r.y() + r.h(), hov ? hover : base);
        g.renderOutline(r.x(), r.y(), r.w(), r.h(), ConfluxTheme.BORDER);
        g.drawCenteredString(font, label, r.x() + r.w() / 2, r.y() + (r.h() - 8) / 2 + 1, 0xFFFFFF);
    }

    private Rect saveButton() {
        return new Rect(vw - MARGIN - 110, vh - FOOTER_H + 8, 110, 16);
    }

    private Rect cancelButton() {
        return new Rect(vw - MARGIN - 110 - 8 - 110, vh - FOOTER_H + 8, 110, 16);
    }

    @Override
    protected void renderScaled(GuiGraphics g, int mx, int my, float pt) {
        ConfluxTheme.refresh();
        g.fill(0, 0, vw, vh, ConfluxTheme.BG);
        int accent = accent();

        for (EditBox b : allBoxes) {
            b.visible = false;
            b.active = false;
        }
        headers.clear();
        pencils.clear();

        int x = colX(), w = colW();
        int y = viewTop() + 8 - scroll;
        int top = viewTop(), bottom = viewBottom();

        GuiScissor.enable(g, 0, top, vw, bottom);

        y = sectionHeader(g, Section.BASIC, x, y, w, mx, my, accent);
        if (!collapsed.contains(Section.BASIC)) {
            y = field(g, "Title", title, x, y, w, top, bottom);
            y = field(g, "Category §8(the sidebar heading; nest with /, such as Discipline/Tier 1)", group, x, y, w,
                    top, bottom);
            if (!editing) {
                y = field(g, "Namespace §8(the first part of the tree's id, such as mypack in mypack:my_tree)",
                        namespace, x, y, w, top, bottom);
            }
            y = field(g, "Order in its category §8(lowest first)", order, x, y, 120, top, bottom);
            y = pencilField(g, "Description", description, "the description", x, y, w, top, bottom, mx, my);
        }

        y = sectionHeader(g, Section.DISCIPLINE, x, y, w, mx, my, accent);
        if (!collapsed.contains(Section.DISCIPLINE)) {
            y = field(g, "Main tree of discipline §8(optional: phoenix, sculk, void, sealed_a or sealed_b)", discipline,
                    x, y, w, top, bottom);
            g.drawString(font, "§8Makes this that discipline's main tree: the one the picker looks for, with the " +
                    "commitment node.", x + 4, y - 6, 0xFFFFFF, false);
            y += 8;
            y = field(g, "Only for discipline §8(optional)", requires, x, y, w, top, bottom);
            g.drawString(font, "§8Only teams in that discipline can research it. Before choosing, everyone can " +
                    "read it.", x + 4, y - 6, 0xFFFFFF, false);
            y += 8;
        }

        y = sectionHeader(g, Section.OPENING, x, y, w, mx, my, accent);
        if (!collapsed.contains(Section.OPENING)) {
            y = field(g, "Opens with milestone §8(comma separated; any one is enough; optional)", milestones, x, y, w,
                    top, bottom);
            y = field(g, "Hint while it is closed §8(optional)", hint, x, y, w, top, bottom);
        }

        y = sectionHeader(g, Section.LEAVING, x, y, w, mx, my, accent);
        if (!collapsed.contains(Section.LEAVING)) {
            g.drawString(font, "§8What a team pays to leave this discipline. Committed teams pay ten times this. " +
                    "Leave every box empty for free.", x + 4, y, 0xFFFFFF, false);
            y += 14;
            for (var entry : leaving.entrySet()) {
                ConfluxDataType type = entry.getKey();
                g.drawString(font, type.displayComponent(), x + 8, y + 4, 0xFFFFFF, false);
                place(entry.getValue(), x + 130, y, Math.min(160, w - 140), top, bottom);
                y += FIELD_H + 6;
            }
            y += 4;
        }

        contentH = y + scroll - viewTop() + 8;
        g.disableScissor();

        GuiScissor.enable(g, 0, top, vw, bottom);
        renderWidgets(g, mx, my, pt);
        g.disableScissor();

        scroll = Math.max(0, Math.min(scroll, Math.max(0, contentH - (bottom - top))));

        g.fill(0, 0, vw, HEADER_H, ConfluxTheme.HEADER);
        g.fillGradient(0, 0, vw, HEADER_H, ConfluxTheme.withAlpha(accent, 70), 0x00000000);
        g.fill(0, HEADER_H, vw, HEADER_H + 1, accent);
        g.fill(0, 0, 3, HEADER_H, accent);
        g.drawString(font, editing ? "§eEditing chapter §f" + initial.title() : "§eNew chapter", MARGIN, 8, 0xFFFFFF,
                false);
        g.drawString(font, "§8" + (editing ? initial.namespace() + " · changes save when you close this" :
                "It starts with one node; right-click its canvas to add more."), MARGIN, 19, 0xFFFFFF, false);
        Rect close = new Rect(vw - 26, 8, 16, 16);
        g.drawString(font, close.has(mx, my) ? "§c×" : "§7×", vw - 20, 12, 0xFFFFFF, false);

        g.fill(0, vh - FOOTER_H, vw, vh, ConfluxTheme.HEADER);
        g.fill(0, vh - FOOTER_H - 1, vw, vh - FOOTER_H, accent);
        boolean ready = !title.getValue().isBlank();
        button(g, cancelButton(), editing ? "§7Discard changes" : "§fCancel", mx, my, 0xFF14142A, 0xFF22223A, true);
        button(g, saveButton(), ready ? (editing ? "§aSave & close" : "§aCreate") : "§8Save", mx, my, 0xFF112211,
                0xFF224422, ready);
    }

    @Override
    protected boolean click(double mx, double my, int btn) {
        if (btn == 0) {
            if (my < HEADER_H && mx >= vw - 26 && mx < vw - 10) {
                closeAndMaybeSave();
                return true;
            }
            if (saveButton().has(mx, my)) {
                finish();
                return true;
            }
            if (cancelButton().has(mx, my)) {
                onClose();
                return true;
            }
        }
        if (my >= viewTop() && my < viewBottom()) {
            if (super.click(mx, my, btn)) return true;
            if (btn != 0) return false;
            for (var entry : headers.entrySet()) {
                if (entry.getValue().has(mx, my)) {
                    if (!collapsed.remove(entry.getKey())) collapsed.add(entry.getKey());
                    return true;
                }
            }
            for (Pencil p : pencils) {
                if (p.rect().has(mx, my)) {
                    Minecraft.getInstance().setScreen(new TextEditorScreen(this, p.heading(), p.box().getValue(),
                            v -> {
                                p.box().setValue(v);
                                p.box().moveCursorToStart(false);
                            }, accent()));
                    return true;
                }
            }
            return false;
        }
        return super.click(mx, my, btn);
    }

    @Override
    protected boolean scrolled(double mx, double my, double sx, double delta) {
        scroll = (int) Math.max(0, Math.min(Math.max(0, contentH - (viewBottom() - viewTop())), scroll - delta * 24));
        return true;
    }

    private void finish() {
        if (title.getValue().isBlank()) return;
        Result r = read();
        onDone.accept(r.group().isEmpty() ? r.withGroup(initial.group()) : r);
        Minecraft.getInstance().setScreen(parent);
    }

    /** Closing an existing chapter saves it; closing a new one that was never created throws it away. */
    private void closeAndMaybeSave() {
        if (editing && !title.getValue().isBlank()) finish();
        else onClose();
    }

    @Override
    public boolean keyPressed(int kc, int sc, int mod) {
        if (kc == GLFW.GLFW_KEY_ESCAPE) {
            closeAndMaybeSave();
            return true;
        }
        if (kc == GLFW.GLFW_KEY_S && (mod & GLFW.GLFW_MOD_CONTROL) != 0) {
            finish();
            return true;
        }
        return super.keyPressed(kc, sc, mod);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
