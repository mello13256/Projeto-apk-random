# PHANTOM — Avaliação de viabilidade técnica

Data da verificação: 10/12/2026. Fontes no fim do documento. Tudo marcado como **[hipótese]** não foi confirmado.

## 1. Compatibilidade com Minecraft Java 26.4

- **26.4 ("Deep Freeze") existe e saiu em 08/12/2026.** O blog do Fabric publicou o guia de porte para 26.4 nesse dia.
- **O jogo é distribuído sem ofuscação desde 26.1.** O código usa os nomes oficiais da Mojang (ex.: `GuiGraphicsExtractor`, `KeyMapping`, `Identifier`). Yarn/Intermediary não se aplicam mais a esta versão.
- **[hipótese] Pode existir um hotfix 26.4.1:** o repositório do Fabric API tem a tag `0.169.3+26.4.1`, mas não encontrei nota oficial da Mojang. O projeto mira 26.4 como pedido; a dependência `"minecraft": "~26.4"` aceita 26.4.x se o hotfix existir.

## 2. Versão de Java

- **Java 25 é obrigatório** (desde 26.1-snapshot-1). O launcher oficial já traz o OpenJDK 25 da Microsoft.
- O projeto compila com `options.release = 25`. O núcleo (sem Minecraft) usa só recursos do Java 21, por isso também é testável em JDK 21.

## 3. Fabric Loader e Fabric API

| Componente | Versão | Origem |
|---|---|---|
| Fabric Loader | 0.20.1 | blog Fabric 26.4 + tags do repositório |
| Fabric Loom | 1.19 (`1.19-SNAPSHOT`, como no example mod oficial) | blog + example mod |
| Gradle | 9.8.2 (wrapper) | example mod oficial |
| Fabric API | 0.169.3+26.4 | tag mais recente para 26.4 no GitHub |

Mudanças de buildscript desde 26.1, todas aplicadas:

- Plugin `net.fabricmc.fabric-loom` (não remapeia nada).
- `implementation` / `compileOnly` em vez de `modImplementation`.
- `jar` em vez de `remapJar`; não existe linha de mappings.
- IntelliJ 2025.3+ para mixins funcionarem bem no IDE.

APIs do Fabric relevantes, conferidas no código-fonte da tag `0.169.3+26.4`:

- `HudElementRegistry` / `HudElement.extractRenderState(GuiGraphicsExtractor)`. O antigo `HudRenderCallback` foi removido em 26.1.
- `KeyMappingHelper.registerKeyMapping(KeyMapping, KeyMappingContext)` com contextos `IN_GAME`, `IN_SCREEN` e `ALL` (novo na 0.167.0).
- `ClientTickEvents`, `ClientLifecycleEvents`, `ClientPlayConnectionEvents`.
- **Mod Protocol API** (0.167.0), útil para o handshake do Server Companion na fase 6.

## 4. Renderização

- **Vulkan é o backend padrão a partir de 26.4** ("Default" agora significa "Prefer Vulkan"). **Consequência:** qualquer chamada OpenGL direta (`GL11`, `RenderSystem` antigo, shaders próprios fora dos pipelines) quebra ou se comporta diferente conforme o backend. O PHANTOM desenha **apenas** por `GuiGraphicsExtractor` e pelos pipelines do jogo (`GuiPipeline`).
- **A GUI usa o modelo "extract":** `Screen.extractRenderState(GuiGraphicsExtractor)` não recebe mais `mouseX`, `mouseY` e `delta`. Os métodos antigos `render(GuiGraphics, …)` não existem.
- **A entrada passou para SDL3** (`org.lwjgl.sdl`). As telas recebem `KeyEvent`, `MouseButtonEvent` e `CharacterEvent` em vez de ints soltos.
- **Integração Vulkan própria: não se justifica.** O jogo já abstrai o backend, e uma integração própria duplicaria isso e quebraria a cada drop.
- **A renderização muda em todo drop** (o próprio Fabric diz isso). Por isso todo desenho fica concentrado na camada `client/ui` e `client/hud`.

