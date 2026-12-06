# Handoff: Launcher RAV4 (parte de software)

## 1. Objetivo

Criar um launcher Android com cara de original de fábrica para a central multimídia (1024x600) de um **Toyota RAV4 2013**, mostrando dados do carro lidos da rede CAN.

Esta frente cuida **só do software**: protótipo HTML, app Android (Kotlin + Jetpack Compose) e a recepção dos dados do carro. Hardware e firmware (ESP8266 + MCP2515) ficam em outra frente.

Decisões que valem para todo o projeto:
- Visual moderno, no estilo Toyota atual, com menu lateral. Branco e prata, com azul só nos detalhes.
- Tela inicial focada em velocímetro e indicador de marchas.
- O carro **não tem modos ECO/SPORT**, só o **4WD LOCK**, que solta sozinho acima de 40 km/h.
- O módulo CAN atual continua cuidando do volante e da câmera de ré. O leitor próprio **só lê** a rede, nunca transmite.
- Todo commit leva o trailer `Co-authored-by: Claude <noreply@anthropic.com>`. Só enviar ao GitHub quando o Arthur pedir.

## 2. Onde parou

- Protótipo na **v4**, já no GitHub.
- Formato dos dados entre o leitor CAN e o launcher definido em `docs/dados-do-carro.md`. Esse arquivo e a linha nova no README **ainda não foram commitados**.
- App Android ainda não começou. Também não se sabe o chip nem a versão do Android da central.

## 3. Arquivos

Repositório: `Documents\Projetos\carro-rav4\launcher-carro`, publicado em https://github.com/arthurbernardodonascimento/launcher-rav4 (público), branch `main`.

| Arquivo | O que é |
|---|---|
| `prototipo/index.html` | Protótipo atual (v4): HTML, CSS e JS num arquivo só, sem dependências |
| `prototipo/versoes-anteriores/` | Versões v1 a v4 |
| `docs/dados-do-carro.md` | Formato JSON das mensagens do leitor CAN (`ola`, `estado`, `falhas`) |
| `README.md` | Descrição, telas, teclas do protótipo e etapas |
| `android/` | App Android (vazio) |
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

1. Commitar `docs/dados-do-carro.md`, a linha nova no README e este `handoff.md`, e enviar ao GitHub se o Arthur aprovar.
2. Descobrir o chip e a versão do Android da central (em Configurações → Sobre). Isso define o `minSdk` do app.
3. Começar o app Android em `android/`:
   - tela inicial em Compose, seguindo o protótipo v4;
   - camada de dados lendo o formato de `docs/dados-do-carro.md`, com simulador.
