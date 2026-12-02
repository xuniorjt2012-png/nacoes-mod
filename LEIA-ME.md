# Mod «Nações» — Minecraft Java 26.2 (Fabric)

## O que faz

- **/nacao** (ou /nacoes): abre um ecrã para escolher a nação (Aliados ou Eixo). A escolha pede confirmação e **não pode ser mudada**.
- Depois de escolher, o nome da nação aparece **no TAB, por cima da cabeça e no chat**, com a cor da nação.
- Membros da mesma nação **não se magoam** uns aos outros (pode ser desligado).
- **/sethome 1**, **/sethome 2**, **/sethome 3**: guarda uma casa (sem número = casa 1).
- **/home 1**, **/home 2**, **/home 3**: teletransporta para a casa.
- **/delhome 2**: apaga uma casa. **/homes**: lista as tuas casas.
- **/teamhome** (ou /basenacao): vai para a base da tua nação.
- **/rtp**: leva-te para um sítio aleatório e seguro do Overworld.
- **/nacao info**: mostra as nações e o número de membros.

### Comandos de administrador (op)
- **/nacao definirbase aliados**: define a base dos Aliados onde estás (faz o mesmo para `eixo`).
- **/nacao admin definir <jogador> <nação>**: mete um jogador numa nação (para corrigir enganos).
- **/nacao admin remover <jogador>**: tira um jogador da nação (pode voltar a escolher).
- **/nacao admin recarregar**: volta a ler o ficheiro de configuração.

Os jogadores **não precisam de instalar este mod**. Só o servidor precisa dele.

## Passo 1 — Compilar o .jar (grátis, no GitHub)

1. Cria uma conta em https://github.com (se ainda não tens).
2. Carrega em **+ → New repository**, dá o nome `nacoes-mod` e carrega em **Create repository**.
3. Na página do repositório, carrega em **uploading an existing file**.
4. Descompacta o zip e **arrasta todo o conteúdo da pasta** `nacoes-mod` (não a pasta em si) para a página. Carrega em **Commit changes**.
   - Importante: a pasta `.github` tem de ir também. Se o teu computador a esconder, ativa a opção de mostrar ficheiros ocultos. Em alternativa, cria o ficheiro à mão no GitHub com **Add file → Create new file**, com o nome `.github/workflows/build.yml` e o conteúdo do ficheiro.
5. Abre o separador **Actions**. A compilação começa sozinha e demora uns 3 a 5 minutos.
6. Quando ficar com o visto verde, entra nessa execução e, em baixo, em **Artifacts**, descarrega **nacoes-mod**. Dentro do zip está o `nacoes-1.0.0.jar`.

Se ficar com uma cruz vermelha, abre a execução, copia a mensagem de erro e envia-a ao Claude para ser corrigida.

## Passo 2 — Instalar no FalixNodes

1. No painel do servidor, o tipo de servidor tem de ser **Fabric**, versão **26.2**.
2. Instala o **Fabric API** (na página de Mods do painel, procura «Fabric API» e instala a versão para 26.2).
3. No **File Manager**, abre a pasta `mods` e carrega o `nacoes-1.0.0.jar`.
4. Reinicia o servidor.
5. Entra no jogo com uma conta op e define as bases: vai ao sítio da base dos Aliados e escreve `/nacao definirbase aliados`. Faz o mesmo para `eixo`.

## Configuração

Depois do primeiro arranque, aparece o ficheiro `config/nacoes/config.json`. Lá podes mudar:

- os **nomes, cores e prefixos** das nações (por exemplo, mudar «Eixo» para «Alemanha»). Não mudes o `id` depois de haver jogadores com nação;
- `maxHomes`: número de casas por jogador (3);
- `rtpRaio`: distância máxima do /rtp em blocos (8000);
- `rtpEsperaSegundos`: espera entre usos do /rtp (120);
- `homeEsperaSegundos`: espera entre usos do /home e /teamhome (5);
- `semFogoAmigo`: `true` impede que membros da mesma nação se magoem.

Depois de mudar, usa `/nacao admin recarregar`. Para mudar `maxHomes`, é preciso reiniciar o servidor.

Os dados dos jogadores (nações e casas) ficam em `config/nacoes/dados.json`.