## 5. Dependências recomendadas

| Dependência | Decisão |
|---|---|
| Fabric API | Obrigatória (HUD, keybinds, eventos, networking) |
| Gson | Já vem com o Minecraft; não é empacotada |
| SLF4J | Já vem com o ambiente Fabric |
| JUnit 4.13.2 | Só para testes |
| Mod Menu, Cloth Config, owo-lib etc. | **Não**: o PHANTOM tem sistema próprio de config/UI e o spec pede para evitar dependências desnecessárias |
| FFmpeg (exportar vídeo no Replay Studio) | Decidir na fase 4; envolve binário nativo e licença (LGPL/GPL) |

## 6. Arquitetura proposta

```
┌───────────────────────── src/client (Minecraft + Fabric) ──────────────────────────┐
│ PhantomClient (entrypoint)   client/hud/*Renderer   client/ui/clickgui/PhantomScreen│
│ adaptadores finos: eventos do jogo → EventBus; desenho via GuiGraphicsExtractor     │
└───────────────────────────────▲────────────────────────────────────────────────────┘
                                │ só depende de ↓, nunca o contrário
┌───────────────────────────── src/main (Java puro, zero imports do Minecraft) ───────┐
│ PhantomCore (composition root)                                                      │
│ EventBus · ServiceRegistry · ModuleManager · PermissionManager · ConfigurationManager│
│ Settings tipados · Theme/Animation · utilitários (FrameCounter, Direction8)          │
│ modules/*  (estado e configurações dos módulos, testáveis sem o jogo)                │
└─────────────────────────────────────────────────────────────────────────────────────┘
```

Decisões principais:

1. **O núcleo não conhece o Minecraft.** Isso deixa 68 testes rodarem sem o jogo, mantém um drop (26.5…) restrito à camada `client` e permite reaproveitar o modelo de permissões no Server Companion.
2. **Módulos não se referenciam.** Dependências são declaradas por id e os serviços passam pelo `ServiceRegistry`.
3. **O modelo de permissões é imposto pelo núcleo, não pela UI.**
   - Módulos `SERVER` começam como `RESTRICTED`.
   - Só um `CapabilityGrant` vindo de uma fonte verificada (handshake do Companion, fase 6) os autoriza.
   - **O arquivo de config nunca guarda grants:** editar `phantom.json` não libera nada (há teste disso).
   - Ao desconectar, os grants são revogados e os módulos que ficaram sem autorização desligam sozinhos.
4. **Os componentes do spec que ficam para depois** não ganham classes vazias agora, porque o spec proíbe stubs apresentados como prontos:
   - `ContextEngine`, `ProfileManager` → fase 2
   - `CompatibilityManager` → fase 2/8
   - `ExtensionManager` → fase 7
5. **Server Companion.** O Aternos aceita tanto plugins Paper quanto mods Fabric de servidor, então o companion pode ser qualquer um dos dois; a escolha fica para a fase 6. O protocolo (capabilities assinadas por sessão) é desenhado a partir do `CapabilityGrant`.

## 7. Riscos técnicos

