/*
  Escuta CAN: firmware de mapeamento da rede CAN do RAV4 2013.

  Hardware: NodeMCU (ESP8266) + módulo MCP2515/TJA1050 (cristal 8 MHz).
  O MCP2515 fica em modo SOMENTE LEITURA (listen-only): não envia quadros
  nem confirmações (ACK). Nada sai do módulo para a rede do carro.

  Ligações (NodeMCU):
    VCC -> VU (5 V)   GND -> G
    SCK -> D5         SI  -> D7
    SO  -> divisor 1k/2k -> D6
    CS  -> D1         INT -> solto (não usado)
  OBD2:
    pino 6 (CAN-H) -> borne H     pino 14 (CAN-L) -> borne L
    pino 5 (terra) -> GND         pino 16 (+12 V) -> não ligar
    Jumper J1 (terminação 120 ohm) retirado.

  Monitor serial: 115200 baud. Digite os comandos e tecle Enter.

    ?        ajuda
    m        mostra só os quadros que MUDARAM (padrão); bytes mudados com *
    t        mostra TODOS os quadros (a serial não acompanha a rede cheia)
    q        silêncio: não mostra quadros, só responde aos comandos
    l        lista os IDs vistos: quantidade, intervalo e últimos dados
    b        marca a BASE (foto de todos os IDs agora)
    d        DIFERENÇAS em relação à base, com os bits de cada byte mudado
    f 3B7    mostra só o ID 3B7 (com bits);  f  sozinho tira o filtro
    i 2C1    ignora o ID 2C1 no modo m;      i  sozinho limpa a lista
    a        aprende o ruído: por 5 s, ignora tudo que mudar sozinho
    x 3      ignora o byte 3 ao procurar mudanças (todos os IDs); x limpa
    p        pausa / retoma a impressão
    z        esquece todos os IDs e recomeça

  Método "mexe numa coisa, vê o que muda":
    1. ignição ligada, nada mexendo;  2. digite a (aprende o ruído);
    3. digite b (base);  4. abra a porta, por exemplo;  5. digite d.
*/

#include <SPI.h>
#include <mcp2515.h>
#include <ESP8266WiFi.h>

#define FIRMWARE "0.1.1"

const uint8_t   PINO_CS    = D1;
const CAN_CLOCK CRISTAL    = MCP_8MHZ;
const CAN_SPEED VELOCIDADE = CAN_500KBPS;
const uint32_t  BAUD       = 115200;

const uint16_t MAX_IDS     = 200;
const uint8_t  MAX_IGNORA  = 48;

MCP2515 mcp(PINO_CS);

struct Id {
  uint32_t id;
  uint8_t  dlc;
  uint8_t  dados[8];
  uint8_t  base[8];
  uint8_t  baseDlc;      // 0xFF = sem base
  uint32_t qtd;
  uint32_t ultimoMs;
  uint32_t intervalo;    // ms, média aproximada
};

Id tabela[MAX_IDS];
uint16_t nIds = 0;
uint32_t ignorados[MAX_IGNORA];
uint8_t nIgnorados = 0;

enum Modo { MUDANCAS, TODAS, SILENCIO };
Modo modo = MUDANCAS;
bool pausado = false;
bool temFiltro = false;
uint32_t filtro = 0;
uint32_t aprendendoAte = 0;
uint8_t mascaraBytes = 0;     // bit n = ignorar byte n nas mudanças

uint32_t totalQuadros = 0, perdidos = 0, cheios = 0;
uint32_t quadrosNaJanela = 0, ultimoAviso = 0, ultimaChecagem = 0;

char linha[32];
uint8_t tamLinha = 0;

// ---------- utilidades ----------

void imprimeId(uint32_t id) {
  if (id & CAN_EFF_FLAG) Serial.printf("%08X", (unsigned)(id & CAN_EFF_MASK));
  else Serial.printf("     %03X", (unsigned)(id & CAN_SFF_MASK));
}

void imprimeTempo(uint32_t ms) {
  Serial.printf("%6lu.%03lu ", (unsigned long)(ms / 1000), (unsigned long)(ms % 1000));
}

void imprimeBits(uint8_t v) {
  for (int8_t b = 7; b >= 0; b--) Serial.print((v >> b) & 1);
}

