# Estado do projeto — 11/12/2026

**Versão:** 0.5.0-beta. **Alvo:** Minecraft 26.4, Fabric Loader 0.20.1, Fabric API 0.169.3+26.4, Java 25.

## Verificação

- **Compilação:** tudo compila contra o 26.4 real no GitHub Actions (`build.yml`).
- **Núcleo:** 131 testes JUnit.
- **No jogo, automático** (`ingame-test.yml`):
  - roda o Minecraft 26.4 de verdade (Fabric client gametest, Xvfb, Vulkan por software)
  - cria um mundo singleplayer, executa comandos, abre todas as páginas, a palette e o inventário com busca, segura o zoom
  - tira 14 screenshots (branch `phantom-screens`) e falha se o jogo crashar
- **Bugs que esse teste encontrou e que foram corrigidos na 0.5.0:**
  - crash ao abrir mundo (permissão do `/phantom`)
  - HUD invisível (fonte nula)
  - gizmos descartados

## Funciona (visto no teste dentro do jogo)

- Núcleo, autorização em singleplayer, HUD Essentials, toasts, waypoints na tela e no mundo.
- Minimap, mapa explorado, Building Suite (caixa e medidas), Chunk Diagnostics (bordas e lista).
- Combat Lab, indicador do Path Recorder, zoom do Camera Studio, busca de inventário com total.
- Interface nova: todas as páginas, a palette e a execução de comandos.

## Implementado, mas não exercitado no jogo

- Cliques e arrastos na UI (o teste só abre e fotografa).
- Editor de HUD, Auto Fish, Auto Tool, Authorized Flight, Inventory Sort.
- Contagem de blocos, export de rota, busca por tooltip.
- Server Companion num servidor dedicado, extensões de terceiros.

## Não implementado (com motivo)

- **Replay completo** (gravar entidades e mundo e reproduzir com câmera livre): exige capturar pacotes e reconstruir um mundo cliente separado. O Path Recorder grava só a sua rota.
- **Freecam:** mostra áreas que você não vê. Precisaria de capability e de mixins de câmera e input que não foram verificados.
- **Auto Build e schematics:** colocar blocos sozinho é automação pesada. O caminho certo é aplicar pelo Companion no servidor, e isso não foi feito.
- **World Exploration Lab, macros genéricas, anotações livres no mapa, fontes próprias, indicadores sonoros:** não iniciados.

## Fraquezas conhecidas

- O teste no jogo usa mundo plano e renderização por software (FPS baixo é do CI, não do mod).
- O minimap desenha com retângulos (sem textura dinâmica): custa por volta de 1 ms por frame no CI por software. Nesta versão o redesenho só acontece quando o mapa muda.
- A mordida do Auto Fish é detectada pela descida da boia. Em servidores com física alterada pode falhar.
