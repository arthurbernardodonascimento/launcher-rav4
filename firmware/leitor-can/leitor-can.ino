/*
  Leitor CAN: firmware de envio para o launcher (RAV4 2013).

  Lê a rede CAN em modo SOMENTE LEITURA (listen-only: não envia quadros nem ACK),
  traduz os IDs mapeados em docs/mapa-can.md e envia o JSON de
  docs/dados-do-carro.md (versão 1), uma mensagem por linha:
    - USB serial, 115200 baud (canal principal);
    - Wi-Fi: rede própria do ESP + WebSocket em ws://192.168.4.1:81/ (opcional).

  Regras do contrato seguidas aqui:
    - campo ausente = desconhecido: só envia o que foi mapeado E chegou há pouco;
    - estado completo a cada 1 s e extra quando algo muda (máx. 10 por segundo);
    - sem "falhas": o leitor não pode pedir diagnóstico (só escuta).

  Hardware e ligações: iguais ao firmware/escuta-can (NodeMCU, MCP2515 8 MHz,
  CS = D1, INT solto, OBD2 6/14/5, J1 retirado).
*/

#include <SPI.h>
#include <mcp2515.h>
#include <ESP8266WiFi.h>
#include <WebSocketsServer.h>

#define FIRMWARE "0.2.1"

// ---------- configuração ----------
const uint8_t   PINO_CS    = D1;
const CAN_CLOCK CRISTAL    = MCP_8MHZ;
const CAN_SPEED VELOCIDADE = CAN_500KBPS;
const uint32_t  BAUD       = 115200;

const bool  WIFI_ATIVO = true;
const char *WIFI_NOME  = "RAV4-CAN";
const char *WIFI_SENHA = "troque-esta-senha";   // mínimo 8 caracteres; troque antes de usar
const uint16_t WS_PORTA = 81;

// Velocidade (0B4) ainda não foi conferida andando; deixe true para testar.
const bool ENVIAR_VEL = true;

const uint32_t VALIDADE_MS   = 3000;  // dado mais velho que isso vira "desconhecido"
const uint32_t REDE_PARADA_MS = 2000; // sem nenhum quadro = ignição desligada
const uint32_t PERIODO_MS    = 1000;  // estado completo
const uint32_t MIN_ENTRE_MS  = 100;   // no máximo 10 mensagens por segundo

// ---------- estado lido da rede ----------
struct Campo { uint32_t quando = 0; bool tem = false; };

Campo cRpm, cVel, cCambio, cLock4, cFarol, cPortas, cCapo, cFreio, cFreioMao, cAc;
uint16_t rpm = 0;
float vel = 0;
char cambio = 'P';
bool lock4 = false, freio = false, freioMao = false, ac = false;
const char *farol = "off";
bool pMot = false, pPas = false, pTe = false, pTd = false, pMala = false;
bool capo = false;

uint32_t ultimoQuadro = 0;
uint32_t ultimoEnvio = 0, ultimoCompleto = 0;
String ultimoJson;

MCP2515 mcp(PINO_CS);
WebSocketsServer ws(WS_PORTA);

// ---------- tradução dos IDs (docs/mapa-can.md) ----------

void marca(Campo &c, uint32_t agora) { c.tem = true; c.quando = agora; }

void traduz(const can_frame &f, uint32_t agora) {
  if (f.can_id & (CAN_EFF_FLAG | CAN_RTR_FLAG)) return;
  const uint8_t *d = f.data;
  switch (f.can_id) {
    case 0x1C4:   // rotação: (b0*256 + b1) * 0,78125
      if (f.can_dlc >= 2) { rpm = (uint16_t)(((d[0] << 8) | d[1]) * 0.78125f + 0.5f); marca(cRpm, agora); }
      break;
    case 0x0B4:   // velocidade: bytes 5-6 * 0,01 km/h
      if (ENVIAR_VEL && f.can_dlc >= 7) { vel = ((d[5] << 8) | d[6]) * 0.01f; marca(cVel, agora); }
      break;
    case 0x3BC: { // câmbio: byte 1
      if (f.can_dlc < 2) break;
      char c = 0;
      switch (d[1]) {
        case 0x20: c = 'P'; break;
        case 0x10: c = 'R'; break;
        case 0x08: c = 'N'; break;
        case 0x00: c = 'D'; break;
        case 0x02: c = 'S'; break;
      }
      if (c) { cambio = c; marca(cCambio, agora); }
      break;
    }
    case 0x392:   // 4WD LOCK: byte 0 = 0C ligado
      if (f.can_dlc >= 1) { lock4 = (d[0] & 0x0C) != 0; marca(cLock4, agora); }
      break;
    case 0x622:   // luzes: byte 3 (bit 6 alto, 5 baixo, 4 lanterna)
      if (f.can_dlc >= 4) {
        uint8_t b = d[3];
        farol = (b & 0x40) ? "alto" : (b & 0x20) ? "baixo" : (b & 0x10) ? "lanterna" : "off";
        marca(cFarol, agora);
      }
      break;
    case 0x620:   // portas: byte 5; freio de mão: byte 7 bit 4
      if (f.can_dlc >= 8) {
        uint8_t b = d[5];
        pMot = b & 0x20; pPas = b & 0x10; pTd = b & 0x08; pTe = b & 0x04; pMala = b & 0x02;
        marca(cPortas, agora);
        freioMao = d[7] & 0x10;
        marca(cFreioMao, agora);
      }
      break;
    case 0x639:   // capô aberto: byte 2 bit 1 (chega 1x/s)
      if (f.can_dlc >= 3) { capo = d[2] & 0x02; marca(cCapo, agora); }
      break;
    case 0x633:   // pedal de freio: byte 1 bit 7
      if (f.can_dlc >= 2) { freio = d[1] & 0x80; marca(cFreio, agora); }
      break;
    case 0x380:   // A/C: byte 0 bit 7
      if (f.can_dlc >= 1) { ac = d[0] & 0x80; marca(cAc, agora); }
      break;
  }
}

