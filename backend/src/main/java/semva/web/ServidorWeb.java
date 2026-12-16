package semva.web;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import semva.almacenamiento.AlmacenamientoException;
import semva.almacenamiento.BaseDatos;
import semva.almacenamiento.Conexion;
import semva.almacenamiento.UsuarioRepositorio;
import semva.modelo.Lectura;
import semva.modelo.Nodo;
import semva.modelo.Rol;
import semva.modelo.Usuario;
import semva.modelo.Variable;
import semva.visualizacion.Calculos;
import semva.visualizacion.DatosDashboard;
import semva.visualizacion.Fechas;
import semva.visualizacion.FiltroConsulta;
import semva.visualizacion.RegistroLectura;
import semva.visualizacion.ReporteR01;
import semva.visualizacion.ResultadoRegistro;
import semva.visualizacion.ServicioVisualizacion;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

/**
 * Versión web de SEMVA Inteligente. Sirve la página (carpeta resources/web) y una API JSON sobre los
 * mismos servicios que usa la aplicación de escritorio. Solo usa el JDK (com.sun.net.httpserver).
 *
 * Seguridad: escucha solo en localhost; sesión en cookie HttpOnly + SameSite=Strict; contraseñas con
 * PBKDF2 (UsuarioRepositorio); bloqueo de 5 minutos tras 5 intentos fallidos; permisos por rol
 * revisados en el servidor (no solo ocultos en la página).
 *
 * Ejecutar desde backend/:  mvn compile exec:java "-Dexec.mainClass=semva.web.ServidorWeb"
 */
public final class ServidorWeb {

    private static final String COOKIE = "SEMVA_SESION";
    private static final long INACTIVIDAD_MS = 30L * 60_000;
    private static final int MAX_INTENTOS = 5;
    private static final long BLOQUEO_MS = 5L * 60_000;
    private static final int MAX_FILAS = 5000;

    private record Sesion(Usuario usuario, long[] ultimoUso) { }

    private static final class Intentos {
        int fallos;
        long bloqueadoHasta;
    }

    private final ServicioVisualizacion servicio;
    private final RegistroLectura registro;
    private final UsuarioRepositorio usuarios;
    private final int puerto;
    private final SecureRandom azar = new SecureRandom();
    private final Map<String, Sesion> sesiones = new ConcurrentHashMap<>();
    private final Map<String, Intentos> intentos = new ConcurrentHashMap<>();

    public ServidorWeb(Conexion conexion, int puerto) {
        this(new ServicioVisualizacion(conexion), new RegistroLectura(conexion), new UsuarioRepositorio(conexion), puerto);
    }

    /** Para pruebas: permite darle servicios ya armados. */
    ServidorWeb(ServicioVisualizacion servicio, RegistroLectura registro, UsuarioRepositorio usuarios, int puerto) {
        this.servicio = servicio;
        this.registro = registro;
        this.usuarios = usuarios;
        this.puerto = puerto;
    }

    public static void main(String[] args) throws IOException {
        int puerto = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        Conexion conexion;
        try {
            conexion = Conexion.desdeConfiguracion();
            new BaseDatos(conexion).inicializar();
        } catch (RuntimeException e) {
            System.err.println("No se pudo conectar con la base de datos. Revise que PostgreSQL esté encendido y "
                    + "que backend/db.properties tenga la clave correcta.\nDetalle: " + e.getMessage());
            System.exit(1);
            return;
        }
        new ServidorWeb(conexion, puerto).iniciar();
    }

