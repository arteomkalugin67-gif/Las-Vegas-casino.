package dev.vegas.casino;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class CasinoScreen extends Screen {
    private static final int PANEL_WIDTH = 560;
    private static final int PANEL_HEIGHT = 330;
    private static final int SIDEBAR_WIDTH = 132;
    private static final int BUTTON_WIDTH = 182;
    private static final int BUTTON_HEIGHT = 22;
    private final int page;
    private int animationTicks;
    private int animationType;
    private int animationSeed;

    public CasinoScreen() {
        this(0);
    }

    CasinoScreen(int page) {
        super(Text.literal("LAS VEGAS"));
        this.page = page;
    }

    @Override
    protected void init() {
        int panelLeft = width / 2 - PANEL_WIDTH / 2;
        int panelTop = height / 2 - PANEL_HEIGHT / 2;
        int sidebarLeft = panelLeft + 16;
        int contentLeft = panelLeft + SIDEBAR_WIDTH + 18;
        int secondColumnLeft = contentLeft + BUTTON_WIDTH + 10;

        if (page == 0) {
            addButton("Показать баланс", "vegas balance", contentLeft, panelTop + 74);
            addButton("Депозит: 1 алмаз", "vegas deposit 1", contentLeft, panelTop + 118);
            addButton("Депозит: 5 алмазов", "vegas deposit 5", secondColumnLeft, panelTop + 118);
            addButton("Депозит: 10 алмазов", "vegas deposit 10", contentLeft, panelTop + 146);
            addButton("Вывести 1 алмаз", "vegas withdraw 1", contentLeft, panelTop + 194);
            addButton("Вывести 5 алмазов", "vegas withdraw 5", secondColumnLeft, panelTop + 194);
            addButton("Вывести 10 алмазов", "vegas withdraw 10", contentLeft, panelTop + 222);
            addButton("Построить казино", "function vegas_casino:build", secondColumnLeft, panelTop + 222);
            addButton("Установить автоматы", "function vegas_casino:install_machines",
                contentLeft, panelTop + 250);
        } else if (page == 1) {
            addGameButton("Слоты: 10", "vegas slots 10", contentLeft, panelTop + 98, 1);
            addGameButton("Слоты: 50", "vegas slots 50", secondColumnLeft, panelTop + 98, 1);
            addGameButton("Слоты: 100", "vegas slots 100", contentLeft, panelTop + 126, 1);
            addGameButton("21 очко: 10", "vegas blackjack start 10", contentLeft, panelTop + 174, 2);
            addGameButton("21 очко: 50", "vegas blackjack start 50", secondColumnLeft, panelTop + 174, 2);
            addGameButton("21 очко: 100", "vegas blackjack start 100", contentLeft, panelTop + 202, 2);
            addGameButton("Взять карту", "vegas blackjack hit", contentLeft, panelTop + 250, 2);
            addGameButton("Остановиться", "vegas blackjack stand", secondColumnLeft, panelTop + 250, 2);
        } else if (page == 2) {
            addGameButton("Красное: 10", "vegas roulette 10 red", contentLeft, panelTop + 98, 3);
            addGameButton("Чёрное: 10", "vegas roulette 10 black", secondColumnLeft, panelTop + 98, 3);
            addGameButton("Красное: 50", "vegas roulette 50 red", contentLeft, panelTop + 126, 3);
            addGameButton("Чёрное: 50", "vegas roulette 50 black", secondColumnLeft, panelTop + 126, 3);
            addGameButton("Чётное: 10", "vegas roulette 10 even", contentLeft, panelTop + 174, 3);
            addGameButton("Нечётное: 10", "vegas roulette 10 odd", secondColumnLeft, panelTop + 174, 3);
            addGameButton("Число 7: 10", "vegas roulette 10 7", contentLeft, panelTop + 202, 3);
            addGameButton("Число 21: 10", "vegas roulette 10 21", secondColumnLeft, panelTop + 202, 3);
        } else {
            addButton("Топ потраченных", "vegas top spent", contentLeft, panelTop + 98);
            addButton("Топ проигранных", "vegas top lost", secondColumnLeft, panelTop + 98);
            addButton("Топ чистого выигрыша", "vegas top won", contentLeft, panelTop + 126);
        }

        addNavigation("Банк", 0, sidebarLeft, panelTop + 94);
        addNavigation("Игры", 1, sidebarLeft, panelTop + 122);
        addNavigation("Рулетка", 2, sidebarLeft, panelTop + 150);
        addNavigation("Лидеры", 3, sidebarLeft, panelTop + 178);
        addButton("Закрыть", null, sidebarLeft, panelTop + 278);
    }

    private void addButton(
        String label,
        String command,
        int x,
        int y
    ) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), button -> {
            if (command == null) {
                close();
            } else {
                VegasCasinoClient.sendCommand(command);
            }
        }).dimensions(x, y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    private void addGameButton(
        String label,
        String command,
        int x,
        int y,
        int type
    ) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), button -> {
            animationType = type;
            animationTicks = 48;
            animationSeed = (animationSeed + 7) % 36;
            VegasCasinoClient.sendCommand(command);
        }).dimensions(x, y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    private void addNavigation(
        String label,
        int destination,
        int x,
        int y
    ) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), button ->
            MinecraftClient.getInstance().setScreen(new CasinoScreen(destination))
        ).dimensions(x, y, 100, BUTTON_HEIGHT).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int panelLeft = width / 2 - PANEL_WIDTH / 2;
        int panelTop = height / 2 - PANEL_HEIGHT / 2;
        int panelRight = panelLeft + PANEL_WIDTH;
        int panelBottom = panelTop + PANEL_HEIGHT;
        int contentLeft = panelLeft + SIDEBAR_WIDTH + 18;
        int contentRight = panelRight - 16;

        context.fill(panelLeft - 8, panelTop - 8, panelRight + 8, panelBottom + 8, 0x78000000);
        context.fill(panelLeft, panelTop, panelRight, panelBottom, 0xF0191924);
        context.fill(panelLeft, panelTop, panelLeft + SIDEBAR_WIDTH, panelBottom, 0xF00F1018);
        context.fill(panelLeft + SIDEBAR_WIDTH, panelTop + 46, panelLeft + SIDEBAR_WIDTH + 1,
            panelBottom - 16, 0xFF34374A);

        context.fill(panelLeft + 16, panelTop + 20, panelLeft + SIDEBAR_WIDTH - 16, panelTop + 76,
            0xFF24273A);
        context.fill(panelLeft + 16, panelTop + 94 + page * 28 - 2,
            panelLeft + 20, panelTop + 94 + page * 28 + 20, 0xFFB8A1FF);
        context.drawTextWithShadow(textRenderer, Text.literal("LAS VEGAS"),
            panelLeft + 28, panelTop + 34, 0xFFF0C35A);
        context.drawTextWithShadow(textRenderer, Text.literal("КАЗино"),
            panelLeft + 28, panelTop + 48, 0xFFB7BAC8);

        context.drawTextWithShadow(textRenderer, title,
            contentLeft, panelTop + 18, 0xFFF6F7FF);
        context.fill(contentLeft, panelTop + 38, contentRight, panelTop + 39, 0xFF34374A);

        String subtitle = switch (page) {
            case 0 -> "Банк • 1 алмаз = 10 фишек";
            case 1 -> "Слоты и 21 очко • выигрыш зачисляется на баланс";
            case 2 -> "Европейская рулетка • 0–36 • красное, чёрное или число";
            default -> "Статистика сервера • общие суммы по всем играм";
        };
        context.drawTextWithShadow(textRenderer, Text.literal(subtitle),
            contentLeft, panelTop + 48, 0xFF9FA4B8);

        if (page == 0) {
            drawCard(context, contentLeft - 8, panelTop + 66, contentRight + 8, panelTop + 102);
            drawCard(context, contentLeft - 8, panelTop + 110, contentRight + 8, panelTop + 174);
            drawCard(context, contentLeft - 8, panelTop + 186, contentRight + 8, panelTop + 278);
            drawSection(context, "Быстрый доступ", contentLeft, panelTop + 68);
            drawSection(context, "Пополнение фишек", contentLeft, panelTop + 112);
            drawSection(context, "Вывод и казино", contentLeft, panelTop + 188);
        } else if (page == 1) {
            drawCard(context, contentLeft - 8, panelTop + 66, contentRight + 8, panelTop + 158);
            drawCard(context, contentLeft - 8, panelTop + 166, contentRight + 8, panelTop + 278);
            drawSection(context, "Слоты", contentLeft, panelTop + 68);
            drawSection(context, "21 очко", contentLeft, panelTop + 168);
        } else if (page == 2) {
            drawCard(context, contentLeft - 8, panelTop + 66, contentRight + 8, panelTop + 158);
            drawCard(context, contentLeft - 8, panelTop + 166, contentRight + 8, panelTop + 230);
            drawSection(context, "Цвет", contentLeft, panelTop + 68);
            drawSection(context, "Четность и числа", contentLeft, panelTop + 168);
        } else {
            drawCard(context, contentLeft - 8, panelTop + 66, contentRight + 8, panelTop + 158);
            drawSection(context, "Рейтинг", contentLeft, panelTop + 68);
        }

        if (animationTicks > 0) {
            int effectRight = contentRight - 4;
            if (animationType == 1) {
                drawSlotAnimation(context, effectRight - 102, panelTop + 68);
            } else if (animationType == 2) {
                drawBlackjackAnimation(context, effectRight - 102, panelTop + 68);
            } else if (animationType == 3) {
                drawRouletteAnimation(context, effectRight - 64, panelTop + 68);
            }
        }

        super.render(context, mouseX, mouseY, delta);
    }

    private void drawSlotAnimation(DrawContext context, int x, int y) {
        String[] symbols = {"7", "◆", "★", "♣", "♦"};
        int speed = Math.max(1, animationTicks / 12);
        for (int reel = 0; reel < 3; reel++) {
            int rx = x + reel * 34;
            context.fill(rx - 2, y - 2, rx + 30, y + 34, 0xFF080912);
            context.fill(rx - 1, y - 1, rx + 29, y + 33, 0xFFF2C14E);
            int symbolIndex = (animationSeed + reel * 2 + speed + reel) % symbols.length;
            context.drawCenteredTextWithShadow(textRenderer, Text.literal(symbols[symbolIndex]),
                rx + 14, y + 10, reel % 2 == 0 ? 0xFF2A2238 : 0xFF6F2A4A);
        }
    }

    private void drawBlackjackAnimation(DrawContext context, int x, int y) {
        String[] cards = {"A", "K", "9", "Q", "J"};
        for (int card = 0; card < 3; card++) {
            int cx = x + card * 32;
            int cy = y + (card == 1 ? 4 : 0);
            context.fill(cx - 2, cy - 2, cx + 25, cy + 36, 0xFF2A1D35);
            context.fill(cx, cy, cx + 21, cy + 32, 0xFFF7F3E8);
            int cardIndex = (animationSeed + card + animationTicks / 8) % cards.length;
            context.drawTextWithShadow(textRenderer, Text.literal(cards[cardIndex]),
                cx + 5, cy + 6, card % 2 == 0 ? 0xFFD33A3A : 0xFF20232C);
        }
    }

    private void drawRouletteAnimation(DrawContext context, int x, int y) {
        int size = 58;
        context.fill(x - 3, y - 3, x + size + 3, y + size + 3, 0xFF3A2818);
        context.fill(x, y, x + size, y + size, 0xFF20232C);
        int inner = size - 14;
        context.fill(x + 7, y + 7, x + 7 + inner, y + 7 + inner, 0xFFE3B15A);

        int offset = (animationTicks * 5 + animationSeed) % 360;
        for (int sector = 0; sector < 8; sector++) {
            int sx = x + 11 + ((offset + sector * 45) % 360) / 30;
            int sy = y + 11 + ((offset * 2 + sector * 45) % 360) / 30;
            int color = sector % 2 == 0 ? 0xFFD54A4A : 0xFF262A32;
            context.fill(sx, sy, sx + 8, sy + 8, color);
        }

        int ballOffset = (animationTicks * 9 + animationSeed) % 16;
        context.fill(x + 25 + ballOffset / 2, y + 25 - ballOffset / 4,
            x + 31 + ballOffset / 2, y + 31 - ballOffset / 4, 0xFFFFFFFF);
    }

    private void drawCard(DrawContext context, int left, int top, int right, int bottom) {
        context.fill(left, top, right, bottom, 0xF0212331);
        context.fill(left, top, right, top + 1, 0xFF34374A);
        context.fill(left, bottom - 1, right, bottom, 0xFF34374A);
    }

    private void drawSection(DrawContext context, String label, int x, int y) {
        context.drawTextWithShadow(textRenderer, Text.literal(label), x, y, 0xFFB8A1FF);
    }

    @Override
    public void tick() {
        if (animationTicks > 0) {
            animationTicks--;
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