bool ignorado(uint32_t id) {
  for (uint8_t i = 0; i < nIgnorados; i++) if (ignorados[i] == id) return true;
  return false;
}

void ignora(uint32_t id) {
  if (ignorado(id) || nIgnorados >= MAX_IGNORA) return;
  ignorados[nIgnorados++] = id;
}

Id *procura(uint32_t id) {
  for (uint16_t i = 0; i < nIds; i++) if (tabela[i].id == id) return &tabela[i];
  return nullptr;
}

// lê "3B7" ou "0x3B7"; IDs acima de 7FF viram estendidos
bool lerHex(const char *s, uint32_t &id) {
  while (*s == ' ') s++;
  if (s[0] == '0' && (s[1] == 'x' || s[1] == 'X')) s += 2;
  if (!*s) return false;
  char *fim;
  unsigned long v = strtoul(s, &fim, 16);
  if (*fim && *fim != ' ') return false;
  id = v > 0x7FF ? ((uint32_t)v | CAN_EFF_FLAG) : (uint32_t)v;
  return true;
}

// ---------- quadros ----------

void mostraQuadro(const can_frame &f, const uint8_t *anterior, bool novo) {
  bool comBits = temFiltro;
  imprimeTempo(millis());
  imprimeId(f.can_id);
  Serial.printf(" [%u]", f.can_dlc);
  for (uint8_t i = 0; i < f.can_dlc; i++) {
    bool mudou = anterior && anterior[i] != f.data[i] && !(mascaraBytes & (1 << i));
    Serial.printf(" %c%02X", mudou ? '*' : ' ', f.data[i]);
  }
  if (novo) Serial.print(F("   NOVO"));
  if (comBits) {
    Serial.print(F("   "));
    for (uint8_t i = 0; i < f.can_dlc; i++) {
      imprimeBits(f.data[i]);
      Serial.print(' ');
    }
  }
  Serial.println();
}

void processa(const can_frame &f) {
  totalQuadros++;
  quadrosNaJanela++;
  if (f.can_id & CAN_RTR_FLAG) return;   // pedidos remotos: ignora
  uint32_t id = f.can_id & (CAN_EFF_FLAG | CAN_EFF_MASK);
  uint8_t dlc = f.can_dlc > 8 ? 8 : f.can_dlc;

  Id *e = procura(id);
  bool novo = false, mudou = false;
  uint8_t anterior[8];
  uint32_t agora = millis();

  if (!e) {
    if (nIds >= MAX_IDS) { cheios++; return; }
    e = &tabela[nIds++];
    memset(e, 0, sizeof(Id));
    e->id = id;
    e->baseDlc = 0xFF;
    novo = true;
  } else {
    memcpy(anterior, e->dados, 8);
    mudou = e->dlc != dlc;
    for (uint8_t i = 0; i < dlc && !mudou; i++)
      if (!(mascaraBytes & (1 << i)) && e->dados[i] != f.data[i]) mudou = true;
    uint32_t dt = agora - e->ultimoMs;
    e->intervalo = e->intervalo ? (e->intervalo * 7 + dt) / 8 : dt;
  }
  e->dlc = dlc;
  memset(e->dados, 0, 8);
  memcpy(e->dados, f.data, dlc);
  e->qtd++;
  e->ultimoMs = agora;

  if (aprendendoAte) {
    if (mudou) ignora(id);
    return;
  }
  if (pausado || modo == SILENCIO) return;
  if (temFiltro && id != filtro) return;

  can_frame g = f;
  g.can_id = id;
  g.can_dlc = dlc;
  if (modo == TODAS || temFiltro) {
    if (modo == TODAS || mudou || novo) mostraQuadro(g, novo ? nullptr : anterior, novo);
  } else if ((novo || mudou) && !ignorado(id)) {
    mostraQuadro(g, novo ? nullptr : anterior, novo);
  }
}

// ---------- comandos ----------

void ajuda() {
  Serial.println(F(
    "\nComandos (digite e tecle Enter):\n"
    "  m  só o que muda (padrão)   t  todos os quadros   q  silêncio\n"
    "  l  lista IDs                b  marca base         d  diferenças da base\n"
    "  f ID  filtra um ID (f limpa) i ID  ignora um ID (i limpa)\n"
    "  a  aprende ruído (5 s)      p  pausa/retoma       z  esquece tudo\n"
    "  x N  ignora o byte N nas mudanças (x limpa)\n"
    "Método: a -> b -> mexa em algo no carro -> d\n"));
}

