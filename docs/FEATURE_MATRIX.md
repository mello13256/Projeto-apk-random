# Matriz de funcionalidades

- **IMPL**: código escrito e compilado contra Minecraft 26.4 real (CI).
- **TEST**: testes automatizados executados e passando (104 testes no núcleo).
- **JOGO**: verificado rodando o Minecraft.

Atualizado em 11/12/2026, build `0.2.0-alpha`.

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
| Temas | 🟡 | ✅ | ❌ | Cor de destaque + animações; alto contraste na fase 11 |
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

## Fases 4, 5, 6, 10, 11, 12, 13 e 14

| Fase | Estado | Detalhe |
|---|---|---|
| Inventory Intelligence (4) | ❌ não iniciada | APIs de inventário e container já verificadas |
| Building Suite (5) | ❌ não iniciada | |
| Camera Studio e Replay (6) | ❌ não iniciada | |
| Server Companion (10) | ❌ não iniciada | Desenho pronto em SERVER_COMPANION.md |
| Accessibility (11) | 🟡 parcial | Só "animações desligadas" (movimento reduzido) |
| Automation Studio (12) | ❌ não iniciada | |
| Visual Scripting (13) | ❌ não iniciada | |
| Extensions (14) | 🟡 parcial | API, descoberta, aprovação e tela prontos; nenhuma extensão de exemplo |
