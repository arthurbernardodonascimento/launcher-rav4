# Handoff: Launcher RAV4 (parte de software)

## 1. Objetivo

Criar um launcher Android com cara de original de fábrica para a central multimídia (1280x720) de um **Toyota RAV4 2013**, mostrando dados do carro lidos da rede CAN.

Esta frente cuida **só do software**: protótipo HTML, app Android (Kotlin + Jetpack Compose) e a recepção dos dados do carro. Hardware e firmware (ESP8266 + MCP2515) ficam em outra frente.

Decisões que valem para todo o projeto:
- Visual moderno, no estilo Toyota atual, com menu lateral. Branco e prata, com azul só nos detalhes.
- Tela inicial focada em velocímetro e indicador de marchas.
- O carro **não tem modos ECO/SPORT**, só o **4WD LOCK**, que solta sozinho acima de 40 km/h.
- O módulo CAN atual continua cuidando do volante e da câmera de ré. O leitor próprio **só lê** a rede, nunca transmite.
- Todo commit leva o trailer `Co-authored-by: Claude <noreply@anthropic.com>`. Só enviar ao GitHub quando o Arthur pedir.

## 2. Onde parou

- Protótipo na **v4**, já no GitHub (desenhado em 1024x600).
- Central identificada por adb: FYT/SYU, chip **SC7731E** (4x Cortex-A7, 32 bits), **1,5 GB** de RAM, **Android 8.1 (API 27)**, tela **1280x720 a 160 dpi** (= 1280x720 dp). Launcher de fábrica: `com.android.launcher2`. Apps da central: `com.syu.music`, `com.syu.radio`, `com.syu.bt`, `com.syu.carlink`, `com.syu.settings`, `com.google.android.apps.maps`.
- **App Android v0.1** em `android/`, instalado e testado na central. **É a tela inicial padrão** (definido por `adb shell cmd package set-home-activity com.arthurbernardo.launcherrav4/.MainActivity`); o botão HOME volta para ele. Acesso a notificações já liberado.
  - Menu lateral (Início, Mapa, Mídia, Rádio, Telefone, Apps, Ajustes, Projeção). Mapa, Mídia, Rádio, Telefone e Projeção abrem os apps da central.
  - Início: velocímetro em Canvas, marchas P R N D S com número, selo e marca de 40 km/h do 4WD LOCK, alertas, modo foco acima de 80 km/h, cartão de mídia (botões mandam teclas de mídia; não mostra a música tocando).
  - Barra inferior: temperatura externa, A/C, portas, combustível e volume real da central.
  - Apps: grade com todos os apps instalados. Ajustes: tema Claro/Escuro, modo foco, escolher tela inicial, controles do simulador.
  - Dados: `data/Protocolo.kt` lê o formato de `docs/dados-do-carro.md`; `data/Simulador.kt` gera essas mesmas linhas; `RepositorioCarro` zera tudo após 3 s sem mensagem e, com `ign:false`, descarta os outros campos.
- **Integração com o leitor CAN (firmware `leitor-can` 0.2.0):** fonte escolhida em Ajustes → Dados do carro (padrão **USB**).
  - `data/FonteUsb.kt`: usb-serial-for-android 3.9.0 (JitPack), 115200 8N1, sem mexer em DTR/RTS, junta bytes em linhas (`JuntaLinhas`), procura a placa de novo a cada 1,5 s se o cabo sair. Plugar a NodeMCU (CH340 `0x1A86` ou CP2102 `0x10C4`, `res/xml/leitor_usb.xml`) abre o launcher e dá a permissão.
  - `data/FonteWifi.kt`: OkHttp 4.12, `ws://192.168.4.1:81/`, reconecta a cada 2 s. A central precisa estar na rede `RAV4-CAN`.
  - Barra de status: "Leitor USB", "Leitor Wi-Fi", "… · carro desligado" ou "Sem dados do carro". Ajustes mostra a situação da fonte.
  - Barra inferior só mostra o que o leitor informa (temp. externa, A/C, portas, combustível somem quando o campo não vem).
  - Velocímetro: número menor com 3 dígitos.
  - Cartão de mídia lê o player ativo pelo MediaSession (`sistema/Midia.kt`, serviço `OuvinteNotificacoes`): título, artista, capa, progresso, e os botões controlam esse player. Precisa de "Acesso a notificações" (a tela existe na central; botão em Ajustes e no cartão). Sem a permissão, volta às teclas de mídia.
  - Ajustes mostra se o Launcher RAV4 é a tela inicial padrão e se a música está liberada.
  - Tema **Automático**: faróis acesos = escuro (sem dado do farol, usa 18h–6h). Com farol aceso, o brilho cai para o valor de Ajustes (30–100%, só enquanto o launcher está na frente).
  - Tela **Veículo** (`ui/TelaVeiculo.kt`): RAV4 visto de cima com portas abrindo, conta-giros 0–7000 (faixa vermelha a partir de 6000), cartão 4WD LOCK e lista com todos os campos do leitor ("—" quando não vem).
  - **Temas** Rubi, Safira e Clássico 2013 (botões e cartões com brilho de vidro, fundo com luz laranja). Em Ajustes: "Tema" (Automático/Claro/Escuro) e "Cores especiais".
  - **Bússola no 4WD LOCK** (abaixo de 40 km/h, chave em Ajustes): a central não tem bússola magnética, então a direção vem do GPS (`sistema/Bussola.kt`), só com o carro andando. Pede a permissão de localização na primeira vez.
  - **Volume:** na FYT o volume é do módulo de áudio (MCU). O `STREAM_MUSIC` do Android fica parado (estava 0 com a central mostrando 2) e a tecla de volume do Android não muda o da central. Por isso o launcher **não tem** controle de volume; usar o volante. Controlar pelo `com.syu.ms` exigiria descobrir o protocolo da FYT.
  - **Som** (Ajustes → Som e equalizador): equalizador do Android na sessão 0 (5 faixas, predefinições; testado: as faixas mudam e o launcher fica com o controle; falta ouvir se muda o som) e atalho para `com.syu.eq` (balanço, fader, loudness e subwoofer são do módulo de áudio da FYT, sem API).
  - **Telefone**: teclado próprio que liga por `com.syu.bt` (atende `CALL`/`DIAL` de `tel:`) e atalhos para Contatos, Recentes, Favoritos e Pareamento (ações `com.syu.bt.act.ActBtContact`, `com.syu.bt`, `com.syu.bt.favrorite`, `com.syu.bt.act.ActBtPairDevices`). A FYT não expõe agenda nem estado de chamada (nada no ContactsProvider, Telecom vazio).
  - **Boas-vindas** (`ui/BoasVindas.kt`) quando a ignição liga, no máximo uma vez a cada 5 min. O simulador tem chave de ignição.
  - **Testado com a NodeMCU plugada na central (USB): funcionou.** A porta precisa estar em modo host; no modo de depuração ela vira dispositivo e a placa não aparece.

