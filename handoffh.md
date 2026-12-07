# Handoff: Hardware e Firmware (RAV4 2013)

## 1. Objetivo
Ler os dados do carro (marcha, farol, portas, 4WD LOCK, velocidade, rotação, combustível…) da rede CAN pela tomada OBD2 e entregar ao launcher.
- Hardware: NodeMCU (ESP8266) + módulo MCP2515/TJA1050 (cristal **8 MHz**), **somente escuta** (nunca transmite na rede do carro).
- Envio: USB serial (notebook, para mapear) e Wi-Fi/WebSocket (para testar ao vivo no protótipo dentro da central, já que o navegador do Android não lê serial).
- Depois: migrar para ESP32 + SN65HVD230 na instalação definitiva.
- Este chat cuida só de hardware e firmware; a interface fica com outro chat (`handoff.md`).

## 2. Onde parou
- Hardware **montado e testado na bancada** (2026-12-07): teste de loopback 7/7 quadros OK.
- Cabo OBD2 com fios soltos ligado ao módulo; tomada OBD do carro está livre.
- Firmware de escuta `0.1.1` **gravado na NodeMCU** e **testado no carro** (2026-12-07): rede chega, ~90 IDs com motor ligado, ~1,5% de quadros perdidos.
- **Mapeamento feito** (ver `docs/mapa-can.md`): portas, porta-malas, capô, cinto do motorista, freio de mão, pedal de freio, faróis e neblinas, câmbio P R N D S, ré, 4WD LOCK, rotação, motor ligado, ar-condicionado completo.
- Nada commitado desta sessão ainda (Arthur pediu para esperar o teste no carro).
- Linux: `arduino-cli` com core ESP8266 3.1.2 e bibliotecas `autowp-mcp2515` 1.3.1 e `mcp_can` instalados; usuário já no grupo `dialout`; placa aparece em `/dev/ttyUSB0`.

## 3. Arquivos
| Arquivo | Papel |
|---|---|
| `README.md` | Visão geral, arquitetura, etapas |
| `docs/dados-do-carro.md` | Formato JSON por linha entre leitor CAN e launcher (commitado) |
| `firmware/teste-modulo/` | Teste de bancada: MCP2515 em loopback, confere SPI. **Não usar no carro** |
| `firmware/escuta-can/` | Firmware de mapeamento, somente leitura, comandos pela serial (ver cabeçalho do `.ino`) |
| `firmware/leitor-can/` | **Firmware de envio 0.2.1**: traduz os IDs do mapa e manda o JSON do contrato (USB 115200 + Wi-Fi AP `RAV4-CAN`, WebSocket `ws://192.168.4.1:81/`). **Gravado e testado no carro (2026-12-07, chave em ON, motor desligado)**: JSON válido, campos aparecem conforme os IDs chegam. Trocar `WIFI_SENHA` antes de usar |
| `docs/mapa-can.md` | **Mapa da rede CAN**: IDs, bytes, bits e fórmulas; tabela "Para o launcher" e pendências |
| `handoff.md` | Handoff da parte de software (outra frente; não mexer) |

A pasta vazia `firmware-esp32/` foi removida; o `handoff.md` da outra frente ainda cita esse nome.

## 4. Ligações (valem hoje)
MCP2515 → NodeMCU: VCC → VU (5 V), GND → G, SCK → D5, SI → D7, SO → **divisor 1 kΩ/2 kΩ** → D6, CS → **D1**, **INT solto** (não usado; solta 5 V, se um dia ligar precisa de divisor igual ao do SO).

OBD2 → módulo (cores do cabo do Arthur):
| Fio | Pino OBD2 | Módulo |
|---|---|---|
| verde com linha branca | 6 (CAN-H) | borne H |
| verde claro | 14 (CAN-L) | borne L |
| verde liso | 5 (terra de sinal) | GND comum |
| — | 16 (+12 V) | **não ligar** (isolado) |

Jumper J1 (120 Ω) retirado. Alimentação pelo USB do notebook, de preferência na bateria.

