package semva.modelo;

/** Rol de un usuario: define qué opciones puede usar. */
public enum Rol {
    ADMINISTRADOR("Administrador", true, true, true, "Registra lecturas, configura umbrales y gestiona usuarios"),
    TECNICO("Técnico", true, false, false, "Registra lecturas, consulta, reportes y dashboard"),
    CONSULTA("Consulta", false, false, false, "Solo consulta, reportes y dashboard");

    private final String nombre;
    private final boolean registraLecturas;
    private final boolean configuraUmbrales;
    private final boolean gestionaUsuarios;
    private final String descripcion;

    Rol(String nombre, boolean registraLecturas, boolean configuraUmbrales, boolean gestionaUsuarios,
        String descripcion) {
        this.nombre = nombre;
        this.registraLecturas = registraLecturas;
        this.configuraUmbrales = configuraUmbrales;
        this.gestionaUsuarios = gestionaUsuarios;
        this.descripcion = descripcion;
    }

    /** Nombre para mostrar en pantalla ("Técnico"). */
    public String nombre() {
        return nombre;
    }

    /** Frase corta que dice qué puede hacer este rol. */
    public String descripcion() {
        return descripcion;
    }

    /** Puede guardar lecturas manuales (Administrador y Técnico). */
    public boolean puedeRegistrarLecturas() {
        return registraLecturas;
    }

    /** Puede cambiar el mínimo y el máximo de cada variable (solo Administrador). */
    public boolean puedeConfigurarUmbrales() {
        return configuraUmbrales;
    }

    /** Puede crear usuarios, cambiarles el rol y activarlos o desactivarlos (solo Administrador). */
    public boolean puedeGestionarUsuarios() {
        return gestionaUsuarios;
    }
}
