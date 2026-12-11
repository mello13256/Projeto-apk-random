# PHANTOM Client

Cliente modular para Minecraft Java 26.4 (Fabric). Versão **0.3.0-alpha** — ver `docs/PROJECT_STATUS.md`.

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

## Checklist de verificação no jogo (0.3.0)

1. **Abrir o jogo.** O jogo abre, e o `latest.log` mostra `PHANTOM core started: 8 module(s) ... profile default`.
2. **HUD no mundo.**
   - O painel do HUD Essentials aparece no canto superior esquerdo.
   - O toast "Profile" pode aparecer no canto superior direito.
3. **Right Shift: janela principal.**
   - Percorrer todas as páginas da barra lateral.
   - Algum texto cortado ou sobreposto? Mandar screenshot.
4. **Modules.**
   - Filtros, busca, ligar/desligar pelo toggle.
   - Clicar num card abre a gaveta; mudar configurações; ⭐ favorito aparece no Dashboard.
5. **\` (crase): palette.**
   - Digitar "perf" e Enter: o relatório é salvo em `config/phantom/reports/`.
   - Tab marca um comando como favorito.
6. **H: editor de HUD.**
   - Arrastar os painéis; o snapping nas bordas e no centro funciona.
   - Done, sair e entrar: as posições se mantêm.
7. **World.** "Add here" cria um waypoint; a lista no HUD mostra a seta e a distância corretas ao girar.
8. **Performance.** Ligar o módulo Frame-time Graph; a página mostra a tabela de custo por módulo.
9. **Entity Observer.**
   - Ligar o módulo; animais e monstros visíveis aparecem com distância e vida.
   - Atrás de uma parede, somem.
10. **Advantage em singleplayer.**
    - Ligar Authorized Flight; dois toques no pulo para voar. Desligar: o voo some.
    - Auto Tool troca para a picareta ao minerar pedra.
11. **Advantage no Aternos sem o Companion.** Os módulos aparecem como "Locked" e não ligam, que é o esperado.
12. **Companion.**
    - Instalar o jar + Fabric API no servidor (software Fabric).
    - Em `phantom-companion.json`, pôr `"phantom.movement.flight": {"allow": "ops"}` e rodar `/phantom reload`.
    - Entrar como op: aparece o toast "Server authorization"; o Authorized Flight liga e você voa.
    - Mudar a regra para `none` e rodar `/phantom reload`: o voo é removido e o módulo desliga.
13. **Settings.** Ligar High contrast e trocar Colour vision: as cores da UI e do HUD mudam.
14. **Automation.**
    - "+ Example from spec" e depois entrar no criativo: o perfil "building" é ativado, com toast.
    - Criar um workflow novo com Save e testar Run.
15. **Profiles.**
    - Criar "build"; mudar algo; voltar para "default": tudo restaurado.
    - Adicionar uma regra para o mundo atual.

## Estrutura

```
src/main/java/dev/phantom/core/      núcleo sem Minecraft (event, service, module, permission, setting, config, ui, util)
src/main/java/dev/phantom/modules/   estado e configurações dos módulos
src/client/java/dev/phantom/client/  entrypoint, HUD e ClickGUI (Minecraft/Fabric)
src/test/java/                       testes JUnit do núcleo
verification/core-harness/           build que testa o núcleo sem Minecraft
docs/                                viabilidade, verificação de API, checklist
```
