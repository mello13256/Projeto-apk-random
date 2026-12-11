# Estado do projeto — 11/12/2026

**Versão:** 0.3.0-alpha. **Alvo:** Minecraft 26.4, Fabric Loader 0.20.1, Fabric API 0.169.3+26.4, Java 25.

## Funcionando (compilado contra o 26.4 real e testado)

- **Núcleo completo:** módulos, eventos, serviços, config com recuperação, permissões, contexto, perfis automáticos, compatibilidade, extensões, notificações, comandos.
- **Interface própria:**
  - dashboard
  - módulos em cards com busca, filtros, favoritos e gaveta de configurações
  - perfis, mundo/waypoints, performance, extensões, configurações
  - command palette e editor de HUD com snapping
- **HUD:** Essentials (FPS, ping, XYZ, direção, biome, memória), toasts, gráfico de frame time, waypoints, Entity Observer.
- **Advantage:** Authorized Flight, Auto Tool, Entity Awareness. Em multiplayer funcionam via Companion, conforme a política do dono do servidor.
- **Server Companion:** handshake, política por capability, voo aplicado pelo servidor e comandos de admin.
- **Accessibility:** alto contraste, modos para daltonismo, movimento reduzido.
- **Automation Studio:** motor de workflows, editor de nós, log de execução, execução pela palette.

## Verificado no jogo

Só a versão 0.1.x: carregamento, núcleo iniciando, entrada em servidor, e o crash da ClickGUI (corrigido). **Nada da 0.2.0 nem da 0.3.0 foi verificado no jogo ainda.**

## Fraquezas conhecidas

- A UI nunca foi vista no jogo: tamanhos e cores podem precisar de ajuste na escala de GUI 4 (480×270).
- Frame time é medido pela extração do HUD; com o HUD escondido (F1), o intervalo vira uma "travada" falsa.
- Os testes de integração com o Minecraft dependem do teste manual (não há testes automatizados no jogo).

## Bloqueios externos

- O ambiente de desenvolvimento não alcança os servidores do Fabric e da Mojang. A compilação e o jar vêm do GitHub Actions.
- Verificar no jogo depende de você rodar o checklist.
