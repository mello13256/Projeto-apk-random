# PHANTOM Client

Cliente modular para Minecraft Java 26.4 (Fabric). Fase atual: **1 — Fundação**.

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

| O quê | Resultado |
|---|---|
| Núcleo (`src/main`) compilado com `-Xlint:all -Werror` | ✅ |
| 68 testes do núcleo | ✅ todos passando |
| Camada cliente (`src/client`) compilada contra stubs com as assinaturas conferidas | ✅ (checa o meu código, não a API real) |
| `./gradlew build` com Minecraft real | ⏳ **não executado** — o ambiente onde isto foi escrito não acessa `maven.fabricmc.net` nem os servidores da Mojang |
| Teste no jogo | ⏳ pendente |

## Checklist de verificação no jogo (fase 1)

1. `./gradlew runClient` abre sem crash. O `latest.log` deve mostrar `PHANTOM core started: 1 module(s), config FRESH`.
2. Entrar num mundo: o painel aparece no canto superior esquerdo com FPS, XYZ e DIR. O FPS mostra `...` no primeiro segundo.
3. Andar e girar a câmera: XYZ e direção acompanham. Olhar para o norte deve mostrar `N (-Z)`.
4. Right Shift abre a ClickGUI com fade. ESC fecha.
5. Desligar o HUD Essentials faz o painel sumir; religar faz voltar.
6. Em configurações do módulo: mudar Position, as opções e Background opacity (−/+) tem efeito imediato.
7. Em "Client settings": trocar Accent colour muda a barra do HUD e o cabeçalho da GUI. Desligar Animations remove o fade.
8. Fechar o jogo, abrir de novo: tudo continua como foi deixado (`config/phantom/phantom.json`).
9. Corromper o `phantom.json` (apagar uma chave `}`) e abrir: o jogo inicia, aparece um `phantom.corrupt-*.json` e um aviso no log.
10. Controls → categoria "PHANTOM" → "Open PHANTOM" aparece e pode ser remapeado.

Anote o resultado de cada passo (ou o crash log) para fecharmos a fase 1 e marcar **VERIFIED IN GAME**.

## Estrutura

```
src/main/java/dev/phantom/core/      núcleo sem Minecraft (event, service, module, permission, setting, config, ui, util)
src/main/java/dev/phantom/modules/   estado e configurações dos módulos
src/client/java/dev/phantom/client/  entrypoint, HUD e ClickGUI (Minecraft/Fabric)
src/test/java/                       testes JUnit do núcleo
verification/core-harness/           build que testa o núcleo sem Minecraft
docs/                                viabilidade, verificação de API, checklist
```
