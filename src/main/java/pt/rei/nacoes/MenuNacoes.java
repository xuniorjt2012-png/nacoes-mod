package pt.rei.nacoes;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

/**
 * Ecra de escolha de nacao (tipo bau, funciona sem o jogador instalar nada).
 * Passo 1: escolher a bandeira. Passo 2: confirmar (a escolha e para sempre).
 */
public class MenuNacoes extends ChestMenu {
	private static final int SLOT_CONFIRMAR = 11;
	private static final int SLOT_INFO = 13;
	private static final int SLOT_CANCELAR = 15;

	private final SimpleContainer caixa;
	private final ServerPlayer jogador;
	private String pendente = null;
	private int[] slotsNacoes = new int[0];

	public static void abrir(ServerPlayer p) {
		p.openMenu(new SimpleMenuProvider(
				(id, inv, pl) -> new MenuNacoes(id, inv, p),
				Component.literal("Escolhe a tua nação").withStyle(ChatFormatting.DARK_GRAY)));
	}

	private MenuNacoes(int id, Inventory inv, ServerPlayer jogador) {
		this(id, inv, jogador, new SimpleContainer(27));
	}

	private MenuNacoes(int id, Inventory inv, ServerPlayer jogador, SimpleContainer caixa) {
		super(MenuType.GENERIC_9x3, id, inv, caixa, 3);
		this.caixa = caixa;
		this.jogador = jogador;
		mostrarEscolha();
	}

	// ---------- Desenho ----------

	private static Style semItalico(ChatFormatting cor) {
		return Style.EMPTY.withItalic(false).withColor(cor);
	}

	private static ItemStack item(Item item, Component nome, List<Component> lore) {
		ItemStack s = new ItemStack(item);
		s.set(DataComponents.ITEM_NAME, nome);
		s.set(DataComponents.LORE, new ItemLore(lore));
		return s;
	}

	private void limpar() {
		for (int i = 0; i < 27; i++) {
			caixa.setItem(i, item(Items.BLACK_STAINED_GLASS_PANE, Component.literal(" "), List.of()));
		}
	}

	private void mostrarEscolha() {
		pendente = null;
		limpar();
		List<Armazem.NacaoCfg> nacoes = Armazem.config.nacoes;
		slotsNacoes = posicoes(nacoes.size());

		for (int i = 0; i < nacoes.size() && i < slotsNacoes.length; i++) {
			Armazem.NacaoCfg n = nacoes.get(i);
			ChatFormatting cor = Util.cor(n);
			caixa.setItem(slotsNacoes[i], item(Util.bandeira(n),
					Component.literal(n.nome).withStyle(cor, ChatFormatting.BOLD),
					List.of(
							Component.literal("Membros: " + Armazem.membros(n.id)).setStyle(semItalico(ChatFormatting.GRAY)),
							Component.literal(" ").setStyle(semItalico(ChatFormatting.GRAY)),
							Component.literal("Clica para escolher").setStyle(semItalico(ChatFormatting.YELLOW)),
							Component.literal("Atenção: não podes mudar depois!").setStyle(semItalico(ChatFormatting.RED))
					)));
		}
	}

	private void mostrarConfirmacao(Armazem.NacaoCfg n) {
		pendente = n.id;
		limpar();
		ChatFormatting cor = Util.cor(n);
		caixa.setItem(SLOT_CONFIRMAR, item(Items.LIME_CONCRETE,
				Component.literal("Confirmar: " + n.nome).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
				List.of(Component.literal("Esta escolha é para sempre.").setStyle(semItalico(ChatFormatting.RED)))));
		caixa.setItem(SLOT_INFO, item(Util.bandeira(n),
				Component.literal(n.nome).withStyle(cor, ChatFormatting.BOLD), List.of()));
		caixa.setItem(SLOT_CANCELAR, item(Items.RED_CONCRETE,
				Component.literal("Voltar").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
				List.of(Component.literal("Escolher outra nação").setStyle(semItalico(ChatFormatting.GRAY)))));
	}

	/** Distribui as bandeiras pela fila do meio. */
	private static int[] posicoes(int quantidade) {
		return switch (quantidade) {
			case 1 -> new int[]{13};
			case 2 -> new int[]{11, 15};
			case 3 -> new int[]{10, 13, 16};
			case 4 -> new int[]{10, 12, 14, 16};
			default -> new int[]{9, 10, 11, 12, 13, 14, 15, 16, 17};
		};
	}

	// ---------- Cliques ----------

	@Override
	public void clicked(int slotId, int clickData, ContainerInput containerInput, Player player) {
		// Nunca chamamos super: os itens nao se podem tirar do menu.
		if (slotId < 0 || slotId >= 27) return;

		if (pendente == null) {
			for (int i = 0; i < slotsNacoes.length && i < Armazem.config.nacoes.size(); i++) {
				if (slotsNacoes[i] == slotId) {
					mostrarConfirmacao(Armazem.config.nacoes.get(i));
					return;
				}
			}
		} else if (slotId == SLOT_CONFIRMAR) {
			String escolha = pendente;
			pendente = null;
			NacoesMod.servidor().execute(() -> {
				jogador.closeContainer();
				NacoesMod.escolherNacao(jogador, escolha);
			});
		} else if (slotId == SLOT_CANCELAR) {
			mostrarEscolha();
		}
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return ItemStack.EMPTY;
	}
}
