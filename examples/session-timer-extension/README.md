# Session Timer — exemplo de extensão PHANTOM

Extensão mínima que usa só a API pública do núcleo:

- registra um módulo (`session_timer.timer`) com um widget de HUD e uma configuração
- assina um evento (`ContextChangedEvent`) para reiniciar o tempo ao trocar de mundo
- dispara uma notificação (lembrete de pausa)
- registra um comando na palette (`Restart session timer`)

As permissões ficam declaradas em `fabric.mod.json` (`custom.phantom.permissions`). O PHANTOM mostra essas permissões e só executa a extensão depois de você aprovar em **PHANTOM > Extensions**. Se o jar mudar de versão, ele pede aprovação de novo.

## Compilar

Projeto Fabric normal, com o jar do PHANTOM como dependência `compileOnly`. O código deste exemplo é compilado e testado pelo `verification/core-harness` a cada mudança (teste `ExampleExtensionTest`), então ele acompanha a API.
