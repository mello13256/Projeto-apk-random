# Matriz de funcionalidades

- **IMPL**: código escrito e compilado contra Minecraft 26.4 real (CI).
- **TEST**: testes automatizados executados e passando.
- **JOGO**: verificado rodando o Minecraft.

Atualizado em 11/12/2026, build `0.4.0-alpha` (118 testes no núcleo).

## Fase 1: Núcleo

| Item | IMPL | TEST | JOGO | Notas |
|---|:-:|:-:|:-:|---|
| EventBus | ✅ | ✅ | ✅ (carregou) | |
| ServiceRegistry | ✅ | ✅ | ✅ (carregou) | |
| ModuleManager | ✅ | ✅ | ✅ (carregou) | |
| ConfigurationManager | ✅ | ✅ | ✅ (`config FRESH` no log) | |
| PermissionManager + AuthorizationPolicy | ✅ | ✅ | ❌ | Singleplayer = dono; multiplayer = nada sem Companion |
| ContextEngine | ✅ | ✅ | ❌ | |
| ProfileManager | ✅ | ✅ | ❌ | Seleção automática por servidor, mundo ou modo de jogo |
| CompatibilityManager | ✅ | ✅ | ❌ | |
| ExtensionManager | ✅ | ✅ | ❌ | Aprovação por versão, sem sandbox (ver TECHNICAL_DECISIONS) |
| NotificationCenter | ✅ | ✅ | ❌ | |

## Fase 2: Interface

| Item | IMPL | TEST | JOGO | Notas |
|---|:-:|:-:|:-:|---|
| Toolkit de UI (botão, toggle, slider, campo de texto, scroll, tooltip, foco, fade) | ✅ | ✅ | ❌ | Lógica no núcleo, desenho via `Canvas` |
| Janela principal com barra lateral | ✅ | ✅ | ❌ | Right Shift |
| Dashboard | ✅ | ✅ | ❌ | |
| Navegador de módulos (cards, filtros, busca, favoritos, gaveta de config) | ✅ | ✅ | ❌ | |
| Command Palette (fuzzy, histórico, favoritos) | ✅ | ✅ | ❌ | Tecla \` |
| Editor de HUD (arrastar, snapping, reset) | ✅ | ✅ | ❌ | Tecla H |
| Temas | ✅ | ✅ | ❌ | Cor de destaque, alto contraste, paletas para daltonismo |
| Seleção de perfis | ✅ | ✅ | ❌ | |
| Notificações em toast | ✅ | ✅ | ❌ | |

## Fase 3: World Intelligence

| Item | IMPL | TEST | JOGO | Notas |
|---|:-:|:-:|:-:|---|
| Waypoints por mundo/servidor | ✅ | ✅ | ❌ | |
| Lista de waypoints no HUD (distância e seta) | ✅ | ✅ | ❌ | |
| Export/import de waypoints | ✅ | ✅ | ❌ | |
| Biome no HUD | ✅ | — | ❌ | |
| Minimapa, mapa global, zoom, marcadores, histórico de exploração, anotações | ❌ | ❌ | ❌ | Exige textura dinâmica (pipeline 26.4) |

## Fase 7: Performance Lab

| Item | IMPL | TEST | JOGO | Notas |
|---|:-:|:-:|:-:|---|
| FPS, frame time, memória | ✅ | ✅ | ❌ | |
| Gráfico de frame time (HUD e página) | ✅ | ✅ | ❌ | |
| Percentis, 1% low, detecção de travadas | ✅ | ✅ | ❌ | |
| Profiling por módulo e widget | ✅ | ✅ | ❌ | |
| Relatório em `.txt` | ✅ | ✅ | ❌ | |
| Diagnóstico de carregamento de chunks | ❌ | ❌ | ❌ | |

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
| Combat Lab, World Exploration Lab, Auto Build, Auto Fish, macros | ❌ | ❌ | ❌ | |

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
| Busca com destaque de slots em containers | ✅ | ✅ | ❌ | Exceto criativo (tem busca própria) |
| Sintaxe `@mod`, `-excluir`, `"frase"`, sem acentos | ✅ | ✅ | ❌ | |
| Total de itens encontrados | ✅ | ✅ | ❌ | |
| Ordenar/organizar automaticamente | ❌ | — | — | Planejado atrás de capability (move itens = automação) |
| Busca por encantamento/lore (tooltip) | ❌ | — | — | API de tooltip não verificada |

## Ainda não iniciadas

| Fase | Detalhe |
|---|---|
| Building Suite (5) | |
| Camera Studio e Replay (6) | |
| Minimapa e mapa global (3) | |
| Combat Lab, World Exploration Lab, Auto Fish, Auto Build (9) | |
| Extensão de exemplo (14) | |
