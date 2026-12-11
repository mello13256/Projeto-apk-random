# Phantom Server Companion

**Estado: não implementado.** Este documento é o desenho a seguir. Sem o Companion, nenhuma ferramenta Advantage funciona em multiplayer, e isso é intencional.

## Objetivo

Deixar o **dono do servidor** decidir, por capability, quais ferramentas do PHANTOM os jogadores podem usar. As ações que afetam o servidor são aplicadas **pelo servidor**.

## Formato

- Mod Fabric de servidor (o Aternos aceita servidores Fabric com mods), num subprojeto Gradle separado com jar próprio.
- Os jogadores não precisam instalá-lo, e as funções normais do cliente continuam funcionando sem ele.

## Protocolo (Fabric Networking API, payloads de play)

| Payload | Direção | Conteúdo |
|---|---|---|
| `phantom:hello` | cliente → servidor | versão do protocolo, versão do cliente |
| `phantom:capabilities` | servidor → cliente | lista de capabilities concedidas a este jogador |
| `phantom:ability` | cliente → servidor | pedido de ativar ou desativar uma habilidade (ex.: `flight`) |

O servidor revalida a capability em **todo** pedido. O cliente só aplica um grant vindo desse handshake (fonte `companion`).

## Configuração do servidor (`config/phantom-companion.json`)

```json
{ "capabilities": {
    "phantom.movement.flight":        { "allow": "ops" },
    "phantom.utility.auto_tool":      { "allow": "everyone" },
    "phantom.entities.through_walls": { "allow": ["Meln", "Joel"] } } }
```

Comando `/phantom reload|grants <jogador>`, permitido só para ops.