// ---------- JSON ----------

bool valido(const Campo &c, uint32_t agora) { return c.tem && agora - c.quando <= VALIDADE_MS; }

const char *bo(bool v) { return v ? "true" : "false"; }

String montaEstado(uint32_t agora) {
  bool ign = ultimoQuadro && agora - ultimoQuadro <= REDE_PARADA_MS;
  String s;
  s.reserve(320);
  s = F("{\"t\":\"estado\",\"ign\":");
  s += bo(ign);
  if (ign) {
    if (valido(cVel, agora))    { s += F(",\"vel\":"); s += String(vel, 1); }
    if (valido(cRpm, agora))    { s += F(",\"rpm\":"); s += rpm; }
    if (valido(cCambio, agora)) { s += F(",\"cambio\":\""); s += cambio; s += '"'; }
    if (valido(cLock4, agora))  { s += F(",\"lock4\":"); s += bo(lock4); }
    if (valido(cFarol, agora))  { s += F(",\"farol\":\""); s += farol; s += '"'; }
    if (valido(cPortas, agora)) {
      s += F(",\"portas\":{\"mot\":"); s += bo(pMot);
      s += F(",\"pas\":");  s += bo(pPas);
      s += F(",\"te\":");   s += bo(pTe);
      s += F(",\"td\":");   s += bo(pTd);
      s += F(",\"mala\":"); s += bo(pMala);
      s += '}';
    }
    if (valido(cCapo, agora))     { s += F(",\"capo\":"); s += bo(capo); }
    if (valido(cFreio, agora))    { s += F(",\"freio\":"); s += bo(freio); }
    if (valido(cFreioMao, agora)) { s += F(",\"freio_mao\":"); s += bo(freioMao); }
    if (valido(cAc, agora))       { s += F(",\"ac\":"); s += bo(ac); }
  }
  s += '}';
  return s;
}

void envia(const String &linha) {
  Serial.print(linha);
  Serial.print('\n');
  if (WIFI_ATIVO) {
    String copia = linha;     // broadcastTXT pede referência não constante
    ws.broadcastTXT(copia);
  }
}

String ola() {
  return String(F("{\"t\":\"ola\",\"versao\":1,\"firmware\":\"" FIRMWARE "\"}"));
}

void eventoWs(uint8_t num, WStype_t tipo, uint8_t *, size_t) {
  if (tipo == WStype_CONNECTED) {
    String s = ola();
    ws.sendTXT(num, s);
    ultimoJson = "";          // força um estado completo logo em seguida
  }
}

// ---------- início ----------

bool iniciaCan() {
  if (mcp.reset() != MCP2515::ERROR_OK) return false;
  if (mcp.setBitrate(VELOCIDADE, CRISTAL) != MCP2515::ERROR_OK) return false;
  // NUNCA usar setNormalMode() no carro: no modo normal o chip envia ACK.
  return mcp.setListenOnlyMode() == MCP2515::ERROR_OK;
}

void setup() {
  Serial.begin(BAUD);
  delay(200);
  Serial.print('\n');

  if (WIFI_ATIVO) {
    WiFi.mode(WIFI_AP);
    WiFi.softAP(WIFI_NOME, WIFI_SENHA);
    ws.begin();
    ws.onEvent(eventoWs);
  } else {
    WiFi.mode(WIFI_OFF);
  }

  SPI.begin();
  while (!iniciaCan()) delay(1000);   // sem texto na serial: só JSON sai por ela

  envia(ola());
}

void loop() {
  uint32_t agora = millis();

  can_frame f;
  for (uint8_t n = 0; n < 16 && mcp.readMessage(&f) == MCP2515::ERROR_OK; n++) {
    ultimoQuadro = agora;
    traduz(f, agora);
  }
  if (mcp.getErrorFlags() & (MCP2515::EFLG_RX0OVR | MCP2515::EFLG_RX1OVR)) mcp.clearRXnOVR();

  if (WIFI_ATIVO) ws.loop();

  if (agora - ultimoEnvio >= MIN_ENTRE_MS) {
    String atual = montaEstado(agora);
    bool mudou = atual != ultimoJson;
    if (mudou || agora - ultimoCompleto >= PERIODO_MS) {
      envia(atual);
      ultimoJson = atual;
      ultimoEnvio = agora;
      ultimoCompleto = agora;
    }
  }
}
