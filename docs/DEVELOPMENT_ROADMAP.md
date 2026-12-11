# Roadmap

Ordem escolhida para entregar valor verificável primeiro. ✅ feito · 🟡 parcial · ⏭ próximo.

1. ✅ Núcleo: context, perfis, compatibilidade, extensões, notificações, comandos.
2. ✅ Interface: toolkit, janela principal, palette, editor de HUD, toasts.
3. 🟡 World Intelligence: waypoints feitos. ⏭ Minimapa: amostrar `MapColor` dos blocos numa thread de trabalho, gerar a imagem e enviar a textura. Antes disso, verificar `DynamicTexture`/`NativeImage`/`TextureManager` no 26.4.
4. ✅ Performance Lab (menos o diagnóstico de chunks).
5. ✅ Entity Observer.
6. 🟡 Advantage: Flight, Auto Tool e Entity Awareness feitos. ⏭ Combat Lab (estatísticas locais de ataques e cooldown) e Auto Fish autorizado.
7. ⏭ Server Companion: mod Fabric de servidor em subprojeto Gradle, payloads `phantom:hello`/`phantom:capabilities`/`phantom:ability`, config por capability (ops, todos, lista) e comando `/phantom`.
8. ⏭ Accessibility: alto contraste, paletas para daltonismo (Okabe-Ito), escala da UI do PHANTOM, indicadores sonoros.
9. ⏭ Inventory Intelligence: busca com destaque de slots via ScreenEvents nas telas de container. Organização automática só com capability.
10. ⏭ Automation Studio e Visual Scripting: motor de workflows JSON no núcleo (eventos → condições → ações sem código arbitrário), depois o editor de nós.
11. Building Suite, Camera Studio, Replay Studio: exigem renderização no mundo e provavelmente mixins. Cada um precisa de verificação de API própria.
12. Integração final e empacotamento.
