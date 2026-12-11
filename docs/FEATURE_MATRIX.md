# Matriz de funcionalidades

- **IMPL**: código escrito e compilado contra Minecraft 26.4 real (CI).
- **TEST**: testes automatizados executados e passando.
- **JOGO**: verificado rodando o Minecraft.
  - ✅ CI: apareceu funcionando no teste automático dentro do jogo (`.github/workflows/ingame-test.yml`). Esse teste roda o Minecraft 26.4 real, abre um mundo singleplayer e tira screenshots (branch `phantom-screens`).
  - 🟡 carregou: rodou no jogo sem erros, mas o comportamento não foi exercitado.
  - ❌: nunca rodou no jogo.

Atualizado em 11/12/2026, build `0.5.0-beta` (131 testes no núcleo + teste no jogo).

## Fase 1: Núcleo

| Item | IMPL | TEST | JOGO | Notas |
|---|:-:|:-:|:-:|---|
| EventBus | ✅ | ✅ | ✅ CI | |
| ServiceRegistry | ✅ | ✅ | ✅ CI | |
| ModuleManager | ✅ | ✅ | ✅ CI | 17 módulos no log |
| ConfigurationManager | ✅ | ✅ | ✅ (`config FRESH` no log) | |
| PermissionManager + AuthorizationPolicy | ✅ | ✅ | ✅ CI | "authorized (5)" no singleplayer | Singleplayer = dono; multiplayer = nada sem Companion |
| ContextEngine | ✅ | ✅ | ✅ CI | |
| ProfileManager | ✅ | ✅ | 🟡 carregou | Seleção automática por servidor, mundo ou modo de jogo |
| CompatibilityManager | ✅ | ✅ | ❌ | |
| ExtensionManager | ✅ | ✅ | ❌ | Aprovação por versão, sem sandbox (ver TECHNICAL_DECISIONS) |
| NotificationCenter | ✅ | ✅ | 🟡 carregou | |

## Fase 2: Interface

