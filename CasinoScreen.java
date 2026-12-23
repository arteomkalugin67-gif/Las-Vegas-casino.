package dev.vegas.casino;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public final class CasinoScreen extends Screen {
    private static final int PANEL_WIDTH = 560;
    private static final int BANK_PANEL_HEIGHT = 330;
    private static final int GAME_PANEL_HEIGHT = 400;
    private static final int SIDEBAR_WIDTH = 132;
    private static final int BUTTON_WIDTH = 182;
    private static final int BUTTON_HEIGHT = 22;
    private static final int ANIMATION_DURATION = 72;
    private final int page;
    private int animationTicks;
    private int animationType;
    private int animationSeed;
    private String pendingCommand;
    private TextFieldWidget betInput;
    private String betError;

    public CasinoScreen() {
        this(0);
    }

    CasinoScreen(int page) {
        super(Text.literal("LAS VEGAS"));
        this.page = page;
    }

    @Override
    protected void init() {
        int panelHeight = panelHeight();
        int panelLeft = width / 2 - PANEL_WIDTH / 2;
        int panelTop = height / 2 - panelHeight / 2;
        int sidebarLeft = panelLeft + 16;
        int contentLeft = panelLeft + SIDEBAR_WIDTH + 18;
        int secondColumnLeft = contentLeft + BUTTON_WIDTH + 10;

        if (page == 1 || page == 2) {
            betInput = new TextFieldWidget(
                textRenderer, contentLeft, panelTop + 98, 100, 20, Text.literal("Ставка")
            );
            betInput.setMaxLength(4);
            betInput.setTextPredicate(value ->
                value.isEmpty() || value.chars().allMatch(Character::isDigit)
            );
            addDrawableChild(betInput);
        }

        if (page == 0) {
            addButton("Показать баланс", "vegas balance", contentLeft, panelTop + 74);
            addButton("Внести 1 алмаз → 1 фишка", "vegas deposit 1", contentLeft, panelTop + 118);
            addButton("Внести 5 алмазов → 5 фишек", "vegas deposit 5",
                secondColumnLeft, panelTop + 118);
            addButton("Внести 10 алмазов → 10 фишек", "vegas deposit 10",
                contentLeft, panelTop + 146);
            addButton("Вывести 1 алмаз (1 фишка)", "vegas withdraw 1",
                contentLeft, panelTop + 194);
            addButton("Вывести 5 алмазов (5 фишек)", "vegas withdraw 5",
                secondColumnLeft, panelTop + 194);
            addButton("Вывести 10 алмазов (10 фишек)", "vegas withdraw 10",
                contentLeft, panelTop + 222);
            addButton("Построить казино", "function vegas_casino:build", secondColumnLeft, panelTop + 222);
            addButton("Установить автоматы", "function vegas_casino:install_machines",
                contentLeft, panelTop + 250);
        } else if (page == 1) {
            addGameButton("Играть в слоты", "vegas slots %BET%", contentLeft, panelTop + 188, 1);
            addGameButton("Начать игру", "vegas blackjack start %BET%", contentLeft, panelTop + 286, 2);
            addGameButton("Взять карту", "vegas blackjack hit", contentLeft, panelTop + 324, 2);
            addGameButton("Остановиться", "vegas blackjack stand", secondColumnLeft, panelTop + 324, 2);
        } else if (page == 2) {
            addGameButton("Красное", "vegas roulette %BET% red", contentLeft, panelTop + 188, 3);
            addGameButton("Чёрное", "vegas roulette %BET% black", secondColumnLeft, panelTop + 188, 3);
            addGameButton("Чётное", "vegas roulette %BET% even", contentLeft, panelTop + 216, 3);
            addGameButton("Нечётное", "vegas roulette %BET% odd", secondColumnLeft, panelTop + 216, 3);
            addGameButton("Число 7", "vegas roulette %BET% 7", contentLeft, panelTop + 286, 3);
            addGameButton("Число 21", "vegas roulette %BET% 21", secondColumnLeft, panelTop + 286, 3);
        } else {
            addButton("Топ потраченных", "vegas top spent", contentLeft, panelTop + 98);
            addButton("Топ проигранных", "vegas top lost", secondColumnLeft, panelTop + 98);
            addButton("Топ чистого выигрыша", "vegas top won", contentLeft, panelTop + 126);
        }

        addNavigation("Банк", 0, sidebarLeft, panelTop + 94);
        addNavigation("Игры", 1, sidebarLeft, panelTop + 122);
        addNavigation("Рулетка", 2, sidebarLeft, panelTop + 150);
        addNavigation("Лидеры", 3, sidebarLeft, panelTop + 178);
        addButton("Закрыть", null, sidebarLeft, panelTop + panelHeight - 52);
    }

    private int panelHeight() {
        return page == 1 || page == 2 ? GAME_PANEL_HEIGHT : BANK_PANEL_HEIGHT;
    }

    private void addButton(
        String label,
        String command,
        int x,
        int y
    ) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), button -> {
            if (animationTicks > 0) {
                return;
            }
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
            if (animationTicks > 0) {
                return;
            }
            String resolvedCommand = command;
            if (command.contains("%BET%")) {
                int bet;
                try {
                    bet = Integer.parseInt(betInput.getText());
                } catch (NumberFormatException exception) {
                    betError = "Введи ставку от 10 до 1000";
                    return;
                }
                if (bet < 10 || bet > 1000) {
                    betError = "Введи ставку от 10 до 1000";
                    return;
                }
                resolvedCommand = command.replace("%BET%", Integer.toString(bet));
            }
            betError = null;
            animationType = type;
            animationTicks = ANIMATION_DURATION;
            animationSeed = (animationSeed + 7) % 36;
            pendingCommand = resolvedCommand;
        }).dimensions(x, y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    private void addNavigation(
        String label,
        int destination,
        int x,
        int y
    ) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), button -> {
            if (animationTicks == 0) {
                MinecraftClient.getInstance().setScreen(new CasinoScreen(destination));
            }
        }).dimensions(x, y, 100, BUTTON_HEIGHT).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int panelLeft = width / 2 - PANEL_WIDTH / 2;
        int panelTop = height / 2 - panelHeight() / 2;
        int panelRight = panelLeft + PANEL_WIDTH;
        int panelBottom = panelTop + panelHeight();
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
            case 0 -> "Банк • ввод и вывод: 1 алмаз = 1 фишка";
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
            drawCard(context, contentLeft - 8, panelTop + 66, contentRight + 8, panelTop + 146);
            drawCard(context, contentLeft - 8, panelTop + 156, contentRight + 8, panelTop + 248);
            drawCard(context, contentLeft - 8, panelTop + 256, contentRight + 8, panelTop + 368);
            drawSection(context, "Анимация раунда", contentLeft, panelTop + 68);
            drawSection(context, "Ставка (10–1000 фишек)", contentLeft, panelTop + 84);
            drawSection(context, "Слоты", contentLeft, panelTop + 158);
            drawSection(context, "21 очко", contentLeft, panelTop + 258);
        } else if (page == 2) {
            drawCard(context, contentLeft - 8, panelTop + 66, contentRight + 8, panelTop + 146);
            drawCard(context, contentLeft - 8, panelTop + 156, contentRight + 8, panelTop + 248);
            drawCard(context, contentLeft - 8, panelTop + 256, contentRight + 8, panelTop + 320);
            drawSection(context, "Анимация раунда", contentLeft, panelTop + 68);
            drawSection(context, "Цвет и чётность", contentLeft, panelTop + 158);
            drawSection(context, "Числа", contentLeft, panelTop + 258);
        } else {
            drawCard(context, contentLeft - 8, panelTop + 66, contentRight + 8, panelTop + 158);
            drawSection(context, "Рейтинг", contentLeft, panelTop + 68);
        }

        if (animationTicks > 0) {
            int pulse = (animationTicks / 5) % 2 == 0 ? 0xFFF0C35A : 0xFFB8A1FF;
            context.drawTextWithShadow(textRenderer, Text.literal("КРУТИМСЯ..."),
                contentLeft, panelTop + 130, pulse);
            int effectRight = contentRight - 4;
            if (animationType == 1) {
                drawSlotAnimation(context, effectRight - 142, panelTop + 82);
            } else if (animationType == 2) {
                drawBlackjackAnimation(context, effectRight - 122, panelTop + 78);
            } else if (animationType == 3) {
                drawRouletteAnimation(context, effectRight - 82, panelTop + 74);
            }
        }

        if (betError != null) {
            context.drawTextWithShadow(textRenderer, Text.literal(betError),
                contentLeft, panelTop + 130, 0xFFFF5555);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    private void drawSlotAnimation(DrawContext context, int x, int y) {
        String[] symbols = {"7", "◆", "★", "♣", "♦"};
        int elapsed = ANIMATION_DURATION - animationTicks;
        int speed = elapsed < 52 ? elapsed / 3 : 17 + (elapsed - 52) / 8;
        for (int reel = 0; reel < 3; reel++) {
            int rx = x + reel * 46;
            context.fill(rx - 3, y - 3, rx + 40, y + 48, 0xFF080912);
            context.fill(rx - 1, y - 1, rx + 38, y + 46, 0xFFF2C14E);
            int symbolIndex = (animationSeed + reel * 2 + speed + reel) % symbols.length;
            context.drawCenteredTextWithShadow(textRenderer, Text.literal(symbols[symbolIndex]),
                rx + 19, y + 15, reel % 2 == 0 ? 0xFF2A2238 : 0xFF6F2A4A);
        }
    }

    private void drawBlackjackAnimation(DrawContext context, int x, int y) {
        String[] cards = {"A", "K", "9", "Q", "J"};
        for (int card = 0; card < 3; card++) {
            int cx = x + card * 38;
            int cy = y + (card == 1 ? 4 : 0);
            context.fill(cx - 3, cy - 3, cx + 32, cy + 48, 0xFF2A1D35);
            context.fill(cx, cy, cx + 28, cy + 44, 0xFFF7F3E8);
            int cardIndex = (animationSeed + card + animationTicks / 5) % cards.length;
            context.drawTextWithShadow(textRenderer, Text.literal(cards[cardIndex]),
                cx + 8, cy + 10, card % 2 == 0 ? 0xFFD33A3A : 0xFF20232C);
        }
    }

    private void drawRouletteAnimation(DrawContext context, int x, int y) {
        int size = 76;
        context.fill(x - 3, y - 3, x + size + 3, y + size + 3, 0xFF3A2818);
        context.fill(x, y, x + size, y + size, 0xFF20232C);
        int inner = size - 18;
        context.fill(x + 9, y + 9, x + 9 + inner, y + 9 + inner, 0xFFE3B15A);

        int offset = ((ANIMATION_DURATION - animationTicks) * 7 + animationSeed) % 360;
        for (int sector = 0; sector < 8; sector++) {
            int sx = x + 13 + ((offset + sector * 45) % 360) / 24;
            int sy = y + 13 + ((offset * 2 + sector * 45) % 360) / 24;
            int color = sector % 2 == 0 ? 0xFFD54A4A : 0xFF262A32;
            context.fill(sx, sy, sx + 10, sy + 10, color);
        }

        int ballOffset = ((ANIMATION_DURATION - animationTicks) * 11 + animationSeed) % 20;
        context.fill(x + 33 + ballOffset / 2, y + 33 - ballOffset / 4,
            x + 40 + ballOffset / 2, y + 40 - ballOffset / 4, 0xFFFFFFFF);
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
            if (animationTicks == 0 && pendingCommand != null) {
                VegasCasinoClient.sendCommand(pendingCommand);
                pendingCommand = null;
            }
        }
    }

    @Override
    public void close() {
        if (animationTicks == 0) {
            super.close();
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