void lista() {
  Serial.printf("\n%u IDs vistos | %lu quadros | %lu perdidos (módulo cheio) | %u ignorados\n",
                nIds, (unsigned long)totalQuadros, (unsigned long)perdidos, nIgnorados);
  Serial.println(F("      ID dlc      qtd  interv  dados"));
  // ordena por ID só na impressão (seleção simples, sem mexer na tabela)
  uint32_t ultimo = 0;
  bool primeiro = true;
  for (uint16_t n = 0; n < nIds; n++) {
    Id *menor = nullptr;
    for (uint16_t i = 0; i < nIds; i++) {
      Id &e = tabela[i];
      if (!primeiro && e.id <= ultimo) continue;
      if (!menor || e.id < menor->id) menor = &e;
    }
    if (!menor) break;
    primeiro = false;
    ultimo = menor->id;
    imprimeId(menor->id);
    Serial.printf("  %u %8lu %5lums ", menor->dlc, (unsigned long)menor->qtd,
                  (unsigned long)menor->intervalo);
    for (uint8_t i = 0; i < menor->dlc; i++) Serial.printf(" %02X", menor->dados[i]);
    if (ignorado(menor->id)) Serial.print(F("   (ignorado)"));
    Serial.println();
    yield();
  }
  Serial.println();
}

void marcaBase() {
  for (uint16_t i = 0; i < nIds; i++) {
    memcpy(tabela[i].base, tabela[i].dados, 8);
    tabela[i].baseDlc = tabela[i].dlc;
  }
  Serial.printf("\nBase marcada com %u IDs. Agora mexa em algo no carro e digite d.\n\n", nIds);
}

void diferencas() {
  Serial.println(F("\nDiferenças em relação à base (ignorados ficam de fora):"));
  uint16_t achados = 0;
  for (uint16_t i = 0; i < nIds; i++) {
    Id &e = tabela[i];
    if (ignorado(e.id)) continue;
    bool semBase = e.baseDlc == 0xFF;
    bool igual = !semBase && e.baseDlc == e.dlc;
    for (uint8_t j = 0; j < e.dlc && igual; j++)
      if (!(mascaraBytes & (1 << j)) && e.base[j] != e.dados[j]) igual = false;
    if (igual) continue;
    achados++;
    imprimeId(e.id);
    if (semBase) {
      Serial.print(F("  apareceu depois da base:"));
      for (uint8_t j = 0; j < e.dlc; j++) Serial.printf(" %02X", e.dados[j]);
      Serial.println();
      continue;
    }
    Serial.print(F("  antes:"));
    for (uint8_t j = 0; j < e.baseDlc; j++) Serial.printf(" %02X", e.base[j]);
    Serial.print(F("  agora:"));
    for (uint8_t j = 0; j < e.dlc; j++) Serial.printf(" %02X", e.dados[j]);
    Serial.println();
    for (uint8_t j = 0; j < e.dlc; j++) {
      if (e.base[j] == e.dados[j] || (mascaraBytes & (1 << j))) continue;
      Serial.printf("           byte %u: ", j);
      imprimeBits(e.base[j]);
      Serial.print(F(" -> "));
      imprimeBits(e.dados[j]);
      Serial.print(F("  bits mudados:"));
      uint8_t x = e.base[j] ^ e.dados[j];
      for (int8_t b = 7; b >= 0; b--) if (x & (1 << b)) Serial.printf(" %d", b);
      Serial.println();
    }
    yield();
  }
  if (!achados) Serial.println(F("  nada mudou."));
  Serial.println();
}

