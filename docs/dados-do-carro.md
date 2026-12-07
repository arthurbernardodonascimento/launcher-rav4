# Dados do carro: formato entre o leitor CAN e o launcher

Este arquivo é o acordo entre as duas partes do projeto:

- **Leitor CAN** (ESP8266 + MCP2515): lê a rede do carro e **envia** as mensagens descritas aqui.
- **Launcher** (app Android e protótipo): **recebe** essas mensagens e mostra na tela.

Quem fizer o firmware só precisa seguir este arquivo; o app não depende de como o dado foi descoberto na rede CAN.

## Transporte

| Item | Valor |
|---|---|
| Canal principal | USB serial, **115200 baud**, 8N1 |
| Canal alternativo | Wi-Fi, WebSocket em `ws://<ip-do-esp>:81/` (útil para testar no navegador da central) |
| Codificação | UTF-8 |
| Formato | Uma mensagem **JSON por linha**, terminada em `\n` |

O conteúdo das mensagens é o mesmo nos dois canais.

## Regras gerais

1. **Campo ausente = valor desconhecido.** O leitor só manda o que já foi mapeado. O launcher mostra "—" ou esconde o item, nunca inventa um valor.
2. **Estado completo a cada 1 s**, e mensagens extras assim que algo mudar (com no máximo 10 mensagens por segundo).
3. O launcher **ignora campos que não conhece**. Assim, o firmware pode ganhar campos novos sem quebrar o app.
4. Unidades fixas (tabela abaixo). Conversão para mph, °F etc. é feita **no launcher**, conforme os Ajustes.
5. Se o launcher ficar **3 s sem receber nada**, considera a conexão perdida e mostra os dados como desconhecidos.

## Mensagens

Todas têm o campo `t` (tipo).

### `ola`: ao ligar o leitor

```json
{"t":"ola","versao":1,"firmware":"0.1.0"}
```

| Campo | Descrição |
|---|---|
| `versao` | Versão deste formato. Hoje: `1`. Muda só se algum campo existente mudar de sentido. |
| `firmware` | Versão do firmware, só para exibir em Ajustes → Sobre. |

### `estado`: dados do carro

```json
{"t":"estado","ign":true,"vel":48,"rpm":1850,"cambio":"D","marcha":3,
 "lock4":false,"farol":"baixo","portas":{"mot":false,"pas":false,"te":false,"td":false,"mala":false},"capo":false,
 "freio":false,"freio_mao":false,"comb":62,"temp_motor":88,"temp_ext":24,"bateria":14.1,"ac":true}
```

| Campo | Tipo | Unidade / valores | Uso no launcher |
|---|---|---|---|
| `ign` | booleano | ignição ligada | Animação de boas-vindas ao ligar |
| `vel` | número | km/h | Velocímetro; soltura do 4WD LOCK acima de 40; modo foco |
| `rpm` | inteiro | rotações por minuto | Conta-giros na tela Veículo |
| `cambio` | texto | `"P"`, `"R"`, `"N"`, `"D"`, `"S"` | Indicador de marchas; `"R"` abre a câmera de ré |
| `marcha` | inteiro | 1 a 6 (só em D ou S) | Número ao lado da letra |
| `lock4` | booleano | 4WD LOCK ligado | Selo 4WD LOCK e bússola |
| `farol` | texto | `"off"`, `"lanterna"`, `"baixo"`, `"alto"` | Tema dia/noite e brilho noturno |
| `portas` | objeto | `mot`, `pas`, `te`, `td`, `mala` (verdadeiro = aberta) | Carro da tela Veículo e alerta de porta |
| `capo` | booleano | capô aberto | Alerta, barra inferior e desenho do carro (fora de `portas` porque vem de outro quadro CAN, 1×/s) |
| `freio` | booleano | pedal de freio pressionado | Reservado |
| `freio_mao` | booleano | freio de mão puxado | Alerta |
| `comb` | número | % do tanque (0–100) | Barra de combustível; reserva abaixo de 12% |
| `temp_motor` | número | °C | Medidor e alerta de motor quente (acima de 105) |
| `temp_ext` | número | °C | Barra inferior |
| `bateria` | número | volts | Alerta de bateria fraca (abaixo de 11,8 com motor ligado) |
| `ac` | booleano | A/C ligado | Botão A/C da barra inferior (só mostra o estado) |

Os limites de alerta (12%, 105 °C, 11,8 V) são decididos pelo launcher e podem mudar sem alterar este formato.

### `falhas`: códigos de falha

Enviada ao ligar e quando a lista mudar.

```json
{"t":"falhas","codigos":["P0171","P0420"]}
```

Lista vazia (`[]`) = nenhuma falha.

## Simulador

Enquanto o leitor não existe, o launcher usa um **simulador** que gera mensagens neste mesmo formato. As teclas do protótipo (`R`, `4`, `L`…) alteram o estado simulado. Quando o leitor real for conectado, só a fonte dos dados muda.

## Histórico

| Versão | Mudança |
|---|---|
| 1 | Primeira versão. |
| 1 | Campo novo `capo` (2026-12-07). Campo a mais não muda a versão: quem não conhece, ignora. |
