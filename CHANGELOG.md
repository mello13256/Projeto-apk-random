# Changelog

## [0.5.5-beta] — 2026-12-12

### Corrigido
- **Cliques e digitação na interface do PHANTOM não funcionavam.** O Minecraft 26.4 lê mouse e teclado pelo SDL, e isso causava dois problemas:
  - o botão esquerdo chega como `1` (antes era `0`), então abas, botões e toggles ignoravam o clique. Agora o botão é lido com `isLeftMouse()` / `isRightMouse()` / `isMiddleMouse()`.
  - os caracteres só chegam enquanto o *text input* está ligado. As caixas de texto do PHANTOM (pesquisa de módulos e pesquisa no inventário) agora o ligam ao receber o foco e o desligam ao perdê-lo, como faz a `EditBox` do jogo.
- O teste no jogo usava o botão `0` e por isso passava sem detectar o problema. Agora usa `MOUSE_BUTTON_LEFT` e confirma que o text input foi ligado.

## [0.5.3-beta] — 2026-12-11

### Mudado
- **Tipografia:** interface e HUD do PHANTOM usam a **Inter** (Medium no texto, SemiBold em títulos e números grandes). É uma fonte TrueType embutida no mod, licença SIL OFL (`licenses/Inter-OFL.txt`). Símbolos que a Inter não tem caem para a fonte do Minecraft. Para voltar à fonte pixelada: Settings > Modern font.
- **Radar de departamentos:** os rótulos não saem mais do card.

## [0.5.2-beta] — 2026-12-11

### Adicionado
- **Settings > Graphics backend (Vulkan):**
  - escolha entre Automático (Vulkan, com OpenGL de reserva), Vulkan e OpenGL
  - mostra em qual backend o jogo está rodando
  - grava na opção do próprio jogo (`preferredGraphicsBackend` no `options.txt`) e vale a partir do próximo início
  - argumento de lançamento que force um backend continua tendo prioridade

## [0.5.1-beta] — 2026-12-11

### Desempenho
- **Causa do lag:** no 26.4, cada elemento novo da GUI é comparado com todos os anteriores (`GuiRenderState.hasIntersection`), então o custo cresce com o quadrado da quantidade de elementos. O minimap desenhava um retângulo por trecho de cor; em terreno real eram milhares por frame, 17–19 ms por frame.
- **Minimap e mapa do mundo** agora são uma textura GPU cada (mesmo caminho das texturas de mapa do vanilla): 27 µs por frame.
- **Cantos arredondados, círculos e contornos** usam máscaras em textura: 7 elementos em vez de 33 a 68.
- **Gráficos, gauge, anéis e radar** são pintados em buffer e mostrados como uma imagem, repintada só quando os dados mudam.
- **Cada widget do HUD numa camada própria** (`nextStratum`).
- **Mapa:** leitura sem lock, consulta de tile uma vez por chunk, chunks iguais não redesenham a vista, amostragem com orçamento de 1,5 ms por tick.
- **Rota gravada:** nada de cópias da rota inteira a cada frame.
- **Medição no teste do jogo** (mundo normal, mesma caminhada, perfil JFR):

  | Versão | FPS sem módulos | FPS com módulos padrão | Overhead | CPU com PHANTOM na pilha |
  |---|---|---|---|---|
  | antes | 18,8 | 13,7 | +20 ms/frame | 30,6% |
  | depois | 25,1 | 26,9 | ruído | 1,8% |

  Os FPS são do CI com renderização por software. Os dois mundos são aleatórios, então só vale comparar dentro de cada linha.

### Corrigido
- **Textos sobrepostos em janelas pequenas:** título do gráfico, barra do Heap e rodapé do mapa.

## [0.5.0-beta] — 2026-12-11

### Adicionado
- **Teste dentro do jogo no CI:**
  - o Minecraft 26.4 real roda com o PHANTOM (Fabric client gametest, Xvfb, Vulkan por software)
  - abre um mundo, passa por todas as telas e tira screenshots, publicadas no branch `phantom-screens`
