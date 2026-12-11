# API de extensões (versão 1)

Uma extensão é um mod Fabric que declara o entrypoint `phantom:extension`:

```json
"entrypoints": { "phantom:extension": ["com.exemplo.MinhaExtensao"] },
"custom": { "phantom": { "api_version": 1, "permissions": ["MODULES", "COMMANDS"], "requires": [] } }
```

```java
public final class MinhaExtensao implements PhantomExtension {
  @Override public void onRegister(ExtensionContext ctx) {
    ctx.registerModule(new MeuModulo());   // id precisa começar com "<id do mod>."
    ctx.registerCommand(Command.of("<id do mod>.ola", "Dizer olá", "Exemplo", () -> ctx.notify("Olá", "mundo")));
  }
}
```

**Permissões:**

| Permissão | Libera |
|---|---|
| `MODULES` | registrar módulos |
| `EVENTS` | assinar eventos |
| `NOTIFICATIONS` | postar notificações |
| `COMMANDS` | adicionar comandos à palette |

Usar algo sem ter declarado a permissão faz a extensão falhar ao carregar.

**Ciclo de vida:**

1. Extensões novas ficam "aguardando aprovação" em PHANTOM → Extensions.
2. A aprovação vale para aquela versão exata.
3. Uma extensão só carrega no próximo início após aprovada.
4. Revogar desativa os módulos dela na hora.

**Limite de segurança:** não há sandbox, porque o Java não isola código dentro do mesmo processo. Aprovar uma extensão é confiar no mod.
