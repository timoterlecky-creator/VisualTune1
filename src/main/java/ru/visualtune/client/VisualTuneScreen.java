package ru.visualtune.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class VisualTuneScreen extends Screen {
    private static final int BG = 0xED0B0914;
    private static final int PANEL = 0xFF171323;
    private static final int CARD = 0xFF211A31;
    private static final int CARD_HOVER = 0xFF2B2140;
    private static final int MUTED = 0xFFAAA2BB;
    private static final int WHITE = 0xFFF7F2FF;
    private static final int GREEN = 0xFF71E3AF;
    private static final int RED = 0xFFFF6B86;

    private enum Page { BATTLE, VISUALS, HUD, EXTRA }
    private enum Kind { TOGGLE, SLIDER, COLOR, CYCLE }
    private record Entry(String key, String title, String hint, Kind kind,
                         double min, double max, String unit, String[] choices) { }

    private Page page = Page.BATTLE;
    private int scroll = 0;
    private String colorKey = null;
    private int draggingChannel = -1;
    private String draggingSlider = null;
    private int panelX, panelY, panelW, panelH;

    public VisualTuneScreen() {
        super(Text.literal("VisualTune"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, BG);
        panelW = Math.min(760, width - 28);
        panelH = Math.min(478, height - 28);
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;

        // Thick pixel-like border inspired by the bold card treatment of the Millida launcher.
        context.fill(panelX - 3, panelY - 3, panelX + panelW + 3, panelY + panelH + 3, 0xFF05040A);
        context.fill(panelX, panelY, panelX + panelW, panelY + panelH, PANEL);
        context.fill(panelX, panelY, panelX + panelW, panelY + 4, accent());

        drawText(context, "VISUALTUNE", panelX + 20, panelY + 16, WHITE, true);
        drawText(context, "CLIENT SETTINGS  /  1.21.11", panelX + 132, panelY + 18, MUTED, false);
        drawText(context, "SHIFT + TAB", panelX + panelW - 105, panelY + 18, accent(), true);
        context.fill(panelX + 16, panelY + 43, panelX + panelW - 16, panelY + 44, 0xFF393047);

        int sidebarX = panelX + 15;
        int sidebarY = panelY + 57;
        int sidebarW = Math.min(164, panelW / 4);
        String[] labels = {"БОЙ", "ВИЗУАЛЫ", "HUD", "ДОПОЛНИТЕЛЬНО"};
        Page[] pages = Page.values();
        for (int i = 0; i < pages.length; i++) {
            int y = sidebarY + i * 48;
            boolean active = page == pages[i];
            boolean hover = mouseX >= sidebarX && mouseX <= sidebarX + sidebarW
                && mouseY >= y && mouseY <= y + 39;
            context.fill(sidebarX, y, sidebarX + sidebarW, y + 39,
                active ? 0xFF3B285B : (hover ? CARD_HOVER : CARD));
            if (active) context.fill(sidebarX, y, sidebarX + 4, y + 39, accent());
            drawText(context, labels[i], sidebarX + 14, y + 13, active ? WHITE : MUTED, active);
        }

        int contentX = sidebarX + sidebarW + 18;
        int contentW = panelX + panelW - contentX - 16;
        drawText(context, pageTitle(), contentX, panelY + 60, WHITE, true);
        drawText(context, pageSubtitle(), contentX, panelY + 77, MUTED, false);
        drawEntries(context, mouseX, mouseY, contentX, contentW);

        context.fill(panelX + 16, panelY + panelH - 34, panelX + panelW - 16, panelY + panelH - 33, 0xFF393047);
        drawText(context, "НАСТРОЙКИ СОХРАНЯЮТСЯ АВТОМАТИЧЕСКИ", panelX + 20,
            panelY + panelH - 23, MUTED, false);
        drawText(context, "ESC  ЗАКРЫТЬ", panelX + panelW - 116,
            panelY + panelH - 23, accent(), true);

        if (colorKey != null) drawColorPicker(context, mouseX, mouseY);
        super.render(context, mouseX, mouseY, delta);
    }

    private void drawEntries(DrawContext context, int mouseX, int mouseY, int x, int w) {
        List<Entry> entries = entriesFor(page);
        int top = panelY + 103;
        int rowH = 43;
        int gap = 6;
        int bottom = panelY + panelH - 45;
        int visible = Math.max(1, (bottom - top + gap) / (rowH + gap));
        int maxScroll = Math.max(0, entries.size() - visible);
        scroll = Math.min(scroll, maxScroll);

        for (int i = 0; i < visible; i++) {
            int index = scroll + i;
            if (index >= entries.size()) break;
            Entry entry = entries.get(index);
            int y = top + i * (rowH + gap);
            boolean hover = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + rowH;
            context.fill(x, y, x + w, y + rowH, hover ? CARD_HOVER : CARD);
            context.fill(x, y, x + 3, y + rowH, entry.kind == Kind.COLOR ? accent() : 0xFF3C3150);
            drawText(context, entry.title, x + 12, y + 8, WHITE, true);
            drawText(context, entry.hint, x + 12, y + 25, MUTED, false);
            drawControl(context, entry, x, y, w);
        }

        if (entries.size() > visible) {
            int trackX = x + w - 4;
            int trackTop = top;
            int trackBottom = bottom;
            context.fill(trackX, trackTop, trackX + 3, trackBottom, 0xFF3A3148);
            int thumbH = Math.max(22, (trackBottom - trackTop) * visible / entries.size());
            int thumbY = trackTop + (trackBottom - trackTop - thumbH) * scroll / Math.max(1, maxScroll);
            context.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, accent());
        }
    }

    private void drawControl(DrawContext context, Entry entry, int x, int y, int w) {
        int right = x + w - 14;
        switch (entry.kind) {
            case TOGGLE -> {
                boolean on = ModConfig.get().enabled(entry.key);
                int sx = right - 46;
                context.fill(sx, y + 12, sx + 46, y + 31, on ? 0xFF6040A0 : 0xFF474052);
                int knobX = on ? sx + 28 : sx + 4;
                context.fill(knobX, y + 15, knobX + 13, y + 28, on ? WHITE : 0xFFD4CEDD);
                drawText(context, on ? "ВКЛ" : "ВЫКЛ", sx - 39, y + 17, on ? GREEN : MUTED, true);
            }
            case SLIDER -> {
                int sx = right - 154;
                int sw = 112;
                double value = ModConfig.get().number(entry.key);
                double t = (value - entry.min) / Math.max(0.0001, entry.max - entry.min);
                t = Math.max(0.0, Math.min(1.0, t));
                context.fill(sx, y + 21, sx + sw, y + 26, 0xFF4A4057);
                context.fill(sx, y + 21, sx + (int) (sw * t), y + 26, accent());
                context.fill(sx + (int) (sw * t) - 3, y + 17, sx + (int) (sw * t) + 3, y + 30, WHITE);
                String valueText = format(value) + entry.unit;
                drawText(context, valueText, right - 37, y + 15, WHITE, true);
            }
            case COLOR -> {
                int swatchX = right - 112;
                context.fill(swatchX, y + 10, swatchX + 27, y + 33, 0xFF05040A);
                context.fill(swatchX + 3, y + 13, swatchX + 24, y + 30, ModConfig.get().color(entry.key));
                drawText(context, "ЦВЕТ", right - 75, y + 17, accent(), true);
            }
            case CYCLE -> {
                String[] choices = entry.choices;
                int idx = (int) Math.round(ModConfig.get().number(entry.key));
                idx = Math.floorMod(idx, choices.length);
                drawText(context, "‹  " + choices[idx] + "  ›", right - 126, y + 15, accent(), true);
            }
        }
    }

    private void drawColorPicker(DrawContext context, int mouseX, int mouseY) {
        int bx = panelX + panelW / 2 - 150;
        int by = panelY + panelH / 2 - 103;
        context.fill(bx - 3, by - 3, bx + 306, by + 210, 0xFF05040A);
        context.fill(bx, by, bx + 300, by + 204, 0xFF20182F);
        context.fill(bx, by, bx + 300, by + 4, accent());
        drawText(context, "НАСТРОЙКА ЦВЕТА", bx + 16, by + 17, WHITE, true);
        int c = ModConfig.get().color(colorKey);
        int r = (c >> 16) & 255;
        int g = (c >> 8) & 255;
        int b = c & 255;
        context.fill(bx + 238, by + 12, bx + 282, by + 40, c);
        drawColorChannel(context, bx, by, 0, "R", r, RED);
        drawColorChannel(context, bx, by, 1, "G", g, GREEN);
        drawColorChannel(context, bx, by, 2, "B", b, 0xFF66A9FF);
        context.fill(bx + 16, by + 167, bx + 284, by + 195, 0xFF342747);
        drawText(context, "ГОТОВО  ·  КЛИК ВНЕ ОКНА", bx + 30, by + 177, WHITE, true);
    }

    private void drawColorChannel(DrawContext context, int bx, int by, int channel,
                                  String label, int value, int color) {
        int y = by + 58 + channel * 34;
        drawText(context, label, bx + 17, y + 4, WHITE, true);
        int sx = bx + 43;
        int sw = 190;
        context.fill(sx, y + 8, sx + sw, y + 14, 0xFF4A4057);
        context.fill(sx, y + 8, sx + sw * value / 255, y + 14, color);
        context.fill(sx + sw * value / 255 - 3, y + 4, sx + sw * value / 255 + 3, y + 18, WHITE);
        drawText(context, Integer.toString(value), bx + 246, y + 3, WHITE, false);
    }

    private void updateColorChannel(double mouseX, int channel) {
        int bx = panelX + panelW / 2 - 150;
        int sx = bx + 43;
        int sw = 190;
        int value = (int) Math.round(255.0 * Math.max(0, Math.min(sw, mouseX - sx)) / sw);
        int old = ModConfig.get().color(colorKey);
        int r = (old >> 16) & 255;
        int g = (old >> 8) & 255;
        int b = old & 255;
        if (channel == 0) r = value;
        if (channel == 1) g = value;
        if (channel == 2) b = value;
        ModConfig.get().setColorLive(colorKey, 0xFF000000 | (r << 16) | (g << 8) | b);
    }

    private void setSliderFromMouse(Entry entry, double mouseX, int x, int w) {
        int right = x + w - 14;
        int sx = right - 154;
        int sw = 112;
        double t = Math.max(0.0, Math.min(1.0, (mouseX - sx) / sw));
        double value = entry.min + t * (entry.max - entry.min);
        double rounded = Math.round(value * 100.0) / 100.0;
        ModConfig.get().setNumberLive(entry.key, rounded);
        if (entry.key.equals("brightness") && net.minecraft.client.MinecraftClient.getInstance().options != null) {
            net.minecraft.client.MinecraftClient.getInstance().options.getGamma().setValue(rounded);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        if (colorKey != null) {
            int bx = panelX + panelW / 2 - 150;
            int by = panelY + panelH / 2 - 103;
            if (mouseX < bx || mouseX > bx + 300 || mouseY < by || mouseY > by + 204) {
                colorKey = null;
                return true;
            }
            for (int i = 0; i < 3; i++) {
                int y = by + 58 + i * 34;
                if (mouseY >= y && mouseY <= y + 23) {
                    draggingChannel = i;
                    updateColorChannel(mouseX, i);
                    return true;
                }
            }
            return true;
        }

        int sidebarX = panelX + 15;
        int sidebarY = panelY + 57;
        int sidebarW = Math.min(164, panelW / 4);
        Page[] pages = Page.values();
        for (int i = 0; i < pages.length; i++) {
            int y = sidebarY + i * 48;
            if (mouseX >= sidebarX && mouseX <= sidebarX + sidebarW && mouseY >= y && mouseY <= y + 39) {
                page = pages[i];
                scroll = 0;
                draggingSlider = null;
                return true;
            }
        }

        int x = sidebarX + sidebarW + 18;
        int w = panelX + panelW - x - 16;
        int top = panelY + 103;
        int rowH = 43;
        int gap = 6;
        int bottom = panelY + panelH - 45;
        int visible = Math.max(1, (bottom - top + gap) / (rowH + gap));
        List<Entry> entries = entriesFor(page);
        for (int i = 0; i < visible; i++) {
            int idx = scroll + i;
            if (idx >= entries.size()) break;
            Entry entry = entries.get(idx);
            int y = top + i * (rowH + gap);
            if (mouseX < x || mouseX > x + w || mouseY < y || mouseY > y + rowH) continue;
            switch (entry.kind) {
                case TOGGLE -> ModConfig.get().setEnabled(entry.key, !ModConfig.get().enabled(entry.key));
                case SLIDER -> {
                    draggingSlider = entry.key;
                    setSliderFromMouse(entry, mouseX, x, w);
                }
                case COLOR -> colorKey = entry.key;
                case CYCLE -> {
                    int count = entry.choices.length;
                    int next = ((int) Math.round(ModConfig.get().number(entry.key)) + 1) % count;
                    ModConfig.get().setNumber(entry.key, next);
                }
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (button == 0 && colorKey != null && draggingChannel >= 0) {
            updateColorChannel(mouseX, draggingChannel);
            return true;
        }
        if (button == 0 && draggingSlider != null) {
            int sidebarW = Math.min(164, panelW / 4);
            int x = panelX + 15 + sidebarW + 18;
            int w = panelX + panelW - x - 16;
            for (Entry entry : entriesFor(page)) {
                if (entry.key.equals(draggingSlider)) {
                    setSliderFromMouse(entry, mouseX, x, w);
                    return true;
                }
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingSlider = null;
        draggingChannel = -1;
        ModConfig.get().save();
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (colorKey != null) return true;
        scroll = Math.max(0, scroll - (int) Math.signum(verticalAmount));
        return true;
    }

    @Override
    public void close() {
        ModConfig.get().save();
        super.close();
    }

    private String pageTitle() {
        return switch (page) {
            case BATTLE -> "БОЕВЫЕ НАСТРОЙКИ";
            case VISUALS -> "ВИЗУАЛЬНЫЕ ЭФФЕКТЫ";
            case HUD -> "ИНТЕРФЕЙС И HUD";
            case EXTRA -> "ДОПОЛНИТЕЛЬНЫЕ ФУНКЦИИ";
        };
    }

    private String pageSubtitle() {
        return switch (page) {
            case BATTLE -> "Прицел, камера и отображение боя";
            case VISUALS -> "Цвет, небо, погода и освещение";
            case HUD -> "Информация поверх игрового экрана";
            case EXTRA -> "Дополнительные мелочи для удобства";
        };
    }

    private static Entry toggle(String key, String title, String hint) {
        return new Entry(key, title, hint, Kind.TOGGLE, 0, 1, "", new String[0]);
    }
    private static Entry slider(String key, String title, String hint, double min, double max, String unit) {
        return new Entry(key, title, hint, Kind.SLIDER, min, max, unit, new String[0]);
    }
    private static Entry color(String key, String title, String hint) {
        return new Entry(key, title, hint, Kind.COLOR, 0, 1, "", new String[0]);
    }
    private static Entry cycle(String key, String title, String hint, String... options) {
        return new Entry(key, title, hint, Kind.CYCLE, 0, options.length - 1, "", options);
    }

    private List<Entry> entriesFor(Page p) {
        List<Entry> list = new ArrayList<>();
        switch (p) {
            case BATTLE -> {
                list.add(toggle("custom_crosshair", "Свой прицел", "Включить настраиваемый прицел"));
                list.add(slider("crosshair_size", "Размер прицела", "Длина линий прицела", 3, 16, " px"));
                list.add(color("crosshair_color", "Цвет прицела", "Выбери любой RGB-цвет"));
                list.add(toggle("tnt_timer", "Таймер TNT", "Обратный отсчёт до взрыва"));
                list.add(toggle("item_physics", "Физика предметов", "Предметы лежат на земле реалистичнее"));
                list.add(toggle("zoom_enabled", "Зум на C", "Зажми английскую C для приближения"));
                list.add(slider("zoom_fov", "Сила зума", "Чем меньше значение, тем сильнее приближение", 10, 70, "°"));
                list.add(toggle("no_damage_tilt", "Без тряски от урона", "Убирает наклон камеры при получении урона"));
                list.add(toggle("lower_fire", "Огонь ниже экрана", "Сдвинуть огонь вниз"));
                list.add(toggle("lower_shield", "Щит ниже экрана", "Сдвинуть щит в руке"));
                list.add(color("hit_color", "Цвет удара", "Цвет визуального эффекта попадания"));
                list.add(toggle("arrow_trajectory", "Траектория стрелы", "Показывать предполагаемую дугу полёта"));
                list.add(toggle("legacy_hits", "Анимация ударов 1.8.9", "Визуальная имитация старой анимации"));
                list.add(toggle("target_mark", "Метка цели", "Пометка последней атакованной цели"));
                list.add(slider("target_mark_seconds", "Время метки", "Сколько секунд держать отметку", 1, 30, " сек"));
            }
            case VISUALS -> {
                list.add(slider("brightness", "Яркость", "Меняет игровую гамму клиента", 0, 1, ""));
                list.add(toggle("saturation_enabled", "Настроить насыщенность", "Включатель цветового фильтра"));
                list.add(slider("saturation", "Насыщенность", "Интенсивность цветов", 0, 2, "×"));
                list.add(color("sky_color", "Цвет неба", "Цвет для будущих эффектов неба"));
                list.add(toggle("stars", "Падающие звёзды", "Декоративные звёзды в небе"));
                list.add(toggle("nebula", "Туманность", "Цветные облака и туманности"));
                list.add(toggle("milky_way", "Млечный путь", "Полоса звёзд на ночном небе"));
                list.add(cycle("weather_mode", "Погода", "Локальный визуальный режим", "Ваниль", "Солнце", "Дождь", "Снег", "Гроза"));
                list.add(toggle("weather_override", "Своя погода", "Включить выбранный визуальный режим"));
                list.add(toggle("wind_enabled", "Ветер", "Визуальная настройка движения окружения"));
                list.add(slider("wind_strength", "Сила ветра", "Интенсивность эффекта ветра", 0, 1, ""));
                list.add(toggle("waves", "Волны на воде", "Декоративная рябь и брызги"));
                list.add(slider("wave_strength", "Сила волн", "Интенсивность ряби", 0, 1, ""));
                list.add(toggle("no_view_bobbing", "Убрать покачивание", "Отключить покачивание камеры при ходьбе"));
                list.add(toggle("sun_rays", "Лучи солнца", "Объёмные солнечные лучи"));
                list.add(slider("sun_ray_strength", "Сила лучей", "Яркость лучей", 0, 1, ""));
                list.add(toggle("sun_moon_halo", "Ореол солнца и луны", "Свечение вокруг светил"));
                list.add(slider("halo_strength", "Сила ореола", "Интенсивность свечения", 0, 1, ""));
                list.add(toggle("block_animations", "Анимации блоков", "Двери, люки, кнопки и рычаги"));
                list.add(toggle("dynamic_lights", "Динамический свет", "Свет от предметов и источников в руке"));
            }
            case HUD -> {
                list.add(toggle("tnt_timer", "Таймер TNT", "Показывать время до взрыва"));
                list.add(toggle("hit_marker", "Метка попадания", "Отображать отклик при попадании"));
                list.add(toggle("target_mark", "Метка цели", "Отмечать последнюю задетую цель"));
                list.add(toggle("fps_counter", "Счётчик FPS", "Показывать текущий FPS"));
                list.add(toggle("cps_counter", "Счётчик CPS", "Показывать клики в секунду"));
                list.add(toggle("keystrokes", "Keystrokes", "Показывать нажатые клавиши"));
                list.add(toggle("coordinates", "Координаты", "Показывать XYZ"));
                list.add(color("ui_accent", "Цвет интерфейса", "Главный акцентный цвет меню"));
            }
            case EXTRA -> {
                list.add(toggle("item_physics", "Физика предметов", "Управление отображением предметов"));
                list.add(toggle("block_animations", "Анимации блоков", "Дополнительные анимации блоков"));
                list.add(toggle("dynamic_lights", "Динамический свет", "Подсветка от предметов и источников"));
                list.add(toggle("sky_tint_enabled", "Окраска окружения", "Подготовка цветового фильтра мира"));
                list.add(slider("sky_effect_strength", "Сила эффектов", "Общая интенсивность визуальных эффектов", 0, 1, ""));
                list.add(slider("item_bounce", "Покачивание предметов", "Высота декоративной анимации", 0, 1, ""));
            }
        }
        return list;
    }

    private int accent() {
        return ModConfig.get().color("ui_accent");
    }

    private void drawText(DrawContext context, String value, int x, int y, int color, boolean shadow) {
        context.drawText(textRenderer, Text.literal(value), x, y, color, shadow);
    }

    private String format(double value) {
        if (Math.abs(value - Math.round(value)) < 0.005) return Integer.toString((int) Math.round(value));
        return String.format(java.util.Locale.US, "%.2f", value);
    }
}
