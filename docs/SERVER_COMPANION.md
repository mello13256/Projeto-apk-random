# Phantom Server Companion

**Estado: implementado na 0.3.0-alpha** (compilado contra o 26.4, ainda não testado no jogo). Sem o Companion, nenhuma ferramenta Advantage funciona em multiplayer, e isso é intencional.

## Instalação no servidor

1. Instale o **mesmo jar do PHANTOM** e o **Fabric API** na pasta `mods` de um servidor Fabric 26.4. No Aternos: escolha o software Fabric e adicione os dois mods.
   - No servidor, só a parte Companion roda; a interface é exclusiva do cliente.
2. Inicie uma vez. É criado o `config/phantom-companion.json` com **tudo negado**.
3. Edite as regras e rode `/phantom reload` como op. `/phantom status` mostra as regras e quantos clientes PHANTOM estão online.

## Objetivo

Deixar o **dono do servidor** decidir, por capability, quais ferramentas do PHANTOM os jogadores podem usar. As ações que afetam o servidor são aplicadas **pelo servidor**.

## Formato

- O Companion vem dentro do mesmo jar (entrypoint `main`). O jar é instalado separadamente no servidor e só é ativado lá.
- Clientes sem PHANTOM continuam entrando normalmente no servidor, e as funções comuns do cliente funcionam sem o Companion.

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
    "phantom.entities.through_walls": { "allow": ["Meln", "Joel"] },
    "phantom.utility.auto_fish":      { "allow": "nobody" },
    "phantom.inventory.sort":         { "allow": "everyone" } } }
```

| Capability | Módulo | O que libera |
|---|---|---|
| `phantom.movement.flight` | Authorized Flight | voo aplicado pelo servidor |
| `phantom.utility.auto_tool` | Auto Tool | troca automática para a melhor ferramenta |
| `phantom.entities.through_walls` | Entity Awareness | entidades vistas através de paredes |
| `phantom.utility.auto_fish` | Auto Fish | puxar e relançar a vara sozinho |
| `phantom.inventory.sort` | Inventory Sort | botão Sort (move itens com cliques normais) |

Servidores criados antes da 0.5.0 não têm as duas últimas linhas no arquivo e por isso as negam. Para liberar, adicione as linhas e rode `/phantom reload`.

Comandos `/phantom reload` e `/phantom status`, permitidos para quem tem nível de permissão 2 (ops) e para o console. Desde a 0.5.0 a checagem usa o Fabric Permission API, então plugins de permissão podem conceder o nó `phantom:command/admin`.

O Companion só remove o voo que ele mesmo concedeu. Jogadores no criativo ou espectador não são afetados.
