# Contribuindo

- **Núcleo** (`src/main`): sem imports de `net.minecraft`/`net.fabricmc`. Teste com `cd verification/core-harness && gradle test`.
- **Cliente** (`src/client`): só adaptadores. Antes de usar uma API do jogo, verifique a assinatura com o workflow `api-dump.yml`: edite `.github/api-dump/classes.txt` e `patterns.txt` e faça push no `phantom-build`.
- **Regras:**
  - Nenhum controle de UI sem função.
  - Nenhuma API inventada.
  - Cada funcionalidade tem os três status (IMPL/TEST/JOGO) atualizados em `FEATURE_MATRIX.md`.
- **Toda mudança:** compilar (CI), rodar testes, atualizar `CHANGELOG.md` e `PHANTOM_CONTINUATION.md`.