| Item | IMPL | TEST | JOGO | Notas |
|---|:-:|:-:|:-:|---|
| Toolkit de UI (botão, toggle, slider, campo de texto, scroll, tooltip, foco, fade) | ✅ | ✅ | ✅ CI | Lógica no núcleo, desenho via `Canvas` |
| Janela principal com barra lateral | ✅ | ✅ | ✅ CI | Todas as páginas fotografadas | Right Shift |
| Dashboard | ✅ | ✅ | ✅ CI | |
| Navegador de módulos (cards, filtros, busca, favoritos, gaveta de config) | ✅ | ✅ | ✅ CI (página) | Cliques não exercitados | |
| Command Palette (fuzzy, histórico, favoritos) | ✅ | ✅ | ✅ CI | Comandos executados pelo teste | Tecla \` |
| Editor de HUD (arrastar, snapping, reset) | ✅ | ✅ | ❌ | Tecla H |
| Temas | ✅ | ✅ | ❌ | Cor de destaque, alto contraste, paletas para daltonismo |
| Seleção de perfis | ✅ | ✅ | ✅ CI (página) | |
| Notificações em toast | ✅ | ✅ | ❌ | |

## Fase 3: World Intelligence

| Item | IMPL | TEST | JOGO | Notas |
|---|:-:|:-:|:-:|---|
| Waypoints por mundo/servidor | ✅ | ✅ | ✅ CI | |
| Lista de waypoints no HUD (distância e seta) | ✅ | ✅ | ✅ CI | |
| Export/import de waypoints | ✅ | ✅ | ❌ | |
| Biome no HUD | ✅ | — | ❌ | |
| Minimapa (redondo/quadrado, rotação, waypoints na borda) | ✅ | ✅ | ✅ CI | Desenhado com retângulos, sem textura dinâmica |
| Mapa do mundo explorado (arrastar, zoom, criar waypoint, dimensões) | ✅ | ✅ | ✅ CI (página) | Arrastar/zoom não exercitados |
| Persistência do mapa por mundo e dimensão | ✅ | ✅ | 🟡 carregou | |
| Waypoints no mundo 3D (nome, distância, caixa) | ✅ | — | ✅ CI | |
| Anotações livres no mapa | ❌ | — | — | |

## Fase 7: Performance Lab

| Item | IMPL | TEST | JOGO | Notas |
|---|:-:|:-:|:-:|---|
| FPS, frame time, memória | ✅ | ✅ | ✅ CI | |
| Gráfico de frame time (HUD e página) | ✅ | ✅ | ✅ CI | |
| Percentis, 1% low, detecção de travadas | ✅ | ✅ | ❌ | |
| Profiling por módulo e widget | ✅ | ✅ | ✅ CI | |
| Relatório em `.txt` | ✅ | ✅ | ❌ | |
| Chunk Diagnostics (chunks mais pesados, bordas do chunk) | ✅ | — | ✅ CI | |

## Fase 8: Entity Observer

| Item | IMPL | TEST | JOGO | Notas |
|---|:-:|:-:|:-:|---|
| Lista de entidades próximas (categoria, distância, vida, filtros, contagens) | ✅ | 🟡 | ❌ | Por padrão só entidades em linha de visão |

## Fase 9: Phantom Advantage

| Item | IMPL | TEST | JOGO | Notas |
|---|:-:|:-:|:-:|---|
| Authorized Flight | ✅ | ✅ | ❌ | Singleplayer real; multiplayer só com Companion |
| Auto Tool | ✅ | 🟡 | ❌ | |
| Entity Awareness | ✅ | 🟡 | ❌ | |
| Combat Lab (CPS, combo, reach, precisão, DPS) | ✅ | ✅ | ✅ CI (HUD) | Ainda não houve combate no teste |
| Auto Fish (capability) | ✅ | — | ❌ | Mordida detectada pela descida da boia |
| Auto Build, World Exploration Lab, macros | ❌ | — | — | Ver PROJECT_STATUS |

## Fase 10: Server Companion

| Item | IMPL | TEST | JOGO | Notas |
|---|:-:|:-:|:-:|---|
| Handshake (hello → capabilities) | ✅ | ✅ protocolo | ❌ | Payloads JSON via Fabric Networking |
| Política por capability (`everyone`, `ops`, `none`, lista de nomes) | ✅ | ✅ | ❌ | Padrão: tudo negado |
| Voo aplicado pelo servidor, com nova checagem a cada pedido | ✅ | — | ❌ | |
| `/phantom reload`, `/phantom status` (só ops) | ✅ | — | ❌ | |
| Grant preso ao servidor (nunca passa para outro) | ✅ | ✅ | ❌ | |

## Fase 11: Accessibility

| Item | IMPL | TEST | JOGO | Notas |
|---|:-:|:-:|:-:|---|
| Alto contraste | ✅ | ✅ | ❌ | Afeta a UI e o HUD inteiros |
| Modos para daltonismo (vermelho-verde, azul-amarelo; Okabe-Ito) | ✅ | ✅ | ❌ | Inclui as cores das categorias de entidades |
| Movimento reduzido | ✅ | ✅ | ❌ | Opção "Animations" |
| Escala da UI | 🟡 | — | — | Segue a escala de GUI do Minecraft |
| Fontes próprias, indicadores sonoros, controles próprios | ❌ | ❌ | ❌ | |

## Fases 12 e 13: Automation e Visual Scripting

| Item | IMPL | TEST | JOGO | Notas |
|---|:-:|:-:|:-:|---|
| Motor de workflows (7 eventos, 7 condições, 7 ações, variáveis) | ✅ | ✅ | ❌ | Sem código arbitrário |
| Validação, execução manual, log de execução | ✅ | ✅ | ❌ | |
| Ações de módulo respeitam autorização | ✅ | ✅ | ❌ | |
| Limite de aninhamento; workflows não iniciam workflows | ✅ | ✅ | ❌ | |
| Editor de nós (EVENT → IF → DO, vertical) | ✅ | ✅ (renderiza) | ❌ | Encadeamento linear, sem grafo livre com fios |
| Rodar workflow pela palette (atalhos) | ✅ | — | ❌ | |
| Import/export de workflows | 🟡 | — | — | Via `workflows.json` |

## Fase 4: Inventory Intelligence

| Item | IMPL | TEST | JOGO | Notas |
|---|:-:|:-:|:-:|---|
| Busca com destaque de slots em containers | ✅ | ✅ | ✅ CI | Exceto criativo (tem busca própria) |
| Sintaxe `@mod`, `-excluir`, `"frase"`, sem acentos | ✅ | ✅ | ✅ CI | `log -birch` no teste |
| Total de itens encontrados | ✅ | ✅ | ✅ CI | |
| Inventory Sort (capability) | ✅ | ✅ planejador | ❌ | Botão Sort; cliques normais |
| Busca por encantamento/lore (tooltip) | ✅ | ✅ | 🟡 carregou | |

## Fase 5: Building Suite

| Item | IMPL | TEST | JOGO | Notas |
|---|:-:|:-:|:-:|---|
| Seleção com dois cantos, caixa e medidas no mundo | ✅ | ✅ | ✅ CI | |
| Volume, diagonal, contagem de blocos em stacks | ✅ | ✅ | ✅ CI (HUD) | Contagem não executada no teste |
| Colocação automática (Auto Build), schematics | ❌ | — | — | |

## Fase 6: Camera Studio e Replay Studio

| Item | IMPL | TEST | JOGO | Notas |
|---|:-:|:-:|:-:|---|
| Zoom (tecla C, scroll, suave) | ✅ | ✅ | ✅ CI | Mixin em `Camera.calculateFov` |
| Câmera cinemática e troca de perspectiva | ✅ | — | 🟡 carregou | |
| Path Recorder (rota, mortes, dimensões, rastro, JSON) | ✅ | ✅ | ✅ CI (HUD REC) | |
| Replay completo (entidades e mundo) e freecam | ❌ | — | — | Ver PROJECT_STATUS |

## Fase 14: Extensões

| Item | IMPL | TEST | JOGO | Notas |
|---|:-:|:-:|:-:|---|
| Extensão de exemplo (Session Timer) | ✅ | ✅ | ❌ | `examples/session-timer-extension` |
