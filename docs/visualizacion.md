# Módulo de Visualización (Mike Neiman Tomalá Tumbaco)

Ventana de escritorio (Java Swing, sin librerías nuevas; los gráficos se dibujan con Java2D) con el menú
principal del Manual: **registrar, umbral, consultar, reporte, dashboard y salir**.

## Cómo ejecutarlo (desde la carpeta `backend/`)

```
mvn compile exec:java "-Dexec.mainClass=semva.visualizacion.Visualizacion"
```

Datos de demostración (opcional): `mvn compile exec:java "-Dexec.mainClass=semva.visualizacion.CargarDatosDemo"`
Mediciones de tiempo: `mvn compile exec:java "-Dexec.mainClass=semva.visualizacion.MedirTiempos" "-Dexec.args=--repeticiones 5"`

## Pantallas

| Opción del menú | Clase | Qué hace |
|---|---|---|
| Registrar lectura | `ui/PanelRegistrar` + `RegistroLectura` | Guarda una lectura manual y avisa si genera alerta |
| Configurar umbral | `ui/PanelUmbral` | Mínimo y máximo de cada variable (mínimo < máximo) |
| Consultar lecturas (C-01) | `ui/PanelConsulta` | Tabla por período, variable y nodo; exporta CSV; muestra tiempo de carga |
| Reporte (R-01) | `ui/PanelReporte` + `ReporteR01` | Por variable: lecturas, mínimo, promedio, máximo y alertas; exporta CSV |
| Dashboard | `ui/PanelDashboard` + `DatosDashboard` | RD-01 a RD-05 y un resumen con el tiempo de carga |
| Salir | `ui/VentanaPrincipal` | Pide confirmación y cierra |

Gráficos (`ui/Grafico*.java`): RD-01 barras (promedio por nodo), RD-02 líneas (promedio por hora, una línea por
nodo), RD-03 circular (alertas por variable), RD-04 histograma (10 intervalos), RD-05 dispersión (dos variables
elegibles, por defecto Temperatura vs Humedad). Al pasar el mouse sobre un dato se ve su valor exacto. Si el
período no tiene datos, cada gráfico muestra un mensaje en vez de fallar.

## Lo que usa de los otros módulos

`LecturaRepositorio.consultar`, `AlertaRepositorio.contarPorVariable` y `listar`, `UmbralRepositorio`,
`VariableRepositorio`, `ExportadorCsv`, `ServicioAlertas`. Solo lee, salvo registrar lectura y guardar umbral.

## Piezas provisionales (reemplazar cuando se integren los módulos de Dave)

* `Calculos.java` calcula mínimo/máximo/promedio, conteos, serie por hora y frecuencias por intervalos. Son los
  algoritmos ALG-05 y ALG-06 de procesamiento; cuando estén en `develop`, `ServicioVisualizacion` debe llamarlos.
* `RegistroLectura.java` valida y guarda la lectura manual. Debe reemplazarse por el algoritmo ALG-01.

## Supuestos (sin el Manual de Análisis y Diseño a la vista)

Los bocetos de C-01 y R-01 y los datos exactos de RD-01..RD-05 salen del Manual. Se tomaron las definiciones de
arriba; si el Manual dice otra cosa, se cambia solo `PanelConsulta`, `PanelReporte` o `PanelDashboard`.
La forma de la interfaz (ventana) debe confirmarse con el grupo antes de entregar.

## Datos para el Manual de Mantenimiento

* **Qué cambió:** paquete `semva.visualizacion` (lógica) y `semva.visualizacion.ui` (ventana y gráficos);
  pruebas en `src/test/java/semva/visualizacion`. No se modificó ningún archivo de otros módulos.
* **Cómo se probó:** pruebas automáticas (cálculos, fechas, reporte, gráficos pintados en memoria y contra
  PostgreSQL en `semva_test`), más una prueba manual de cada pantalla con 1455 lecturas y 40 alertas.
* **Medición de tiempos** (`MedirTiempos`, 5 repeticiones tras calentamiento, 1455 lecturas, PostgreSQL local):
  ver la tabla que imprime el programa; en la máquina de desarrollo, consulta ≈ 30 ms, reporte ≈ 70-90 ms,
  dashboard ≈ 40-50 ms. Los tiempos dependen del equipo: repetir la medición en el computador de Mike.
* **Limitaciones:** el período corto y largo se cuentan hacia atrás desde la última lectura guardada; los
  nombres de variables y nodos se leen de la base de datos.
