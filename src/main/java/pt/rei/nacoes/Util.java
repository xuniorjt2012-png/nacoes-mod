package pt.rei.nacoes;

import java.util.Locale;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Funcoes de apoio. Equipas e teletransportes sao feitos atraves dos comandos
 * do proprio Minecraft (/team, /tp, /spreadplayers), que sao estaveis entre versoes.
 */
public final class Util {
	private Util() { }

	// ---------- Mensagens ----------

	public static MutableComponent prefixo() {
		return Component.literal("[Nações] ").withStyle(ChatFormatting.GOLD);
	}

	public static void ok(ServerPlayer p, String texto) {
		p.sendSystemMessage(prefixo().append(Component.literal(texto).withStyle(ChatFormatting.GREEN)));
	}

	public static void info(ServerPlayer p, String texto) {
		p.sendSystemMessage(prefixo().append(Component.literal(texto).withStyle(ChatFormatting.YELLOW)));
	}

	public static void erro(ServerPlayer p, String texto) {
		p.sendSystemMessage(prefixo().append(Component.literal(texto).withStyle(ChatFormatting.RED)));
	}

	public static void anunciar(MinecraftServer server, Component texto) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			p.sendSystemMessage(prefixo().append(texto));
		}
	}

	// ---------- Cores ----------

	public static ChatFormatting cor(Armazem.NacaoCfg n) {
		ChatFormatting f = n.cor == null ? null : ChatFormatting.getByName(n.cor.toLowerCase(Locale.ROOT));
		return (f != null && f.isColor()) ? f : ChatFormatting.WHITE;
	}

	public static Item bandeira(Armazem.NacaoCfg n) {
		return switch (cor(n)) {
			case BLUE, DARK_BLUE -> Items.BLUE_BANNER;
			case RED, DARK_RED -> Items.RED_BANNER;
			case GREEN -> Items.LIME_BANNER;
			case DARK_GREEN -> Items.GREEN_BANNER;
			case YELLOW, GOLD -> Items.YELLOW_BANNER;
			case AQUA -> Items.LIGHT_BLUE_BANNER;
			case DARK_AQUA -> Items.CYAN_BANNER;
			case LIGHT_PURPLE -> Items.MAGENTA_BANNER;
			case DARK_PURPLE -> Items.PURPLE_BANNER;
			case GRAY -> Items.LIGHT_GRAY_BANNER;
			case DARK_GRAY -> Items.GRAY_BANNER;
			case BLACK -> Items.BLACK_BANNER;
			default -> Items.WHITE_BANNER;
		};
	}

	// ---------- Comandos do servidor ----------

	public static void executar(MinecraftServer server, String comando) {
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), comando);
	}

	/** Texto JSON seguro (escapa aspas e barras). */
	private static String json(String s) {
		return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
	}

	/** Cria/atualiza as equipas do scoreboard de cada nacao (prefixo, cor, fogo amigo). */
	public static void prepararEquipas(MinecraftServer server) {
		for (Armazem.NacaoCfg n : Armazem.config.nacoes) {
			String id = "nacao_" + n.id;
			String cor = cor(n).getName();
			executar(server, "team add " + id);
			executar(server, "team modify " + id + " displayName " + json(n.nome));
			executar(server, "team modify " + id + " color " + cor);
			executar(server, "team modify " + id + " prefix {\"text\":" + json(n.prefixo) + ",\"color\":" + json(cor) + ",\"bold\":true}");
			executar(server, "team modify " + id + " friendlyFire " + !Armazem.config.semFogoAmigo);
			executar(server, "team modify " + id + " seeFriendlyInvisibles true");
		}
	}

	public static void juntarEquipa(MinecraftServer server, String nomeJogador, String nacaoId) {
		executar(server, "team join nacao_" + nacaoId + " " + nomeJogador);
	}

	public static void sairEquipa(MinecraftServer server, String nomeJogador) {
		executar(server, "team leave " + nomeJogador);
	}

	// ---------- Posicoes e teletransporte ----------

	public static Armazem.Posicao posicaoAtual(ServerPlayer p) {
		Armazem.Posicao pos = new Armazem.Posicao();
		pos.dim = p.level().dimension().identifier().toString();
		pos.x = p.getX();
		pos.y = p.getY();
		pos.z = p.getZ();
		pos.yaw = p.getYRot();
		pos.pitch = p.getXRot();
		return pos;
	}

	public static void teletransportar(MinecraftServer server, ServerPlayer p, Armazem.Posicao pos) {
		executar(server, String.format(Locale.ROOT, "execute in %s run tp %s %.3f %.3f %.3f %.1f %.1f",
				pos.dim, p.getUUID(), pos.x, pos.y, pos.z, pos.yaw, pos.pitch));
	}

	/** Leva o jogador para um sitio aleatorio e seguro do Overworld. */
	public static void rtp(MinecraftServer server, ServerPlayer p, int raio) {
		executar(server, String.format(Locale.ROOT,
				"execute in minecraft:overworld run spreadplayers 0 0 0 %d false %s", raio, p.getUUID()));
	}

	public static String nomeDimensao(String dim) {
		return switch (dim) {
			case "minecraft:overworld" -> "Overworld";
			case "minecraft:the_nether" -> "Nether";
			case "minecraft:the_end" -> "End";
			default -> dim;
		};
	}
}
