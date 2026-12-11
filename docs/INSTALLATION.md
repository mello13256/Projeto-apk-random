# Instalação

1. No launcher (Prism, oficial, etc.), crie uma instância **Minecraft 26.4** com **Fabric Loader 0.20.1** ou mais novo.
2. Use **Java 25**. O Prism e o launcher oficial já trazem.
3. Coloque na pasta `mods`:
   - `phantom-client-<versão>.jar` (só o jar sem `-sources`)
   - **Fabric API** para 26.4 (testado com `0.169.3+26.4` e `0.169.3+26.4.1`)
4. Remova versões antigas do PHANTOM da pasta `mods`. Duas versões juntas impedem o jogo de abrir.

## Atalhos

Remapeáveis em Opções → Controles → PHANTOM.

| Tecla | Ação |
|---|---|
| Right Shift | Janela principal |
| \` (crase) | Command palette |
| H | Editor de HUD |

## Onde ficam os arquivos

`.minecraft/config/phantom/` (no Prism: `instances/<instância>/minecraft/config/phantom/`):

- `phantom.json`: configuração ativa
- `profiles/`: perfis e regras
- `worlds/<mundo>/waypoints.json`
- `palette.json`, `ui.json`, `extensions.json`
- `reports/`, `exports/`, `imports/`

## Problemas comuns

- **O jogo não abre e menciona "phantom" duas vezes:** há duas versões na pasta `mods`.
- **Config corrompida:** o PHANTOM renomeia o arquivo para `phantom.corrupt-<data>.json` e inicia com os padrões.
- **Módulo "Locked":** precisa de autorização. Em singleplayer, confira a opção em Settings; em multiplayer é preciso o Server Companion.

## Servidor (opcional): Phantom Server Companion

Ver `SERVER_COMPANION.md`. Mesmo jar + Fabric API num servidor Fabric 26.4; regras em `config/phantom-companion.json`.