## 5. Firmware de escuta: como usar
Monitor a 115200 baud:
```
arduino-cli monitor -p /dev/ttyUSB0 -c baudrate=115200
```
Comandos: `m` só o que muda (padrão, bytes mudados com `*`), `t` todos, `q` silêncio, `l` lista IDs, `b` marca base, `d` diferenças da base com bits, `f ID` filtra um ID, `i ID` ignora, `x N` ignora o byte N (liga/desliga a cada vez), `a` aprende ruído (5 s), `p` pausa, `z` zera.
Método: ignição ligada → `f` → `q` → `a` → `b` → mexer em uma coisa → esperar ~12 s (IDs lentos, ex.: 61C, 639) → `d`.
Para um ID conhecido: `f 620` + `m` (o modo `q` esconde tudo, inclusive o filtro). Depois de reiniciar a placa, filtros e `x` se perdem.
Para ler a lista sem a tela correr: `q` e depois `l`.
Regra: nunca chamar `setNormalMode()` com o módulo no carro (modo normal envia ACK).

## 6. O que deu errado / ressalvas
- Placa sumiu do USB uma vez (sem `/dev/ttyUSB0`); voltou ao reconectar o cabo.
- Gravar com o monitor aberto falha ("Device or resource busy"): fechar o monitor (Ctrl+C) antes.
- `x 3` digitado duas vezes desliga o filtro de byte (é liga/desliga).
- Capô: o 1º `d` foi digitado antes do quadro chegar e pareceu "sem sensor"; com `f 639` apareceu. IDs lentos precisam de espera.
- Temperatura externa: 640 e 619 pareciam candidatos, mas desceram enquanto o painel ficou em 26 °C: descartados.
- `a` pode ignorar IDs úteis que tenham contador (ex.: tensão/temperaturas podem estar entre os 14 ignorados).
- O MCP2515 só guarda 2 mensagens: com a rede cheia perde quadros (o firmware conta em "perdidos" no `l`). Para mapear serve; definitivo, ESP32.
- MCP2515 a 5 V espera ~3,5 V em SCK/SI/CS; com 3,3 V do ESP funcionou no teste, mas fica como suspeito se falhar depois.
- Modo `t` a 115200 baud não acompanha a rede cheia; usar `m` ou `f`.
- Dados de carroceria (portas, faróis) podem estar em outra rede e não chegar na tomada OBD. Só o teste no carro confirma.
- Git: reescrever histórico publicado (force push) foi bloqueado antes. Não tentar sem permissão explícita.

## 7. Próximo passo
1. **Andando** (alguém dirige): velocidade (`0B4`, `0AA`), marcha no S (`3BC` byte 4), soltura do 4WD LOCK >40 km/h (`392`), cinto do passageiro sem cinto em movimento, freio com motor ligado (`224`).
2. **Motor frio** (de manhã): `q` + `l` logo após a partida e a cada 3–4 min até o ponteiro chegar ao meio (temperatura do motor: 263/3BB; ar de admissão: 1C4 byte 2).
3. **Posto**: `l` antes e depois de abastecer (combustível). Temperatura externa: 2º ponto com o painel em outro valor.
4. Bateria: repetir ligado/desligado depois de `i` (sem ignorados).
5. Commitar firmware + `docs/mapa-can.md` + README + este arquivo (Arthur pediu commit só depois do carro).
6. **Firmware de envio** (`firmware/leitor-can`, feito): gravar, conferir o JSON no monitor e no carro. Envia `ign`, `rpm`, `cambio`, `lock4`, `farol`, `portas`, `capo`, `freio`, `freio_mao`, `ac` e `vel` (flag `ENVIAR_VEL`, falta confirmar andando). Omite `marcha`, `comb`, temperaturas, `bateria` e `falhas`. Campo some se o ID ficar 3 s sem chegar; rede parada 2 s = `ign:false`.
   No app (outra frente): falta uma `FonteDados` USB (usb-serial-for-android, CH340/CP2102, 115200) e/ou WebSocket.
7. Depois: conversor mini560/LM2596 + porta-fusível 2 A para alimentar pelo pino 16.

Commits levam o trailer `Co-authored-by: Claude <noreply@anthropic.com>`. Enviar ao GitHub só quando o Arthur pedir.
