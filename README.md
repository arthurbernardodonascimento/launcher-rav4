# Launcher RAV4

Launcher Android sob medida para a central multimídia (1024x600) de um Toyota RAV4 2013, com dados do carro lidos da rede CAN por um ESP8266.

## Estrutura

| Pasta | Conteúdo |
|---|---|
| `prototipo/` | Protótipo interativo em HTML. Abra `prototipo/index.html` no navegador. |
| `prototipo/versoes-anteriores/` | Versões antigas do protótipo, para comparação. |
| `firmware-esp32/` | Firmware do ESP8266 que escuta a rede CAN (a fazer). A pasta manteve o nome antigo. |
| `android/` | App launcher em Kotlin + Jetpack Compose (a fazer). |

## Arquitetura

```
Carro (CAN) ──► tomada OBD2 ──► divisor ──┬──► módulo CAN atual ──► central (volante, ré, Android Auto/CarPlay)
                                          └──► ESP8266 + MCP2515 (só escuta) ──USB──► launcher
```

- O módulo CAN original continua cuidando do volante e da câmera de ré.
- O ESP8266 fica em **modo somente leitura** (nunca transmite na rede do carro) e entrega ao launcher: velocidade, rotação, marcha, portas, faróis, 4WD LOCK, combustível, temperatura e códigos de falha.

## Teclas do protótipo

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

## Próximos passos

1. Identificar central (chip, Android) e modelo do módulo CAN.
2. Montar ESP8266 + módulo CAN MCP2515 (o ESP8266 não tem controlador CAN próprio) + divisor OBD2 + conversor 12V→5V com fusível.
3. Firmware de escuta para mapear as mensagens CAN do carro.
4. Firmware final + app Android.