| # | Risco | Impacto | Mitigação |
|---|---|---|---|
| 1 | A API de render/GUI muda a cada drop | Alto | Desenho concentrado em `client/ui` e `client/hud`; núcleo sem Minecraft |
| 2 | Vulkan padrão: código GL direto quebra | Alto | Proibido; só `GuiGraphicsExtractor`/pipelines |
| 3 | Os nomes Mojang ainda não têm javadoc publicado (o projeto Annotater do Fabric não saiu) | Médio | Conferir assinaturas no código do Fabric API e decompilar o jogo; manter `API_VERIFICATION.md` |
| 4 | **Extensões não podem ser isoladas dentro da JVM:** o SecurityManager foi desativado de vez no Java 24, então um `.jar` de terceiros roda com permissão total | Alto | Extensões "não confiáveis" só podem ser **declarativas** (JSON: workflows, temas, widgets). Código Java de terceiros = mod Fabric comum, instalado conscientemente pelo usuário |
| 5 | Phantom Advantage e anticheat: voo, auto-build etc. são detectáveis e violam regras de servidores públicos | Alto | Sem grant do Companion o módulo fica `RESTRICTED`; nada de bypass; grant revogado ao desconectar |
| 6 | Entity Observer: "ver através de paredes" é vantagem, mesmo usando só dados enviados pelo servidor | Médio | Modo padrão limitado a entidades em linha de visão; o modo completo vira capability de Advantage |
| 7 | O 26.4 introduziu o payload `minecraft:mod_list`, e servidores podem passar a ver os mods do cliente | Baixo | Transparência: o Companion usa isso a favor (detectar o PHANTOM) |
| 8 | Replay Studio (gravar pacotes, timeline, exportar vídeo) é o maior bloco do projeto | Alto | Fase própria; avaliar escopo/FFmpeg antes |
| 9 | Minimapa/mapa global: custo de amostrar chunks e tamanho do armazenamento | Médio | Amostragem assíncrona fora da thread de render; tiles em disco por região |
| 10 | Escopo: 12 departamentos + Advantage + scripting para um dev | Alto | Roadmap por fases; "pronto" = compila + carrega + testado + verificado no jogo |
| 11 | Este ambiente não alcança `maven.fabricmc.net` nem a Mojang | Médio | Ver seção "Estado da verificação" no README |

## 8. Plano da fase 1

| Passo | Entrega | Estado |
|---|---|---|
| 1 | Projeto Fabric (Loom 1.19, Gradle 9.8.2, Java 25, split source sets) | Escrito; **não executado aqui** |
| 2 | `EventBus` (prioridade, hierarquia de tipos, isolamento de exceções, cancelamento, cache sem alocação) | Testado |
| 3 | `ServiceRegistry` | Testado |
| 4 | `ModuleManager` (registro, ordem topológica, ciclos, deps faltando, enable em cascata, disable em cascata, rollback, limpeza de listeners) | Testado |
| 5 | Settings tipados (bool, número com clamp/step, enum, cor) + JSON | Testado |
| 6 | `PermissionManager` (AUTHORIZED / LOCAL_ONLY / RESTRICTED, grants imutáveis, aplicação automática) | Testado |
| 7 | `ConfigurationManager` (escrita atômica, backup de arquivo corrompido, fallback por valor, preservar módulos desconhecidos, export/import, versão de schema) | Testado |
| 8 | Entrypoint, keybind (Right Shift), HUD Essentials, ClickGUI inicial | Escrito com APIs conferidas; **não compilado contra o Minecraft** |
| 9 | `./gradlew build` + `runClient` + checklist de verificação no jogo | **Pendente: rodar na tua máquina** |

## Fontes

- Fabric — *Fabric for Minecraft 26.4*: https://fabricmc.net/2026/12/08/264.html
- Fabric — *Fabric for Minecraft 26.1* (mudanças de buildscript): https://fabricmc.net/2026/03/14/261.html
- Minecraft — *26.4 Snapshot 1* (Vulkan padrão, `mod_list`): https://www.minecraft.net/en-us/article/minecraft-26-4-snapshot-1
- Minecraft — *26.1 Snapshot 1* (Java 25, sem ofuscação): https://www.minecraft.net/en-us/article/minecraft-26-1-snapshot-1
- Minecraft Wiki — Java Edition 26.1 Snapshot 1: https://minecraft.wiki/w/Java_Edition_26.1-snapshot-1
- FabricMC/fabric-example-mod (build.gradle, gradle.properties, wrapper)
- FabricMC/fabric-api, tag `0.169.3+26.4` (código-fonte lido diretamente)
