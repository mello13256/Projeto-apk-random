# Verificação de API (Minecraft 26.4 / Fabric API 0.169.3+26.4)

> **Desde a 0.2.0:**
> - Além do código-fonte do Fabric API, as assinaturas do próprio Minecraft são conferidas com javap no CI (`.github/workflows/api-dump.yml`).
> - Toda a camada cliente é compilada contra o jar real a cada push.
> - Classes conferidas por javap: Screen, GuiEventListener, os records de input, GuiGraphicsExtractor, Font, Minecraft, ServerData, ClientLevel, Entity, LivingEntity, EntityType, MobCategory, Inventory, Abilities, Player, ServerPlayer, MultiPlayerGameMode, GameType, ResourceKey, Holder, PlayerInfo, ClientPacketListener, Options, KeyMapping, InputConstants, MapColor, ItemStack, AbstractContainerScreen e AbstractContainerMenu.

Regra do projeto: nenhuma API inventada. Cada símbolo do Minecraft/Fabric usado em `src/client` está listado abaixo com a origem da confirmação. A fonte primária é o código-fonte do Fabric API na tag `0.169.3+26.4`: a definição da API ou um uso real em código/testmod que compila contra 26.4.

| Símbolo | Usado em | Confirmado por |
|---|---|---|
| `HudElementRegistry.addLast(Identifier, HudElement)` | PhantomClient | definição em `fabric-rendering-v1` |
| `HudElement.extractRenderState(GuiGraphicsExtractor)` | HudEssentialsRenderer | definição em `fabric-rendering-v1` |
| `GuiGraphicsExtractor.fill(int,int,int,int,int)` | HUD, ClickGUI | `HudTests` (testmod) |
| `GuiGraphicsExtractor.text(Font, String, int, int, int)` | HUD, ClickGUI | `HudTests` (testmod) |
| `GuiGraphicsExtractor.guiWidth()/guiHeight()` | HUD | `HudTests` (testmod) |
| `Minecraft.getInstance().font` | HUD | `HudTests` (testmod) |
| `Font.width(Component)`, `Font.lineHeight` | HUD, ClickGUI | `ChannelScreen` (testmod) |
| `KeyMapping(String, int, KeyMapping.Category)` | PhantomClient | `KeyMappingContextTest` (testmod) |
| `KeyMapping.Category.register(Identifier)` | PhantomClient | `KeyMappingContextTest` (testmod) |
| `KeyMappingHelper.registerKeyMapping(KeyMapping, KeyMappingContext)` | PhantomClient | definição em `fabric-key-mapping-api-v1` |
| `KeyMappingContext.IN_GAME` | PhantomClient | definição |
| `KeyMapping.consumeClick()` | PhantomClient | `NetworkingChannelClientTest` |
| `InputConstants.KEY_RSHIFT` | PhantomClient | uso em fabric-api |
| `ClientTickEvents.END_CLIENT_TICK` → `(Minecraft) -> void` | PhantomClient | definição + testmods |
| `client.gui.screen()` / `client.gui.setScreen(Screen)` | PhantomClient | `NetworkingChannelClientTest` (**mudou: não é mais `client.setScreen`**) |
| `ClientLifecycleEvents.CLIENT_STOPPING` → `(Minecraft) -> void` | PhantomClient | definição |
| `ClientPlayConnectionEvents.DISCONNECT` → `(ClientPacketListener, Minecraft) -> void` | PhantomClient | definição |
| `Identifier.fromNamespaceAndPath(String, String)` | PhantomClient | vários usos |
| `FabricLoader.getInstance().getConfigDir()` | PhantomClient | `Indigo.java` |
| `client.player`, `player.blockPosition()`, `BlockPos.getX/Y/Z()`, `player.getYRot()` | HUD | vários usos |
| `Screen(Component)`, `init()`, `width`, `height`, `font`, `onClose()` | PhantomScreen | `ChannelScreen` (testmod) |
| `Screen.extractRenderState(GuiGraphicsExtractor)` | PhantomScreen | `ChannelScreen` (testmod). Não chamar `extractBackground` aqui: ver item 2 abaixo |
| `Screen.addRenderableWidget(...)` (retorna o widget) | PhantomScreen | `ChannelScreen` (testmod) |
| `Screen.rebuildWidgets()` | PhantomScreen | uso em fabric-api |
| `Button.builder(Component, OnPress).pos().size().tooltip().build()` | PhantomScreen | `ChannelScreen` (testmod) |
| `Button.active` (campo público) | PhantomScreen | `ChannelScreen` (testmod) |
| `Tooltip.create(Component)` | PhantomScreen | `ChannelScreen` (testmod) |
| `Component.literal(String)` | vários | vários usos |
| Chave de tradução `key.category.<ns>.<path>` | lang | `en_us.json` do testmod de key mappings |

## Comportamentos assumidos que só o teste no jogo confirma

1. O `HudElement` é extraído uma vez por frame enquanto o HUD está visível. A medição de FPS depende disso.
2. ~~Chamar `extractBackground` dentro de `extractRenderState`, como faz o `ChannelScreen`.~~ **Refutado no jogo (11/12/2026):** o vanilla já chama `extractBackground` em `Screen.extractRenderStateWithTooltipAndSubtitles` antes de `extractRenderState`. Uma segunda chamada faz o 26.4 lançar `IllegalStateException: Can only blur once per frame`. Corrigido em 0.1.1.
3. O `onClose()` é chamado ao apertar ESC (o config é salvo nele e também ao fechar o jogo).
4. O caractere `>` e o texto ASCII aparecem corretamente na fonte padrão.

## Fora de uso de propósito na fase 1

- **Métodos de input das telas** (`mouseClicked(MouseButtonEvent, boolean)`, `keyPressed(KeyEvent)`): as assinaturas existem, mas os acessores dos objetos de evento (`x()`, `button()`, `key()`) não foram confirmados. A ClickGUI usa botões vanilla até isso ser verificado.
- **`Minecraft.getFps()`**: não confirmado. O FPS é medido pelo próprio PHANTOM.
- **Mixins**: nenhum na fase 1.
