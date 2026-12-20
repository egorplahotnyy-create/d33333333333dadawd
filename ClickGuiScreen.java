package dev.visualclient.gui;

import dev.visualclient.Binds;
import dev.visualclient.Brand;
import dev.visualclient.Changelog;
import dev.visualclient.Config;
import dev.visualclient.Module;
import dev.visualclient.Ui;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class ClickGuiScreen extends Screen {
    private static final int SIDE = 84, HEAD = 28, FOOT = 30, PAD = 8, GAP = 5, COLS = 3, CARD_H = 34;
    private static Module.Category tab = Module.Category.HUD;
    private static boolean showLog;
    private int logScroll;
    private int logMax;

    private final boolean[] down = new boolean[GLFW.GLFW_KEY_LAST + 1];
    private Module hovered;

    public ClickGuiScreen() {
        super(Text.literal(Brand.name()));
    }

    @Override
    protected void init() {
        long window = GLFW.glfwGetCurrentContext();
        for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
            down[k] = window != 0 && GLFW.glfwGetKey(window, k) == GLFW.GLFW_PRESS;
        }
    }

    private int winW() { return Math.min(430, width - 16); }
    private int winH() { return Math.min(262, height - 16); }
    private int wx() { return (width - winW()) / 2; }
    private int wy() { return (height - winH()) / 2; }
    private int cardW() { return (winW() - SIDE - PAD * 2 - GAP * (COLS - 1)) / COLS; }

    private List<Module> modules() {
        List<Module> list = new ArrayList<>();
        if (showLog) return list;
        for (Module m : Module.values()) if (m.category == tab) list.add(m);
        return list;
    }

    private int cardX(int i) { return wx() + SIDE + PAD + (i % COLS) * (cardW() + GAP); }
    private int cardY(int i) { return wy() + HEAD + PAD + (i / COLS) * (CARD_H + GAP); }
    private int tabY(int i) { return wy() + HEAD + 8 + i * 26; }
    private int btnW() { return 80; }
    private int editX() { return wx() + winW() - PAD - btnW(); }
    private int themeX() { return editX() - 6 - btnW(); }
    private int footY() { return wy() + winH() - FOOT + 6; }

    private String extra(Module m) {
        return switch (m) {
            case ZOOM -> " x" + Config.zoom;
            case KILLER -> " WL: " + Config.whitelist().size();
            case TALLIK -> " " + Config.TALLIK_MODES[Config.tallikMode] + " HP<=" + Config.tallikHealth;
            case TARGET_HUD -> " " + Config.TARGET_STYLES[Config.targetStyle];
            case SWING_ANIM -> " " + Config.SWING_MODES[Config.swingMode] + " " + Config.swingScale + "%";
            case TRAJECTORY -> " " + Config.TRAJ_MODES[Config.trajMode];
            case VIEW_MODEL -> String.format(" %s %+.2f", Config.VM_AXES[Config.vmAxis], Config.vm(Config.vmAxis));
            case HANDS_3D -> " " + Config.HANDS_MODES[Config.hands3dMode];
            case AUTO_DUEL -> " " + Config.autoDuelSeconds + "s";
            case HUD_SCALE -> String.format(" x%.1f", Config.hudScale);
            case ESP -> String.format(" x%.1f", Config.espScale);
            case GM1 -> String.format(" fly %.2f", Config.gm1Speed);
            default -> "";
        };
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int x = wx(), y = wy(), w = winW(), h = winH();
        int accent = Config.accent();
        ctx.fill(0, 0, width, height, 0x70000000);

        Ui.round(ctx, x - 1, y - 1, w + 2, h + 2, Ui.alpha(accent, 0x70));
        Ui.round(ctx, x, y, w, h, 0xF4101016);
        ctx.fillGradient(x + 1, y + 1, x + w - 1, y + HEAD, Ui.alpha(accent, 0x55), 0x00000000);
        ctx.drawTextWithShadow(textRenderer, Brand.first(), x + 10, y + 10, accent);
        ctx.drawTextWithShadow(textRenderer, Brand.second(), x + 10 + textRenderer.getWidth(Brand.first() + " "), y + 10, 0xFFFFFFFF);
        String hint = "RShift: закрыть";
        ctx.drawTextWithShadow(textRenderer, hint, x + w - 10 - textRenderer.getWidth(hint), y + 10, 0xFF8A8A96);

        // Вкладки
        ctx.fill(x + SIDE, y + HEAD, x + SIDE + 1, y + h - FOOT, 0x30FFFFFF);
        Module.Category[] cats = Module.Category.values();
        for (int i = 0; i < cats.length; i++) {
            boolean sel = !showLog && cats[i] == tab;
            boolean hot = Ui.in(mouseX, mouseY, x + 6, tabY(i), SIDE - 12, 22);
            if (sel || hot) Ui.round(ctx, x + 6, tabY(i), SIDE - 12, 22, sel ? Ui.alpha(accent, 0x38) : 0x20FFFFFF);
            if (sel) ctx.fill(x + 6, tabY(i) + 3, x + 8, tabY(i) + 19, accent);
            ctx.drawTextWithShadow(textRenderer, cats[i].label, x + 16, tabY(i) + 7, sel ? accent : 0xFFD0D0D8);
        }

        // Вкладка Changelog
        {
            int ty = tabY(cats.length);
            boolean hot = Ui.in(mouseX, mouseY, x + 6, ty, SIDE - 12, 22);
            if (showLog || hot) Ui.round(ctx, x + 6, ty, SIDE - 12, 22, showLog ? Ui.alpha(accent, 0x38) : 0x20FFFFFF);
            if (showLog) ctx.fill(x + 6, ty + 3, x + 8, ty + 19, accent);
            ctx.drawTextWithShadow(textRenderer, "Changelog", x + 16, ty + 7, showLog ? accent : 0xFFD0D0D8);
        }

        if (showLog) {
            renderLog(ctx);
            hovered = null;
        }

        // Карточки функций
        hovered = null;
        List<Module> list = modules();
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int cx = cardX(i), cy = cardY(i), cw = cardW();
            boolean hot = Ui.in(mouseX, mouseY, cx, cy, cw, CARD_H);
            if (hot) hovered = m;
            Ui.round(ctx, cx, cy, cw, CARD_H, m.enabled ? Ui.alpha(accent, hot ? 0x40 : 0x2C) : (hot ? 0x28FFFFFF : 0x18FFFFFF));
            ctx.drawTextWithShadow(textRenderer, m.title, cx + 7, cy + 7, m.enabled ? 0xFFFFFFFF : 0xFFB0B0BA);
            if (m == Module.HUD_SCALE) {
                // Размер HUD: вместо переключателя кнопки - и +
                ctx.drawTextWithShadow(textRenderer, String.format("x%.1f", Config.hudScale), cx + 7, cy + 20, accent);
                scaleButton(ctx, mouseX, mouseY, minusX(i), cy + 8, "-");
                scaleButton(ctx, mouseX, mouseY, plusX(i), cy + 8, "+");
                continue;
            }
            String sub = "[" + Binds.name(m.key) + "]" + extra(m);
            int subW = (m == Module.ESP || m == Module.VIEW_MODEL) ? cw - 48 : cw - 14;
            ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(sub, subW), cx + 7, cy + 20, 0xFF7C7C88);
            if (m == Module.ESP || m == Module.VIEW_MODEL) {
                // Размер ESP: кнопки - и + справа внизу карточки
                miniButton(ctx, mouseX, mouseY, minusX(i), cy + 19, "-");
                miniButton(ctx, mouseX, mouseY, plusX(i), cy + 19, "+");
            }
            // переключатель
            int sx = cx + cw - 24, sy = cy + 8;
            Ui.round(ctx, sx, sy, 18, 9, m.enabled ? accent : 0xFF3A3A44);
            int knob = m.enabled ? sx + 10 : sx + 1;
            Ui.round(ctx, knob, sy + 1, 7, 7, 0xFFFFFFFF);
        }

        // Подвал
        ctx.fill(x + 1, y + h - FOOT, x + w - 1, y + h - FOOT + 1, 0x30FFFFFF);
        String info = showLog ? "Колесо мыши: прокрутка списка обновлений"
                : hovered == null ? "Наведите на функцию. Клавиша назначает бинд, Del снимает"
                : hovered.description;
        ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(info, themeX() - x - PAD * 2),
                x + PAD + 2, footY() + 6, 0xFFA0A0AC);
        button(ctx, mouseX, mouseY, themeX(), "Theme: " + Config.THEMES[Config.theme]);
        button(ctx, mouseX, mouseY, editX(), "Edit HUD");

        pollKeys();
    }

    private void renderLog(DrawContext ctx) {
        int accent = Config.accent();
        int x0 = wx() + SIDE + PAD, y0 = wy() + HEAD + PAD;
        int w = winW() - SIDE - PAD * 2, h = winH() - HEAD - FOOT - PAD * 2;
        ctx.enableScissor(x0, y0, x0 + w, y0 + h);
        int y = y0 - logScroll;
        for (Changelog.Entry e : Changelog.ENTRIES) {
            Ui.round(ctx, x0, y, w, 16, Ui.alpha(accent, 0x30));
            ctx.drawTextWithShadow(textRenderer, "v" + e.version(), x0 + 7, y + 4, accent);
            ctx.drawTextWithShadow(textRenderer, e.date(), x0 + 7 + textRenderer.getWidth("v" + e.version() + "  "), y + 4, 0xFF8A8A96);
            y += 21;
            for (String line : e.lines()) {
                int col = line.startsWith("+") ? 0xFF7DDC8B : line.startsWith("*") ? 0xFFE8C468 : 0xFFD0D0D8;
                for (net.minecraft.text.OrderedText part : textRenderer.wrapLines(net.minecraft.text.Text.literal(line), w - 14)) {
                    ctx.drawTextWithShadow(textRenderer, part, x0 + 7, y, col);
                    y += 11;
                }
                y += 2;
            }
            y += 8;
        }
        ctx.disableScissor();
        logMax = Math.max(0, y + logScroll - y0 - h);
        logScroll = Math.max(0, Math.min(logScroll, logMax));
    }

    private int minusX(int i) { return cardX(i) + cardW() - 37; }
    private int plusX(int i) { return cardX(i) + cardW() - 20; }

    private void scaleButton(DrawContext ctx, int mx, int my, int bx, int by, String label) {
        boolean hot = Ui.in(mx, my, bx, by, 15, 14);
        Ui.round(ctx, bx, by, 15, 14, hot ? Ui.alpha(Config.accent(), 0x60) : 0x30FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, label, bx + 7, by + 3, 0xFFFFFFFF);
    }

    private void miniButton(DrawContext ctx, int mx, int my, int bx, int by, String label) {
        boolean hot = Ui.in(mx, my, bx, by, 15, 12);
        Ui.round(ctx, bx, by, 15, 12, hot ? Ui.alpha(Config.accent(), 0x60) : 0x30FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, label, bx + 7, by + 2, 0xFFFFFFFF);
    }

    private void button(DrawContext ctx, int mx, int my, int bx, String label) {
        boolean hot = Ui.in(mx, my, bx, footY(), btnW(), 18);
        Ui.round(ctx, bx, footY(), btnW(), 18, hot ? Ui.alpha(Config.accent(), 0x50) : 0x28FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, textRenderer.trimToWidth(label, btnW() - 6),
                bx + btnW() / 2, footY() + 5, 0xFFFFFFFF);
    }

    /** Нажатие клавиши над функцией назначает бинд; закрытие по RShift. */
    private void pollKeys() {
        long window = GLFW.glfwGetCurrentContext();
        if (window == 0) return;
        for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
            boolean d = GLFW.glfwGetKey(window, k) == GLFW.GLFW_PRESS;
            if (d && !down[k]) {
                if (k == GLFW.GLFW_KEY_RIGHT_SHIFT) {
                    close();
                    return;
                }
                if (hovered != null && k != GLFW.GLFW_KEY_ESCAPE) {
                    hovered.key = (k == GLFW.GLFW_KEY_DELETE || k == GLFW.GLFW_KEY_BACKSPACE) ? -1 : k;
                }
            }
            down[k] = d;
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        Module.Category[] cats = Module.Category.values();
        for (int i = 0; i < cats.length; i++) {
            if (Ui.in(mx, my, wx() + 6, tabY(i), SIDE - 12, 22)) {
                tab = cats[i];
                showLog = false;
                return true;
            }
        }
        if (Ui.in(mx, my, wx() + 6, tabY(cats.length), SIDE - 12, 22)) {
            showLog = true;
            logScroll = 0;
            return true;
        }
        List<Module> list = modules();
        for (int i = 0; i < list.size(); i++) {
            if (!Ui.in(mx, my, cardX(i), cardY(i), cardW(), CARD_H)) continue;
            Module m = list.get(i);
            if (m == Module.HUD_SCALE) {
                int cy = cardY(i) + 8;
                if (Ui.in(mx, my, minusX(i), cy, 15, 14)) Config.setHudScale(Config.hudScale - 0.1f);
                else if (Ui.in(mx, my, plusX(i), cy, 15, 14)) Config.setHudScale(Config.hudScale + 0.1f);
                else if (click.button() == 2) Config.setHudScale(1.0f);
                return true;
            }
            if (m == Module.ESP && click.button() == 0) {
                int by = cardY(i) + 19;
                if (Ui.in(mx, my, minusX(i), by, 15, 12)) {
                    Config.setEspScale(Config.espScale - 0.1f);
                    return true;
                }
                if (Ui.in(mx, my, plusX(i), by, 15, 12)) {
                    Config.setEspScale(Config.espScale + 0.1f);
                    return true;
                }
            }
            if (m == Module.VIEW_MODEL) {
                int by = cardY(i) + 19;
                if (click.button() == 0 && Ui.in(mx, my, minusX(i), by, 15, 12)) {
                    Config.setVm(Config.vmAxis, Config.vm(Config.vmAxis) - 0.05f);
                    return true;
                }
                if (click.button() == 0 && Ui.in(mx, my, plusX(i), by, 15, 12)) {
                    Config.setVm(Config.vmAxis, Config.vm(Config.vmAxis) + 0.05f);
                    return true;
                }
                if (click.button() == 1) {
                    Config.vmAxis = (Config.vmAxis + 1) % Config.VM_AXES.length;
                    return true;
                }
                if (click.button() == 2) {
                    Config.vmX = 0f; Config.vmY = 0f; Config.vmZ = 0f;
                    return true;
                }
            }
            if (m == Module.HANDS_3D && click.button() == 1) {
                Config.hands3dMode = (Config.hands3dMode + 1) % Config.HANDS_MODES.length;
                return true;
            }
            if (m == Module.ESP && click.button() == 2) {
                Config.setEspScale(1.0f);
                return true;
            }
            if (m == Module.GM1 && click.button() == 1) {
                dev.visualclient.Gm1.nextSpeed();
                return true;
            }
            if (click.button() == 0) {
                m.enabled = !m.enabled;
            } else if (click.button() == 1 && m == Module.ZOOM) {
                nextZoom();
            } else if (click.button() == 1 && m == Module.TALLIK) {
                Config.tallikHealth = Config.tallikHealth >= 14 ? 4 : Config.tallikHealth + 2;
            } else if (click.button() == 2 && m == Module.TALLIK) {
                Config.tallikMode = (Config.tallikMode + 1) % Config.TALLIK_MODES.length;
            } else if (click.button() == 1 && m == Module.TARGET_HUD) {
                Config.targetStyle = (Config.targetStyle + 1) % Config.TARGET_STYLES.length;
            } else if (click.button() == 1 && m == Module.SWING_ANIM) {
                Config.swingMode = (Config.swingMode + 1) % Config.SWING_MODES.length;
            } else if (click.button() == 2 && m == Module.SWING_ANIM) {
                Config.swingScale = Config.swingScale <= 50 ? 100 : Config.swingScale - 10;
            } else if (click.button() == 1 && m == Module.AUTO_DUEL) {
                dev.visualclient.AutoDuel.nextInterval();
            } else if (click.button() == 1 && m == Module.TRAJECTORY) {
                Config.trajMode = (Config.trajMode + 1) % Config.TRAJ_MODES.length;
            }
            return true;
        }
        if (Ui.in(mx, my, themeX(), footY(), btnW(), 18)) {
            Config.theme = (Config.theme + 1) % Config.THEMES.length;
            return true;
        }
        if (Ui.in(mx, my, editX(), footY(), btnW(), 18)) {
            client.setScreen(new HudEditorScreen(this));
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    /** Колесо мыши над карточкой HUDSize меняет размер HUD. */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (showLog && vertical != 0) {
            logScroll = Math.max(0, Math.min(logMax, logScroll - (int) (vertical * 14)));
            return true;
        }
        if (hovered == Module.VIEW_MODEL && vertical != 0) {
            Config.setVm(Config.vmAxis, Config.vm(Config.vmAxis) + (vertical > 0 ? 0.05f : -0.05f));
            return true;
        }
        if (hovered == Module.ESP && vertical != 0) {
            Config.setEspScale(Config.espScale + (vertical > 0 ? 0.1f : -0.1f));
            return true;
        }
        if (hovered == Module.HUD_SCALE && vertical != 0) {
            Config.setHudScale(Config.hudScale + (vertical > 0 ? 0.1f : -0.1f));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    private static void nextZoom() {
        int i = 0;
        while (i < Config.ZOOMS.length && Config.ZOOMS[i] <= Config.zoom) i++;
        Config.zoom = Config.ZOOMS[i % Config.ZOOMS.length];
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