- **Minimap e mapa do mundo:**
  - feitos só com os chunks que o cliente carregou; ficam salvos por mundo e dimensão
  - minimap redondo ou quadrado, com rotação opcional, waypoints na borda e coordenadas
  - página World > Map: arrastar move, scroll dá zoom, botão direito cria waypoint; troca de dimensão
  - modo caverna no Nether
- **Waypoints no mundo 3D:** nome e distância, visíveis de longe.
- **Building Suite:**
  - seleção com dois cantos (pela palette), caixa e medidas desenhadas no mundo
  - volume e diagonal
  - contagem de blocos com lista de materiais em stacks
- **Chunk Diagnostics:** chunks mais pesados por perto (entidades e block entities) e bordas do chunk atual.
- **Camera Studio:** zoom segurando C, scroll muda o zoom, mouse suave enquanto o zoom está ativo; comandos de câmera cinemática e perspectiva.
- **Combat Lab:** CPS, combo, reach de cada golpe, precisão, DPS, dano causado e recebido. Só estatística, nunca age por você.
- **Auto Fish** (capability `phantom.utility.auto_fish`): puxa quando o peixe morde, relança e para antes de a vara quebrar.
- **Path Recorder** (Replay Studio):
  - grava a rota, as mortes e as trocas de dimensão
  - mostra o trajeto no mapa e um rastro no mundo
  - exporta em JSON
- **Inventory Sort** (capability `phantom.inventory.sort`): botão Sort em baús e no inventário.
- **Busca de inventário também no tooltip:** encantamentos, efeitos e lore.
- **Extensão de exemplo** (`examples/session-timer-extension`), compilada e testada junto com o núcleo.

### Corrigido
- **Crash ao abrir um mundo singleplayer:** o 26.4 recusa permissão de comando escrita como lambda. O `/phantom` agora usa o Fabric Permission API, nó `phantom:command/admin`. Encontrado pelo teste no jogo.
- **HUD não aparecia no jogo:** a fonte era lida antes de o jogo carregar.
- **Elementos no mundo não apareciam:** agora são desenhados no coletor de gizmos do frame.

## [0.4.0-alpha] — 2026-12-11

### Adicionado
- **Inventory Search** (Inventory Intelligence, fase 4):
  - barra de busca sobre inventário, baús e demais containers (o criativo fica de fora porque já tem busca própria)
  - destaca os slots que batem, escurece o resto e mostra o total de itens
  - sintaxe: palavras (nome ou id, sem diferenciar maiúsculas nem acentos), `@mod`, `-excluir`, `"frase"`
  - Ctrl+F ou clique foca; botão direito limpa; ESC sai do campo; a busca é lembrada entre containers (opcional)
  - puramente visual, não move itens
- Access widener `phantom.classtweaker` (posição e tamanho do container).
- Previews PNG da interface (`verification/core-harness`, tarefa `renderPreviews`).

### Mudado
- **Interface nova:** barra lateral de ícones, barra superior em pílula, cards com gradiente e cantos arredondados, glow nos itens ativos.
  - Dashboard: gráfico de área do FPS, gauge de desempenho em gradiente, radar por departamento, checklist de módulos e 4 cards com sparkline.
  - Widgets do kit redesenhados.
  - Filtros de categoria com nomes curtos.

## [0.3.0-alpha] — 2026-12-11

### Adicionado
- **Phantom Server Companion** (mesmo jar, entrypoint de servidor):
  - handshake e política por capability (`phantom-companion.json`, padrão nega tudo)
  - voo aplicado e rechecado pelo servidor
  - `/phantom reload|status`
- Cliente: o grant do Companion fica preso ao servidor que o enviou; o Authorized Flight funciona em multiplayer via Companion.
- **Accessibility:** alto contraste e modos de visão de cor (Okabe-Ito), aplicados a toda a UI, ao HUD e às categorias de entidades.
- **Automation Studio:**
  - workflows declarativos (eventos, condições, ações, variáveis), sem código arbitrário
  - validação e log de execução
  - editor de nós na página Automation
  - workflows na palette
  - exemplo do spec (Creative → perfil Building)