void executa(char *c) {
  while (*c == ' ') c++;
  char cmd = tolower(c[0]);
  char *arg = c[0] ? c + 1 : c;
  uint32_t id;
  switch (cmd) {
    case 0: return;
    case '?': case 'h': ajuda(); break;
    case 'm': modo = MUDANCAS; Serial.println(F("\nModo: só o que muda.\n")); break;
    case 't': modo = TODAS;    Serial.println(F("\nModo: todos os quadros.\n")); break;
    case 'q': modo = SILENCIO; Serial.println(F("\nModo: silêncio.\n")); break;
    case 'p': pausado = !pausado; Serial.println(pausado ? F("\nPausado.\n") : F("\nRetomado.\n")); break;
    case 'l': lista(); break;
    case 'b': marcaBase(); break;
    case 'd': diferencas(); break;
    case 'z':
      nIds = 0; totalQuadros = 0; perdidos = 0; cheios = 0;
      Serial.println(F("\nTabela zerada.\n"));
      break;
    case 'a':
      aprendendoAte = millis() + 5000;
      Serial.println(F("\nAprendendo o ruído por 5 s: não mexa em nada no carro..."));
      break;
    case 'f':
      if (lerHex(arg, id)) {
        temFiltro = true; filtro = id;
        Serial.print(F("\nFiltro: só o ID ")); imprimeId(id); Serial.println(F(" (com bits).\n"));
      } else {
        temFiltro = false;
        Serial.println(F("\nFiltro removido.\n"));
      }
      break;
    case 'x': {
      char *a = arg; while (*a == ' ') a++;
      if (*a >= '0' && *a <= '7') {
        mascaraBytes ^= 1 << (*a - '0');
        Serial.printf("\nByte %c %s.", *a, (mascaraBytes & (1 << (*a - '0'))) ? "ignorado" : "volta a contar");
      } else {
        mascaraBytes = 0;
        Serial.print(F("\nNenhum byte ignorado."));
      }
      Serial.print(F(" Ignorando bytes:"));
      for (uint8_t b = 0; b < 8; b++) if (mascaraBytes & (1 << b)) Serial.printf(" %u", b);
      Serial.println(F("\n"));
      break;
    }
    case 'i':
      if (lerHex(arg, id)) {
        ignora(id);
        Serial.print(F("\nIgnorando ")); imprimeId(id);
        Serial.printf(" (%u na lista).\n\n", nIgnorados);
      } else {
        nIgnorados = 0;
        Serial.println(F("\nLista de ignorados limpa.\n"));
      }
      break;
    default:
      Serial.printf("\nComando desconhecido: %s  (digite ? para ajuda)\n\n", c);
  }
}

void leSerial() {
  while (Serial.available()) {
    char ch = Serial.read();
    if (ch == '\r' || ch == '\n') {
      linha[tamLinha] = 0;
      if (tamLinha) executa(linha);
      tamLinha = 0;
    } else if (tamLinha < sizeof(linha) - 1) {
      linha[tamLinha++] = ch;
    }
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
  WiFi.mode(WIFI_OFF);
  Serial.begin(BAUD);
  delay(300);
  Serial.println(F("\n\n=== Escuta CAN RAV4 " FIRMWARE " | 500 kbps | cristal 8 MHz | SOMENTE LEITURA ==="));
  SPI.begin();
  while (!iniciaCan()) {
    Serial.println(F("MCP2515 não respondeu. Confira as ligações SPI. Nova tentativa em 3 s."));
    delay(3000);
  }
  Serial.println(F("MCP2515 em modo somente leitura. Aguardando quadros..."));
  ajuda();
  ultimoAviso = millis();
}

void loop() {
  can_frame f;
  for (uint8_t n = 0; n < 16 && mcp.readMessage(&f) == MCP2515::ERROR_OK; n++) processa(f);

  uint32_t agora = millis();

  if (agora - ultimaChecagem >= 50) {
    ultimaChecagem = agora;
    uint8_t ef = mcp.getErrorFlags();
    if (ef & (MCP2515::EFLG_RX0OVR | MCP2515::EFLG_RX1OVR)) {
      perdidos++;
      mcp.clearRXnOVR();
    }
  }

  if (aprendendoAte && (int32_t)(agora - aprendendoAte) >= 0) {
    aprendendoAte = 0;
    Serial.printf("Ruído aprendido: %u IDs ignorados (mudam sozinhos). Digite b para marcar a base.\n\n",
                  nIgnorados);
  }

  if (agora - ultimoAviso >= 10000) {
    if (quadrosNaJanela == 0) {
      Serial.println(F("-- nenhum quadro em 10 s: ignição ligada? H e L trocados? cabo na tomada?"));
    }
    if (cheios) {
      Serial.printf("-- tabela cheia: %lu quadros de IDs novos descartados (digite z)\n",
                    (unsigned long)cheios);
      cheios = 0;
    }
    quadrosNaJanela = 0;
    ultimoAviso = agora;
  }

  leSerial();
}
