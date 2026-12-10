# Checklist de funcionalidades

Estados (conforme o spec, seção 14):

- **IMPLEMENTED**: código escrito e compilado. Para a camada cliente, aqui só foi possível compilar contra stubs de assinatura.
- **TESTED**: testes automatizados executados e passando.
- **VERIFIED IN GAME**: conferido rodando o Minecraft 26.4.

Inspecionar o código não conta como TESTED.

## Fase 1 — Fundação

| Funcionalidade | IMPLEMENTED | TESTED | VERIFIED IN GAME | Observação |
|---|:-:|:-:|:-:|---|
| Projeto Gradle/Loom 26.4 | ✅ | — | ❌ | Build não executado aqui (sem acesso ao maven do Fabric) |
| EventBus | ✅ | ✅ 8 testes | ❌ | |
| ServiceRegistry | ✅ | ✅ | ❌ | |
| ModuleManager (lifecycle, deps, ciclos, cascata, rollback) | ✅ | ✅ 18 testes | ❌ | |
| Settings tipados + JSON | ✅ | ✅ 9 testes | ❌ | |
| PermissionManager (3 estados) | ✅ | ✅ 6 testes + 3 integrados | ❌ | Sem fonte de grant até a fase 6 (por design) |
| ConfigurationManager (atômico, recuperação, export/import) | ✅ | ✅ 12 testes | ❌ | Export/import ainda sem UI (fase 2, junto com perfis) |
| Tema, cores, animação | ✅ | ✅ 6 testes | ❌ | |
| Entrypoint + keybind Right Shift | ✅ (stubs) | — | ❌ | |
| HUD Essentials (FPS, frame time, XYZ, direção, canto, opacidade) | ✅ núcleo / ✅ (stubs) render | ✅ núcleo | ❌ | |
| ClickGUI inicial (categorias, toggle, configurações, paginação, status) | ✅ (stubs) | — | ❌ | Widgets vanilla; toolkit próprio na fase 2 |
| Revogar grants ao desconectar | ✅ | ✅ (lógica) | ❌ | |

## Componentes do núcleo previstos no spec, ainda não iniciados

| Componente | Fase |
|---|---|
| ContextEngine | 2 |
| ProfileManager (perfis por mundo/servidor) | 2 |
| CompatibilityManager | 2 / 8 |
| ExtensionManager | 7 |

## Fases 2–8

Não iniciadas. Ver o roadmap no spec e `docs/FEASIBILITY.md`.