## [0.2.0-alpha] — 2026-12-11

### Adicionado
- **Núcleo:**
  - ContextEngine
  - ProfileManager (snapshots completos, regras automáticas por servidor, mundo ou modo de jogo)
  - CompatibilityManager
  - ExtensionManager (aprovação por versão, permissões declaradas, namespace obrigatório)
  - NotificationCenter
  - CommandRegistry (busca fuzzy, histórico, favoritos, comandos dinâmicos)
  - AuthorizationPolicy (singleplayer = dono; multiplayer exige o Companion)
  - armazenamento atômico compartilhado
- **Toolkit de UI no núcleo** sobre `Canvas` (testável sem o jogo).
- **Janela principal:** Dashboard, Modules (cards, busca, filtros, favoritos, gaveta), World, Performance, Profiles, Extensions, Settings.
- **Command palette** (tecla \`) e **editor de HUD** (tecla H) com snapping. Posições do HUD salvas por perfil.
- **Módulos:**
  - Notifications (toasts)
  - Frame-time Graph
  - Waypoints (por mundo, export/import)
  - Entity Observer
  - Authorized Flight, Auto Tool, Entity Awareness (Advantage)
- **HUD Essentials:** ping, biome e memória.
- **Performance Lab:** frame times, 1% low, p99, travadas, profiling por módulo e relatório.
- **CI:** workflow `api-dump.yml`, que verifica assinaturas do Minecraft 26.4 via javap.

### Alterado
- A ClickGUI de botões vanilla foi substituída pela janela própria.
- O HUD Essentials perdeu a opção "canto"; o posicionamento agora é livre pelo editor de HUD.

## [0.1.1-phase1] — 2026-12-11

### Corrigido
- Abrir a ClickGUI (Right Shift) crashava o jogo com `IllegalStateException: Can only blur once per frame`. A tela pedia um segundo desfoque de fundo no mesmo frame; agora usa só o que o vanilla já desenha.

### Verificado no jogo (Prism Launcher, 26.4, Fabric API 0.169.3+26.4.1, Vulkan, Windows 11)
- O mod carrega e o núcleo inicia (`PHANTOM core started: 1 module(s), config FRESH`).
- O jogo entra em servidor multiplayer sem erro com o mod ativo.

## [0.1.0-phase1] — 2026-12-10

### Adicionado
- Projeto Fabric para Minecraft 26.4: Loom 1.19, Gradle 9.8.2, Loader 0.20.1, Fabric API 0.169.3+26.4, Java 25. Usa split source sets: `main` = núcleo sem Minecraft, `client` = adaptadores.
- Núcleo:
  - `EventBus`, `ServiceRegistry`, `ModuleManager`, `PermissionManager`, `ConfigurationManager`
  - Settings tipados (boolean, número, enum, cor)
  - Tema e animação
- Modelo de permissões AUTHORIZED / LOCAL_ONLY / RESTRICTED. O arquivo de config nunca guarda grants, e os grants são revogados ao desconectar.
- Configuração JSON:
  - escrita atômica
  - backup automático de arquivo corrompido
  - fallback por valor inválido
  - preservação de módulos desinstalados
  - export/import
  - `schema_version`
- Módulo HUD Essentials: FPS medido pelo próprio cliente, frame time médio, coordenadas, direção em 8 pontos, canto configurável, opacidade.
- ClickGUI inicial (Right Shift): categorias, ligar/desligar módulos, edição de todas as configurações, paginação, estado de permissão e mensagens de status.
- Harness `verification/core-harness` que compila e testa o núcleo sem o Minecraft (68 testes).
- Documentação: `FEASIBILITY.md`, `API_VERIFICATION.md`, `FEATURE_CHECKLIST.md`.
