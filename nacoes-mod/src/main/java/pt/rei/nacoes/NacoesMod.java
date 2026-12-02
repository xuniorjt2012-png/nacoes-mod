package pt.rei.nacoes;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;

public class NacoesMod implements ModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("nacoes");

	private static MinecraftServer servidor;
	private static final Map<UUID, Long> esperaRtp = new HashMap<>();
	private static final Map<UUID, Long> esperaHome = new HashMap<>();

	public static MinecraftServer servidor() {
		return servidor;
	}

	@Override
	public void onInitialize() {
		Armazem.carregar();

		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			servidor = server;
			Util.prepararEquipas(server);
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> Armazem.guardar());

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer p = handler.getPlayer();
			server.execute(() -> aoEntrar(server, p));
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> registarComandos(dispatcher));

		LOGGER.info("[Nacoes] Mod carregado.");
	}

	// ---------- Entrada no servidor ----------

	private static void aoEntrar(MinecraftServer server, ServerPlayer p) {
		Armazem.Jogador j = Armazem.jogadorSeExistir(p.getUUID());
		Armazem.NacaoCfg n = j == null ? null : Armazem.nacao(j.nacao);

		if (n == null) {
			Util.info(p, "Ainda não escolheste a tua nação! Escreve /nacao para escolher.");
		} else {
			if (!p.getScoreboardName().equals(j.nome)) {
				j.nome = p.getScoreboardName();
				Armazem.guardar();
			}
			Util.juntarEquipa(server, p.getScoreboardName(), n.id);
		}
	}

	/** Chamado pelo menu quando o jogador confirma. */
	public static void escolherNacao(ServerPlayer p, String nacaoId) {
		Armazem.NacaoCfg n = Armazem.nacao(nacaoId);
		if (n == null) return;

		Armazem.Jogador j = Armazem.jogador(p.getUUID(), p.getScoreboardName());
		if (j.nacao != null && Armazem.nacao(j.nacao) != null) {
			Util.erro(p, "Já pertences a uma nação. Não podes mudar.");
			return;
		}

		j.nacao = n.id;
		Armazem.guardar();
		Util.juntarEquipa(servidor, p.getScoreboardName(), n.id);

		Util.anunciar(servidor, Component.literal(p.getScoreboardName() + " juntou-se à nação ").withStyle(ChatFormatting.YELLOW)
				.append(Component.literal(n.nome).withStyle(Util.cor(n), ChatFormatting.BOLD))
				.append(Component.literal("!").withStyle(ChatFormatting.YELLOW)));

		if (Armazem.dados.bases.containsKey(n.id)) {
			Util.info(p, "Usa /teamhome para ires para a base da tua nação.");
		}
	}

	// ---------- Comandos ----------

	private static final SuggestionProvider<CommandSourceStack> SUGERIR_NACOES = (ctx, builder) ->
			SharedSuggestionProvider.suggest(Armazem.config.nacoes.stream().map(n -> n.id), builder);

	private static ServerPlayer jogador(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		return ctx.getSource().getPlayerOrException();
	}

	private static void registarComandos(CommandDispatcher<CommandSourceStack> d) {
		var admin = PermissionPredicates.<CommandSourceStack>require(
				Identifier.fromNamespaceAndPath("nacoes", "admin"), PermissionLevel.GAMEMASTERS);
		int max = Math.max(1, Armazem.config.maxHomes);

		// /nacao e /nacoes
		for (String nome : new String[]{"nacao", "nacoes"}) {
			LiteralArgumentBuilder<CommandSourceStack> raiz = literal(nome)
					.executes(ctx -> cmdNacao(jogador(ctx)))
					.then(literal("info").executes(ctx -> cmdInfo(jogador(ctx))))
					.then(literal("definirbase").requires(admin)
							.then(argument("nacao", StringArgumentType.word()).suggests(SUGERIR_NACOES)
									.executes(ctx -> cmdDefinirBase(jogador(ctx), StringArgumentType.getString(ctx, "nacao")))))
					.then(literal("admin").requires(admin)
							.then(literal("definir")
									.then(argument("jogador", EntityArgument.player())
											.then(argument("nacao", StringArgumentType.word()).suggests(SUGERIR_NACOES)
													.executes(ctx -> cmdAdminDefinir(ctx.getSource(),
															EntityArgument.getPlayer(ctx, "jogador"),
															StringArgumentType.getString(ctx, "nacao"))))))
							.then(literal("remover")
									.then(argument("jogador", EntityArgument.player())
											.executes(ctx -> cmdAdminRemover(ctx.getSource(), EntityArgument.getPlayer(ctx, "jogador")))))
							.then(literal("recarregar").executes(ctx -> {
								Armazem.carregar();
								Util.prepararEquipas(ctx.getSource().getServer());
								ctx.getSource().sendSystemMessage(Component.literal("[Nações] Configuração recarregada.").withStyle(ChatFormatting.GREEN));
								return 1;
							})));
			d.register(raiz);
		}

		// /sethome [n]
		d.register(literal("sethome")
				.executes(ctx -> cmdSetHome(jogador(ctx), 1))
				.then(argument("numero", IntegerArgumentType.integer(1, max))
						.executes(ctx -> cmdSetHome(jogador(ctx), IntegerArgumentType.getInteger(ctx, "numero")))));

		// /home [n]
		d.register(literal("home")
				.executes(ctx -> cmdHome(jogador(ctx), 1))
				.then(argument("numero", IntegerArgumentType.integer(1, max))
						.executes(ctx -> cmdHome(jogador(ctx), IntegerArgumentType.getInteger(ctx, "numero")))));

		// /delhome <n>
		d.register(literal("delhome")
				.then(argument("numero", IntegerArgumentType.integer(1, max))
						.executes(ctx -> cmdDelHome(jogador(ctx), IntegerArgumentType.getInteger(ctx, "numero")))));

		// /homes
		d.register(literal("homes").executes(ctx -> cmdHomes(jogador(ctx))));

		// /teamhome e /basenacao
		for (String nome : new String[]{"teamhome", "basenacao"}) {
			d.register(literal(nome).executes(ctx -> cmdTeamHome(jogador(ctx))));
		}

		// /rtp
		d.register(literal("rtp").executes(ctx -> cmdRtp(jogador(ctx))));
	}

	// ---------- Nacoes ----------

	private static int cmdNacao(ServerPlayer p) {
		Armazem.Jogador j = Armazem.jogadorSeExistir(p.getUUID());
		Armazem.NacaoCfg n = j == null ? null : Armazem.nacao(j.nacao);
		if (n != null) {
			p.sendSystemMessage(Util.prefixo().append(Component.literal("Pertences à nação ").withStyle(ChatFormatting.YELLOW))
					.append(Component.literal(n.nome).withStyle(Util.cor(n), ChatFormatting.BOLD))
					.append(Component.literal(". A escolha é permanente.").withStyle(ChatFormatting.YELLOW)));
			return 1;
		}
		MenuNacoes.abrir(p);
		return 1;
	}

	private static int cmdInfo(ServerPlayer p) {
		Util.info(p, "Nações do servidor:");
		for (Armazem.NacaoCfg n : Armazem.config.nacoes) {
			p.sendSystemMessage(Component.literal(" • ").withStyle(ChatFormatting.GRAY)
					.append(Component.literal(n.nome).withStyle(Util.cor(n), ChatFormatting.BOLD))
					.append(Component.literal(" — " + Armazem.membros(n.id) + " membros"
							+ (Armazem.dados.bases.containsKey(n.id) ? "" : " (sem base definida)")).withStyle(ChatFormatting.GRAY)));
		}
		return 1;
	}

	private static int cmdDefinirBase(ServerPlayer p, String nacaoId) {
		Armazem.NacaoCfg n = Armazem.nacao(nacaoId);
		if (n == null) {
			Util.erro(p, "Essa nação não existe.");
			return 0;
		}
		Armazem.dados.bases.put(n.id, Util.posicaoAtual(p));
		Armazem.guardar();
		Util.ok(p, "Base da nação " + n.nome + " definida aqui.");
		return 1;
	}

	private static int cmdAdminDefinir(CommandSourceStack src, ServerPlayer alvo, String nacaoId) {
		Armazem.NacaoCfg n = Armazem.nacao(nacaoId);
		if (n == null) {
			src.sendSystemMessage(Component.literal("[Nações] Essa nação não existe.").withStyle(ChatFormatting.RED));
			return 0;
		}
		Armazem.Jogador j = Armazem.jogador(alvo.getUUID(), alvo.getScoreboardName());
		j.nacao = n.id;
		Armazem.guardar();
		Util.juntarEquipa(src.getServer(), alvo.getScoreboardName(), n.id);
		Util.info(alvo, "Um administrador colocou-te na nação " + n.nome + ".");
		src.sendSystemMessage(Component.literal("[Nações] " + alvo.getScoreboardName() + " está agora na nação " + n.nome + ".").withStyle(ChatFormatting.GREEN));
		return 1;
	}

	private static int cmdAdminRemover(CommandSourceStack src, ServerPlayer alvo) {
		Armazem.Jogador j = Armazem.jogadorSeExistir(alvo.getUUID());
		if (j != null) {
			j.nacao = null;
			Armazem.guardar();
		}
		Util.sairEquipa(src.getServer(), alvo.getScoreboardName());
		Util.info(alvo, "Um administrador retirou-te da tua nação. Usa /nacao para escolher de novo.");
		src.sendSystemMessage(Component.literal("[Nações] " + alvo.getScoreboardName() + " já não tem nação.").withStyle(ChatFormatting.GREEN));
		return 1;
	}

	// ---------- Homes ----------

	private static int cmdSetHome(ServerPlayer p, int numero) {
		Armazem.Jogador j = Armazem.jogador(p.getUUID(), p.getScoreboardName());
		j.homes.put(String.valueOf(numero), Util.posicaoAtual(p));
		Armazem.guardar();
		Util.ok(p, "Home " + numero + " guardada! Usa /home " + numero + " para voltar aqui.");
		return 1;
	}

	private static int cmdHome(ServerPlayer p, int numero) {
		Armazem.Jogador j = Armazem.jogadorSeExistir(p.getUUID());
		Armazem.Posicao pos = j == null ? null : j.homes.get(String.valueOf(numero));
		if (pos == null) {
			Util.erro(p, "Não tens a home " + numero + ". Usa /sethome " + numero + " para a criar.");
			return 0;
		}
		if (!passouEspera(p, esperaHome, Armazem.config.homeEsperaSegundos)) return 0;
		Util.teletransportar(servidor, p, pos);
		Util.ok(p, "Teletransportado para a home " + numero + ".");
		return 1;
	}

	private static int cmdDelHome(ServerPlayer p, int numero) {
		Armazem.Jogador j = Armazem.jogadorSeExistir(p.getUUID());
		if (j == null || j.homes.remove(String.valueOf(numero)) == null) {
			Util.erro(p, "Não tens a home " + numero + ".");
			return 0;
		}
		Armazem.guardar();
		Util.ok(p, "Home " + numero + " apagada.");
		return 1;
	}

	private static int cmdHomes(ServerPlayer p) {
		Armazem.Jogador j = Armazem.jogadorSeExistir(p.getUUID());
		Util.info(p, "As tuas homes:");
		for (int i = 1; i <= Math.max(1, Armazem.config.maxHomes); i++) {
			Armazem.Posicao pos = j == null ? null : j.homes.get(String.valueOf(i));
			String linha = pos == null ? "vazia" : String.format(java.util.Locale.ROOT, "%s (%d, %d, %d)",
					Util.nomeDimensao(pos.dim), (int) Math.floor(pos.x), (int) Math.floor(pos.y), (int) Math.floor(pos.z));
			p.sendSystemMessage(Component.literal(" • Home " + i + ": ").withStyle(ChatFormatting.GRAY)
					.append(Component.literal(linha).withStyle(pos == null ? ChatFormatting.DARK_GRAY : ChatFormatting.WHITE)));
		}
		return 1;
	}

	// ---------- Base da nacao ----------

	private static int cmdTeamHome(ServerPlayer p) {
		Armazem.Jogador j = Armazem.jogadorSeExistir(p.getUUID());
		Armazem.NacaoCfg n = j == null ? null : Armazem.nacao(j.nacao);
		if (n == null) {
			Util.erro(p, "Ainda não tens nação. Escreve /nacao para escolher.");
			return 0;
		}
		Armazem.Posicao base = Armazem.dados.bases.get(n.id);
		if (base == null) {
			Util.erro(p, "A base da nação " + n.nome + " ainda não foi definida por um administrador.");
			return 0;
		}
		if (!passouEspera(p, esperaHome, Armazem.config.homeEsperaSegundos)) return 0;
		Util.teletransportar(servidor, p, base);
		Util.ok(p, "Bem-vindo à base da nação " + n.nome + "!");
		return 1;
	}

	// ---------- RTP ----------

	private static int cmdRtp(ServerPlayer p) {
		if (!passouEspera(p, esperaRtp, Armazem.config.rtpEsperaSegundos)) return 0;
		Util.info(p, "A procurar um sítio seguro...");
		Util.rtp(servidor, p, Math.max(100, Armazem.config.rtpRaio));
		return 1;
	}

	// ---------- Tempos de espera ----------

	private static boolean passouEspera(ServerPlayer p, Map<UUID, Long> mapa, int segundos) {
		if (segundos <= 0) return true;
		long agora = System.currentTimeMillis();
		Long ultimo = mapa.get(p.getUUID());
		if (ultimo != null) {
			long falta = (ultimo + segundos * 1000L - agora + 999) / 1000;
			if (falta > 0) {
				Util.erro(p, "Espera " + falta + " segundo(s) antes de usares isto outra vez.");
				return false;
			}
		}
		mapa.put(p.getUUID(), agora);
		return true;
	}
}