## 3. Arquivos

Repositório: `~/Documentos/carro-rav4/launcher-carro` (Linux), publicado em https://github.com/arthurbernardodonascimento/launcher-rav4 (público), branch `main`.

| Arquivo | O que é |
|---|---|
| `prototipo/index.html` | Protótipo atual (v4): HTML, CSS e JS num arquivo só, sem dependências |
| `prototipo/versoes-anteriores/` | Versões v1 a v4 |
| `docs/dados-do-carro.md` | Formato JSON das mensagens do leitor CAN (`ola`, `estado`, `falhas`) |
| `README.md` | Descrição, telas, teclas do protótipo e etapas |
| `android/` | App Android v0.1 (Kotlin + Compose, minSdk 27). Compilar: `./gradlew assembleRelease` |
| `firmware-esp32/` | Firmware (outra frente; a pasta manteve o nome antigo, mas o hardware agora é ESP8266) |

## 4. O que mudou

- **Protótipo v1 → v4:**
  - O mapa saiu da tela inicial.
  - Entraram o velocímetro com indicador de marchas, o selo 4WD LOCK e a bússola no 4WD LOCK.
  - Entraram alertas, as telas Telefone e Som, os Ajustes completos, os temas (incluindo Diurno automático e Clássico 2013) e a animação de boas-vindas.
- **Removidos a pedido:** seletor ECO/SPORT (o carro não tem), indicador de cintos, tema Liquid Glass e o protótipo da Tucson.
- **Hardware planejado:** trocado de ESP32 para ESP8266 + MCP2515, que o Arthur já tem. Isso já está no README.
- **Novo:** `docs/dados-do-carro.md`, o contrato de dados entre o firmware e o app.

## 5. O que deu errado e por quê

| Problema | Causa | Solução |
|---|---|---|
| Tela do protótipo descentralizada | Escala calculada sem centralizar | Posição absoluta com `translate(-50%,-50%)` |
| Texto branco no tema claro | `#screen` sem cor de texto definida | `color: var(--text)` no `#screen` |
| Número da marcha quebrando linha | Elemento sem flex | Trocado para flex |
| CSS e JS quebrados após edição | Strings em PowerShell gravaram `` `n `` literal no lugar de quebra de linha | Edições multilinha passaram a ser feitas pela ferramenta Edit |
| Linhas sumidas e erro com `#focustog` | Script PowerShell de substituição cortou trechos sem avisar | Trechos repostos à mão e conferidos no console |
| 4WD LOCK soltava na hora | Velocidade simulada já estava acima de 40 | Carência de 5 s (`lockAt`) e velocidade limitada com o LOCK ligado |
| `gh repo create` falhou | Git e GitHub CLI fora do PATH | Adicionar `C:\Program Files\Git\cmd` e `C:\Program Files\GitHub CLI` ao PATH da sessão |
| Commit inicial sem co-autor | Reescrever histórico publicado (force push) foi bloqueado | Commit novo com o trailer. Não tentar force push sem autorização explícita |
| Liquid Glass ainda aparecendo | Página antiga aberta no navegador | Recarregar a página |

## 6. Próximo passo

1. Arthur usar a v0.1 no carro e dizer o que ajustar (tamanhos, cores, o que falta na tela inicial).
2. Conferir a música no cartão com algo tocando (Spotify, Música da FYT, Bluetooth) e o HOME do volante.
3. Testar no carro andando (o leitor USB já funciona na central).
4. Chamada recebida em cima da tela: investigar com uma ligação de verdade (logcat, broadcasts de `com.syu.ms`/`com.syu.bt`, notificações) como a FYT avisa a chamada.
5. Conferir na central: bússola andando (liberar a permissão de localização), se o equalizador muda o som de verdade e se o teclado completa uma ligação. Temas, Telefone e Som já foram vistos na tela.
6. Ajustar o protótipo para 1280x720.
