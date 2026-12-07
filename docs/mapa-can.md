# Mapa da rede CAN do RAV4 2013

Mapeado na tomada OBD2 (pinos 6/14), 500 kbps, com o firmware `firmware/escuta-can`.
Bytes numerados de 0 a 7; bits de 7 (mais à esquerda) a 0. Referência: opendbc (Toyota).
Com o motor ligado aparecem ~90 IDs; o módulo perde ~1,5% dos quadros (aceitável para mapear).

## Para o launcher (campos de `docs/dados-do-carro.md`)

| Campo | ID | Onde | Como ler | Situação |
|---|---|---|---|---|
| `ign` | — | — | rede ativa = ignição ligada | a definir |
| `vel` | 0B4 | bytes 5–6 | km/h = valor × 0,01 | confirmar andando |
| `rpm` | 1C4 | bytes 0–1 | rpm = (b0×256 + b1) × 0,78125 | ✅ |
| `cambio` | 3BC | byte 1 | P `20`, R `10`, N `08`, D `00`, S `02` | ✅ |
| `marcha` | 3BC | byte 4, bits 7–4 | `10` = 1ª | confirmar andando |
| `lock4` | 392 | byte 0 | `0C` = ligado, `00` = desligado | ✅ (soltura >40 km/h a testar) |
| `farol` | 622 | byte 3 | `00` off, `10` lanterna, `30` baixo, `70` alto (bits 3/2 = neblinas) | ✅ |
| `portas` | 620 | byte 5 | bit 5 mot, 4 pas, 2 te, 3 td, 1 mala | ✅ |
| `freio` | 633 | byte 1, bit 7 | `80` = pressionado | ✅ (motor desligado) |
| `freio_mao` | 620 | byte 7, bit 4 | `10` = puxado | ✅ |
| `comb` | ? | | | testar antes/depois de abastecer |
| `temp_motor` | ? | | candidatos 263 byte 4 / 3BB byte 2 | testar com motor frio |
| `temp_ext` | ? | | 640 e 619 descartados | precisa de 2º ponto |
| `bateria` | ? | | não apareceu | tentar sem ignorados |
| `ac` | 380 | byte 0, bit 7 | `80` = ligado | ✅ |

## Carroceria

| Item | ID | Byte | Bit | Valor | Observação |
|---|---|---|---|---|---|
| Porta dianteira esquerda (motorista) | 620 | 5 | 5 | `20` | confirmado 3× |
| Porta dianteira direita (passageiro) | 620 | 5 | 4 | `10` | confirmado 2× |
| Porta traseira esquerda | 620 | 5 | 2 | `04` | |
| Porta traseira direita | 620 | 5 | 3 | `08` | |
| Porta-malas | 620 | 5 | 1 | `02` | |
| Capô aberto | 639 | 2 | 1 | `02` | painel não avisa, mas o sinal existe; 639 chega 1×/s |
| Cinto do motorista solto | 620 | 7 | 6 | `40` | ligado = solto |
| Freio de mão puxado | 620 | 7 | 4 | `10` | |
| Pulso "mudou algo" | 620 / 622 / 639 | 1 | 7 | `80` | dura 1 quadro a cada mudança |
| Porta dianteira aberta (geral) | 626 | 2 | 5 e 4 | `30` | motorista ou passageiro; provável luz de cortesia |

## Luzes (ID 622, 1×/s)

| Item | Byte | Bit | Valor | Observação |
|---|---|---|---|---|
| Lanterna | 3 | 4 | `10` | fica ligado também com farol |
| Farol baixo | 3 | 5 | `20` | |
| Farol alto | 3 | 6 | `40` | |
| Neblina dianteira | 3 | 3 | `08` | |
| Neblina traseira | 3 | 2 | `04` | |
| Alavanca na posição lanterna | 2 | 6 | `40` | byte 2 = `48` |
| Alavanca na posição farol | 2 | 7 | `80` | byte 2 = `88` |

Coincide com `BODY_CONTROL_STATE` (0x620) e `LIGHT_STALK` (0x622) do opendbc.

## Motor e câmbio

