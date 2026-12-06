# Handoff: Hardware e Firmware (RAV4 2013)

## 1. Objetivo
Ler os dados do carro (marcha, farol, portas, 4WD LOCK, velocidade, rotação, combustível…) da rede CAN pela tomada OBD2 e entregar ao launcher.
- Hardware: ESP8266 (que o Arthur já tem) + módulo MCP2515/TJA1050, **somente escuta** (nunca transmite na rede do carro).
- Envio: USB serial (notebook, para mapear) e Wi-Fi/WebSocket (para testar ao vivo no protótipo dentro da central, já que o navegador do Android não lê serial).
- Depois: migrar para ESP32 + SN65HVD230 na instalação definitiva.

## 2. Onde parou
- Arquitetura, lista de compras e esquema de ligação definidos (só na conversa; resumidos aqui).
- Formato das mensagens definido em `docs/dados-do-carro.md`.
- **Nenhum firmware escrito ainda.** Peças ainda não compradas.
- Falta o Arthur informar: modelo da placa ESP8266 (NodeMCU ou Wemos D1 mini), se a tomada OBD está livre e o sistema operacional (cogitou Linux).

## 3. Arquivos
| Arquivo | Papel |
|---|---|
| `README.md` | Visão geral, arquitetura, etapas |
| `docs/dados-do-carro.md` | Formato JSON por linha entre leitor CAN e launcher (não commitado) |
| `handoff.md` | Handoff da parte de software (outra frente) |
| `prototipo/index.html` | Protótipo da interface (outra frente) |
| `firmware-esp32/` | Ainda não existe no repositório; criar como `firmware/` ou similar |

## 4. O que mudou (decisões)
- ESP32 → **ESP8266 + MCP2515** para começar, porque o Arthur já tem o ESP8266.
- Ligação MCP2515 → ESP8266: VCC 5V, GND, SCK D5, SI D7, SO D6 **com divisor 1 kΩ/2 kΩ** (ou 1k/2k2), CS **D1** (não D8, trava o boot), INT D2.
- OBD2: pino 6 CAN-H, 14 CAN-L, 4/5 GND, 16 +12 V (só na instalação fixa, com fusível 2 A e conversor regulado a 5,0 V antes de ligar). **Remover jumper J1** (terminação 120 Ω).
- Começar alimentando pelo USB do notebook; nunca USB e conversor ao mesmo tempo.
- Conector: cabo OBD2 macho 16 pinos com fios soltos (ou Y se a tomada estiver ocupada). Encaixar fio direto na tomada só para teste parado, longe do pino 16.
- Controle do carro (A/C, 4WD) **não** pela CAN: no futuro, relé/optoacoplador em paralelo ao botão físico. 4WD fica só como indicação.
- Softwares: Arduino IDE 2, pacote ESP8266, biblioteca MCP2515 (`mcp_can` ou `autowp-mcp2515`), SavvyCAN. Todos têm versão Linux.
- Este chat cuida de hardware e firmware; a interface fica com outro chat.

## 5. O que deu errado e por quê
- Nada de hardware falhou ainda (nada foi montado).
- Ressalva: o MCP2515 só guarda 2 mensagens, então pode perder quadros com a rede cheia. Serve para mapear; para uso definitivo, ESP32.
- Incerteza: dados de carroceria (portas, faróis, cintos) podem estar numa rede separada e não chegar na tomada OBD. Só o teste no carro confirma.
- O `handoff.md` original desta frente foi sobrescrito pela frente de software; por isso este arquivo se chama `handoffh.md`.
- Git: reescrever histórico publicado (force push) foi bloqueado antes. Não tentar sem permissão explícita.

## 6. Próximo passo
1. Comprar: módulo MCP2515 TJA1050, cabo OBD2 macho com fios soltos, resistores 1 kΩ e 2 kΩ, jumpers. Depois: conversor mini560/LM2596 e porta-fusível 2 A.
2. Instalar Arduino IDE 2 + pacote ESP8266 + biblioteca MCP2515 (no Linux: `sudo usermod -aG dialout $USER`).
3. Escrever o firmware de escuta (500 kbps, listen-only, imprime ID + bytes pela serial, destacando o que mudou) quando souber a placa e o cristal do módulo (8 ou 16 MHz).
4. Mapear no carro usando o opendbc (Toyota) como ponto de partida e o método "mexe numa coisa, vê o que muda"; registrar num `.dbc`.
5. Firmware de envio por Wi-Fi/WebSocket no formato de `docs/dados-do-carro.md`.

Commits levam o trailer `Co-authored-by: Claude <noreply@anthropic.com>`. Enviar ao GitHub só quando o Arthur pedir.
