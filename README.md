# Launcher RAV4

Launcher Android sob medida para a central multimídia (1024x600) de um Toyota RAV4 2013, com dados do carro lidos da rede CAN por um ESP32.

## Estrutura

| Pasta | Conteúdo |
|---|---|
| `prototipo/` | Protótipo interativo em HTML. Abra `prototipo/index.html` no navegador. |
| `prototipo/versoes-anteriores/` | Versões antigas do protótipo, para comparação. |
| `firmware-esp32/` | Firmware do ESP32 que escuta a rede CAN (a fazer). |
| `android/` | App launcher em Kotlin + Jetpack Compose (a fazer). |

## Arquitetura

```
Carro (CAN) ──► tomada OBD2 ──► divisor ──┬──► módulo CAN atual ──► central (volante, ré, Android Auto/CarPlay)
                                          └──► ESP32 (só escuta) ──USB──► launcher
```

- O módulo CAN original continua cuidando do volante e da câmera de ré.
- O ESP32 fica em **modo somente escuta** (nunca transmite na rede do carro) e entrega ao launcher: velocidade, rotação, marcha, portas, faróis, 4WD LOCK, combustível, temperatura e códigos de falha.

## Teclas do protótipo

`←`/`→` faixa · `↑`/`↓` volume · `R` ré · `S`/`N` câmbio · `L` faróis (dia/noite) · `4` 4WD LOCK · `B` ligar o carro · `P` celular · `A` estrada · `C` reserva · `H` motor quente · `V` bateria fraca

## Autoria

Projeto de Arthur Bernardo, desenvolvido em parceria com o Claude (Anthropic).

## Próximos passos

1. Identificar central (chip, Android) e modelo do módulo CAN.
2. Montar ESP32-S3 + SN65HVD230 + divisor OBD2 + conversor 12V→5V com fusível.
3. Firmware de escuta para mapear as mensagens CAN do carro.
4. Firmware final + app Android.
