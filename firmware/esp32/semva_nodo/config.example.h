// Copia este archivo como "config.h" (en la misma carpeta) y escribe tus datos.
// config.h NO se sube a Git: contiene la clave del Wi-Fi.
#pragma once

// Red Wi-Fi (el ESP32 solo funciona en 2.4 GHz)
#define WIFI_SSID      "NOMBRE_DE_TU_RED"
#define WIFI_CLAVE     "CLAVE_DE_TU_RED"

// Direccion del backend: IP de la PC donde corre
//   mvn compile exec:java -Dexec.mainClass=semva.adquisicion.Adquisicion -Dexec.args="servidor --guardar"
// (en Windows se ve con el comando ipconfig, "Direccion IPv4")
#define URL_SERVIDOR   "http://192.168.1.100:8080/lecturas"

// Numero de este nodo (id_nodo de la tabla NODO: 1 a 5)
#define ID_NODO        1

// Cada cuanto se mide y se envia (milisegundos)
#define INTERVALO_MS   10000
