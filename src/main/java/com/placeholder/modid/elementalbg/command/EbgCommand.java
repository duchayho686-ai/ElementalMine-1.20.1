package com.placeholder.modid.elementalbg.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.placeholder.modid.elementalbg.spell.ElementReactions;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.ElementalBGConfig;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.capability.ProgressionActions;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.registry.SpellScrollItem;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellCaster;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;

import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

/**
 * /elm (0.14.0, trước là /ebg): quản trị và thử nghiệm.
 *
 * <pre>
 * /elm info [player]                       (mọi người, xem của chính mình)
 * /elm combat on|off [targets]             (mọi người cho chính mình, op cho người khác)
 * /elm unlockall [targets]                 (op, hoặc bật allowPlayerTestCommands)
 * /elm element &lt;id&gt; [targets]              (op, hoặc bật allowPlayerTestCommands)
 * /elm refill [targets]                    (op, hoặc bật allowPlayerTestCommands)
 * /elm give shards|diamonds &lt;n&gt; [targets]   (op)
 * /elm deck &lt;1-6&gt; &lt;spell&gt; [targets]         (op, tự mở khóa chiêu)
 * /elm cast &lt;spell&gt; [instant]              (op; instant = bỏ qua chi phí và hồi chiêu, vẫn tụ lực để xem VFX)
 * /elm scroll &lt;spell&gt; [targets]            (op, cho Cuộn Phép)
 * /elm stats points &lt;n&gt; [targets]         (op / allowPlayerTestCommands: điểm chỉ số)
 * /elm stats reset [targets]               (hoàn lại toàn bộ điểm chỉ số)
 * /elm reset [targets]                     (op)
 * /elm resetcd [targets]                   (op / allowPlayerTestCommands: xoá mọi hồi chiêu)
 * /elm gamerule nocooldown [true|false]    (op: tắt hồi chiêu cho cả thế giới, lưu theo thế giới)
 * </pre>
 * Mọi thay đổi chạy trên server rồi đồng bộ cho người chơi bằng gói tin sẵn có.
 */
public final class EbgCommand {
    private static final String P = "commands." + ElementalBG.MODID + ".";
    private static final DynamicCommandExceptionType UNKNOWN_ELEMENT =
            new DynamicCommandExceptionType(id -> Component.translatable(P + "unknown_element", id));
    private static final DynamicCommandExceptionType UNKNOWN_SPELL =
            new DynamicCommandExceptionType(id -> Component.translatable(P + "unknown_spell", id));

    private static final SuggestionProvider<CommandSourceStack> ELEMENTS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(ElementRegistry.all().stream().map(Element::getId), builder);
    private static final SuggestionProvider<CommandSourceStack> SPELLS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(SpellRegistry.all().stream().map(Spell::getId), builder);

    private EbgCommand() {
    }

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static boolean admin(CommandSourceStack src) {
        return src.hasPermission(2);
    }

