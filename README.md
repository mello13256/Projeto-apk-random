# PHANTOM Client

Cliente modular para Minecraft Java 26.4 (Fabric). Versão **0.5.0-beta** — ver `docs/PROJECT_STATUS.md`.

## Requisitos

- JDK 25 (`java -version` precisa mostrar 25)
- Internet (o Gradle baixa Minecraft, Loom e Fabric API na primeira execução)

## Comandos

```bash
./gradlew build        # compila + roda os testes; o jar sai em build/libs/
./gradlew runClient    # abre o Minecraft 26.4 de desenvolvimento com o PHANTOM
./gradlew test         # só os testes
```

Teste do núcleo sem Minecraft (funciona com JDK 21+, sem Loom):

```bash
cd verification/core-harness
gradle test -PgsonJar=/caminho/gson.jar -PjunitJar=/caminho/junit-4.13.2.jar
```

## Estado da verificação

Ver `docs/FEATURE_MATRIX.md` (status IMPL/TEST/JOGO por funcionalidade) e `docs/PROJECT_STATUS.md`.

## Teste automático no jogo

`.github/workflows/ingame-test.yml` roda o Minecraft 26.4 real com o PHANTOM a cada push. Ele cria um mundo, passa por todas as telas e publica screenshots no branch `phantom-screens`. Localmente (Linux com Xvfb): `./gradlew runProductionClientGameTest`.

## Checklist no jogo real (o que o CI não cobre)

1. **Cliques na UI:** toggles, sliders, gaveta de configurações, favoritos, arrastar no editor de HUD (tecla H).
2. **Mapa:** em World > Map, arrastar, dar scroll e clicar com o botão direito para criar um waypoint.
3. **Zoom:** segurar C, dar scroll enquanto segura, soltar.
4. **Building Suite:** na palette, "Set corner 1" e "Set corner 2" olhando para blocos, depois "Count blocks in selection".
5. **Inventory Sort** (em singleplayer liga direto): abrir um baú bagunçado e clicar em Sort.
6. **Auto Fish:** ligar, pescar em água aberta, conferir se puxa e relança.
7. **Path Recorder:** "Start recording", andar, "Stop recording and export"; o JSON fica em `config/phantom/replays/`.
8. **Companion num servidor Fabric:** liberar `phantom.movement.flight` para ops e testar o voo (ver `docs/SERVER_COMPANION.md`).
9. **GPU real:** abrir a página Performance; a linha `hud world.minimap.map` mostra o custo do minimap.

## Estrutura

```
src/main/java/dev/phantom/core/      núcleo sem Minecraft (event, service, module, permission, setting, config, ui, util)
src/main/java/dev/phantom/modules/   estado e configurações dos módulos
src/client/java/dev/phantom/client/  entrypoint, HUD, telas, mixins, teste no jogo (Minecraft/Fabric)
examples/session-timer-extension/   extensão de exemplo
src/test/java/                       testes JUnit do núcleo
verification/core-harness/           build que testa o núcleo sem Minecraft
docs/                                viabilidade, verificação de API, checklist
```