| Item | ID | Byte | Valor | Observação |
|---|---|---|---|---|
| Rotação | 1C4 | 0–1 | × 0,78125 | `038D` ≈ 710 (painel ~700); `093C` ≈ 1847 (painel ~2000); 0 com motor parado; ~40×/s; byte 7 = checksum |
| Motor funcionando | 1C8 | 0 | `80` ligado, `00` parado | |
| Consumo instantâneo (provável) | 3D3 | 0–1 | caiu com o motor aquecendo (`0126 → 00E1 → 00CA → 00BC`), `0000` parado | fórmula a definir |
| Câmbio | 3BC | 1 | P `20`, R `10`, N `08`, D `00`, S `02` | opendbc `GEAR_PACKET` |
| Câmbio em D ou S | 3BC | 5 | bit 7 = `80` | |
| Marcha no modo S | 3BC | 4 | `10` = 1ª | parado não troca; confirmar andando |
| Ré engatada | 13E e 2FC | 0 | bit 6 = `40` | só em R; confirmação para a câmera |
| Marcha engatada (R ou D) | 6C0 | 2 | bit 3 = `08` | desliga em P e N |
| Câmbio (2º sinal) | 1D0 | 2 | P `09`, R `02`, N `0C`, D `10` | bytes 0–1 zeram com motor parado |
| 4WD LOCK | 392 | 0 | `0C` ligado | luz no painel acende junto |
| Pedal de freio | 633 | 1 | bit 7 = `80` | confirmado 2×; com motor ligado conferir também o 224 |
| Velocidade das 4 rodas | 0AA | 0–7 | 4×16 bits, km/h = valor × 0,01 − 67,67 | `1A6F` = 0 km/h; confirmar andando |
| Velocidade do carro | 0B4 | 5–6 | km/h = valor × 0,01 | confirmar andando |

## Ar-condicionado (completo)

| Item | ID | Byte | Valor | Observação |
|---|---|---|---|---|
| A/C ligado | 380 | 0 | bit 7 = `80` | junto: 380 byte 2 bit 5, 381 byte 1 bit 0, 38A byte 0 `08` = A/C desligado |
| Desembaçador dianteiro | 380 | 3 | bit 3 = `08` | liga junto: AUTO sai, ventilador 5, modo `00` |
| AUTO | 381 | 1 | bit 7 = `80` | 381 byte 4 bit 7 parece "manual" |
| Ventilador | 381 | 2 | `01` (mínimo) … `07` (máximo), 7 velocidades | 381 byte 5 pisca `01` ~40 ms a cada toque no botão |
| Modo de saída | 381 | 3 | `11` cabeça, `22` cabeça + pés, `33` pés, `40` pés + para-brisa, `00` para-brisa | |
| Temperatura esquerda | 382 | 0 | °C = valor × 0,5 + 15,5 (`05` = 18,0 … `21` = 32,0) | códigos: `00` = LO, `37` = HI, `39` = ar desligado |
| Temperatura direita | 382 | 1 | igual à esquerda | confirmado nas pontas com SYNC (os dois bytes juntos) |
| Recirculação | 61C | 1 | bit 7 = `80` | confirmado 3×; 61C chega a cada ~10 s ou na mudança; byte 7 = contador |
| Desembaçador traseiro | 3B0 | 0 | bit 7 = `80` | |
| Compressor (provável) | 3B0 | 5 | bit 3 = `08` | desligou junto com o A/C |
| SYNC | — | — | não aparece na rede | só copia a temperatura esquerda para a direita |

## Outros

| Item | ID | Observação |
|---|---|---|
| Código do modelo | 63C bytes 2–4, 63D | texto ASCII: `5A 53 41` = "ZSA" (RAV4 ZSA4x, 2.0) |
| Diagnóstico | 770/778, 7C6/7CE | perguntas/respostas de algum aparelho (provável módulo CAN da central); ignorar |
| Ângulo do volante | 025 | opendbc `STEER_ANGLE_SENSOR`; não testado |
| Torque do volante | 260 | opendbc `STEER_TORQUE_SENSOR`; não testado |

## A investigar

| Item | Candidatos / situação | Próximo teste |
|---|---|---|
| Temperatura do motor | 263 byte 4 e 3BB byte 2 (sobem juntos; `6D` motor desligado → `B5` quente) | `l` a cada 3–4 min a partir do motor frio |
| Temperatura do ar de admissão | 1C4 byte 2 (`21 → 2A`, continua subindo após desligar) | idem |
| Temperatura interna | 3B0 byte 1 e 380 byte 6 (caíram com o A/C, sobem sem ele) | comparar com o termômetro |
| Temperatura externa | painel 26 °C; 640 byte 5 e 619 byte 6 descartados (desceram com o painel parado) | 2º ponto com outra temperatura, sem ignorados |
| Combustível | painel quase no E | `l` antes e depois de abastecer |
| Tensão da bateria | nada caiu na proporção 14 → 12,5 V | repetir motor ligado/desligado após `i` (sem ignorados) |
| Cinto do passageiro / ocupação | parado não aparece (busca geral 2×); o alerta só vem em movimento | andando, passageiro sentado sem cinto |
| Cintos traseiros | não testados | |
| 620 byte 3 | varia sozinho (2E–7B) | sensor de luz ou tensão? |
| Códigos de falha | provavelmente só por diagnóstico (o leitor não transmite) | |

## Ruído (contadores, checksums, sensores)

025, 260, 2C1, 2C3, 63B, 44D, 4AC, 263, 3BB, 3A0: último byte costuma ser checksum ou contador.
Para filtrar no firmware: `x 3` ignora o byte 3 (útil com `f 620`).

## Histórico

- 2026-12-07: carroceria, luzes, câmbio, 4WD LOCK e freio (motor desligado); rotação, ar-condicionado completo, capô e motor ligado/desligado (motor ligado, parado).
