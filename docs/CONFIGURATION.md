# Configuração

## `phantom.json`

```json
{
  "schema_version": 1,
  "global": { "accent_color": "#A78BFA", "animations": true, "singleplayer_authorization": true },
  "modules": {
    "hud.essentials": { "enabled": true, "settings": { "show_fps": true, "panel_x": 0.005, "panel_y": 0.01 } }
  }
}
```

- Valores inválidos voltam ao padrão, um por um, com aviso no log.
- Módulos desconhecidos são preservados, por exemplo de uma extensão removida.
- `*_x`/`*_y` são posições do HUD: frações de 0 a 1 do espaço livre da tela.
- Capabilities **não** podem ser concedidas por este arquivo.

## Perfis (`profiles/rules.json`)

```json
{ "active": "default",
  "rules": [ { "environment": "MULTIPLAYER", "world": "*.aternos.me", "profile": "private-smp" },
             { "game_mode": "creative", "profile": "building" } ] }
```

- A primeira regra que combinar vence.
- `world` aceita `*`.
- A regra é aplicada ao entrar num mundo ou servidor, ou ao trocar o modo de jogo.

## Waypoints e Performance

- Export de waypoints vai para `exports/waypoints-<mundo>.json`.
- Import lê o `.json` mais recente em `imports/`.
- Relatórios de performance ficam em `reports/performance-<data>.txt`.
