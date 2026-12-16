# Usuarios y roles de SEMVA Inteligente

Al abrir la aplicación aparece la pantalla de inicio de sesión. Los usuarios se guardan en la tabla `usuario`
de PostgreSQL; la contraseña **nunca** se guarda en texto, solo su cifrado (PBKDF2-HMAC-SHA256 con sal y 120 000
repeticiones). Los tres usuarios iniciales se crean solos la primera vez que se abre el programa.

| Usuario    | Contraseña inicial | Rol           |
|------------|--------------------|---------------|
| `admin`    | `Admin2026*`       | Administrador |
| `tecnico`  | `Tecnico2026*`     | Técnico       |
| `consulta` | `Consulta2026*`    | Consulta      |

Son contraseñas de demostración para la entrega del proyecto: en un uso real hay que cambiarlas.

## Permisos por rol

| Opción                         | Administrador | Técnico | Consulta |
|--------------------------------|:-------------:|:-------:|:--------:|
| Registrar lectura              | sí            | sí      | no       |
| Configurar umbral              | sí            | no      | no       |
| Consultar lecturas (C-01)      | sí            | sí      | sí       |
| Reporte (R-01)                 | sí            | sí      | sí       |
| Dashboard (RD-01 a RD-05)      | sí            | sí      | sí       |
| Crear usuarios y asignar roles (solo versión web) | sí | no | no |
| Cambiar mi propia contraseña (solo versión web)   | sí | sí | sí |

Las opciones no permitidas aparecen bloqueadas con un candado en el menú principal y desactivadas en el menú superior.

## Seguridad del inicio de sesión

- Tras 5 intentos fallidos la pantalla se bloquea 5 minutos.
- El mensaje de error no dice si falló el usuario o la contraseña.
- "Recordar usuario" guarda solo el nombre de usuario en el equipo, nunca la contraseña.

## Versión web

En la versión web, el Administrador gestiona usuarios desde **Administración → Usuarios**: puede buscar por usuario,
nombre o cédula, filtrar por rol o estado, crear usuarios (nombre completo, cédula ecuatoriana, usuario, rol y
contraseña de mínimo 8 caracteres con letras y números) y editar los datos, el rol o el estado de la cuenta.
No puede cambiar su propio rol ni desactivarse, para no quedarse sin administrador.
Si a alguien le cambian el rol o le desactivan la cuenta, su sesión se cierra y debe entrar de nuevo.
Los tres usuarios iniciales no tienen cédula; se les puede agregar al editarlos.
Cada usuario ve sus datos en **Mi perfil → Datos** y cambia su contraseña desde el menú de su nombre (arriba a la derecha).

Además de la ventana de escritorio, SEMVA se puede usar desde el navegador (mismos usuarios, roles y base de datos).
Desde la carpeta `backend/`:

```powershell
mvn compile exec:java "-Dexec.mainClass=semva.web.ServidorWeb"
```

Luego abrir <http://localhost:8080>. El servidor escucha solo en localhost (no se ve desde otros equipos) y se detiene con Ctrl+C.
Los permisos por rol se validan en el servidor, no solo en la página.

Cada usuario tiene además correo y área (opcionales). El administrador los llena en Administración → Usuarios; cada persona los ve en Mi perfil → Datos. La contraseña propia se cambia desde el menú del nombre (arriba a la derecha) → Cambiar contraseña.
