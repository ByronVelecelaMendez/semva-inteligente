# Módulo de Adquisición de datos

Responsable: **Del Pezo Rodríguez Julio José** · Paquete `semva.adquisicion` · Firmware en `firmware/esp32/`

Entrada de ALG-01. Genera (simulador) o recibe (ESP32 por Wi-Fi) las lecturas y las
entrega al siguiente módulo en el **formato común**: `id_nodo`, `id_variable`, `valor`, `fecha_hora`
(record `semva.modelo.Lectura`).

| id_variable | Variable | Unidad |
|---|---|---|
| 1 | Temperatura | °C |
| 2 | Humedad | % |
| 3 | Luminosidad | lux |

## Clases

| Clase | Qué hace |
|---|---|
| `SimuladorSensores` | Genera temperatura, humedad y luminosidad para N nodos. Cada valor sigue una caminata aleatoria (series realistas) y, opcionalmente, valores anómalos para probar alertas. |
| `ServidorAdquisicion` | Recibe por HTTP (`POST /lecturas`) el JSON que envía el ESP32 y entrega cada lectura al destino. `GET /estado` muestra contadores. |
| `LecturaJson` | Convierte el JSON del ESP32 al formato común (sin dependencias externas). Solo revisa la forma del mensaje; rango y duplicados los valida procesamiento (ALG-01). |
| `DestinoLecturas` | Interfaz de entrega. **Procesamiento la implementa** para recibir las lecturas. |
| `DestinoConsola` / `DestinoAlmacenamiento` | Destinos de la fase 1: mostrar por consola o guardar directo con `LecturaRepositorio`. Con `--guardar` ya no se usa el segundo: se usa `DestinoProcesamiento`. |
| `DestinoProcesamiento` (paquete `procesamiento`) | Entrega cada lectura a `ProcesadorLecturas` (valida, guarda y evalúa alertas) y cuenta procesadas y rechazadas. |
| `MonitorMemoria` | Medición del plan: memoria usada durante la recepción continua. |
| `Adquisicion` | Punto de entrada con los modos `simulador`, `servidor` y `memoria`. |

### Integración con procesamiento

Con `--guardar`, `Adquisicion` entrega cada lectura a `DestinoProcesamiento`, que usa `ProcesadorLecturas`
(ALG-01): valida la variable y el rango, guarda en PostgreSQL y evalúa las alertas. Las lecturas rechazadas se
muestran por consola con su motivo.

## Ejecución (desde `backend/`)

```
# Simulador: 5 nodos, cada 3 s, 10 ciclos, solo consola
mvn compile exec:java -Dexec.mainClass=semva.adquisicion.Adquisicion -Dexec.args="simulador"

# Simulador guardando en PostgreSQL (usa db.properties), con 10 % de valores anómalos
mvn compile exec:java -Dexec.mainClass=semva.adquisicion.Adquisicion -Dexec.args="simulador --ciclos 20 --anomalias 0.1 --guardar"

# Servidor que espera al ESP32 en el puerto 8080 y guarda en la base
mvn compile exec:java -Dexec.mainClass=semva.adquisicion.Adquisicion -Dexec.args="servidor --guardar"

# Medición de memoria con 100, 1.000 y 10.000 lecturas
mvn compile exec:java -Dexec.mainClass=semva.adquisicion.Adquisicion -Dexec.args="memoria"
```

Opciones: `--nodos`, `--intervalo` (s), `--ciclos` (0 = sin fin), `--anomalias` (0 a 1), `--puerto`, `--guardar`.

Probar el servidor sin ESP32 (PowerShell):

```
Invoke-RestMethod -Method Post -Uri http://localhost:8080/lecturas -ContentType "application/json" `
  -Body '[{"id_nodo":1,"id_variable":1,"valor":27.4,"fecha_hora":"2026-12-14 08:00:00"}]'
```

En Windows, la primera vez el Firewall pregunta si permite a Java recibir conexiones: aceptar
en redes privadas, si no el ESP32 no llega a la PC.

## ESP32

Ver `firmware/esp32/semva_nodo/semva_nodo.ino`. Sensores: DHT22 (temperatura y humedad, GPIO 4)
y BH1750 (luminosidad, I2C en GPIO 21/22). Copiar `config.example.h` como `config.h` y poner la red
Wi-Fi, la IP de la PC (`ipconfig`) y el `ID_NODO`. La hora se toma por NTP (UTC-5); si no hay hora,
el backend asigna la de recepción.

## Pruebas (P-códigos para el manual)

`mvn test` ejecuta 15 pruebas del módulo, que no necesitan base de datos:

| Prueba | Qué se espera | Resultado |
|---|---|---|
| `SimuladorSensoresTest` (5) | 3 variables por nodo, sin repetir nodo + variable + fecha; valores en rango; cambios graduales; anomalías cuando se piden | Cumple |
| `LecturaJsonTest` (4) | Lee arreglo u objeto; sin fecha usa la del servidor; rechaza 14 mensajes mal formados | Cumple |
| `ServidorAdquisicionTest` (6) | Por HTTP: entrega lecturas al destino, 400 si el mensaje está mal (sin entregar nada), 405 sin POST, 500 si el destino falla, 150 lecturas de 5 nodos | Cumple |

Prueba manual con PostgreSQL: `simulador --nodos 5 --ciclos 2 --guardar` guardó 30 lecturas (10 por variable).

## Medición de memoria (modo `memoria`)

Resultado de referencia (JVM 21, Linux; repetir en la PC del grupo y anotar):

| Lecturas recibidas | Tiempo (ms) | Memoria mín (MB) | Memoria prom (MB) | Memoria máx (MB) |
|---:|---:|---:|---:|---:|
| 100 | 427 | 8.43 | 8.74 | 9.07 |
| 1.000 | 2.931 | 4.78 | 7.16 | 10.45 |
| 10.000 | 29.431 | 4.69 | 9.34 | 14.54 |

La memoria no crece con la cantidad de lecturas: el módulo no acumula lecturas, las entrega
una a una al destino.
