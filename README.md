# Launcher RAV4

Launcher Android sob medida para a central multimídia (1280x720, Android 8.1) de um Toyota RAV4 2013, com dados do carro lidos da rede CAN por um ESP8266.

## Estrutura

| Pasta | Conteúdo |
|---|---|
| `prototipo/` | Protótipo interativo em HTML. Abra `prototipo/index.html` no navegador. |
| `prototipo/versoes-anteriores/` | Versões antigas do protótipo, para comparação. |
| `firmware/teste-modulo/` | Teste de bancada do ESP8266 + MCP2515 (loopback, sem carro). |
| `firmware/escuta-can/` | Firmware de mapeamento: escuta a rede CAN em modo somente leitura e mostra pela serial o que muda. |
| `firmware/leitor-can/` | Firmware de uso: lê a rede (somente leitura) e envia ao launcher o JSON de `docs/dados-do-carro.md` por USB serial e Wi-Fi/WebSocket. |
| `docs/mapa-can.md` | Mapa dos IDs CAN do carro (bytes, bits, fórmulas). |
| `android/` | App launcher em Kotlin + Jetpack Compose (v0.1: tela inicial, Apps, Ajustes e simulador). |
| `docs/dados-do-carro.md` | Formato das mensagens que o leitor CAN envia ao launcher. |

## Arquitetura

```
Carro (CAN) ──► tomada OBD2 ──► divisor ──┬──► módulo CAN atual ──► central (volante, ré, Android Auto/CarPlay)
                                          └──► ESP8266 + MCP2515 (só lê) ──USB──► launcher
```

- O módulo CAN original continua cuidando do volante e da câmera de ré.
- O ESP8266 fica em **modo somente leitura** (nunca transmite na rede do carro) e entrega ao launcher: velocidade, rotação, marcha, portas, faróis, 4WD LOCK, combustível, temperatura e códigos de falha.

## Protótipo

Protótipo interativo em HTML, CSS e JavaScript puro: um único arquivo, sem dependências. Ele foi desenhado em 1024x600 (a central real tem 1280x720) e serve de referência visual e de comportamento para o app Android. Basta abrir `prototipo/index.html` no navegador; a tela se ajusta à janela.

### Telas

| Tela | O que mostra |
|---|---|
| **Início** | Velocímetro com indicador de marchas (P R N D S), selo 4WD LOCK, alertas e card de mídia. Com 4WD LOCK ligado e abaixo de 40 km/h, o velocímetro vira bússola. |
| **Mapa** | Atalhos de destino; no app real, abre o Waze ou o Google Maps. |
| **Mídia** | Player com as fontes Spotify, Bluetooth, Rádio FM, USB e YouTube Music. |
| **Telefone** | Teclado, recentes, favoritos e contatos; telas de chamada recebida e em andamento. |
| **Veículo** | RAV4 preta de lado e vista de cima, com portas que abrem. No 4WD LOCK, aparece terreno de terra, lama e poeira. |
| **Apps** | Grade de aplicativos instalados. |
| **Projeção** | Entrada para Android Auto e Apple CarPlay. |
| **Câmera de ré** | Abre sozinha ao engatar a ré. |
| **Ajustes** | Cinco seções: Tela, Som, Conexões, Veículo e Sobre (detalhes abaixo). |
| **Som** | Equalizador de 6 bandas com predefinições e controle de balanço/fader, aberto pelos Ajustes. |

### Ajustes

- **Tela:** tema, tema diurno automático pelos faróis, brilho de dia e brilho noturno separados, formato de hora 24h/12h, modo foco.
- **Som:** equalizador, volume ao ligar e opções de áudio.
- **Conexões:** celular pareado, abertura automática do Android Auto/CarPlay, leitura de mensagens, app de navegação (Waze ou Maps) e alertas de radar.
- **Veículo:** unidades (km/h ou mph, °C ou °F, km/l ou l/100 km), bússola no 4WD LOCK, botões do volante, câmera de ré e OBD2.
- **Sobre:** versão do launcher, dados do carro e da tela, verificar atualizações e restaurar padrões.

### Temas

RAV4 (padrão, escuro com azul), Rubi, Safira, Diurno (claro) e Clássico 2013 (visual brilhante das centrais da época).

### Versões

| Versão | Arquivo | Principais mudanças |
|---|---|---|
| v1 | `versoes-anteriores/prototipo-v1.html` | Primeira versão de fábrica: menu lateral, tela inicial com mapa e mídia. |
| v2 | `versoes-anteriores/prototipo-v2.html` | Visual mais moderno, adaptado a Android Auto/CarPlay e CAN. |
| v3 | `versoes-anteriores/prototipo-v3.html` | Sem mapa na tela inicial, cores branco e prata, tela de veículo mais realista. |
| v4 | `versoes-anteriores/prototipo-v4.html` (atual: `index.html`) | Telefone, Som, bússola no 4WD, tema Clássico 2013 e Ajustes completos. |

### Teclas do protótipo

As teclas simulam os sinais que, no carro, viriam da rede CAN.

| Tecla | Simula |
|---|---|
| `←` / `→` | Faixa anterior / próxima |
| `↑` / `↓` | Volume |
| `R` | Engatar ré (abre a câmera) |
| `S` / `N` | Câmbio em S (sequencial) / N |
| `L` | Faróis: alterna dia/noite (tema e brilho noturno) |
| `4` | 4WD LOCK (com menos de 40 km/h, o velocímetro vira bússola) |
| `B` | Ligar o carro (animação de boas-vindas) |
| `P` | Conectar/desconectar celular |
| `I` | Chamada recebida |
| `A` | Velocidade de estrada |
| `C` | Combustível na reserva |
| `H` | Motor quente |
| `V` | Bateria fraca |
| Clique nas portas | Abrir/fechar portas na tela Veículo |

## Uso de IA

O protótipo em HTML (`prototipo/`), incluindo todas as versões, foi feito com auxílio de IA (Claude, da Anthropic), a partir das ideias, decisões e revisões do autor.

## Autoria

Projeto de Arthur Bernardo, desenvolvido em parceria com o Claude (Anthropic).

## Compilar e instalar o app

Precisa do JDK 17+ e do Android SDK. Com a central ligada por USB e a depuração USB ativa:

```bash
cd android
./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

Use sempre o APK **release**: o chip da central é fraco e a versão de depuração fica lenta.

## Etapas

| # | Etapa | Situação |
|---|---|---|
| 1 | Protótipo da interface em HTML | 🔄 Em andamento (v4) |
| 2 | Identificar a central (chip, versão do Android) e o modelo do módulo CAN | 🔄 Central identificada: FYT/SYU, SC7731E, Android 8.1, 1280x720 |
| 3 | Montar o hardware: ESP8266 + módulo CAN MCP2515 (o ESP8266 não tem controlador CAN próprio) | ✅ Montado e testado na bancada |
| 4 | Firmware de leitura para mapear as mensagens CAN do carro | 🔄 Firmware pronto; falta testar no carro |
| 5 | App launcher em Kotlin + Jetpack Compose, a partir do protótipo | 🔄 v0.1 instalada e testada na central com o simulador |
| 6 | Firmware final integrado ao app e testes no carro | ⏳ Pendente |
