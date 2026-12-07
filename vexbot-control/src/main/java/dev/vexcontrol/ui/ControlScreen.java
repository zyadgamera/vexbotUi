package dev.vexcontrol.ui;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.ui.pages.*;
import dev.vexcontrol.vex.VexLink;
import dev.vexcontrol.vex.VexState;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Full-screen shell: rounded window, icon navigation, one dedicated page per tab. */
public class ControlScreen extends Screen {
    private record Tab(String icon, Supplier<Page> factory) {}
    private static final Map<String, Tab> TABS = new LinkedHashMap<>();
    private static final Map<String, Page> PAGES = new HashMap<>();
    static {
        TABS.put("Home", new Tab("compass", HomePage::new));
        TABS.put("Bots", new Tab("armor_stand", () -> new OpsPage("bots", "Bots", "Spawn, remove and manage bots")));
        TABS.put("Teams", new Tab("white_banner", () -> new OpsPage("teams", "Teams", "Create teams, manage members and alliances")));
        TABS.put("SMP", new Tab("grass_block", SmpPage::new));
        TABS.put("Behaviour", new Tab("redstone", () -> new OpsPage("behaviour", "Behaviour", "Difficulty, play style and team orders")));
        TABS.put("Movement", new Tab("leather_boots", () -> new OpsPage("movement", "Movement", "Follow, navigate and saved paths")));
        TABS.put("Appearance", new Tab("leather_chestplate", () -> new OpsPage("appearance", "Appearance", "Nicknames, skins, name pools, language")));
        TABS.put("Equipment", new Tab("chest", EquipmentPage::new));
        TABS.put("Keybinds", new Tab("lever", KeybindsPage::new));
        TABS.put("Presets", new Tab("bookshelf", PresetsPage::new));
        TABS.put("Settings", new Tab("repeater", SettingsPage::new));
        TABS.put("Extensions", new Tab("piston", () -> new OpsPage("extensions", "Extensions", "VexBot extensions and info")));
        TABS.put("Command Reference", new Tab("writable_book", ReferencePage::new));
        TABS.put("Recording & Tools", new Tab("ender_eye", () -> new OpsPage("tools", "Recording & Tools", "POV recording and utilities")));
    }
    public static String currentTab = "Home";
    private static String searchQuery = "";
    private final Ui ui = new Ui();
    private Page page;
    private int x0, y0, x1, y1, navW;

    public ControlScreen() {
        super(Text.literal("VexBot Control"));
        if (Mc.client().player != null) VexState.refreshIfStale();
    }

    public TextRenderer font() { return this.textRenderer; }
    public <T extends Element & Drawable & Selectable> T add(T widget) { return this.addDrawableChild(widget); }
    public void rebuild() { this.clearAndInit(); }
    public void openTab(String name) { currentTab = name; searchQuery = ""; rebuild(); }

    @Override
    protected void init() {
        x0 = Math.max(4, width / 80); y0 = Math.max(4, height / 60); x1 = width - x0; y1 = height - y0;
        navW = Math.max(112, Math.min(170, width / 6));
        int header = 34;
        int cx = x0 + navW + 8, cy = y0 + header + 8, cw = x1 - cx - 8, ch = y1 - cy - 8;
        TextFieldWidget search = new TextFieldWidget(font(), x1 - 270, y0 + 9, 190, 16, Text.literal("Search"));
        search.setDrawsBackground(false); search.setMaxLength(60); search.setPlaceholder(Text.literal("Search anything...")); search.setText(searchQuery);
        search.setChangedListener(v -> { searchQuery = v; rebuild(); });
        this.addDrawableChild(search);
        if (!searchQuery.isEmpty()) this.setInitialFocus(search);
        page = searchQuery.isEmpty() ? PAGES.computeIfAbsent(currentTab, k -> TABS.get(k).factory().get()) : new SearchPage(searchQuery);
        page.layout(this, ui, cx, cy, cw, ch);
        page.initPage();
    }

    @Override public void renderBackground(DrawContext c, int mx, int my, float d) { c.fill(0, 0, width, height, Theme.SCRIM); }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        ui.begin(mx, my);
        renderBackground(c, mx, my, delta);
        TextRenderer f = font();
        Gfx.rrB(c, x0, y0, x1 - x0, y1 - y0, 8, Theme.WINDOW, Theme.BORDER_HI);
        // header
        Gfx.rr(c, x0 + 8, y0 + 5, 26, 26, 6, Theme.ACCENT);
        Gfx.center(c, f, "V", x0 + 21, y0 + 14, 0xFFFFFFFF, true);
        Gfx.textS(c, f, "VexBot Control Center", x0 + 42, y0 + 7, Theme.TEXT);
        Gfx.text(c, f, "Manage and customize everything about VexBot", x0 + 42, y0 + 19, Theme.MUTED);
        Gfx.rrB(c, x1 - 276, y0 + 7, 202, 20, 6, Theme.INPUT, Theme.BORDER);
        ui.button(c, f, "X", null, x1 - 66, y0 + 7, 28, 20, 0, this::close);
        // navigation
        Gfx.rrB(c, x0 + 6, y0 + 38, navW, y1 - y0 - 44, 6, Theme.PANEL, Theme.BORDER);
        int rowH = Math.max(16, Math.min(26, (y1 - y0 - 44 - 46) / TABS.size()));
        int ny = y0 + 44;
        for (var e : TABS.entrySet()) {
            String name = e.getKey();
            boolean sel = searchQuery.isEmpty() && name.equals(currentTab), hov = ui.over(x0 + 10, ny, navW - 8, rowH - 2);
            float t = ui.hover(ny * 13 + 5, hov);
            Gfx.rr(c, x0 + 10, ny, navW - 8, rowH - 2, 5, sel ? Theme.ACCENT : Gfx.lerp(Theme.PANEL, Theme.CARD2, t));
            c.drawItem(Icons.item(e.getValue().icon()), x0 + 13, ny + (rowH - 2 - 16) / 2);
            Gfx.fit(c, f, name, x0 + 34, ny + (rowH - 10) / 2, navW - 36, sel ? 0xFFFFFFFF : Theme.TEXT);
            ui.hit(x0 + 10, ny, navW - 8, rowH - 2, () -> openTab(name));
            ny += rowH;
        }
        // status box
        int sy = y1 - 40;
        Gfx.rrB(c, x0 + 10, sy, navW - 8, 30, 6, Theme.CARD, Theme.BORDER);
        boolean ok = VexLink.compatible();
        Gfx.dot(c, x0 + 16, sy + 11, 7, ok ? Theme.OK : Theme.WARN);
        Gfx.fit(c, f, VexLink.installedLocally() ? "VexBot " + VexLink.version() : "VexBot (server-side)", x0 + 28, sy + 6, navW - 30, Theme.TEXT);
        Gfx.fit(c, f, ok ? "Connected" : VexLink.installedLocally() ? "Untested version" : "Commands only", x0 + 28, sy + 17, navW - 30, Theme.MUTED);
        page.renderPage(c, mx, my);
        super.render(c, mx, my, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        boolean handledByWidget = super.mouseClicked(click, doubled);
        if (ui.click(click.x(), click.y())) return true;
        return handledByWidget;
    }

    @Override public boolean mouseScrolled(double mx, double my, double h, double v) { return page.scrolled(v) || super.mouseScrolled(mx, my, h, v); }
    @Override public boolean keyPressed(KeyInput input) { return page.keyPressed(input.key()) || super.keyPressed(input); }
    @Override public boolean shouldPause() { return false; }
}
