/*
  Teste do módulo MCP2515 com o ESP8266 (NodeMCU), na bancada, sem o carro.

  O que faz:
    1. Reinicia o MCP2515 e configura 500 kbps com cristal de 8 MHz.
    2. Coloca o módulo em modo LOOPBACK: o quadro enviado volta por dentro
       do chip e NÃO sai pelos fios CAN-H/CAN-L. Nada vai para a rede.
    3. Envia um quadro de teste a cada 1 s e confere se ele volta igual.

  Se der "OK", a comunicação SPI funciona nos dois sentidos
  (ESP -> módulo e módulo -> ESP, passando pelo divisor do SO).

  Ligações (NodeMCU):
    VCC -> VU (5 V)   GND -> G
    SCK -> D5         SI  -> D7
    SO  -> divisor 1k/2k -> D6
    CS  -> D1         INT -> solto (não usado aqui)

  Monitor serial: 115200 baud.

  NÃO ligue este teste no carro: no carro usaremos o firmware de escuta,
  que fica em modo somente leitura.
*/

#include <SPI.h>
#include <mcp2515.h>
#include <ESP8266WiFi.h>

const uint8_t PINO_CS = D1;
const CAN_CLOCK CRISTAL = MCP_8MHZ;   // cristal do módulo: 8.000 MHz
const CAN_SPEED VELOCIDADE = CAN_500KBPS;

MCP2515 mcp(PINO_CS);

uint32_t enviados = 0, ok = 0, falhas = 0;
bool iniciou = false;

const char *nomeErro(MCP2515::ERROR e) {
  switch (e) {
    case MCP2515::ERROR_OK:        return "OK";
    case MCP2515::ERROR_FAIL:      return "FALHA";
    case MCP2515::ERROR_ALLTXBUSY: return "BUFFERS DE ENVIO OCUPADOS";
    case MCP2515::ERROR_FAILINIT:  return "FALHA AO INICIAR";
    case MCP2515::ERROR_FAILTX:    return "FALHA AO ENVIAR";
    case MCP2515::ERROR_NOMSG:     return "NENHUMA MENSAGEM";
  }
  return "?";
}

bool passo(const char *descricao, MCP2515::ERROR e) {
  Serial.printf("  %-34s %s\n", descricao, nomeErro(e));
  return e == MCP2515::ERROR_OK;
}

bool iniciar() {
  Serial.println(F("\nIniciando o MCP2515..."));
  bool r = true;
  r &= passo("reset", mcp.reset());
  r &= passo("velocidade 500 kbps, cristal 8 MHz", mcp.setBitrate(VELOCIDADE, CRISTAL));
  r &= passo("modo loopback (nada sai nos fios)", mcp.setLoopbackMode());
  if (!r) {
    Serial.println(F("\n>> O módulo não respondeu. Confira:"));
    Serial.println(F("   - VCC no VU (5 V) e GND no G; LED do módulo aceso"));
    Serial.println(F("   - SCK no D5, SI no D7, CS no D1"));
    Serial.println(F("   - SO passando pelo divisor e chegando no D6"));
    Serial.println(F("   - fios firmes na protoboard"));
    Serial.println(F("   Nova tentativa em 3 s."));
  }
  return r;
}

void setup() {
  WiFi.mode(WIFI_OFF);              // Wi-Fi não é usado neste teste
  Serial.begin(115200);
  delay(300);
  Serial.println(F("\n\n=== Teste do módulo MCP2515 (loopback) ==="));
  SPI.begin();
  iniciou = iniciar();
}

void loop() {
  if (!iniciou) {
    delay(3000);
    iniciou = iniciar();
    return;
  }

  struct can_frame tx;
  tx.can_id = 0x123;
  tx.can_dlc = 8;
  for (uint8_t i = 0; i < 8; i++) tx.data[i] = (uint8_t)(enviados + i * 0x11);

  enviados++;
  MCP2515::ERROR e = mcp.sendMessage(&tx);
  if (e != MCP2515::ERROR_OK) {
    falhas++;
    Serial.printf("#%lu envio: %s\n", (unsigned long)enviados, nomeErro(e));
    delay(1000);
    return;
  }

  // espera o quadro voltar (até 50 ms)
  struct can_frame rx;
  uint32_t inicio = millis();
  e = MCP2515::ERROR_NOMSG;
  while (millis() - inicio < 50) {
    e = mcp.readMessage(&rx);
    if (e == MCP2515::ERROR_OK) break;
    yield();
  }

  bool igual = (e == MCP2515::ERROR_OK) && rx.can_id == tx.can_id &&
               rx.can_dlc == tx.can_dlc && memcmp(rx.data, tx.data, 8) == 0;
  if (igual) ok++; else falhas++;

  Serial.printf("#%lu enviado %03X:", (unsigned long)enviados, (unsigned)tx.can_id);
  for (uint8_t i = 0; i < 8; i++) Serial.printf(" %02X", tx.data[i]);
  if (e != MCP2515::ERROR_OK) {
    Serial.printf("  -> não voltou (%s)", nomeErro(e));
  } else {
    Serial.print(F("  -> voltou:"));
    for (uint8_t i = 0; i < rx.can_dlc && i < 8; i++) Serial.printf(" %02X", rx.data[i]);
  }
  Serial.printf("  %s   [ok %lu / falhas %lu]\n", igual ? "OK" : "DIFERENTE",
                (unsigned long)ok, (unsigned long)falhas);

  delay(1000);
}
