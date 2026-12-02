package pt.rei.nacoes;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Configuracao (config/nacoes/config.json) e dados (config/nacoes/dados.json).
 */
public final class Armazem {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final Path PASTA = FabricLoader.getInstance().getConfigDir().resolve("nacoes");
	private static final Path FICHEIRO_CONFIG = PASTA.resolve("config.json");
	private static final Path FICHEIRO_DADOS = PASTA.resolve("dados.json");

	public static Config config = new Config();
	public static Dados dados = new Dados();

	private Armazem() { }

	// ---------- Modelos ----------

	public static class Config {
		/** Nacoes disponiveis. Podes mudar nomes, cores e prefixos aqui. */
		public List<NacaoCfg> nacoes = new ArrayList<>(List.of(
				new NacaoCfg("aliados", "Aliados", "blue", "[Aliados] "),
				new NacaoCfg("eixo", "Eixo", "red", "[Eixo] ")
		));
		/** Numero maximo de homes por jogador (os comandos aceitam 1 ate este numero). */
		public int maxHomes = 3;
		/** Distancia maxima (em blocos, a partir de 0,0) para o /rtp. */
		public int rtpRaio = 8000;
		/** Tempo de espera entre usos do /rtp, em segundos. */
		public int rtpEsperaSegundos = 120;
		/** Tempo de espera entre usos do /home e /teamhome, em segundos (0 = sem espera). */
		public int homeEsperaSegundos = 5;
		/** Se true, membros da mesma nacao nao se podem magoar. */
		public boolean semFogoAmigo = true;
	}

	public static class NacaoCfg {
		public String id;
		public String nome;
		/** Cor do Minecraft: blue, red, green, yellow, gold, aqua, dark_red, gray, black, white, ... */
		public String cor;
		public String prefixo;

		public NacaoCfg() { }

		public NacaoCfg(String id, String nome, String cor, String prefixo) {
			this.id = id;
			this.nome = nome;
			this.cor = cor;
			this.prefixo = prefixo;
		}
	}

	public static class Dados {
		public Map<String, Jogador> jogadores = new HashMap<>();
		public Map<String, Posicao> bases = new HashMap<>();
	}

	public static class Jogador {
		public String nome;
		public String nacao;
		public Map<String, Posicao> homes = new LinkedHashMap<>();
	}

	public static class Posicao {
		public String dim;
		public double x;
		public double y;
		public double z;
		public float yaw;
		public float pitch;
	}

	// ---------- Leitura / escrita ----------

	public static void carregar() {
		try {
			Files.createDirectories(PASTA);

			if (Files.exists(FICHEIRO_CONFIG)) {
				try (Reader r = Files.newBufferedReader(FICHEIRO_CONFIG, StandardCharsets.UTF_8)) {
					Config c = GSON.fromJson(r, Config.class);
					if (c != null && c.nacoes != null && !c.nacoes.isEmpty()) config = c;
				}
			}
			escrever(FICHEIRO_CONFIG, config); // cria o ficheiro com os valores por defeito

			if (Files.exists(FICHEIRO_DADOS)) {
				try (Reader r = Files.newBufferedReader(FICHEIRO_DADOS, StandardCharsets.UTF_8)) {
					Dados d = GSON.fromJson(r, Dados.class);
					if (d != null) dados = d;
				}
			}
			if (dados.jogadores == null) dados.jogadores = new HashMap<>();
			if (dados.bases == null) dados.bases = new HashMap<>();
		} catch (Exception e) {
			NacoesMod.LOGGER.error("[Nacoes] Erro ao carregar ficheiros", e);
		}
	}

	public static void guardar() {
		try {
			Files.createDirectories(PASTA);
			escrever(FICHEIRO_DADOS, dados);
		} catch (IOException e) {
			NacoesMod.LOGGER.error("[Nacoes] Erro ao guardar dados", e);
		}
	}

	private static void escrever(Path ficheiro, Object objeto) throws IOException {
		Path tmp = ficheiro.resolveSibling(ficheiro.getFileName() + ".tmp");
		try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
			GSON.toJson(objeto, w);
		}
		Files.move(tmp, ficheiro, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
	}

	// ---------- Ajudas ----------

	public static NacaoCfg nacao(String id) {
		if (id == null) return null;
		for (NacaoCfg n : config.nacoes) {
			if (n.id.equalsIgnoreCase(id)) return n;
		}
		return null;
	}

	public static Jogador jogador(java.util.UUID uuid, String nome) {
		Jogador j = dados.jogadores.computeIfAbsent(uuid.toString(), k -> new Jogador());
		if (nome != null) j.nome = nome;
		if (j.homes == null) j.homes = new LinkedHashMap<>();
		return j;
	}

	public static Jogador jogadorSeExistir(java.util.UUID uuid) {
		return dados.jogadores.get(uuid.toString());
	}

	public static int membros(String nacaoId) {
		int total = 0;
		for (Jogador j : dados.jogadores.values()) {
			if (nacaoId.equalsIgnoreCase(j.nacao)) total++;
		}
		return total;
	}
}
