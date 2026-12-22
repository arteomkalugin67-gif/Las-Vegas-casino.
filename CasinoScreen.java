package dev.vegas.casino;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class CasinoScreen extends Screen {
    private static final int PANEL_WIDTH = 330;
    private static final int BUTTON_WIDTH = 156;
    private final int page;

    public CasinoScreen() {
        this(0);
    }

    CasinoScreen(int page) {
        super(Text.literal("LAS VEGAS"));
        this.page = page;
    }

    @Override
    protected void init() {
        int left = width / 2 - BUTTON_WIDTH - 4;
        int right = width / 2 + 4;
        int top = height / 2 - 60;

        if (page == 0) {
            addButton("Баланс", "vegas balance", left, right, top, 0, 0);
            addButton("Депозит: 1 алмаз", "vegas deposit 1", left, right, top, 1, 0);
            addButton("Депозит: 5 алмазов", "vegas deposit 5", left, right, top, 1, 1);
            addButton("Депозит: 10 алмазов", "vegas deposit 10", left, right, top, 2, 0);
            addButton("Вывести 1 алмаз", "vegas withdraw 1", left, right, top, 2, 1);
            addButton("Вывести 5 алмазов", "vegas withdraw 5", left, right, top, 3, 0);
            addButton("Вывести 10 алмазов", "vegas withdraw 10", left, right, top, 3, 1);
            addNavigation("Игры и столы", 1, left, right, top, 4, 0);
            addButton("Построить казино", "function vegas_casino:build", left, right, top, 4, 1);
            addButton("Установить игровые автоматы", "function vegas_casino:install_machines",
                left, right, top, 5, 0);
            addNavigation("Таблица лидеров", 3, left, right, top, 5, 1);
            addButton("Закрыть", null, left, right, top, 6, 1);
        } else if (page == 1) {
            addButton("Слоты: ставка 10", "vegas slots 10", left, right, top, 0, 0);
            addButton("Слоты: ставка 50", "vegas slots 50", left, right, top, 0, 1);
            addButton("Слоты: ставка 100", "vegas slots 100", left, right, top, 1, 0);
            addButton("21 очко: ставка 10", "vegas blackjack start 10", left, right, top, 1, 1);
            addButton("21 очко: ставка 50", "vegas blackjack start 50", left, right, top, 2, 0);
            addButton("21 очко: ставка 100", "vegas blackjack start 100", left, right, top, 2, 1);
            addButton("Взять карту (HIT)", "vegas blackjack hit", left, right, top, 3, 0);
            addButton("Остановиться (STAND)", "vegas blackjack stand", left, right, top, 3, 1);
            addNavigation("Рулетка", 2, left, right, top, 4, 0);
            addNavigation("В банк", 0, left, right, top, 4, 1);
        } else if (page == 2) {
            addButton("Красное: 10", "vegas roulette 10 red", left, right, top, 0, 0);
            addButton("Чёрное: 10", "vegas roulette 10 black", left, right, top, 0, 1);
            addButton("Красное: 50", "vegas roulette 50 red", left, right, top, 1, 0);
            addButton("Чёрное: 50", "vegas roulette 50 black", left, right, top, 1, 1);
            addButton("Чётное: 10", "vegas roulette 10 even", left, right, top, 2, 0);
            addButton("Нечётное: 10", "vegas roulette 10 odd", left, right, top, 2, 1);
            addButton("На число 7: 10", "vegas roulette 10 7", left, right, top, 3, 0);
            addButton("На число 21: 10", "vegas roulette 10 21", left, right, top, 3, 1);
            addNavigation("Другие игры", 1, left, right, top, 4, 0);
            addNavigation("В банк", 0, left, right, top, 4, 1);
        } else {
            addButton("Топ потраченных фишек", "vegas top spent", left, right, top, 0, 0);
            addButton("Топ проигранных фишек", "vegas top lost", left, right, top, 0, 1);
            addButton("Топ чистого выигрыша", "vegas top won", left, right, top, 1, 0);
            addNavigation("В банк", 0, left, right, top, 1, 1);
        }
    }

    private void addButton(
        String label,
        String command,
        int left,
        int right,
        int top,
        int row,
        int column
    ) {
        int x = column == 0 ? left : right;
        addDrawableChild(ButtonWidget.builder(Text.literal(label), button -> {
            if (command == null) {
                close();
            } else {
                VegasCasinoClient.sendCommand(command);
            }
        }).dimensions(x, top + row * 24, BUTTON_WIDTH, 20).build());
    }

    private void addNavigation(
        String label,
        int destination,
        int left,
        int right,
        int top,
        int row,
        int column
    ) {
        int x = column == 0 ? left : right;
        addDrawableChild(ButtonWidget.builder(Text.literal(label), button ->
            MinecraftClient.getInstance().setScreen(new CasinoScreen(destination))
        ).dimensions(x, top + row * 24, BUTTON_WIDTH, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int left = (width - PANEL_WIDTH) / 2;
        int top = height / 2 - 100;
        context.fill(left - 12, top - 8, left + PANEL_WIDTH + 12, top + 250, 0xE0201018);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, top, 0xFFAA00);

        String subtitle = switch (page) {
            case 0 -> "Банк • 1 алмаз = 10 фишек";
            case 1 -> "Слоты и 21 очко • выигрыш зачисляется на баланс";
            case 2 -> "Европейская рулетка • 0–36 • красное, чёрное или число";
            default -> "Статистика сервера • общие суммы по всем играм";
        };
        context.drawCenteredTextWithShadow(textRenderer, Text.literal(subtitle),
            width / 2, top + 16, 0xFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
