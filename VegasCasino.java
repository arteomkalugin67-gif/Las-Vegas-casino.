package dev.vegas.casino;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.scoreboard.ScoreHolder;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardCriterion;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public final class VegasCasino implements ModInitializer {
    public static final Block SLOT_MACHINE = Registry.register(
        Registries.BLOCK,
        Identifier.of("vegas_casino", "slot_machine"),
        new Block(AbstractBlock.Settings.copy(Blocks.RED_CONCRETE).strength(3.5F))
    );
    private static final String BALANCE_OBJECTIVE = "vegas_chips";
    private static final String SPENT_OBJECTIVE = "vegas_spent";
    private static final String LOST_OBJECTIVE = "vegas_lost";
    private static final String WON_OBJECTIVE = "vegas_won";
    private static final Map<UUID, BlackjackHand> BLACKJACK_HANDS = new HashMap<>();
    private static final Set<Integer> RED_NUMBERS = Set.of(
        1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36
    );

    @Override
    public void onInitialize() {
        Registry.register(
            Registries.ITEM,
            Identifier.of("vegas_casino", "slot_machine"),
            new BlockItem(SLOT_MACHINE, new Item.Settings())
        );
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(literal("vegas")
                .then(literal("balance").executes(context -> showBalance(context.getSource())))
                .then(literal("top")
                    .then(argument("category", StringArgumentType.word())
                        .executes(context -> showLeaderboard(
                            context.getSource(),
                            StringArgumentType.getString(context, "category")
                        ))))
                .then(literal("deposit")
                    .then(argument("diamonds", IntegerArgumentType.integer(1, 64))
                        .executes(context -> deposit(
                            context.getSource(),
                            IntegerArgumentType.getInteger(context, "diamonds")
                        ))))
                .then(literal("withdraw")
                    .then(argument("chips", IntegerArgumentType.integer(1, 64))
                        .executes(context -> withdraw(
                            context.getSource(),
                            IntegerArgumentType.getInteger(context, "chips")
                        ))))
                .then(literal("slots")
                    .then(argument("bet", IntegerArgumentType.integer(10, 1000))
                        .executes(context -> playSlots(
                            context.getSource(),
                            IntegerArgumentType.getInteger(context, "bet")
                        ))))
                .then(literal("blackjack")
                    .then(literal("start")
                        .then(argument("bet", IntegerArgumentType.integer(10, 1000))
                            .executes(context -> startBlackjack(
                                context.getSource(),
                                IntegerArgumentType.getInteger(context, "bet")
                            ))))
                    .then(literal("hit").executes(context -> hitBlackjack(context.getSource())))
                    .then(literal("stand").executes(context -> standBlackjack(context.getSource()))))
                .then(literal("roulette")
                    .then(argument("bet", IntegerArgumentType.integer(10, 1000))
                        .then(argument("choice", StringArgumentType.word())
                            .executes(context -> playRoulette(
                                context.getSource(),
                                IntegerArgumentType.getInteger(context, "bet"),
                                StringArgumentType.getString(context, "choice")
                            )))))
            )
        );
    }

    private static int showBalance(ServerCommandSource source) {
        ServerPlayerEntity player = player(source);
        if (player == null) return 0;
        int balance = balance(source.getServer(), player);
        player.sendMessage(Text.literal("Баланс казино: " + balance + " фишек")
            .formatted(Formatting.GOLD), false);
        return balance;
    }

    private static int deposit(ServerCommandSource source, int diamonds) {
        ServerPlayerEntity player = player(source);
        if (player == null) return 0;

        String playerName = player.getGameProfile().getName();
        int removed = source.getServer().getCommandManager().executeWithPrefix(
            source.getServer().getCommandSource(),
            "clear " + playerName + " minecraft:diamond " + diamonds
        );
        if (removed != diamonds) {
            if (removed > 0) {
                source.getServer().getCommandManager().executeWithPrefix(
                    source.getServer().getCommandSource(),
                    "give " + playerName + " minecraft:diamond " + removed
                );
            }
            player.sendMessage(Text.literal("Недостаточно алмазов для этого депозита.")
                .formatted(Formatting.RED), false);
            return 0;
        }

        int credited = diamonds;
        setBalance(source.getServer(), player, balance(source.getServer(), player) + credited);
        player.sendMessage(Text.literal("Зачислено " + credited + " фишек ("
            + diamonds + " алмазов).")
            .formatted(Formatting.GREEN), false);
        return credited;
    }

    private static int withdraw(ServerCommandSource source, int chips) {
        ServerPlayerEntity player = player(source);
        if (player == null) return 0;

        int current = balance(source.getServer(), player);
        if (current < chips) {
            player.sendMessage(Text.literal("Нужно " + chips + " фишек для вывода "
                + chips + " алмазов.").formatted(Formatting.RED), false);
            return 0;
        }

        int diamonds = chips;
        setBalance(source.getServer(), player, current - chips);
        source.getServer().getCommandManager().executeWithPrefix(
            source.getServer().getCommandSource(),
            "give " + player.getGameProfile().getName() + " minecraft:diamond " + diamonds
        );
        player.sendMessage(Text.literal("Выведено " + diamonds + " алмазов за "
            + chips + " фишек.")
            .formatted(Formatting.GREEN), false);
        return chips;
    }

    private static int playSlots(ServerCommandSource source, int bet) {
        ServerPlayerEntity player = player(source);
        if (player == null) return 0;

        MinecraftServer server = source.getServer();
        int current = balance(server, player);
        if (current < bet) {
            player.sendMessage(Text.literal("Недостаточно фишек для ставки " + bet + ".")
                .formatted(Formatting.RED), false);
            return 0;
        }

        recordBet(server, player, bet);
        int first = ThreadLocalRandom.current().nextInt(1, 8);
        int second = ThreadLocalRandom.current().nextInt(1, 8);
        int third = ThreadLocalRandom.current().nextInt(1, 8);
        int payout = first == second && second == third ? bet * 5
            : first == second || first == third || second == third ? bet * 2 : 0;
        setBalance(server, player, current - bet + payout);
        recordOutcome(server, player, bet, payout);

        player.sendMessage(Text.literal("БАРАБАНЫ  [" + slotSymbol(first) + "] ["
            + slotSymbol(second) + "] [" + slotSymbol(third) + "]")
            .formatted(Formatting.LIGHT_PURPLE), false);
        if (payout > 0) {
            player.sendMessage(Text.literal("Выигрыш: " + payout + " фишек!")
                .formatted(Formatting.GOLD), false);
        } else {
            player.sendMessage(Text.literal("Не повезло — ставка проиграна.")
                .formatted(Formatting.RED), false);
        }
        player.sendMessage(Text.literal("Баланс: " + balance(server, player) + " фишек.")
            .formatted(Formatting.YELLOW), false);
        return payout;
    }

    private static int startBlackjack(ServerCommandSource source, int bet) {
        ServerPlayerEntity player = player(source);
        if (player == null) return 0;
        if (BLACKJACK_HANDS.containsKey(player.getUuid())) {
            player.sendMessage(Text.literal("Сначала заверши текущую раздачу: HIT или STAND.")
                .formatted(Formatting.RED), false);
            return 0;
        }

        MinecraftServer server = source.getServer();
        int current = balance(server, player);
        if (current < bet) {
            player.sendMessage(Text.literal("Недостаточно фишек для ставки " + bet + ".")
                .formatted(Formatting.RED), false);
            return 0;
        }
        setBalance(server, player, current - bet);
        recordBet(server, player, bet);

        BlackjackHand hand = new BlackjackHand(bet);
        hand.playerCards.add(drawCard());
        hand.dealerCards.add(drawCard());
        hand.playerCards.add(drawCard());
        hand.dealerCards.add(drawCard());
        BLACKJACK_HANDS.put(player.getUuid(), hand);
        showBlackjack(player, hand, false);

        if (handValue(hand.playerCards) == 21) {
            BLACKJACK_HANDS.remove(player.getUuid());
            boolean dealerBlackjack = handValue(hand.dealerCards) == 21;
            int payout = dealerBlackjack ? bet : bet * 5 / 2;
            setBalance(server, player, balance(server, player) + payout);
            recordOutcome(server, player, bet, payout);
            showBlackjack(player, hand, true);
            player.sendMessage(Text.literal(dealerBlackjack
                ? "У дилера тоже блэкджек — ничья, ставка возвращена."
                : "Блэкджек! Выплата " + payout + " фишек.")
                .formatted(dealerBlackjack ? Formatting.YELLOW : Formatting.GOLD), false);
        } else {
            player.sendMessage(Text.literal("Нажми HIT, чтобы взять карту, или STAND, чтобы закончить.")
                .formatted(Formatting.YELLOW), false);
        }
        return 1;
    }

    private static int hitBlackjack(ServerCommandSource source) {
        ServerPlayerEntity player = player(source);
        if (player == null) return 0;
        BlackjackHand hand = BLACKJACK_HANDS.get(player.getUuid());
        if (hand == null) {
            player.sendMessage(Text.literal("Нет активной раздачи. Начни игру в блэкджек из меню.")
                .formatted(Formatting.RED), false);
            return 0;
        }

        hand.playerCards.add(drawCard());
        int value = handValue(hand.playerCards);
        showBlackjack(player, hand, false);
        if (value > 21) {
            BLACKJACK_HANDS.remove(player.getUuid());
            recordOutcome(source.getServer(), player, hand.bet, 0);
            player.sendMessage(Text.literal("Перебор! Ставка проиграна.")
                .formatted(Formatting.RED), false);
            player.sendMessage(Text.literal("Баланс: " + balance(source.getServer(), player) + " фишек.")
                .formatted(Formatting.YELLOW), false);
        } else if (value == 21) {
            return settleBlackjack(source, player, hand);
        }
        return value;
    }

    private static int standBlackjack(ServerCommandSource source) {
        ServerPlayerEntity player = player(source);
        if (player == null) return 0;
        BlackjackHand hand = BLACKJACK_HANDS.get(player.getUuid());
        if (hand == null) {
            player.sendMessage(Text.literal("Нет активной раздачи. Начни игру в блэкджек из меню.")
                .formatted(Formatting.RED), false);
            return 0;
        }
        return settleBlackjack(source, player, hand);
    }

    private static int settleBlackjack(
        ServerCommandSource source,
        ServerPlayerEntity player,
        BlackjackHand hand
    ) {
        while (handValue(hand.dealerCards) < 17) {
            hand.dealerCards.add(drawCard());
        }

        int playerValue = handValue(hand.playerCards);
        int dealerValue = handValue(hand.dealerCards);
        int payout = playerValue > 21 ? 0
            : dealerValue > 21 || playerValue > dealerValue ? hand.bet * 2
            : playerValue == dealerValue ? hand.bet : 0;
        BLACKJACK_HANDS.remove(player.getUuid());
        setBalance(source.getServer(), player, balance(source.getServer(), player) + payout);
        recordOutcome(source.getServer(), player, hand.bet, payout);
        showBlackjack(player, hand, true);

        String result = payout == 0 ? "Дилер выиграл. Ставка проиграна."
            : playerValue == dealerValue ? "Ничья — ставка возвращена."
            : "Ты выиграл " + payout + " фишек!";
        player.sendMessage(Text.literal(result).formatted(
            payout == 0 ? Formatting.RED : Formatting.GOLD
        ), false);
        player.sendMessage(Text.literal("Баланс: " + balance(source.getServer(), player) + " фишек.")
            .formatted(Formatting.YELLOW), false);
        return payout;
    }

    private static void showBlackjack(ServerPlayerEntity player, BlackjackHand hand, boolean revealDealer) {
        String dealerCards = revealDealer
            ? cards(hand.dealerCards) + " (" + handValue(hand.dealerCards) + ")"
            : cardName(hand.dealerCards.get(0)) + " [скрытая карта]";
        player.sendMessage(Text.literal("21 | Твои карты: " + cards(hand.playerCards)
            + " (" + handValue(hand.playerCards) + ") | Дилер: " + dealerCards)
            .formatted(Formatting.AQUA), false);
    }

    private static int playRoulette(ServerCommandSource source, int bet, String choice) {
        ServerPlayerEntity player = player(source);
        if (player == null) return 0;
        String normalized = choice.toLowerCase();
        Integer chosenNumber = parseRouletteNumber(normalized);
        boolean simpleBet = Set.of("red", "black", "even", "odd").contains(normalized);
        if (!simpleBet && chosenNumber == null) {
            player.sendMessage(Text.literal("Ставь на red, black, even, odd или число от 0 до 36.")
                .formatted(Formatting.RED), false);
            return 0;
        }

        MinecraftServer server = source.getServer();
        int current = balance(server, player);
        if (current < bet) {
            player.sendMessage(Text.literal("Недостаточно фишек для ставки " + bet + ".")
                .formatted(Formatting.RED), false);
            return 0;
        }

        int result = ThreadLocalRandom.current().nextInt(37);
        boolean won = chosenNumber != null ? result == chosenNumber
            : switch (normalized) {
                case "red" -> RED_NUMBERS.contains(result);
                case "black" -> result != 0 && !RED_NUMBERS.contains(result);
                case "even" -> result != 0 && result % 2 == 0;
                case "odd" -> result % 2 == 1;
                default -> false;
            };
        int payout = won ? bet * (chosenNumber != null ? 36 : 2) : 0;
        setBalance(server, player, current - bet + payout);
        recordBet(server, player, bet);
        recordOutcome(server, player, bet, payout);

        String color = result == 0 ? "ЗЕЛЁНОЕ" : RED_NUMBERS.contains(result) ? "КРАСНОЕ" : "ЧЁРНОЕ";
        player.sendMessage(Text.literal("РУЛЕТКА: " + result + " — " + color)
            .formatted(Formatting.LIGHT_PURPLE), false);
        player.sendMessage(Text.literal(won
            ? "Выигрыш: " + payout + " фишек."
            : "Ставка не сыграла." ).formatted(won ? Formatting.GOLD : Formatting.RED), false);
        player.sendMessage(Text.literal("Баланс: " + balance(server, player) + " фишек.")
            .formatted(Formatting.YELLOW), false);
        return payout;
    }

    private static int showLeaderboard(ServerCommandSource source, String category) {
        ServerPlayerEntity player = player(source);
        if (player == null) return 0;

        String objectiveName = switch (category.toLowerCase()) {
            case "spent" -> SPENT_OBJECTIVE;
            case "lost" -> LOST_OBJECTIVE;
            case "won" -> WON_OBJECTIVE;
            default -> null;
        };
        if (objectiveName == null) {
            player.sendMessage(Text.literal("Используй: /vegas top spent, lost или won.")
                .formatted(Formatting.RED), false);
            return 0;
        }

        Scoreboard scoreboard = source.getServer().getScoreboard();
        ScoreboardObjective objective = statisticObjective(scoreboard, objectiveName);
        List<LeaderboardEntry> entries = scoreboard.getKnownScoreHolders().stream()
            .map(holder -> new LeaderboardEntry(
                holder.getNameForScoreboard(),
                scoreboard.getOrCreateScore(holder, objective).getScore()
            ))
            .filter(entry -> entry.score() > 0)
            .sorted(Comparator.comparingInt(LeaderboardEntry::score).reversed()
                .thenComparing(LeaderboardEntry::name))
            .limit(10)
            .toList();

        String title = switch (objectiveName) {
            case SPENT_OBJECTIVE -> "Больше всего поставили";
            case LOST_OBJECTIVE -> "Больше всего проиграли";
            default -> "Больше всего выиграли";
        };
        player.sendMessage(Text.literal("=== " + title + " (фишки) ===")
            .formatted(Formatting.GOLD), false);
        if (entries.isEmpty()) {
            player.sendMessage(Text.literal("Пока нет результатов.").formatted(Formatting.GRAY), false);
            return 0;
        }
        for (int i = 0; i < entries.size(); i++) {
            LeaderboardEntry entry = entries.get(i);
            player.sendMessage(Text.literal((i + 1) + ". " + entry.name() + " — " + entry.score())
                .formatted(Formatting.YELLOW), false);
        }
        return entries.size();
    }

    private static void recordBet(MinecraftServer server, ServerPlayerEntity player, int bet) {
        addStatistic(server, player, SPENT_OBJECTIVE, bet);
    }

    private static void recordOutcome(
        MinecraftServer server,
        ServerPlayerEntity player,
        int bet,
        int payout
    ) {
        addStatistic(server, player, LOST_OBJECTIVE, Math.max(0, bet - payout));
        addStatistic(server, player, WON_OBJECTIVE, Math.max(0, payout - bet));
    }

    private static void addStatistic(
        MinecraftServer server,
        ServerPlayerEntity player,
        String objectiveName,
        int amount
    ) {
        if (amount <= 0) return;
        Scoreboard scoreboard = server.getScoreboard();
        ScoreboardObjective objective = statisticObjective(scoreboard, objectiveName);
        var score = scoreboard.getOrCreateScore(
            ScoreHolder.fromName(player.getGameProfile().getName()),
            objective
        );
        score.setScore(score.getScore() + amount);
    }

    private static Integer parseRouletteNumber(String choice) {
        try {
            int number = Integer.parseInt(choice);
            return number >= 0 && number <= 36 ? number : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static int drawCard() {
        return ThreadLocalRandom.current().nextInt(1, 14);
    }

    private static int handValue(List<Integer> cards) {
        int total = 0;
        int aces = 0;
        for (int card : cards) {
            if (card == 1) {
                total += 11;
                aces++;
            } else {
                total += Math.min(card, 10);
            }
        }
        while (total > 21 && aces > 0) {
            total -= 10;
            aces--;
        }
        return total;
    }

    private static String cards(List<Integer> cards) {
        return cards.stream().map(VegasCasino::cardName).reduce((a, b) -> a + ", " + b).orElse("");
    }

    private static String cardName(int card) {
        return switch (card) {
            case 1 -> "A";
            case 11 -> "J";
            case 12 -> "Q";
            case 13 -> "K";
            default -> Integer.toString(card);
        };
    }

    private static String slotSymbol(int symbol) {
        return switch (symbol) {
            case 1 -> "CHERRY";
            case 2 -> "LEMON";
            case 3 -> "BELL";
            case 4 -> "BAR";
            case 5 -> "STAR";
            case 6 -> "DIAMOND";
            case 7 -> "7";
            default -> "?";
        };
    }

    private static ServerPlayerEntity player(ServerCommandSource source) {
        try {
            return source.getPlayerOrThrow();
        } catch (CommandSyntaxException exception) {
            source.sendError(Text.literal("Эта команда доступна только игроку."));
            return null;
        }
    }

    private static int balance(MinecraftServer server, ServerPlayerEntity player) {
        Scoreboard scoreboard = server.getScoreboard();
        ScoreboardObjective objective = objective(scoreboard);
        return scoreboard.getOrCreateScore(ScoreHolder.fromName(player.getGameProfile().getName()), objective)
            .getScore();
    }

    private static void setBalance(MinecraftServer server, ServerPlayerEntity player, int value) {
        Scoreboard scoreboard = server.getScoreboard();
        ScoreboardObjective objective = objective(scoreboard);
        scoreboard.getOrCreateScore(ScoreHolder.fromName(player.getGameProfile().getName()), objective)
            .setScore(value);
    }

    private static ScoreboardObjective objective(Scoreboard scoreboard) {
        ScoreboardObjective objective = scoreboard.getNullableObjective(BALANCE_OBJECTIVE);
        if (objective == null) {
            objective = scoreboard.addObjective(
                BALANCE_OBJECTIVE,
                ScoreboardCriterion.DUMMY,
                Text.literal("Casino Chips"),
                ScoreboardCriterion.RenderType.INTEGER,
                false,
                null
            );
        }
        return objective;
    }

    private static ScoreboardObjective statisticObjective(Scoreboard scoreboard, String name) {
        ScoreboardObjective objective = scoreboard.getNullableObjective(name);
        if (objective == null) {
            objective = scoreboard.addObjective(
                name,
                ScoreboardCriterion.DUMMY,
                Text.literal(name),
                ScoreboardCriterion.RenderType.INTEGER,
                false,
                null
            );
        }
        return objective;
    }

    private record LeaderboardEntry(String name, int score) {
    }

    private static final class BlackjackHand {
        private final int bet;
        private final List<Integer> playerCards = new ArrayList<>();
        private final List<Integer> dealerCards = new ArrayList<>();

        private BlackjackHand(int bet) {
            this.bet = bet;
        }
    }
}