    private static boolean tester(CommandSourceStack src) {
        return src.hasPermission(2) || ElementalBGConfig.ALLOW_PLAYER_TEST_COMMANDS.get();
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("elm")
                .then(Commands.literal("info")
                        .executes(ctx -> info(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player()).requires(EbgCommand::admin)
                                .executes(ctx -> info(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("combat")
                        .then(targets(Commands.literal("on"), EbgCommand::admin, (p, ctx) -> setCombat(p, true)))
                        .then(targets(Commands.literal("off"), EbgCommand::admin, (p, ctx) -> setCombat(p, false))))
                .then(targets(Commands.literal("unlockall").requires(EbgCommand::tester), EbgCommand::admin,
                        (p, ctx) -> ProgressionActions.unlockEverything(p)))
                .then(Commands.literal("element").requires(EbgCommand::tester)
                        .then(targets(Commands.argument("id", StringArgumentType.word()).suggests(ELEMENTS), EbgCommand::admin,
                                (p, ctx) -> ProgressionActions.grantElement(p, element(ctx)))))
                .then(targets(Commands.literal("refill").requires(EbgCommand::tester), EbgCommand::admin, EbgCommand::refill))
                .then(Commands.literal("give").requires(EbgCommand::admin)
                        .then(Commands.literal("shards")
                                .then(targets(Commands.argument("amount", IntegerArgumentType.integer(1, 1_000_000)),
                                        EbgCommand::admin, (p, ctx) -> give(p, IntegerArgumentType.getInteger(ctx, "amount"), false))))
                        .then(Commands.literal("diamonds")
                                .then(targets(Commands.argument("amount", IntegerArgumentType.integer(1, 1_000_000)),
                                        EbgCommand::admin, (p, ctx) -> give(p, IntegerArgumentType.getInteger(ctx, "amount"), true)))))
                .then(Commands.literal("deck").requires(EbgCommand::admin)
                        .then(Commands.argument("slot", IntegerArgumentType.integer(1, ElementalProgression.DECK_SIZE))
                                .then(targets(Commands.argument("spell", ResourceLocationArgument.id()).suggests(SPELLS),
                                        EbgCommand::admin, (p, ctx) -> setDeck(p, IntegerArgumentType.getInteger(ctx, "slot") - 1, spell(ctx))))))
                .then(Commands.literal("cast").requires(EbgCommand::admin)
                        .then(Commands.argument("spell", ResourceLocationArgument.id()).suggests(SPELLS)
                                .executes(ctx -> cast(ctx, false))
                                .then(Commands.literal("instant").executes(ctx -> cast(ctx, true)))))
                .then(Commands.literal("scroll").requires(EbgCommand::admin)
                        .then(targets(Commands.argument("spell", ResourceLocationArgument.id()).suggests(SPELLS),
                                EbgCommand::admin, (p, ctx) -> giveScroll(p, spell(ctx)))))
                .then(Commands.literal("stats")
                        .then(Commands.literal("points").requires(EbgCommand::tester)
                                .then(targets(Commands.argument("amount", IntegerArgumentType.integer(1, 1000)),
                                        EbgCommand::admin, (p, ctx) -> givePoints(p, IntegerArgumentType.getInteger(ctx, "amount")))))
                        .then(targets(Commands.literal("reset"), EbgCommand::admin,
                                (p, ctx) -> com.placeholder.modid.elementalbg.capability.PlayerStats.reset(p))))
                .then(targets(Commands.literal("reset").requires(EbgCommand::admin), EbgCommand::admin,
                        (p, ctx) -> ProgressionActions.resetProgression(p)))
                .then(targets(Commands.literal("resetcd").requires(EbgCommand::tester), EbgCommand::admin,
                        (p, ctx) -> resetCooldowns(p)))
                .then(Commands.literal("combo").executes(ctx -> combo(ctx.getSource())))
                .then(Commands.literal("resonance").executes(ctx -> resonance(ctx.getSource())))
                .then(Commands.literal("summons").then(Commands.literal("clear").executes(ctx -> clearSummons(ctx.getSource()))))
                .then(Commands.literal("awaken").requires(EbgCommand::admin)
                        .then(Commands.argument("id", StringArgumentType.word()).suggests(ELEMENTS)
                                .executes(ctx -> awaken(ctx.getSource(), StringArgumentType.getString(ctx, "id"), 1))
                                .then(Commands.argument("tier", IntegerArgumentType.integer(0, 3))
                                        .executes(ctx -> awaken(ctx.getSource(), StringArgumentType.getString(ctx, "id"),
                                                IntegerArgumentType.getInteger(ctx, "tier"))))))
                .then(Commands.literal("trial").requires(EbgCommand::admin)
                        .then(Commands.literal("reset").executes(ctx -> {
                            com.placeholder.modid.elementalbg.trial.AwakeningTrial.reset(ctx.getSource().getPlayerOrException());
                            ctx.getSource().sendSuccess(() -> Component.literal("/elm trial reset"), false);
                            return 1;
                        }))
                        .then(Commands.argument("id", StringArgumentType.word()).suggests(ELEMENTS)
                                .executes(ctx -> com.placeholder.modid.elementalbg.trial.AwakeningTrial.start(
                                        ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "id"), true) ? 1 : 0)))
                .then(Commands.literal("domain")
                        .then(Commands.literal("close").executes(ctx -> {
                            com.placeholder.modid.elementalbg.domain.DomainEntity d = com.placeholder.modid.elementalbg.domain
                                    .DomainEntity.ownedBy(ctx.getSource().getPlayerOrException());
                            if (d == null) {
                                return 0;
                            }
                            d.collapse(false);
                            return 1;
                        }))
                        .then(Commands.literal("pick").then(Commands.argument("id", StringArgumentType.word()).suggests(ELEMENTS)
                                .executes(ctx -> com.placeholder.modid.elementalbg.domain.DomainSkill.choose(
                                        ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "id")) ? 1 : 0)))
                        .then(Commands.literal("open").requires(EbgCommand::admin)
                                .executes(ctx -> domainOpen(ctx.getSource(), null))
                                .then(Commands.argument("id", StringArgumentType.word()).suggests(ELEMENTS)
                                        .executes(ctx -> domainOpen(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
                        .then(Commands.literal("resetcd").requires(EbgCommand::admin).executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability.get(p).ifPresent(data -> {
                                data.setCooldown(com.placeholder.modid.elementalbg.domain.DomainSkill.COOLDOWN_KEY,
                                        p.level().getGameTime(), 0);
                                com.placeholder.modid.elementalbg.network.ElementalBGNetwork.sendToPlayer(p,
                                        new com.placeholder.modid.elementalbg.network.SpellCooldownPacket(
                                                com.placeholder.modid.elementalbg.domain.DomainSkill.COOLDOWN_KEY, 0));
                            });
                            return 1;
                        })))
                .then(Commands.literal("gate")
                        .then(Commands.literal("leave").executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            if (!p.getPersistentData().contains(com.placeholder.modid.elementalbg.gate.GateDuel.KEY)) {
                                return 0;
                            }
                            com.placeholder.modid.elementalbg.gate.GateDuel.lose(p, "left");
                            return 1;
                        }))
                        .then(Commands.literal("open").requires(EbgCommand::admin)
                                .executes(ctx -> gateOpen(ctx.getSource(), null))
                                .then(Commands.argument("id", StringArgumentType.word()).suggests(ELEMENTS)
                                        .executes(ctx -> gateOpen(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
                        .then(Commands.literal("wave").requires(EbgCommand::admin).executes(ctx -> {
                            int n = com.placeholder.modid.elementalbg.gate.GateScheduler.wave(ctx.getSource().getServer());
                            ctx.getSource().sendSuccess(() -> Component.literal("/elm gate wave: " + n), true);
                            return n;
                        }))
                        .then(Commands.literal("warn").requires(EbgCommand::admin).executes(ctx -> {
                            com.placeholder.modid.elementalbg.gate.GateScheduler.warn(ctx.getSource().getServer());
                            return 1;
                        }))
                        .then(Commands.literal("next").requires(EbgCommand::admin).executes(ctx -> {
                            long t = com.placeholder.modid.elementalbg.gate.GateScheduler.ticksToNext(ctx.getSource().getServer());
                            ctx.getSource().sendSuccess(() -> Component.literal("Next gate wave in " + t / 20 + " s"), false);
                            return (int) Math.max(0, t / 20);
                        })))
                .then(Commands.literal("mastery").requires(EbgCommand::admin)
                        .then(Commands.argument("id", StringArgumentType.word()).suggests(ELEMENTS)
                                .then(Commands.argument("level", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 100))
                                        .executes(ctx -> mastery(ctx.getSource(), StringArgumentType.getString(ctx, "id"),
                                                com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "level"))))))
                .then(Commands.literal("boss").requires(EbgCommand::admin)
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                        com.placeholder.modid.elementalbg.explore.GuardianEntity.ELEMENTS, b))
                                .executes(ctx -> boss(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
                .then(Commands.literal("bench").requires(EbgCommand::admin)
                        .executes(ctx -> bench(ctx.getSource(), "all"))
                        .then(Commands.argument("filter", StringArgumentType.greedyString())
                                .executes(ctx -> bench(ctx.getSource(), StringArgumentType.getString(ctx, "filter")))))
                .then(Commands.literal("gamerule").requires(EbgCommand::admin)
                        .then(Commands.literal("nocooldown")
                                .executes(ctx -> noCooldown(ctx.getSource(), null))
                                .then(Commands.argument("value", com.mojang.brigadier.arguments.BoolArgumentType.bool())
                                        .executes(ctx -> noCooldown(ctx.getSource(),
                                                com.mojang.brigadier.arguments.BoolArgumentType.getBool(ctx, "value")))))));
    }

    /** 0.16.0: /elm bench [all|element|element:index]: balance measurements into elm_bench.csv. */
    /** 0.19.0: /elm boss <element> (op, for tests): an Elemental Guardian 6 blocks in front of you. */
    private static int boss(CommandSourceStack src, String id) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        if (ElementRegistry.get(id) == null) {
            src.sendFailure(Component.literal("unknown element " + id));
            return 0;
        }
        var level = player.serverLevel();
        var g = com.placeholder.modid.elementalbg.registry.ElementalBGRegistries.GUARDIAN.get().create(level);
        if (g == null) {
            return 0;
        }
        var look = player.getLookAngle().multiply(1.0D, 0.0D, 1.0D).normalize().scale(6.0D);
        g.moveTo(player.getX() + look.x, player.getY(), player.getZ() + look.z, player.getYRot() + 180.0F, 0.0F);
        g.finalizeSpawn(level, level.getCurrentDifficultyAt(g.blockPosition()),
                net.minecraft.world.entity.MobSpawnType.COMMAND, null, null);
        g.setElement(id);
        level.addFreshEntity(g);
        src.sendSuccess(() -> Component.literal("/elm boss: " + id), false);
        return 1;
    }

    /** 0.20.0: /elm resonance: the terrain resonance of your elements here and where each one resonates. */
    private static int resonance(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            player.sendSystemMessage(Component.translatable("message.elementalbg.resonance.title").withStyle(ChatFormatting.AQUA));
            com.placeholder.modid.elementalbg.spell.TerrainResonance.report(player, data);
        });
        return 1;
    }

