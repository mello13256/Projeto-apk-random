# PHANTOM — registro de continuação

**Última atualização:** 11/12/2026.

**Repositório:** `mello13256/Projeto-apk-random`, branch `phantom-build`. Esse branch é a fonte da verdade; o branch padrão do repo não é tocado.

## Último build e testes bem-sucedidos

- CI `build.yml` no commit desta sessão: JDK 25, Loom 1.19.7, `compileJava`, `compileClientJava`, `test` e `build` OK.
- Núcleo: 104 testes, 0 falhas (`verification/core-harness`, JDK 21 local, jars locais de Gson 2.13.1 e JUnit 4.13.2).

## Fases

| Fase | Estado |
|---|---|
| 1 Núcleo | ✅ |
| 2 Interface | ✅ (falta tema de alto contraste) |
| 3 World | 🟡 waypoints ok; falta minimapa e mapa global |
| 7 Performance | ✅ (falta diagnóstico de chunks) |
| 8 Entities | ✅ |
| 9 Advantage | 🟡 3 ferramentas |
| 14 Extensions | 🟡 sem extensão de exemplo |
| 4, 5, 6, 10, 11, 12, 13 | ❌ |

## Próximas ações (prioridade)

1. Pedir ao Meln o resultado do checklist de jogo da 0.2.0 (README). Corrigir o que aparecer antes de avançar.
2. Server Companion (desenho em `docs/SERVER_COMPANION.md`): subprojeto Gradle `companion/`; verificar `PayloadTypeRegistry`/`StreamCodec` do 26.4 no fabric-api 0.169.3.
3. Accessibility: alto contraste e paletas para daltonismo. `PhantomTheme` precisa virar uma instância trocável.
4. Minimapa: verificar `DynamicTexture(NativeImage)`, `TextureManager.register` e o blit de textura dinâmica no `GuiGraphicsExtractor`.
5. Motor de automação (núcleo) e depois o editor de nós.

## Arquivos-chave

- `src/main/java/dev/phantom/core/PhantomCore.java`: raiz de composição
- `core/ui/kit/*`: toolkit; `core/ui/app/*`: telas
- `src/client/java/dev/phantom/client/PhantomClient.java`: entrypoint e registro de módulos
- `.github/workflows/api-dump.yml` + `.github/api-dump/*.txt`: verificação de API

Ao retomar, confirme o estado real (build no CI e testes) antes de confiar neste arquivo.
