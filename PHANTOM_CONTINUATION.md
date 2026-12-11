# PHANTOM — registro de continuação

**Última atualização:** 11/12/2026.

**Repositório:** `mello13256/Projeto-apk-random`, branch `phantom-build`. Esse branch é a fonte da verdade; o branch padrão do repo não é tocado.

## Último build e testes bem-sucedidos

- CI `build.yml`, 0.5.0-beta: compila cliente, núcleo e Companion contra o 26.4.
- CI `ingame-test.yml`: Minecraft real + screenshots em `phantom-screens` (clonar com `git clone -b phantom-screens`).
- Núcleo: 131 testes, 0 falhas.

## Fases

| Fase | Estado |
|---|---|
| 1 Núcleo, 2 Interface, 3 World, 4 Inventory, 7 Performance, 8 Entities, 10 Companion, 11 Accessibility, 12/13 Automation, 14 Extensions | ✅ (lacunas em FEATURE_MATRIX) |
| 5 Building | 🟡 seleção, medidas e contagem; sem Auto Build |
| 6 Camera/Replay | 🟡 zoom, cinemático e Path Recorder; sem replay completo e sem freecam |
| 9 Advantage | 🟡 Flight, Auto Tool, Entity Awareness, Combat Lab, Auto Fish |

## Próximas ações (prioridade)

1. Pegar o resultado do Meln no jogo real (GPU, servidor). O teste do CI não cobre cliques, Companion em dedicado nem Auto Fish.
2. Estender `PhantomClientGameTest`:
   - cliques na UI via `TestInput.setCursorPos` e `pressMouse`
   - Auto Fish em água
   - Inventory Sort com o módulo ligado
   - servidor dedicado com o Companion (`worldBuilder().createServer`)
3. Replay completo: estudar a captura de pacotes (`ClientPacketListener`) antes de prometer.
4. Medir o custo do minimap numa GPU real; se passar de 0,5 ms, cachear em textura (`TextureProvider`, API nova do 26.4).

## Como verificar uma API nova

- **Assinaturas:** adicionar a classe em `.github/api-dump/classes.txt`.
- **Bytecode filtrado:** adicionar `classe|regex` em `code.txt`.
- O workflow `api-dump.yml` roda ao dar push nesses arquivos. Ler com `gh run view <id> --log`.
- Os fontes do Fabric API 0.169.3 ficam clonados em `/tmp/fapi` (se o ambiente foi recriado, clonar de novo a tag).

## Arquivos-chave

- `src/main/java/dev/phantom/core/PhantomCore.java`: raiz de composição
- `core/ui/kit/*`: toolkit; `core/ui/app/*`: telas
- `src/client/java/dev/phantom/client/PhantomClient.java`: entrypoint e registro de módulos
- `.github/workflows/api-dump.yml` + `.github/api-dump/*.txt`: verificação de API

Ao retomar, confirme o estado real (build no CI e testes) antes de confiar neste arquivo.