    public HttpServer iniciar() throws IOException {
        HttpServer http = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), puerto), 0);
        http.createContext("/", this::atender);
        http.setExecutor(Executors.newFixedThreadPool(8));
        http.start();
        System.out.println("SEMVA Inteligente (web) listo: abra http://localhost:" + puerto + " en el navegador");
        System.out.println("Para detener el servidor presione Ctrl+C");
        return http;
    }

    // ------------------------------------------------------------------ enrutador

    private void atender(HttpExchange ex) throws IOException {
        try {
            String ruta = ex.getRequestURI().getPath();
            String metodo = ex.getRequestMethod();
            if (!ruta.startsWith("/api/")) {
                if (!"GET".equals(metodo) && !"HEAD".equals(metodo)) {
                    texto(ex, 405, "Método no permitido");
                    return;
                }
                estatico(ex, ruta);
                return;
            }
            if ("POST".equals(metodo) && ex.getRequestHeaders().getFirst("X-Requested-With") == null) {
                error(ex, 403, "Solicitud no permitida");
                return;
            }
            Map<String, String> q = "POST".equals(metodo) ? formulario(ex) : consulta(ex.getRequestURI().getRawQuery());
            switch (metodo + " " + ruta) {
                case "POST /api/login" -> login(ex, q);
                case "POST /api/logout" -> logout(ex);
                default -> {
                    Usuario u = usuarioActual(ex);
                    if (u == null) {
                        error(ex, 401, "Inicie sesión para continuar");
                        return;
                    }
                    rutaProtegida(ex, metodo + " " + ruta, q, u);
                }
            }
        } catch (IllegalArgumentException e) {
            error(ex, 400, e.getMessage());
        } catch (AlmacenamientoException e) {
            System.err.println("Error de base de datos: " + e.getMessage());
            error(ex, 500, "No se pudo completar la operación con la base de datos");
        } catch (RuntimeException e) {
            e.printStackTrace();
            error(ex, 500, "Error interno del servidor");
        } finally {
            ex.close();
        }
    }

    private void rutaProtegida(HttpExchange ex, String clave, Map<String, String> q, Usuario u) throws IOException {
        if (clave.contains(" /api/usuarios") && !u.rol().puedeGestionarUsuarios()) {
            error(ex, 403, "Tu rol (" + u.rol().nombre() + ") no puede gestionar usuarios");
            return;
        }
        switch (clave) {
            case "GET /api/sesion" -> json(ex, 200, Map.of("usuario", usuario(u)));
            case "GET /api/catalogos" -> json(ex, 200, catalogos());
            case "GET /api/resumen" -> json(ex, 200, resumen());
            case "GET /api/lecturas" -> lecturas(ex, q);
            case "GET /api/lecturas.csv" -> lecturasCsv(ex, q);
            case "GET /api/reporte" -> json(ex, 200, reporte(q));
            case "GET /api/reporte.csv" -> archivo(ex, "reporte_R01.csv", reporteObjeto(q).aCsv().getBytes(StandardCharsets.UTF_8));
            case "GET /api/dashboard" -> json(ex, 200, dashboard(q));
            case "GET /api/usuarios" -> json(ex, 200, listaUsuarios());
            case "POST /api/usuarios" -> crearUsuario(ex, q);
            case "POST /api/usuarios/editar" -> editarUsuario(ex, q, u);
            case "POST /api/clave" -> cambiarClave(ex, q, u);
            case "POST /api/lecturas" -> {
                if (!u.rol().puedeRegistrarLecturas()) {
                    error(ex, 403, "Tu rol (" + u.rol().nombre() + ") no puede registrar lecturas");
                    return;
                }
                registrar(ex, q);
            }
            case "POST /api/umbral" -> {
                if (!u.rol().puedeConfigurarUmbrales()) {
                    error(ex, 403, "Tu rol (" + u.rol().nombre() + ") no puede configurar umbrales");
                    return;
                }
                umbral(ex, q);
            }
            default -> error(ex, 404, "No existe " + clave);
        }
    }

    // ------------------------------------------------------------------ sesión

    private void login(HttpExchange ex, Map<String, String> q) throws IOException {
        String nombre = q.getOrDefault("usuario", "").trim();
        String clave = q.getOrDefault("clave", "");
        if (nombre.isEmpty() || clave.isEmpty()) {
            error(ex, 400, "Escribe tu usuario y tu contraseña");
            return;
        }
        Intentos in = intentos.computeIfAbsent(nombre.toLowerCase(), k -> new Intentos());
        String bloqueo = mensajeBloqueo(in);
        if (bloqueo != null) {
            error(ex, 429, bloqueo);
            return;
        }
        Optional<Usuario> u = usuarios.autenticar(nombre, clave.toCharArray());
        if (u.isEmpty()) {
            fallo(ex, in, "Usuario o contraseña incorrectos", 401);
            return;
        }
        synchronized (in) {
            in.fallos = 0;
        }
        byte[] bytes = new byte[32];
        azar.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sesiones.put(token, new Sesion(u.get(), new long[] {System.currentTimeMillis()}));
        ex.getResponseHeaders().add("Set-Cookie", COOKIE + "=" + token + "; Path=/; HttpOnly; SameSite=Strict");
        json(ex, 200, Map.of("usuario", usuario(u.get())));
    }

    /** Mensaje de bloqueo si la cuenta está bloqueada por intentos fallidos; si no, null. */
    private static String mensajeBloqueo(Intentos in) {
        synchronized (in) {
            long ahora = System.currentTimeMillis();
            if (in.bloqueadoHasta > ahora) {
                long min = (in.bloqueadoHasta - ahora + 59_999) / 60_000;
                return "Demasiados intentos. Espera " + min + " minuto(s) e inténtalo de nuevo.";
            }
            return null;
        }
    }

    /** Cuenta un intento fallido: a los 5 bloquea 5 minutos; antes avisa cuántos quedan. */
    private static void fallo(HttpExchange ex, Intentos in, String texto, int codigo) throws IOException {
        int c = codigo;
        String mensaje;
        synchronized (in) {
            in.fallos++;
            if (in.fallos >= MAX_INTENTOS) {
                in.fallos = 0;
                in.bloqueadoHasta = System.currentTimeMillis() + BLOQUEO_MS;
                c = 429;
                mensaje = "Demasiados intentos. Espera 5 minutos e inténtalo de nuevo.";
            } else {
                mensaje = texto + ". Intentos restantes: " + (MAX_INTENTOS - in.fallos);
            }
        }
        error(ex, c, mensaje);
    }

    private void logout(HttpExchange ex) throws IOException {
        String token = cookie(ex);
        if (token != null) {
            sesiones.remove(token);
        }
        ex.getResponseHeaders().add("Set-Cookie", COOKIE + "=; Path=/; HttpOnly; SameSite=Strict; Max-Age=0");
        json(ex, 200, Map.of("ok", true));
    }

    private Usuario usuarioActual(HttpExchange ex) {
        String token = cookie(ex);
        if (token == null) {
            return null;
        }
        Sesion s = sesiones.get(token);
        if (s == null) {
            return null;
        }
        long ahora = System.currentTimeMillis();
        if (ahora - s.ultimoUso()[0] > INACTIVIDAD_MS) {
            sesiones.remove(token);
            return null;
        }
        s.ultimoUso()[0] = ahora;
        return s.usuario();
    }

    private static String cookie(HttpExchange ex) {
        List<String> lista = ex.getRequestHeaders().get("Cookie");
        if (lista == null) {
            return null;
        }
        for (String linea : lista) {
            for (String par : linea.split(";")) {
                String p = par.trim();
                if (p.startsWith(COOKIE + "=")) {
                    return p.substring(COOKIE.length() + 1);
                }
            }
        }
        return null;
    }

    private static Map<String, Object> usuario(Usuario u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.id());
        m.put("cedula", u.cedula());
        m.put("correo", u.correo());
        m.put("area", u.area());
        m.put("usuario", u.nombreUsuario());
        m.put("nombre", u.nombreCompleto());
        m.put("rol", u.rol().nombre());
        m.put("rolClave", u.rol().name());
        m.put("rolDescripcion", u.rol().descripcion());
        m.put("puedeUsuarios", u.rol().puedeGestionarUsuarios());
        m.put("puedeRegistrar", u.rol().puedeRegistrarLecturas());
        m.put("puedeUmbrales", u.rol().puedeConfigurarUmbrales());
        return m;
    }

    // ------------------------------------------------------------------ datos

    private Map<String, Object> catalogos() {
        List<Object> vars = new ArrayList<>();
        for (Variable v : servicio.variables()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", v.id());
            m.put("nombre", v.nombre());
            m.put("unidad", v.unidad());
            m.put("rangoMin", v.rangoMin());
            m.put("rangoMax", v.rangoMax());
            var u = servicio.umbral(v.id());
            m.put("umbralMin", u.map(x -> x.minimo()).orElse(null));
            m.put("umbralMax", u.map(x -> x.maximo()).orElse(null));
            vars.add(m);
        }
        List<Object> nodos = new ArrayList<>();
        for (Nodo n : servicio.nodos()) {
            nodos.add(Map.of("id", n.id(), "nombre", n.nombre()));
        }
        LocalDateTime[] p = servicio.periodoGuardado();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("variables", vars);
        m.put("nodos", nodos);
        m.put("primera", p[0]);
        m.put("ultima", p[1]);
        return m;
    }

    private Map<String, Object> resumen() {
        Map<String, Object> m = catalogos();
        LocalDateTime[] p = servicio.periodoGuardado();
        long lecturas = 0;
        long alertas = 0;
        if (p[0] != null && p[1] != null) {
            DatosDashboard d = servicio.dashboard(p[0], p[1], null, 1, 1, 2);
            lecturas = d.totalLecturas();
            alertas = d.totalAlertas();
        }
        m.put("totalLecturas", lecturas);
        m.put("totalAlertas", alertas);
        return m;
    }

    private FiltroConsulta filtro(Map<String, String> q) {
        return new FiltroConsulta(Fechas.leer(q.get("desde"), false, "desde"), Fechas.leer(q.get("hasta"), true, "hasta"),
                entero(q.get("variable")), entero(q.get("nodo")));
    }

    private void lecturas(HttpExchange ex, Map<String, String> q) throws IOException {
        long inicio = System.nanoTime();
        List<Lectura> todas = servicio.consultar(filtro(q));
        List<Object> filas = new ArrayList<>();
        for (Lectura l : todas) {
            if (filas.size() >= MAX_FILAS) {
                break;
            }
            filas.add(List.of(l.id(), l.idNodo(), l.idVariable(), l.valor(), l.fechaHora()));
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("total", todas.size());
        m.put("truncado", todas.size() > MAX_FILAS);
        m.put("filas", filas);
        m.put("ms", (System.nanoTime() - inicio) / 1_000_000);
        json(ex, 200, m);
    }

    private void lecturasCsv(HttpExchange ex, Map<String, String> q) throws IOException {
        FiltroConsulta f = filtro(q);
        Path temporal = Files.createTempFile("semva_lecturas", ".csv");
        try {
            servicio.exportarCsv(f, temporal);
            archivo(ex, "lecturas.csv", Files.readAllBytes(temporal));
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

    private ReporteR01 reporteObjeto(Map<String, String> q) {
        FiltroConsulta f = filtro(q);
        return servicio.reporte(f.desde(), f.hasta(), f.idNodo());
    }

    private Map<String, Object> reporte(Map<String, String> q) {
        ReporteR01 r = reporteObjeto(q);
        List<Object> filas = new ArrayList<>();
        for (ReporteR01.Fila f : r.filas()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("variable", f.variable());
            m.put("unidad", f.unidad());
            m.put("lecturas", f.lecturas());
            m.put("minimo", f.minimo());
            m.put("promedio", f.promedio());
            m.put("maximo", f.maximo());
            m.put("alertas", f.alertas());
            filas.add(m);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("desde", r.desde());
        m.put("hasta", r.hasta());
        m.put("nodo", r.nodo());
        m.put("filas", filas);
        m.put("totalLecturas", r.totalLecturas());
        m.put("totalAlertas", r.totalAlertas());
        return m;
    }

    private Map<String, Object> dashboard(Map<String, String> q) {
        FiltroConsulta f = filtro(q);
        Integer v = entero(q.get("variable"));
        Integer x = entero(q.get("x"));
        Integer y = entero(q.get("y"));
        if (v == null || x == null || y == null) {
            throw new IllegalArgumentException("Elige la variable y las dos variables de la dispersión");
        }
        DatosDashboard d = servicio.dashboard(f.desde(), f.hasta(), f.idNodo(), v, x, y);
        List<Object> barras = new ArrayList<>();
        for (Calculos.PromedioNodo p : d.promedioPorNodo()) {
            barras.add(Map.of("nodo", p.idNodo(), "lecturas", p.lecturas(), "promedio", p.promedio()));
        }
        Map<String, Object> series = new LinkedHashMap<>();
        d.seriePorHora().forEach((nodo, puntos) -> {
            List<Object> l = new ArrayList<>();
            for (Calculos.PuntoHora p : puntos) {
                l.add(List.of(p.hora(), p.promedio(), p.lecturas()));
            }
            series.put(String.valueOf(nodo), l);
        });
        List<Object> hist = new ArrayList<>();
        for (Calculos.Intervalo i : d.histograma()) {
            hist.add(List.of(i.desde(), i.hasta(), i.frecuencia()));
        }
        List<Object> disp = new ArrayList<>();
        for (Calculos.PuntoDispersion p : d.dispersion()) {
            disp.add(List.of(p.idNodo(), p.x(), p.y()));
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("totalLecturas", d.totalLecturas());
        m.put("totalAlertas", d.totalAlertas());
        m.put("barras", barras);
        m.put("series", series);
        m.put("alertas", d.alertasPorVariable());
        m.put("histograma", hist);
        m.put("dispersion", disp);
        m.put("ms", d.milisegundos());
        m.put("desde", f.desde());
        m.put("hasta", f.hasta());
        return m;
    }

    private void registrar(HttpExchange ex, Map<String, String> q) throws IOException {
        BigDecimal valor = decimal(q.get("valor"), "valor");
        LocalDateTime fecha = Fechas.leer(q.get("fecha"), false, "fecha y hora");
        ResultadoRegistro r = registro.registrar(entero(q.get("nodo")), entero(q.get("variable")), valor, fecha);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("estado", r.estado().name());
        m.put("mensaje", r.mensaje());
        m.put("alerta", r.alerta().isPresent());
        json(ex, r.guardada() ? 200 : 422, m);
    }

    private void umbral(HttpExchange ex, Map<String, String> q) throws IOException {
        Integer variable = entero(q.get("variable"));
        if (variable == null) {
            throw new IllegalArgumentException("Elige la variable");
        }
        BigDecimal min = decimal(q.get("minimo"), "mínimo");
        BigDecimal max = decimal(q.get("maximo"), "máximo");
        if (min == null || max == null) {
            throw new IllegalArgumentException("Escribe el mínimo y el máximo");
        }
        if (min.compareTo(max) >= 0) {
            throw new IllegalArgumentException("El mínimo debe ser menor que el máximo");
        }
        servicio.guardarUmbral(variable, min, max);
        json(ex, 200, Map.of("ok", true, "mensaje", "Umbral guardado"));
    }

    // ------------------------------------------------------------------ usuarios

    private static Map<String, Object> mapaUsuario(Usuario x) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", x.id());
        m.put("usuario", x.nombreUsuario());
        m.put("nombre", x.nombreCompleto());
        m.put("cedula", x.cedula());
        m.put("correo", x.correo());
        m.put("area", x.area());
        m.put("rol", x.rol().name());
        m.put("rolNombre", x.rol().nombre());
        m.put("activo", x.activo());
        return m;
    }

    private Map<String, Object> listaUsuarios() {
        List<Object> lista = new ArrayList<>();
        for (Usuario x : usuarios.listar()) {
            lista.add(mapaUsuario(x));
        }
        List<Object> roles = new ArrayList<>();
        for (Rol r : Rol.values()) {
            roles.add(Map.of("clave", r.name(), "nombre", r.nombre(), "descripcion", r.descripcion()));
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("usuarios", lista);
        m.put("roles", roles);
        return m;
    }

    private static Rol rolDe(String texto) {
        try {
            return Rol.valueOf(texto == null ? "" : texto.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Elige un rol válido");
        }
    }

    private void crearUsuario(HttpExchange ex, Map<String, String> q) throws IOException {
        String clave = q.getOrDefault("clave", "");
        if (!clave.equals(q.getOrDefault("confirmar", ""))) {
            throw new IllegalArgumentException("Las contraseñas no coinciden");
        }
        String cedula = q.getOrDefault("cedula", "").trim();
        if (cedula.isEmpty()) {
            throw new IllegalArgumentException("Escribe la cédula del usuario (10 dígitos)");
        }
        try {
            Usuario nuevo = usuarios.crear(q.getOrDefault("usuario", ""), q.get("nombre"), cedula, q.get("correo"), q.get("area"), rolDe(q.get("rol")),
                    clave.toCharArray());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("ok", true);
            m.put("mensaje", "Usuario '" + nuevo.nombreUsuario() + "' creado con el rol " + nuevo.rol().nombre() + ".");
            m.put("usuario", mapaUsuario(nuevo));
            json(ex, 200, m);
        } catch (AlmacenamientoException e) {
            if (e.getMessage() != null && e.getMessage().startsWith("Ya existe")) {
                error(ex, 409, e.getMessage() + ".");
                return;
            }
            throw e;
        }
    }

    private void editarUsuario(HttpExchange ex, Map<String, String> q, Usuario actual) throws IOException {
        Integer id = entero(q.get("id"));
        if (id == null) {
            throw new IllegalArgumentException("Falta elegir el usuario");
        }
        Usuario antes = usuarios.obtener(id).orElseThrow(() -> new IllegalArgumentException("No existe el usuario"));
        Rol rol = rolDe(q.get("rol"));
        boolean activo = "true".equals(q.get("activo"));
        if (id.equals(actual.id()) && (rol != antes.rol() || !activo)) {
            throw new IllegalArgumentException("No puedes cambiar tu propio rol ni desactivar tu propia cuenta");
        }
        String cedula = q.getOrDefault("cedula", "").trim();
        if (cedula.isEmpty() && antes.cedula() != null) {
            throw new IllegalArgumentException("Escribe la cédula del usuario (10 dígitos)");
        }
        try {
            usuarios.editar(id, q.get("nombre"), cedula, q.get("correo"), q.get("area"), rol, activo);
        } catch (AlmacenamientoException e) {
            if (e.getMessage() != null && e.getMessage().startsWith("Ya existe")) {
                error(ex, 409, e.getMessage() + ".");
                return;
            }
            throw e;
        }
        if (rol != antes.rol() || !activo) {
            cerrarSesionesDe(id);
        }
        String extra = rol != antes.rol() || !activo
                ? " Si tenía la sesión abierta, deberá iniciarla de nuevo." : "";
        json(ex, 200, Map.of("ok", true, "mensaje", "Cambios guardados." + extra));
    }

    private void cerrarSesionesDe(int idUsuario) {
        sesiones.values().removeIf(s -> s.usuario().id() != null && s.usuario().id() == idUsuario);
    }

    private void cambiarClave(HttpExchange ex, Map<String, String> q, Usuario u) throws IOException {
        String actual = q.getOrDefault("actual", "");
        String nueva = q.getOrDefault("nueva", "");
        if (actual.isEmpty()) {
            throw new IllegalArgumentException("Escribe tu contraseña actual");
        }
        if (!nueva.equals(q.getOrDefault("confirmar", ""))) {
            throw new IllegalArgumentException("La contraseña nueva y su confirmación no coinciden");
        }
        Intentos in = intentos.computeIfAbsent(u.nombreUsuario().toLowerCase(), k -> new Intentos());
        String bloqueo = mensajeBloqueo(in);
        if (bloqueo != null) {
            error(ex, 429, bloqueo);
            return;
        }
        if (!usuarios.cambiarClave(u.id(), actual.toCharArray(), nueva.toCharArray())) {
            fallo(ex, in, "La contraseña actual no es correcta", 400);
            return;
        }
        synchronized (in) {
            in.fallos = 0;
        }
        json(ex, 200, Map.of("ok", true, "mensaje", "Contraseña cambiada."));
    }

    // ------------------------------------------------------------------ utilidades

    private static Integer entero(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(s.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Valor no válido: " + s);
        }
    }

    private static BigDecimal decimal(String s, String campo) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(s.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El " + campo + " debe ser un número (ejemplo: 25,5)");
        }
    }

    private static Map<String, String> consulta(String crudo) {
        Map<String, String> m = new HashMap<>();
        if (crudo == null || crudo.isEmpty()) {
            return m;
        }
        for (String par : crudo.split("&")) {
            int i = par.indexOf('=');
            String k = URLDecoder.decode(i < 0 ? par : par.substring(0, i), StandardCharsets.UTF_8);
            String v = i < 0 ? "" : URLDecoder.decode(par.substring(i + 1), StandardCharsets.UTF_8);
            m.put(k, v);
        }
        return m;
    }

    private static Map<String, String> formulario(HttpExchange ex) throws IOException {
        try (InputStream in = ex.getRequestBody()) {
            byte[] datos = in.readNBytes(16 * 1024);
            return consulta(new String(datos, StandardCharsets.UTF_8));
        }
    }

    private void estatico(HttpExchange ex, String ruta) throws IOException {
        String nombre = "/".equals(ruta) ? "/index.html" : ruta;
        if (!nombre.matches("/[A-Za-z0-9_./-]+") || nombre.contains("..")) {
            texto(ex, 404, "No encontrado");
            return;
        }
        String recurso = "/logo.png".equals(nombre) ? "/img/logo.png" : "/web" + nombre;
        try (InputStream in = ServidorWeb.class.getResourceAsStream(recurso)) {
            if (in == null) {
                texto(ex, 404, "No encontrado");
                return;
            }
            byte[] datos = in.readAllBytes();
            String tipo = nombre.endsWith(".html") ? "text/html; charset=utf-8"
                    : nombre.endsWith(".js") ? "text/javascript; charset=utf-8"
                    : nombre.endsWith(".css") ? "text/css; charset=utf-8"
                    : nombre.endsWith(".png") ? "image/png"
                    : nombre.endsWith(".svg") ? "image/svg+xml"
                    : "application/octet-stream";
            Headers h = ex.getResponseHeaders();
            h.set("Content-Type", tipo);
            h.set("Cache-Control", nombre.endsWith(".png") ? "max-age=86400" : "no-cache");
            seguridad(h);
            ex.sendResponseHeaders(200, "HEAD".equals(ex.getRequestMethod()) ? -1 : datos.length);
            if (!"HEAD".equals(ex.getRequestMethod())) {
                ex.getResponseBody().write(datos);
            }
        }
    }

    private static void seguridad(Headers h) {
        h.set("X-Content-Type-Options", "nosniff");
        h.set("X-Frame-Options", "DENY");
        h.set("Referrer-Policy", "no-referrer");
        h.set("Content-Security-Policy",
                "default-src 'self'; img-src 'self' data:; style-src 'self' 'unsafe-inline'; frame-ancestors 'none'");
    }

    private static void json(HttpExchange ex, int codigo, Object cuerpo) throws IOException {
        enviar(ex, codigo, "application/json; charset=utf-8", Json.escribir(cuerpo).getBytes(StandardCharsets.UTF_8));
    }

    private static void error(HttpExchange ex, int codigo, String mensaje) throws IOException {
        json(ex, codigo, Map.of("error", mensaje == null ? "Error" : mensaje));
    }

    private static void texto(HttpExchange ex, int codigo, String texto) throws IOException {
        enviar(ex, codigo, "text/plain; charset=utf-8", texto.getBytes(StandardCharsets.UTF_8));
    }

    private static void archivo(HttpExchange ex, String nombre, byte[] datos) throws IOException {
        ex.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"" + nombre + "\"");
        enviar(ex, 200, "text/csv; charset=utf-8", datos);
    }

    private static void enviar(HttpExchange ex, int codigo, String tipo, byte[] datos) throws IOException {
        Headers h = ex.getResponseHeaders();
        h.set("Content-Type", tipo);
        h.set("Cache-Control", "no-store");
        seguridad(h);
        ex.sendResponseHeaders(codigo, datos.length);
        ex.getResponseBody().write(datos);
    }
}
