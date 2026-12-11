# PHANTOM — registro de continuação

**Última atualização:** 11/12/2026.

**Repositório:** `mello13256/Projeto-apk-random`, branch `phantom-build`. Esse branch é a fonte da verdade; o branch padrão do repo não é tocado.

## Último build e testes bem-sucedidos

- CI `build.yml`, 0.3.0-alpha: compila cliente, núcleo e Companion contra o 26.4.
- Núcleo: 113 testes, 0 falhas.

## Fases

| Fase | Estado |
|---|---|
| 1 Núcleo, 2 Interface, 7 Performance, 8 Entities, 10 Companion, 11 Accessibility, 12/13 Automation | ✅ (com as lacunas listadas em FEATURE_MATRIX) |
| 3 World | 🟡 waypoints ok; falta minimapa e mapa global |
| 9 Advantage | 🟡 3 ferramentas |
| 14 Extensions | 🟡 sem extensão de exemplo |
| 4 Inventory, 5 Building, 6 Camera/Replay | ❌ |

## Próximas ações (prioridade)

1. Pedir ao Meln o resultado do checklist de jogo (README), incluindo o teste do Companion num servidor. Corrigir o que aparecer antes de avançar.
2. Inventory Intelligence:
   - Verificar `ScreenEvents.afterExtract`/`ScreenKeyboardEvents` do fabric-screen-api 0.169.3.
   - Busca com destaque de slots em `AbstractContainerScreen` (campos `leftPos`, `topPos`, `menu.slots` já verificados).
3. Minimapa: verificar `DynamicTexture`/`NativeImage`/`TextureManager` (já pedidos no dump4: `/tmp/dump4.txt` ou rodar de novo) e o blit de textura no `GuiGraphicsExtractor`.
4. Combat Lab (estatísticas locais) e Auto Fish autorizado (verificar `FishingHook` no dump3).
5. Building Suite, Camera Studio, Replay: exigem renderização no mundo; verificar a API de world render do Fabric 26.4 antes.

## Arquivos-chave

- `src/main/java/dev/phantom/core/PhantomCore.java`: raiz de composição
- `core/ui/kit/*`: toolkit; `core/ui/app/*`: telas
- `src/client/java/dev/phantom/client/PhantomClient.java`: entrypoint e registro de módulos
- `.github/workflows/api-dump.yml` + `.github/api-dump/*.txt`: verificação de API

Ao retomar, confirme o estado real (build no CI e testes) antes de confiar neste arquivo.
