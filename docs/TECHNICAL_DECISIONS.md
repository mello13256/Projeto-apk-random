# Decisões técnicas

1. **Núcleo sem Minecraft** (`src/main`).
   - Toda a lógica fica no núcleo: módulos, permissões, perfis, UI, HUD, waypoints e performance.
   - Só o `src/client` importa Minecraft ou Fabric.
   - Consequência: 104 testes rodam sem o jogo, e um drop novo do Minecraft afeta só a camada cliente.
2. **UI própria sobre um `Canvas`.**
   - Widgets, layout, foco e input são Java puro.
   - O cliente implementa `Canvas` sobre o `GuiGraphicsExtractor` e mapeia `KeyEvent`/`MouseButtonEvent` (assinaturas conferidas via javap).
3. **APIs conferidas por javap no CI.**
   - O workflow `api-dump.yml` imprime assinaturas reais do jar do Minecraft 26.4 que o Loom resolve.
   - Nenhum método é usado sem passar por essa verificação ou por uma compilação real no CI.
4. **Sem mixins até agora.** Tudo usa APIs públicas do Fabric API e do jogo, o que reduz quebras entre versões.
5. **Autorização.**
   - Singleplayer concede todas as capabilities declaradas, porque o jogador é dono do mundo (desligável em Settings).
   - Multiplayer não concede nada, inclusive em servidores "privados" ou LAN, até o Server Companion confirmar.
   - Grants nunca vêm do arquivo de config e são revogados ao sair do mundo.
6. **Flight é aplicado pelo servidor.** Em singleplayer, a habilidade `mayfly` é alterada no servidor integrado (na thread dele). O cliente nunca simula voo; em multiplayer o pedido é recusado sem o Companion.
7. **Perfis são snapshots completos da configuração.**
   - Usam o mesmo formato e o mesmo código do export/import.
   - As posições do HUD são settings ocultas dos módulos, então entram automaticamente em cada perfil.
8. **Extensões não têm sandbox.**
   - O Java 24 removeu o SecurityManager, então um mod Java não pode ser isolado.
   - O PHANTOM oferece consentimento (aprovação por versão), limita a API por permissões declaradas e exige namespace nos módulos.
   - A documentação diz isso explicitamente.
9. **Entity Observer usa só o que o cliente já tem** (`entitiesForRendering`). Listar entidades atrás de paredes é tratado como vantagem e exige a capability `phantom.entities.through_walls`.
10. **Performance.**
    - Registro de frames sem alocação (ring buffer).
    - Estatísticas recalculadas no máximo 4 vezes por segundo.
    - Scan de entidades a 5 Hz.
    - Biome só é recalculado quando o bloco muda.
    - Profiling com duas chamadas a `nanoTime` por seção.
11. **Build via GitHub Actions.**
    - O ambiente de desenvolvimento não acessa os servidores do Fabric e da Mojang.
    - O CI compila com JDK 25 e Loom 1.19.7.
    - Os testes do núcleo também rodam localmente via `verification/core-harness`.
