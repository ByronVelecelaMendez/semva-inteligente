/*
 * SEMVA Inteligente - Firmware del nodo ESP32 (modulo de adquisicion)
 * Responsable: Del Pezo Rodriguez Julio Jose
 *
 * Mide temperatura y humedad (DHT22) y luminosidad (BH1750) y envia las tres
 * lecturas por Wi-Fi al backend en el formato comun:
 *   [{"id_nodo":1,"id_variable":1,"valor":27.4,"fecha_hora":"2026-12-14 08:00:00"}, ...]
 * id_variable: 1 Temperatura (°C), 2 Humedad (%), 3 Luminosidad (lux).
 *
 * La hora se toma por NTP (hora de Ecuador, UTC-5). Si todavia no hay hora,
 * se envia sin fecha_hora y el backend usa la hora en que la recibe.
 *
 * Conexiones:
 *   DHT22  : VCC -> 3V3, GND -> GND, DATA -> GPIO 4 (resistencia de 10k entre DATA y 3V3)
 *   BH1750 : VCC -> 3V3, GND -> GND, SDA -> GPIO 21, SCL -> GPIO 22, ADDR sin conectar (0x23)
 *
 * Librerias (Arduino IDE > Gestor de librerias):
 *   "DHT sensor library" de Adafruit (y "Adafruit Unified Sensor")
 *   "BH1750" de Christopher Laws
 * Placa: "ESP32 Dev Module" (paquete esp32 de Espressif).
 */

#include <WiFi.h>
#include <HTTPClient.h>
#include <Wire.h>
#include <time.h>
#include <DHT.h>
#include <BH1750.h>

#include "config.h"   // copiar config.example.h como config.h

#define PIN_DHT        4
#define TIPO_DHT       DHT22
#define VAR_TEMPERATURA 1
#define VAR_HUMEDAD     2
#define VAR_LUMINOSIDAD 3

DHT dht(PIN_DHT, TIPO_DHT);
BH1750 medidorLuz;
bool hayMedidorLuz = false;
unsigned long ultimoEnvio = 0;

void conectarWiFi() {
  if (WiFi.status() == WL_CONNECTED) return;
  Serial.printf("Conectando a %s", WIFI_SSID);
  WiFi.mode(WIFI_STA);
  WiFi.begin(WIFI_SSID, WIFI_CLAVE);
  for (int i = 0; i < 40 && WiFi.status() != WL_CONNECTED; i++) {
    delay(500);
    Serial.print(".");
  }
  if (WiFi.status() == WL_CONNECTED) {
    Serial.printf("\nWi-Fi conectado, IP: %s\n", WiFi.localIP().toString().c_str());
  } else {
    Serial.println("\nNo se pudo conectar al Wi-Fi; se reintenta en el siguiente ciclo.");
  }
}

// Devuelve "yyyy-MM-dd HH:mm:ss" o "" si todavia no hay hora por NTP.
String fechaHoraActual() {
  struct tm t;
  if (!getLocalTime(&t, 100)) return "";
  char texto[20];
  strftime(texto, sizeof(texto), "%Y-%m-%d %H:%M:%S", &t);
  return String(texto);
}

void agregarLectura(String &json, int idVariable, float valor, int decimales, const String &fecha) {
  if (json.length() > 1) json += ",";
  json += "{\"id_nodo\":" + String(ID_NODO) + ",\"id_variable\":" + String(idVariable)
        + ",\"valor\":" + String(valor, decimales);
  if (fecha.length() > 0) json += ",\"fecha_hora\":\"" + fecha + "\"";
  json += "}";
}

bool enviar(const String &json) {
  HTTPClient http;
  http.begin(URL_SERVIDOR);
  http.addHeader("Content-Type", "application/json");
  http.setTimeout(5000);
  int codigo = http.POST(json);
  String respuesta = codigo > 0 ? http.getString() : http.errorToString(codigo);
  http.end();
  Serial.printf("Envio -> %d %s\n", codigo, respuesta.c_str());
  return codigo == 200;
}

void medirYEnviar() {
  float temperatura = dht.readTemperature();
  float humedad = dht.readHumidity();
  float lux = hayMedidorLuz ? medidorLuz.readLightLevel() : -1;
  String fecha = fechaHoraActual();

  String json = "[";
  if (!isnan(temperatura)) agregarLectura(json, VAR_TEMPERATURA, temperatura, 1, fecha);
  else Serial.println("DHT22: no se pudo leer la temperatura");
  if (!isnan(humedad)) agregarLectura(json, VAR_HUMEDAD, humedad, 1, fecha);
  else Serial.println("DHT22: no se pudo leer la humedad");
  if (lux >= 0) agregarLectura(json, VAR_LUMINOSIDAD, lux, 0, fecha);
  else Serial.println("BH1750: no se pudo leer la luminosidad");
  json += "]";

  Serial.printf("[%s] T=%.1f C  H=%.1f %%  L=%.0f lux\n",
                fecha.length() ? fecha.c_str() : "sin hora", temperatura, humedad, lux);
  if (json.length() <= 2) {
    Serial.println("No hay lecturas validas para enviar.");
    return;
  }
  conectarWiFi();
  if (WiFi.status() != WL_CONNECTED) return;
  for (int intento = 1; intento <= 3; intento++) {
    if (enviar(json)) return;
    delay(1000);
  }
  Serial.println("No se pudo entregar la lectura al backend (3 intentos).");
}

void setup() {
  Serial.begin(115200);
  delay(500);
  Serial.printf("\nSEMVA Inteligente - nodo %d\n", ID_NODO);

  dht.begin();
  Wire.begin();  // SDA 21, SCL 22
  hayMedidorLuz = medidorLuz.begin(BH1750::CONTINUOUS_HIGH_RES_MODE);
  if (!hayMedidorLuz) Serial.println("No se encontro el BH1750; se enviaran solo temperatura y humedad.");

  conectarWiFi();
  configTime(-5 * 3600, 0, "pool.ntp.org", "time.google.com");  // Ecuador, UTC-5
}

void loop() {
  if (ultimoEnvio == 0 || millis() - ultimoEnvio >= INTERVALO_MS) {
    ultimoEnvio = millis();
    medirYEnviar();
  }
  delay(50);
}