    /** 0.20.0: /elm summons clear: dismisses your summons. */
    private static int clearSummons(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        int n = com.placeholder.modid.elementalbg.spell.Summons.clear(player);
        com.placeholder.modid.elementalbg.spell.Aftermath.clear(player.getUUID());
        src.sendSuccess(() -> Component.literal("/elm summons clear: " + n), false);
        return n;
    }

    /** 0.20.0: /elm awaken <element> [tier] (op, for tests): mastery max and that awakening tier (0.24.0), free. */
    private static int awaken(CommandSourceStack src, String id, int tier) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        com.placeholder.modid.elementalbg.element.Element element = com.placeholder.modid.elementalbg.element.ElementRegistry.get(id);
        if (element == null) {
            src.sendFailure(Component.literal("unknown element " + id));
            return 0;
        }
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            int target = com.placeholder.modid.elementalbg.capability.ElementalProgression.MASTERY_XP[
                    com.placeholder.modid.elementalbg.capability.ElementalProgression.MASTERY_MAX_LEVEL - 1];
            int need = target - data.getMasteryXp(id);
            if (need > 0) {
                com.placeholder.modid.elementalbg.spell.Mastery.gain(player, data, element, need);
            }
            data.setAwakenTier(id, tier);
            ElementalProgressionCapability.syncFull(player);
        });
        src.sendSuccess(() -> Component.literal("/elm awaken: " + id + " tier " + tier), false);
        return 1;
    }

    /** 0.18.0: /elm mastery <element> <level> (op, for tests): raises the element's mastery xp to that level. */
    private static int mastery(CommandSourceStack src, String id, int level) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        com.placeholder.modid.elementalbg.element.Element element = com.placeholder.modid.elementalbg.element.ElementRegistry.get(id);
        if (element == null) {
            src.sendFailure(Component.literal("unknown element " + id));
            return 0;
        }
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            int target = level == 0 ? 0 : com.placeholder.modid.elementalbg.capability.ElementalProgression.MASTERY_XP[level - 1];
            int need = target - data.getMasteryXp(id);
            if (need > 0) {
                com.placeholder.modid.elementalbg.spell.Mastery.gain(player, data, element, need);
            }
            ElementalProgressionCapability.syncFull(player);
        });
        src.sendSuccess(() -> Component.literal("/elm mastery: " + id + " -> " + level), false);
        return 1;
    }

    /** 0.17.0: /elm combo lists the element reactions, the counter table and which essence each element has. */
    private static int combo(CommandSourceStack src) {
        src.sendSuccess(() -> Component.translatable("command.elementalbg.combo.header").withStyle(net.minecraft.ChatFormatting.GOLD), false);
        for (ElementReactions.Reaction r : ElementReactions.Reaction.values()) {
            src.sendSuccess(() -> Component.literal("- ").append(Component.translatable(r.key())
                    .withStyle(st -> st.withColor(r.color).withBold(true)))
                    .append(Component.literal(": ")).append(Component.translatable(r.key() + ".desc")), false);
        }
        src.sendSuccess(() -> Component.translatable("command.elementalbg.combo.counter_header").withStyle(net.minecraft.ChatFormatting.GOLD), false);
        for (ElementReactions.Essence a : ElementReactions.Essence.values()) {
            MutableComponent beaten = Component.empty();
            int n = 0;
            for (ElementReactions.Essence d : ElementReactions.Essence.values()) {
                if (ElementReactions.beats(a, d)) {
                    if (n++ > 0) {
                        beaten.append(", ");
                    }
                    beaten.append(essence(d));
                }
            }
            if (n > 0) {
                src.sendSuccess(() -> Component.literal("- ").append(Component.translatable("command.elementalbg.combo.counter",
                        essence(a), beaten)), false);
            }
        }
        MutableComponent groups = Component.empty();
        for (ElementReactions.Essence e : ElementReactions.Essence.values()) {
            if (e == ElementReactions.Essence.NONE) {
                continue;
            }
            MutableComponent names = Component.empty();
            int n = 0;
            for (com.placeholder.modid.elementalbg.element.Element el : com.placeholder.modid.elementalbg.element.ElementRegistry.all()) {
                if (ElementReactions.of(el) == e) {
                    if (n++ > 0) {
                        names.append(", ");
                    }
                    names.append(Component.translatable("element." + ElementalBG.MODID + "." + el.getId()));
                }
            }
            groups.append(Component.literal("\n  ")).append(essence(e)).append(": ").append(names);
        }
        src.sendSuccess(() -> Component.translatable("command.elementalbg.combo.groups", groups), false);
        if (src.getEntity() instanceof ServerPlayer p) {
            ElementReactions.Essence mine = ElementReactions.essenceOf(p, p.serverLevel().getGameTime());
            src.sendSuccess(() -> Component.translatable("command.elementalbg.combo.yours", essence(mine)), false);
        }
        return 1;
    }

    private static MutableComponent essence(ElementReactions.Essence e) {
        return Component.translatable("essence." + ElementalBG.MODID + "." + e.name().toLowerCase(java.util.Locale.ROOT))
                .withStyle(st -> st.withColor(e.color));
    }

    private static int bench(CommandSourceStack src, String filter) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        try {
            int n = com.placeholder.modid.elementalbg.spell.SpellBench.start(player, filter);
            src.sendSuccess(() -> Component.literal(n < 0 ? "[bench] already running" : "[bench] " + n + " spells queued"), false);
            return Math.max(0, n);
        } catch (java.io.IOException ex) {
            src.sendFailure(Component.literal("[bench] " + ex.getMessage()));
            return 0;
        }
    }

    /** 0.14.0: /elm resetcd: every spell and staff cooldown of the player ends now (synced). */
    private static void resetCooldowns(ServerPlayer player) {
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            data.clearCooldowns();
            data.clearCharge();
        });
        for (com.placeholder.modid.elementalbg.staff.StaffElement staff : com.placeholder.modid.elementalbg.staff.StaffElement.values()) {
            player.getCooldowns().removeCooldown(com.placeholder.modid.elementalbg.registry.ElementalBGRegistries.staffFor(staff));
        }
        ElementalProgressionCapability.syncFull(player);
        ElementalProgressionCapability.get(player).ifPresent(data ->
                com.placeholder.modid.elementalbg.staff.StaffSpellCaster.sendState(player, data));
    }

    /** 0.14.0: /elm gamerule nocooldown [value]: reads or sets the world rule (vanilla game rule elmNoCooldown). */
    private static int noCooldown(CommandSourceStack src, @javax.annotation.Nullable Boolean value) {
        net.minecraft.world.level.GameRules rules = src.getServer().getGameRules();
        net.minecraft.world.level.GameRules.BooleanValue rule = rules.getRule(com.placeholder.modid.elementalbg.spell.ElmGameRules.NO_COOLDOWN);
        if (value != null) {
            rule.set(value, src.getServer());
            if (value) {
                for (ServerPlayer player : src.getServer().getPlayerList().getPlayers()) {
                    resetCooldowns(player);
                }
            }
        }
        boolean now = rule.get();
        src.sendSuccess(() -> Component.translatable(P + (now ? "nocooldown.on" : "nocooldown.off")), value != null);
        return now ? 1 : 0;
    }

    private static void givePoints(ServerPlayer player, int amount) {
        ElementalProgressionCapability.get(player).ifPresent(data -> data.addStatPoints(amount));
        ElementalProgressionCapability.syncFull(player);
    }

    @FunctionalInterface
    private interface PlayerAction {
        void apply(ServerPlayer player, CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException;
    }

    /**
     * Adds "execute on self" to {@code node} plus an optional {@code targets} argument that needs
     * {@code othersPermission}.
     */
    private static <T extends ArgumentBuilder<CommandSourceStack, T>> T targets(T node,
            Predicate<CommandSourceStack> othersPermission, PlayerAction action) {
        return node
                .executes(ctx -> run(ctx, List.of(ctx.getSource().getPlayerOrException()), action))
                .then(Commands.argument("targets", EntityArgument.players()).requires(othersPermission)
                        .executes(ctx -> run(ctx, EntityArgument.getPlayers(ctx, "targets"), action)));
    }

    private static int run(CommandContext<CommandSourceStack> ctx, Collection<ServerPlayer> players, PlayerAction action)
            throws CommandSyntaxException {
        for (ServerPlayer player : players) {
            action.apply(player, ctx);
        }
        String node = ctx.getNodes().get(1).getNode().getName();
        int count = players.size();
        ctx.getSource().sendSuccess(() -> Component.translatable(P + "done", node, count), true);
        return count;
    }

    // ------------------------------------------------------------------ arguments

    private static Element element(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String id = StringArgumentType.getString(ctx, "id");
        Element element = ElementRegistry.get(id);
        if (element == null) {
            throw UNKNOWN_ELEMENT.create(id);
        }
        return element;
    }

    private static Spell spell(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String id = ResourceLocationArgument.getId(ctx, "spell").toString();
        Spell spell = SpellRegistry.get(id);
        if (spell == null) {
            throw UNKNOWN_SPELL.create(id);
        }
        return spell;
    }

    // ------------------------------------------------------------------ actions

    private static int info(CommandSourceStack src, ServerPlayer player) {
        ElementalProgression data = ElementalProgressionCapability.get(player).orElse(null);
        if (data == null) {
            return 0;
        }
        MutableComponent elements = Component.empty();
        boolean first = true;
        for (String id : data.getUnlockedElements()) {
            Element e = ElementRegistry.get(id);
            if (e == null) {
                continue;
            }
            if (!first) {
                elements.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
            }
            first = false;
            elements.append(e.getDisplayName()).append(Component.literal(" " + Integer.bitCount(data.getSpellMask(id)) + "/" + ElementalProgression.SPELLS_PER_ELEMENT)
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        MutableComponent deck = Component.empty();
        for (int i = 0; i < ElementalProgression.DECK_SIZE; i++) {
            Spell spell = SpellRegistry.get(data.getDeckSlot(i));
            deck.append(Component.literal((i == 0 ? "" : "  ") + (i + 1) + ": ").withStyle(ChatFormatting.YELLOW));
            deck.append(spell != null ? spell.getDisplayName() : Component.literal("-").withStyle(ChatFormatting.DARK_GRAY));
        }
        src.sendSuccess(() -> Component.translatable(P + "info.header", player.getDisplayName(),
                data.getUnlockedElements().size(), ElementRegistry.size(), data.getShards(), data.getDiamonds(),
                Component.translatable(P + (data.isCombatMode() ? "info.combat_on" : "info.combat_off"))), false);
        src.sendSuccess(() -> Component.translatable(P + "info.elements", elements), false);
        src.sendSuccess(() -> Component.translatable(P + "info.deck", deck), false);
        return 1;
    }

    private static void setCombat(ServerPlayer player, boolean enabled) {
        ProgressionActions.setCombatMode(player, enabled);
        ElementalProgressionCapability.syncFull(player);
    }

    private static void refill(ServerPlayer player, CommandContext<CommandSourceStack> ctx) {
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            data.refill();
            data.clearCooldowns();
        });
        ElementalProgressionCapability.syncFull(player);
    }

    private static void give(ServerPlayer player, int amount, boolean diamonds) {
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            if (diamonds) {
                data.addDiamonds(amount);
            } else {
                data.addShards(amount);
            }
        });
        ElementalProgressionCapability.syncFull(player);
    }

    private static void setDeck(ServerPlayer player, int slot, Spell spell) {
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            data.unlockElement(spell.getElement().getId());
            data.unlockSpell(spell.getElement().getId(), spell.getIndex());
            data.setDeckSlot(slot, spell.getId());
        });
        ElementalProgressionCapability.syncFull(player);
    }

    private static void giveScroll(ServerPlayer player, Spell spell) {
        ItemStack stack = SpellScrollItem.create(spell.getElement(), spell.getIndex());
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static int cast(CommandContext<CommandSourceStack> ctx, boolean instant) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Spell spell = spell(ctx);
        ElementalProgression data = ElementalProgressionCapability.get(player).orElse(null);
        if (instant) {
            if (data != null) {
                SpellCaster.castFree(player, data, spell);
            } else {
                SpellCaster.execute(player, spell);
            }
            return 1;
        }
        return data != null && SpellCaster.tryCast(player, data, spell) ? 1 : 0;
    }

    /** 0.25.0: opens a gate 8 blocks in front of the player (random element weighted like a wave when none given). */
    /** /elm domain open [id]: free test Domain (any element, no tier, cost or cooldown). */
    private static int domainOpen(CommandSourceStack src, String id) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        com.placeholder.modid.elementalbg.element.Element e = null;
        if (id != null) {
            e = com.placeholder.modid.elementalbg.element.ElementRegistry.get(id);
        } else {
            com.placeholder.modid.elementalbg.capability.ElementalProgression data =
                    com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability.get(p).orElse(null);
            if (data != null) {
                e = com.placeholder.modid.elementalbg.domain.DomainSkill.element(p, data);
                com.placeholder.modid.elementalbg.spell.Spell lead = com.placeholder.modid.elementalbg.spell.CombatFlair.deckLead(data);
                if (e == null && lead != null) {
                    e = lead.getElement();
                }
            }
        }
        if (e == null) {
            src.sendFailure(Component.literal("Unknown element"));
            return 0;
        }
        com.placeholder.modid.elementalbg.domain.DomainSkill.open(p, e);
        return 1;
    }

    private static int gateOpen(CommandSourceStack src, String id) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        Element e = id == null ? com.placeholder.modid.elementalbg.gate.GateScheduler.pickElement(p) : ElementRegistry.get(id);
        if (e == null) {
            src.sendFailure(Component.literal("Unknown element: " + id));
            return 0;
        }
        net.minecraft.world.phys.Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize().scale(8.0D);
        var g = com.placeholder.modid.elementalbg.gate.GateScheduler.openAt(p.serverLevel(), p, e,
                ElementalBGConfig.GATE_LIFE_MINUTES.get() * 1200,
                p.getX() + look.x, p.getZ() + look.z, List.of());
        if (g == null) {
            src.sendFailure(Component.literal("No room for a gate here."));
            return 0;
        }
        src.sendSuccess(() -> Component.literal("Gate opened: " + e.getId()), true);
        return 1;
    }

}
