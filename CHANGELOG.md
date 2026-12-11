# Changelog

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
