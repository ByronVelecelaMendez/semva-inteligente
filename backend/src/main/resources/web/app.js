'use strict';
/* SEMVA Inteligente - versión web. Sin librerías: DOM, fetch y gráficos SVG propios. */

const NODO_COLORES = ['#1565C0', '#F57C00', '#2E7D32', '#F9A825', '#D81B60'];
const VAR_COLORES = { 1: '#E53935', 2: '#29B6F6', 3: '#FBC02D' };
const NS = 'http://www.w3.org/2000/svg';

const ICONOS = {
  usuario: '<circle cx="12" cy="8" r="4"/><path d="M4 21c0-4 4-6 8-6s8 2 8 6"/>',
  candado: '<rect x="5" y="11" width="14" height="10" rx="2"/><path d="M8 11V8a4 4 0 018 0v3"/>',
  ojo: '<path d="M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/>',
  ojoTachado: '<path d="M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/><path d="M3 3l18 18"/>',
  info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7.5v.01"/>',
  error: '<circle cx="12" cy="12" r="9"/><path d="M12 7v6M12 16.5v.01"/>',
  triangulo: '<path d="M12 3l10 18H2z"/><path d="M12 10v5M12 18v.01"/>',
  salir: '<path d="M9 4H5a1 1 0 00-1 1v14a1 1 0 001 1h4"/><path d="M16 8l4 4-4 4M20 12H9"/>',
  inicio: '<path d="M3 11l9-8 9 8"/><path d="M5 10v10h14V10"/><path d="M10 20v-6h4v6"/>',
  mas: '<path d="M12 5v14M5 12h14"/>',
  ajustes: '<path d="M4 7h16M4 12h16M4 17h16"/><circle cx="9" cy="7" r="2" fill="currentColor"/><circle cx="15" cy="12" r="2" fill="currentColor"/><circle cx="8" cy="17" r="2" fill="currentColor"/>',
  lupa: '<circle cx="11" cy="11" r="7"/><path d="M16.5 16.5L21 21"/>',
  reporte: '<rect x="5" y="3" width="14" height="18" rx="2"/><path d="M9 8h6M9 12h6M9 16h4"/>',
  barras: '<path d="M6 20v-7M12 20V6M18 20v-11" stroke-width="3.6"/>',
  nodos: '<circle cx="12" cy="12" r="2"/><circle cx="5" cy="5" r="2"/><circle cx="19" cy="5" r="2"/><circle cx="12" cy="20" r="2"/><path d="M6.5 6.5l4 4M17.5 6.5l-4 4M12 14v4"/>',
  reloj: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
  usuarios: '<circle cx="9" cy="8" r="3.5"/><path d="M2 20c0-3.5 3-5.5 7-5.5s7 2 7 5.5"/><circle cx="17" cy="9" r="2.5"/><path d="M17 14.5c2.8 0 5 1.6 5 4.5"/>',
  chevron: '<path d="M6 9l6 6 6-6"/>',
  check: '<path d="M5 12l5 5 9-10"/>',
  equis: '<path d="M6 6l12 12M18 6L6 18"/>'
};

/* ---------------------------------------------------------------- utilidades DOM */

function h(etiqueta, atributos, ...hijos) {
  const el = document.createElement(etiqueta);
  for (const [k, v] of Object.entries(atributos || {})) {
    if (v === null || v === undefined || v === false) continue;
    if (k === 'clase') el.className = v;
    else if (k === 'texto') el.textContent = v;
    else if (k.startsWith('on')) el.addEventListener(k.slice(2), v);
    else if (k === 'valor') el.value = v;
    else el.setAttribute(k, v === true ? '' : v);
  }
  for (const hijo of hijos.flat()) {
    if (hijo === null || hijo === undefined || hijo === false) continue;
    el.append(hijo.nodeType ? hijo : document.createTextNode(String(hijo)));
  }
  return el;
}

function s(etiqueta, atributos, ...hijos) {
  const el = document.createElementNS(NS, etiqueta);
  for (const [k, v] of Object.entries(atributos || {})) {
    if (v === null || v === undefined) continue;
    if (k === 'texto') el.textContent = v;
    else el.setAttribute(k, v);
  }
  for (const hijo of hijos.flat()) if (hijo) el.append(hijo);
  return el;
}

function ico(nombre, clase) {
  const el = document.createElementNS(NS, 'svg');
  el.setAttribute('viewBox', '0 0 24 24');
  el.setAttribute('fill', 'none');
  el.setAttribute('stroke', 'currentColor');
  el.setAttribute('stroke-width', '2');
  el.setAttribute('stroke-linecap', 'round');
  el.setAttribute('stroke-linejoin', 'round');
  el.setAttribute('aria-hidden', 'true');
  if (clase) el.setAttribute('class', clase);
  el.innerHTML = ICONOS[nombre]; // textos fijos del programa, nunca datos del usuario
  return el;
}

function aviso(tipo, texto) {
  const icono = { error: 'error', ok: 'info', info: 'info', alerta: 'triangulo' }[tipo];
  return h('div', { clase: 'aviso ' + tipo, role: tipo === 'error' ? 'alert' : 'status' }, ico(icono), h('span', { texto }));
}

/* ---------------------------------------------------------------- formato */

const pad = n => String(n).padStart(2, '0');
const nf = (n, d = 2) => new Intl.NumberFormat('es-EC', { minimumFractionDigits: d, maximumFractionDigits: d }).format(n);
const nEntero = n => new Intl.NumberFormat('es-EC').format(n);
const nLibre = n => new Intl.NumberFormat('es-EC', { maximumFractionDigits: 2 }).format(n);
const numTxt = v => (v === null || v === undefined ? '' : String(v).replace('.', ','));

function aFecha(texto) {
  const m = String(texto).replace('T', ' ').match(/(\d+)-(\d+)-(\d+) (\d+):(\d+)(?::(\d+))?/);
  return new Date(+m[1], +m[2] - 1, +m[3], +m[4], +m[5], +(m[6] || 0));
}
const aInput = d => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
const corta = d => `${pad(d.getDate())}/${pad(d.getMonth() + 1)} ${pad(d.getHours())}:${pad(d.getMinutes())}`;

function fechaLarga(d) {
  const t = d.toLocaleDateString('es-EC', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
  return t.charAt(0).toUpperCase() + t.slice(1);
}

/* ---------------------------------------------------------------- API */

let alExpirarSesion = () => {};

async function api(ruta, { metodo = 'GET', datos = null } = {}) {
  const init = { method: metodo, headers: { 'X-Requested-With': 'fetch' }, credentials: 'same-origin' };
  let url = ruta;
  if (datos) {
    const p = new URLSearchParams();
    for (const [k, v] of Object.entries(datos)) if (v !== null && v !== undefined && v !== '') p.set(k, v);
    if (metodo === 'GET') url += '?' + p; else init.body = p;
  }
  let r;
  try {
    r = await fetch(url, init);
  } catch (e) {
    throw new Error('No hay conexión con el servidor. ¿Sigue encendido?');
  }
  let cuerpo = null;
  try { cuerpo = await r.json(); } catch (e) { /* respuesta sin JSON */ }
  if (!r.ok) {
    if (r.status === 401 && ruta !== '/api/login') alExpirarSesion();
    const err = new Error((cuerpo && (cuerpo.error || cuerpo.mensaje)) || 'Error ' + r.status);
    err.estado = r.status;
    err.cuerpo = cuerpo;
    throw err;
  }
  return cuerpo;
}

/* ---------------------------------------------------------------- estado */

const estado = { usuario: null, cat: null };
const raiz = document.getElementById('raiz');

const nombreNodo = id => (estado.cat.nodos.find(n => n.id === id) || { nombre: 'Nodo ' + id }).nombre;
const variable = id => estado.cat.variables.find(v => v.id === id);

/* ---------------------------------------------------------------- login */

function pantallaLogin(mensaje) {
  let recordado = '';
  try { recordado = localStorage.getItem('semva_usuario') || ''; } catch (e) { /* sin almacenamiento */ }

  const banner = h('div', { 'aria-live': 'polite' });
  const mostrarAviso = (tipo, texto) => { banner.replaceChildren(tipo ? aviso(tipo, texto) : ''); };
  if (mensaje) mostrarAviso('info', mensaje);

  const usuario = h('input', { clase: 'entrada', id: 'usuario', type: 'text', autocomplete: 'username',
    placeholder: 'Escribe tu usuario', maxlength: 30, valor: recordado });
  const clave = h('input', { clase: 'entrada', id: 'clave', type: 'password', autocomplete: 'current-password',
    placeholder: 'Escribe tu contraseña', maxlength: 100 });
  const ojo = h('button', { type: 'button', clase: 'ojo', 'aria-label': 'Mostrar u ocultar la contraseña' }, ico('ojo'));
  ojo.addEventListener('click', () => {
    const oculto = clave.type === 'password';
    clave.type = oculto ? 'text' : 'password';
    ojo.replaceChildren(ico(oculto ? 'ojoTachado' : 'ojo'));
  });
  const recordar = h('input', { type: 'checkbox', id: 'recordar' });
  recordar.checked = !!recordado;
  const boton = h('button', { clase: 'btn primario ancho', type: 'submit' }, 'Iniciar sesión');

  const form = h('form', { clase: 'login-form', novalidate: true },
    h('h1', { texto: 'Iniciar sesión' }),
    h('p', { clase: 'sub', texto: 'Ingresa para monitorear tus cultivos' }),
    banner,
    h('div', { clase: 'campo' }, h('label', { for: 'usuario', texto: 'Usuario' }),
      h('div', { clase: 'con-icono' }, ico('usuario', 'ic'), usuario)),
    h('div', { clase: 'campo' }, h('label', { for: 'clave', texto: 'Contraseña' }),
      h('div', { clase: 'con-icono' }, ico('candado', 'ic'), clave, ojo)),
    h('div', { clase: 'fila-opciones' },
      h('label', {}, recordar, 'Recordar usuario'),
      h('button', { type: 'button', clase: 'enlace', onclick: () =>
        mostrarAviso('info', 'Para recuperar tu contraseña comunícate con el administrador del sistema.') }, '¿Olvidaste tu contraseña?')),
    boton);

  form.addEventListener('submit', async e => {
    e.preventDefault();
    usuario.classList.remove('error');
    clave.classList.remove('error');
    if (!usuario.value.trim() || !clave.value) {
      if (!usuario.value.trim()) usuario.classList.add('error');
      if (!clave.value) clave.classList.add('error');
      mostrarAviso('error', 'Escribe tu usuario y tu contraseña.');
      return;
    }
    boton.disabled = true;
    boton.textContent = 'Verificando...';
    try {
      const r = await api('/api/login', { metodo: 'POST', datos: { usuario: usuario.value.trim(), clave: clave.value } });
      try {
        if (recordar.checked) localStorage.setItem('semva_usuario', usuario.value.trim());
        else localStorage.removeItem('semva_usuario');
      } catch (err) { /* sin almacenamiento */ }
      estado.usuario = r.usuario;
      await entrar();
    } catch (err) {
      clave.value = '';
      clave.focus();
      mostrarAviso(err.estado === 429 ? 'alerta' : 'error', err.message);
      boton.disabled = false;
      boton.textContent = 'Iniciar sesión';
    }
  });

  raiz.replaceChildren(h('div', { clase: 'login' },
    h('div', { clase: 'login-izq' }, h('img', { src: '/logo.png', alt: 'SEMVA Inteligente' })),
    h('div', { clase: 'login-der' }, form)));
  (recordado ? clave : usuario).focus();
}

/* ---------------------------------------------------------------- estructura de la app */

const PANTALLAS = {
  inicio: { texto: 'Inicio', icono: 'inicio', dibujar: dibujarInicio },
  datos: { texto: 'Datos', icono: 'usuario', dibujar: dibujarDatos },
  registrar: { texto: 'Registrar lectura', icono: 'mas', permiso: 'puedeRegistrar', aviso: 'Disponible para Administrador y Técnico', dibujar: dibujarRegistrar },
  consulta: { texto: 'Consultar lecturas', icono: 'lupa', dibujar: dibujarConsulta },
  reporte: { texto: 'Reporte', icono: 'reporte', dibujar: dibujarReporte },
  dashboard: { texto: 'Dashboard', icono: 'barras', dibujar: dibujarDashboard },
  umbral: { texto: 'Configurar umbral', icono: 'ajustes', permiso: 'puedeUmbrales', aviso: 'Disponible solo para Administrador', dibujar: dibujarUmbral },
  usuarios: { texto: 'Usuarios', icono: 'usuarios', permiso: 'puedeUsuarios', aviso: 'Disponible solo para Administrador', dibujar: dibujarUsuarios }
};

const GRUPOS = [
  { id: 'perfil', texto: 'MI PERFIL', icono: 'usuario', items: ['inicio', 'datos'] },
  { id: 'monitoreo', texto: 'MONITOREO', icono: 'barras', items: ['registrar', 'consulta', 'reporte', 'dashboard'] },
  { id: 'admin', texto: 'ADMINISTRACIÓN', icono: 'ajustes', items: ['umbral', 'usuarios'] }
];

function grupoDe(clave) {
  return GRUPOS.find(g => g.items.includes(clave));
}

function abrirGrupo(id) {
  const caja = document.querySelector(`.grupo[data-grupo="${id}"]`);
  if (caja) caja.classList.add('abierto');
}

async function entrar() {
  estado.cat = await api('/api/catalogos');
  const u = estado.usuario;

  const lateral = h('nav', { clase: 'lateral', 'aria-label': 'Menú principal' });
  for (const g of GRUPOS) {
    const caja = h('div', { clase: 'grupo abierto', 'data-grupo': g.id });
    const cab = h('button', { type: 'button', clase: 'grupo-cab', 'aria-expanded': 'true' },
      ico(g.icono, 'ic-grupo'), h('span', { texto: g.texto }), ico('chevron', 'chevron'));
    cab.addEventListener('click', () => {
      const abierto = caja.classList.toggle('abierto');
      cab.setAttribute('aria-expanded', String(abierto));
    });
    const lista = h('div', { clase: 'grupo-items' });
    for (const clave of g.items) {
      const p = PANTALLAS[clave];
      const permitido = !p.permiso || u[p.permiso];
      const a = h('a', { href: permitido ? '#' + clave : null, 'data-ruta': clave, title: permitido ? null : p.aviso,
        'aria-disabled': permitido ? null : 'true', clase: permitido ? '' : 'bloqueado' }, ico(p.icono), p.texto);
      if (!permitido) a.append(ico('candado', 'candado'));
      lista.append(a);
    }
    caja.append(cab, lista);
    lateral.append(caja);
  }

  const principal = h('main', { clase: 'principal', id: 'principal' });
  raiz.replaceChildren(h('div', { clase: 'app' },
    h('header', { clase: 'encabezado' },
      h('img', { src: '/logo.png', alt: 'SEMVA Inteligente' }),
      h('div', { clase: 'marca', texto: 'SEMVA Inteligente' }),
      menuUsuario(u)),
    h('div', { clase: 'cuerpo' }, lateral, principal)));

  window.onhashchange = mostrar;
  if (!location.hash || !PANTALLAS[location.hash.slice(1)]) location.hash = '#inicio';
  mostrar();
}

function menuUsuario(u) {
  const boton = h('button', { clase: 'quien', type: 'button', 'aria-haspopup': 'true', 'aria-expanded': 'false' },
    h('span', { clase: 'avatar mini', 'aria-hidden': 'true', texto: iniciales(u.nombre) }),
    h('span', { clase: 'quien-nombre', texto: u.nombre }),
    ico('chevron', 'chevron'));
  const panel = h('div', { clase: 'menu-usuario', hidden: true },
    h('div', { clase: 'menu-cab' },
      h('div', { clase: 'menu-nombre', texto: u.nombre }),
      h('div', { clase: 'menu-sub', texto: '@' + u.usuario })),
    h('a', { href: '#datos' }, ico('usuario'), 'Mis datos'),
    h('button', { type: 'button', onclick: () => { cerrar(); dialogoClave(); } }, ico('candado'), 'Cambiar contraseña'),
    h('button', { type: 'button', onclick: cerrarSesion }, ico('salir'), 'Cerrar sesión'));
  const caja = h('div', { clase: 'caja-usuario' }, boton, panel);
  const cerrar = () => { panel.hidden = true; boton.setAttribute('aria-expanded', 'false'); };
  boton.addEventListener('click', e => {
    e.stopPropagation();
    panel.hidden = !panel.hidden;
    boton.setAttribute('aria-expanded', String(!panel.hidden));
  });
  panel.addEventListener('click', e => { if (e.target.closest('a')) cerrar(); });
  document.addEventListener('click', e => { if (!caja.contains(e.target)) cerrar(); });
  document.addEventListener('keydown', e => { if (e.key === 'Escape') cerrar(); });
  return caja;
}

let tokenPantalla = 0;

async function mostrar() {
  if (!estado.usuario) return;
  const clave = location.hash.slice(1);
  const p = PANTALLAS[clave];
  const u = estado.usuario;
  if (!p || (p.permiso && !u[p.permiso])) {
    location.hash = '#inicio';
    return;
  }
  document.querySelectorAll('.lateral a').forEach(a => a.classList.toggle('activo', a.dataset.ruta === clave));
  abrirGrupo(grupoDe(clave).id);
  const principal = document.getElementById('principal');
  const mio = ++tokenPantalla;
  principal.replaceChildren();
  principal.scrollTop = 0;
  try {
    await p.dibujar(principal, () => mio === tokenPantalla);
  } catch (e) {
    if (mio === tokenPantalla && e.estado !== 401) principal.append(aviso('error', e.message));
  }
}

async function cerrarSesion() {
  try { await api('/api/logout', { metodo: 'POST' }); } catch (e) { /* ya cerrada */ }
  estado.usuario = null;
  window.onhashchange = null;
  history.replaceState(null, '', location.pathname);
  pantallaLogin();
}

alExpirarSesion = () => {
  if (!estado.usuario) return;
  estado.usuario = null;
  window.onhashchange = null;
  pantallaLogin('Tu sesión terminó. Vuelve a iniciar sesión.');
};

function cabecera(titulo, subtitulo, acciones) {
  return h('div', { clase: 'cabecera' },
    h('div', {}, h('h1', { texto: titulo }), h('div', { clase: 'sub', texto: subtitulo })),
    h('div', { clase: 'acciones' }, acciones || []));
}

/* ---------------------------------------------------------------- inicio */

async function dibujarInicio(cont, vigente) {
  const u = estado.usuario;
  cont.append(cabecera('Bienvenido, ' + u.nombre, fechaLarga(new Date())));
  const r = await api('/api/resumen');
  if (!vigente()) return;
  estado.cat = { variables: r.variables, nodos: r.nodos, primera: r.primera, ultima: r.ultima };

  const tarjeta = (icono, color, fondo, titulo, valor, detalle) => h('div', { clase: 'tarjeta indicador' },
    h('div', { clase: 'bola', style: `background:${fondo};color:${color}` }, ico(icono)),
    h('div', {}, h('div', { clase: 'tit', texto: titulo }), h('div', { clase: 'val', texto: valor }), h('div', { clase: 'det', texto: detalle })));

  let fecha = '—', hora = 'Sin lecturas';
  if (r.ultima) {
    const d = aFecha(r.ultima);
    fecha = `${pad(d.getDate())}/${pad(d.getMonth() + 1)}/${d.getFullYear()}`;
    hora = `a las ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`;
  }
  cont.append(
    h('h2', { clase: 'seccion', texto: 'Resumen del sistema' }),
    h('div', { clase: 'indicadores' },
      tarjeta('barras', '#1565C0', '#E3F2FD', 'Lecturas registradas', nEntero(r.totalLecturas), r.totalLecturas ? 'En toda la base de datos' : 'Aún no hay datos'),
      tarjeta('triangulo', '#E65100', '#FFF3E0', 'Alertas generadas', nEntero(r.totalAlertas), r.totalAlertas ? 'Fuera de los umbrales' : 'Todo dentro de los umbrales'),
      tarjeta('nodos', '#0B6623', '#E8F5E9', 'Nodos de sensores', String(r.nodos.length), 'Sensores activos'),
      tarjeta('reloj', '#6A4CE2', '#EDE7F6', 'Última lectura', fecha, hora)),
    h('h2', { clase: 'seccion', texto: 'Variables monitoreadas' }),
    h('div', { clase: 'tarjeta' }, h('table', { clase: 'tabla-vars' },
      h('thead', {}, h('tr', {}, h('th', { texto: 'VARIABLE' }), h('th', { texto: 'RANGO PERMITIDO' }))),
      h('tbody', {}, r.variables.map(v => {
        const color = VAR_COLORES[v.id] || '#607D8B';
        const rango = v.umbralMin === null || v.umbralMax === null ? 'Sin umbral definido'
          : `${nf(v.umbralMin)}  a  ${nf(v.umbralMax)} ${v.unidad}`;
        return h('tr', {}, h('td', {}, h('div', { clase: 'var' },
          h('div', { clase: 'bolita', style: `background:${color}26` }, h('i', { style: `background:${color}` })),
          h('div', {}, h('div', { clase: 'nom', texto: v.nombre }), h('div', { clase: 'uni', texto: 'Unidad: ' + v.unidad })))),
          h('td', { clase: 'rango', texto: rango }));
      })))));
}

/* ---------------------------------------------------------------- perfil */

function iniciales(nombre) {
  const p = nombre.trim().split(/\s+/);
  return ((p[0] || '?')[0] + (p.length > 1 ? p[1][0] : '')).toUpperCase();
}

function permisosDe(u) {
  return [
    ['Consultar lecturas, reporte y dashboard', true],
    ['Registrar lecturas', u.puedeRegistrar],
    ['Configurar umbrales', u.puedeUmbrales],
    ['Gestionar usuarios', u.puedeUsuarios]
  ];
}

function tarjetaDatos(u) {
  const dato = (etiqueta, valor) => h('div', { clase: 'dato' },
    h('div', { clase: 'dato-et', texto: etiqueta }),
    valor ? h('div', { clase: 'dato-val', texto: valor }) : h('div', { clase: 'dato-val vacio-dato', texto: 'No registrado' }));
  const pendiente = !u.cedula || !u.correo || !u.area;
  return h('div', { clase: 'tarjeta datos-personales' },
    h('div', { clase: 'datos-cab' },
      h('div', { clase: 'avatar', 'aria-hidden': 'true', texto: iniciales(u.nombre) }),
      h('div', {}, h('div', { clase: 'perfil-nombre', texto: u.nombre }),
        h('div', { clase: 'perfil-desc', texto: u.rolDescripcion }))),
    h('div', { clase: 'datos-rejilla' },
      dato('Nombres', u.nombre), dato('Cédula', u.cedula), dato('Correo', u.correo),
      dato('Usuario', u.usuario), dato('Rol', u.rol), dato('Área', u.area)),
    pendiente ? h('div', { clase: 'ayuda', texto: 'Si falta algún dato, pídele al administrador que lo complete en Administración → Usuarios.' }) : null,
    h('div', { clase: 'dato-et', style: 'margin-top:16px', texto: 'Lo que puedes hacer' }),
    h('div', { clase: 'chips' }, permisosDe(u).map(([t, ok]) =>
      h('span', { clase: 'chip ' + (ok ? 'si' : 'no') }, ico(ok ? 'check' : 'equis'), t))));
}

async function dibujarDatos(cont) {
  cont.append(cabecera('Mis datos', 'Tu información en el sistema'), tarjetaDatos(estado.usuario));
}

/** Ventana para cambiar la contraseña propia (se abre desde el menú del usuario). */
function dialogoClave() {
  const actual = h('input', { clase: 'entrada', id: 'c-actual', type: 'password', autocomplete: 'current-password' });
  const nueva = h('input', { clase: 'entrada', id: 'c-nueva', type: 'password', autocomplete: 'new-password' });
  const conf = h('input', { clase: 'entrada', id: 'c-conf', type: 'password', autocomplete: 'new-password' });
  const resultado = h('div', { 'aria-live': 'polite' });
  const boton = h('button', { clase: 'btn primario', type: 'submit' }, 'Cambiar contraseña');
  const dlg = h('dialog', { clase: 'dialogo', 'aria-labelledby': 'clave-titulo' });
  const cancelar = h('button', { clase: 'btn', type: 'button', onclick: () => dlg.close() }, 'Cerrar');
  const form = h('form', { novalidate: true, clase: 'dialogo-form' },
    h('h2', { id: 'clave-titulo', texto: 'Cambiar contraseña' }),
    h('div', { clase: 'campo' }, h('label', { for: 'c-actual', texto: 'Contraseña actual' }), actual),
    h('div', { clase: 'campo' }, h('label', { for: 'c-nueva', texto: 'Contraseña nueva' }), nueva,
      h('div', { clase: 'ayuda', texto: 'Mínimo 8 caracteres, con letras y números.' })),
    h('div', { clase: 'campo' }, h('label', { for: 'c-conf', texto: 'Repite la contraseña nueva' }), conf),
    resultado, h('div', { clase: 'acciones' }, boton, cancelar));
  form.addEventListener('submit', async e => {
    e.preventDefault();
    boton.disabled = true;
    try {
      const r = await api('/api/clave', { metodo: 'POST', datos: { actual: actual.value, nueva: nueva.value, confirmar: conf.value } });
      resultado.replaceChildren(aviso('ok', r.mensaje));
      actual.value = nueva.value = conf.value = '';
    } catch (err) {
      resultado.replaceChildren(aviso(err.estado === 429 ? 'alerta' : 'error', err.message));
    } finally {
      boton.disabled = false;
    }
  });
  dlg.append(form);
  dlg.addEventListener('close', () => dlg.remove());
  document.body.append(dlg);
  dlg.showModal();
  actual.focus();
}

/* ---------------------------------------------------------------- usuarios (solo administrador) */

const sinTildes = t => String(t || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();

async function dibujarUsuarios(cont, vigente) {
  const yo = estado.usuario;
  const zonaMensaje = h('div', { 'aria-live': 'polite' });
  const zonaTabla = h('div', {});
  let roles = [];
  let todos = [];

  const bNuevo = h('button', { clase: 'btn primario', type: 'button' }, ico('mas'), 'Nuevo usuario');
  const buscar = h('input', { clase: 'entrada', type: 'search', id: 'u-buscar', autocomplete: 'off',
    placeholder: 'Buscar por usuario, nombre, cédula, correo o área' });
  const filtroRol = h('select', { clase: 'entrada', 'aria-label': 'Filtrar por rol' });
  const filtroEstado = h('select', { clase: 'entrada', 'aria-label': 'Filtrar por estado' },
    h('option', { value: '', texto: 'Todos los estados' }), h('option', { value: 'true', texto: 'Activos' }),
    h('option', { value: 'false', texto: 'Inactivos' }));
  const contador = h('div', { clase: 'ayuda contador' });
  const barra = h('div', { clase: 'tarjeta filtros' },
    h('div', { clase: 'campo ancho' }, h('label', { for: 'u-buscar', texto: 'Buscar' }),
      h('div', { clase: 'con-icono' }, ico('lupa', 'ic'), buscar)),
    h('div', { clase: 'campo' }, h('label', { texto: 'Rol' }), filtroRol),
    h('div', { clase: 'campo' }, h('label', { texto: 'Estado' }), filtroEstado));
  cont.append(cabecera('Usuarios', 'Administra las cuentas: busca, edita el rol o los datos, o crea un usuario nuevo', [bNuevo]),
    zonaMensaje, barra, zonaTabla, contador);

  const mensaje = (tipo, texto) => zonaMensaje.replaceChildren(aviso(tipo, texto));

  async function cargar() {
    const r = await api('/api/usuarios');
    if (!vigente()) return;
    roles = r.roles;
    todos = r.usuarios;
    if (filtroRol.options.length === 0) {
      filtroRol.append(h('option', { value: '', texto: 'Todos los roles' }),
        roles.map(x => h('option', { value: x.clave, texto: x.nombre })));
    }
    pintar();
  }

  function pintar() {
    const texto = sinTildes(buscar.value.trim());
    const lista = todos.filter(x =>
      (!texto || sinTildes(x.usuario).includes(texto) || sinTildes(x.nombre).includes(texto) || (x.cedula || '').includes(texto) || sinTildes(x.correo || '').includes(texto) || sinTildes(x.area || '').includes(texto)) &&
      (!filtroRol.value || x.rol === filtroRol.value) &&
      (!filtroEstado.value || String(x.activo) === filtroEstado.value));
    contador.textContent = `${lista.length} de ${todos.length} usuarios`;
    if (lista.length === 0) {
      zonaTabla.replaceChildren(h('div', { clase: 'tarjeta vacio', texto: 'Ningún usuario coincide con la búsqueda.' }));
      return;
    }
    const filas = lista.map(x => h('tr', {},
      h('td', { texto: x.nombre }), h('td', { texto: x.cedula || '—' }), h('td', { texto: x.correo || '—' }), h('td', { texto: x.area || '—' }), h('td', { texto: x.usuario }),
      h('td', {}, h('span', { clase: 'pildora', texto: x.rolNombre })),
      h('td', {}, h('span', { clase: 'pildora ' + (x.activo ? '' : 'inactivo'), texto: x.activo ? 'Activo' : 'Inactivo' })),
      h('td', { clase: 'num' }, h('button', { clase: 'btn', type: 'button', onclick: () => dialogoUsuario(x) }, 'Editar'))));
    zonaTabla.replaceChildren(h('div', { clase: 'tarjeta envoltura-tabla' }, h('table', { clase: 'datos' },
      h('thead', {}, h('tr', {}, ['Nombre', 'Cédula', 'Correo', 'Área', 'Usuario', 'Rol', 'Estado', ''].map((t, i) => h('th', { clase: i === 7 ? 'num' : '', texto: t })))),
      h('tbody', {}, filas))));
  }
  buscar.addEventListener('input', pintar);
  filtroRol.addEventListener('change', pintar);
  filtroEstado.addEventListener('change', pintar);

  /** Ventana para crear (usuario === null) o editar un usuario. */
  function dialogoUsuario(usuario) {
    const editando = usuario !== null;
    const soyYo = editando && usuario.id === yo.id;
    const nombre = h('input', { clase: 'entrada', id: 'n-nombre', type: 'text', maxlength: 80, autocomplete: 'off', valor: editando ? usuario.nombre : '' });
    const cedula = h('input', { clase: 'entrada', id: 'n-cedula', type: 'text', inputmode: 'numeric', maxlength: 10, autocomplete: 'off', valor: editando ? (usuario.cedula || '') : '' });
    const correo = h('input', { clase: 'entrada', id: 'n-correo', type: 'email', maxlength: 100, autocomplete: 'off', valor: editando ? (usuario.correo || '') : '' });
    const area = h('input', { clase: 'entrada', id: 'n-area', type: 'text', maxlength: 60, autocomplete: 'off', valor: editando ? (usuario.area || '') : '' });
    const login = h('input', { clase: 'entrada', id: 'n-usuario', type: 'text', maxlength: 30, autocomplete: 'off', valor: editando ? usuario.usuario : '', disabled: editando });
    const rol = h('select', { clase: 'entrada', id: 'n-rol', disabled: soyYo }, roles.map(r => h('option', { value: r.clave, texto: r.nombre })));
    rol.value = editando ? usuario.rol : 'CONSULTA';
    const descripcion = h('div', { clase: 'ayuda' });
    const ver = () => { descripcion.textContent = (roles.find(r => r.clave === rol.value) || {}).descripcion || ''; };
    rol.addEventListener('change', ver);
    ver();
    const activo = h('input', { type: 'checkbox', id: 'n-activo', disabled: soyYo });
    activo.checked = editando ? usuario.activo : true;
    const clave = h('input', { clase: 'entrada', id: 'n-clave', type: 'password', autocomplete: 'new-password' });
    const conf = h('input', { clase: 'entrada', id: 'n-conf', type: 'password', autocomplete: 'new-password' });
    const resultado = h('div', { 'aria-live': 'polite' });
    const guardar = h('button', { clase: 'btn primario', type: 'submit' }, editando ? 'Guardar cambios' : 'Crear usuario');
    const dlg = h('dialog', { clase: 'dialogo', 'aria-labelledby': 'dlg-titulo' });
    const cancelar = h('button', { clase: 'btn', type: 'button', onclick: () => dlg.close() }, 'Cancelar');
    const campo = (t, id, c, extra) => h('div', { clase: 'campo' }, h('label', { for: id, texto: t }), c, extra || null);

    const form = h('form', { novalidate: true, clase: 'dialogo-form' },
      h('h2', { id: 'dlg-titulo', texto: editando ? 'Editar usuario' : 'Nuevo usuario' }),
      h('div', { clase: 'dos' }, campo('Nombre completo', 'n-nombre', nombre), campo('Cédula', 'n-cedula', cedula)),
      h('div', { clase: 'dos' }, campo('Correo', 'n-correo', correo), campo('Área', 'n-area', area)),
      campo('Usuario', 'n-usuario', login, editando ? null : h('div', { clase: 'ayuda', texto: '3 a 30 caracteres, sin espacios.' })),
      campo('Rol', 'n-rol', rol, descripcion),
      editando ? h('label', { clase: 'casilla' }, activo, 'Cuenta activa (si la desactivas, no podrá iniciar sesión)') : null,
      soyYo ? h('div', { clase: 'ayuda', texto: 'No puedes cambiar tu propio rol ni desactivar tu propia cuenta.' }) : null,
      editando ? null : h('div', { clase: 'dos' },
        campo('Contraseña', 'n-clave', clave, h('div', { clase: 'ayuda', texto: 'Mínimo 8 caracteres, con letras y números.' })),
        campo('Repite la contraseña', 'n-conf', conf)),
      resultado, h('div', { clase: 'acciones' }, guardar, cancelar));
    form.addEventListener('submit', async e => {
      e.preventDefault();
      guardar.disabled = true;
      try {
        const r = editando
          ? await api('/api/usuarios/editar', { metodo: 'POST', datos: { id: usuario.id, nombre: nombre.value, cedula: cedula.value, correo: correo.value, area: area.value, rol: rol.value, activo: activo.checked } })
          : await api('/api/usuarios', { metodo: 'POST', datos: { nombre: nombre.value, cedula: cedula.value, correo: correo.value, area: area.value, usuario: login.value, rol: rol.value, clave: clave.value, confirmar: conf.value } });
        dlg.close();
        mensaje('ok', r.mensaje);
        await cargar();
      } catch (err) {
        resultado.replaceChildren(aviso('error', err.message));
        guardar.disabled = false;
      }
    });
    dlg.append(form);
    dlg.addEventListener('close', () => dlg.remove());
    document.body.append(dlg);
    dlg.showModal();
    (editando ? nombre : nombre).focus();
  }

  bNuevo.addEventListener('click', () => { zonaMensaje.replaceChildren(); dialogoUsuario(null); });
  await cargar();
}

/* ---------------------------------------------------------------- registrar lectura */

async function dibujarRegistrar(cont) {
  cont.append(cabecera('Registrar lectura', 'Guardar una lectura manual'));
  const cat = estado.cat;
  const nodo = h('select', { clase: 'entrada', id: 'r-nodo' }, cat.nodos.map(n => h('option', { value: n.id, texto: n.nombre })));
  const vari = h('select', { clase: 'entrada', id: 'r-var' }, cat.variables.map(v => h('option', { value: v.id, texto: `${v.nombre} (${v.unidad})` })));
  const valor = h('input', { clase: 'entrada', id: 'r-valor', type: 'text', inputmode: 'decimal', placeholder: 'Ejemplo: 25,5' });
  const fecha = h('input', { clase: 'entrada', id: 'r-fecha', type: 'datetime-local', valor: aInput(new Date()) });
  const ayuda = h('div', { clase: 'ayuda' });
  const resultado = h('div', { 'aria-live': 'polite' });
  const boton = h('button', { clase: 'btn primario', type: 'submit' }, 'Guardar lectura');
  const actualizarAyuda = () => {
    const v = variable(+vari.value);
    ayuda.textContent = v ? `Rango válido de ${v.nombre}: ${nLibre(v.rangoMin)} a ${nLibre(v.rangoMax)} ${v.unidad}` : '';
  };
  vari.addEventListener('change', actualizarAyuda);
  actualizarAyuda();

  const form = h('form', { clase: 'tarjeta formulario', novalidate: true },
    h('h2', { texto: 'Nueva lectura' }),
    h('div', { clase: 'dos' },
      h('div', { clase: 'campo' }, h('label', { for: 'r-nodo', texto: 'Nodo' }), nodo),
      h('div', { clase: 'campo' }, h('label', { for: 'r-var', texto: 'Variable' }), vari)),
    h('div', { clase: 'dos' },
      h('div', { clase: 'campo' }, h('label', { for: 'r-valor', texto: 'Valor' }), valor, ayuda),
      h('div', { clase: 'campo' }, h('label', { for: 'r-fecha', texto: 'Fecha y hora' }), fecha)),
    resultado, h('div', {}, boton));
  form.addEventListener('submit', async e => {
    e.preventDefault();
    boton.disabled = true;
    try {
      const r = await api('/api/lecturas', { metodo: 'POST', datos: { nodo: nodo.value, variable: vari.value, valor: valor.value, fecha: fecha.value } });
      resultado.replaceChildren(aviso(r.alerta ? 'alerta' : 'ok', r.mensaje));
      valor.value = '';
      valor.focus();
    } catch (err) {
      const m = err.cuerpo && err.cuerpo.mensaje ? err.cuerpo.mensaje : err.message;
      resultado.replaceChildren(aviso(err.cuerpo && err.cuerpo.estado === 'DUPLICADA' ? 'alerta' : 'error', m));
    } finally {
      boton.disabled = false;
    }
  });
  cont.append(form);
}

/* ---------------------------------------------------------------- configurar umbral */

async function dibujarUmbral(cont) {
  cont.append(cabecera('Configurar umbral', 'Mínimo y máximo permitido por variable'));
  const cat = estado.cat;
  const vari = h('select', { clase: 'entrada', id: 'u-var' }, cat.variables.map(v => h('option', { value: v.id, texto: `${v.nombre} (${v.unidad})` })));
  const min = h('input', { clase: 'entrada', id: 'u-min', type: 'text', inputmode: 'decimal' });
  const max = h('input', { clase: 'entrada', id: 'u-max', type: 'text', inputmode: 'decimal' });
  const ayuda = h('div', { clase: 'ayuda' });
  const resultado = h('div', { 'aria-live': 'polite' });
  const boton = h('button', { clase: 'btn primario', type: 'submit' }, 'Guardar umbral');
  const cargar = () => {
    const v = variable(+vari.value);
    min.value = numTxt(v.umbralMin);
    max.value = numTxt(v.umbralMax);
    ayuda.textContent = `Rango válido de ${v.nombre}: ${nLibre(v.rangoMin)} a ${nLibre(v.rangoMax)} ${v.unidad}`;
    resultado.replaceChildren();
  };
  vari.addEventListener('change', cargar);
  cargar();
  const form = h('form', { clase: 'tarjeta formulario', novalidate: true },
    h('h2', { texto: 'Umbral de alerta' }),
    h('div', { clase: 'campo' }, h('label', { for: 'u-var', texto: 'Variable' }), vari, ayuda),
    h('div', { clase: 'dos' },
      h('div', { clase: 'campo' }, h('label', { for: 'u-min', texto: 'Mínimo' }), min),
      h('div', { clase: 'campo' }, h('label', { for: 'u-max', texto: 'Máximo' }), max)),
    resultado, h('div', {}, boton));
  form.addEventListener('submit', async e => {
    e.preventDefault();
    boton.disabled = true;
    try {
      const r = await api('/api/umbral', { metodo: 'POST', datos: { variable: vari.value, minimo: min.value, maximo: max.value } });
      estado.cat = await api('/api/catalogos');
      resultado.replaceChildren(aviso('ok', r.mensaje + '.'));
    } catch (err) {
      resultado.replaceChildren(aviso('error', err.message));
    } finally {
      boton.disabled = false;
    }
  });
  cont.append(form);
}

/* ---------------------------------------------------------------- filtros comunes */

function crearFiltros(modo) {
  const cat = estado.cat;
  const ATAJOS = ['Todo el período guardado', 'Última hora', 'Últimas 24 horas', 'Últimos 7 días', 'Personalizado'];
  const atajo = h('select', { clase: 'entrada' }, ATAJOS.map((t, i) => h('option', { value: i, texto: t })));
  const desde = h('input', { clase: 'entrada', type: 'datetime-local' });
  const hasta = h('input', { clase: 'entrada', type: 'datetime-local' });
  const vari = h('select', { clase: 'entrada' },
    modo === 'opcional' ? h('option', { value: '', texto: 'Todas las variables' }) : null,
    cat.variables.map(v => h('option', { value: v.id, texto: `${v.nombre} (${v.unidad})` })));
  const nodo = h('select', { clase: 'entrada' }, h('option', { value: '', texto: 'Todos los nodos' }),
    cat.nodos.map(n => h('option', { value: n.id, texto: n.nombre })));

  function aplicar() {
    const i = +atajo.value;
    if (i === 4) return;
    const fin = cat.ultima ? aFecha(cat.ultima) : new Date();
    const ini = cat.primera ? aFecha(cat.primera) : new Date(fin.getTime() - 86400000);
    const horas = [null, 1, 24, 168][i];
    desde.value = aInput(horas === null ? ini : new Date(Math.max(ini.getTime(), fin.getTime() - horas * 3600000)));
    hasta.value = aInput(fin);
  }
  atajo.addEventListener('change', aplicar);
  desde.addEventListener('input', () => { atajo.value = 4; });
  hasta.addEventListener('input', () => { atajo.value = 4; });
  aplicar();

  const campo = (t, c, clase) => h('div', { clase: 'campo ' + (clase || '') }, h('label', { texto: t }), c);
  const el = h('div', { clase: 'tarjeta filtros' },
    campo('Período', atajo, 'ancho'), campo('Desde', desde), campo('Hasta', hasta),
    modo === 'ninguna' ? null : campo('Variable', vari), campo('Nodo', nodo));
  return {
    el, variable: vari,
    leer() {
      if (!desde.value || !hasta.value) throw new Error("Escribe la fecha 'desde' y la fecha 'hasta'.");
      if (desde.value > hasta.value) throw new Error("La fecha 'desde' debe ser anterior o igual a la fecha 'hasta'.");
      return { desde: desde.value, hasta: hasta.value, variable: modo === 'ninguna' ? '' : vari.value, nodo: nodo.value };
    }
  };
}

function descargar(ruta, datos) {
  const p = new URLSearchParams();
  for (const [k, v] of Object.entries(datos)) if (v !== '' && v !== null && v !== undefined) p.set(k, v);
  const a = h('a', { href: ruta + '?' + p, download: '' });
  document.body.append(a);
  a.click();
  a.remove();
}

/* ---------------------------------------------------------------- consultar lecturas */

async function dibujarConsulta(cont, vigente) {
  const filtros = crearFiltros('opcional');
  const zona = h('div', {});
  const pie = h('div', { clase: 'pie-tabla' });
  const bExportar = h('button', { clase: 'btn secundario', type: 'button', disabled: true }, 'Exportar CSV');
  const bConsultar = h('button', { clase: 'btn primario', type: 'button' }, 'Consultar');
  let ultimo = null;

  async function consultar() {
    zona.replaceChildren();
    let datos;
    try { datos = filtros.leer(); } catch (e) { zona.append(aviso('error', e.message)); return; }
    bConsultar.disabled = true;
    try {
      const r = await api('/api/lecturas', { datos });
      if (!vigente()) return;
      ultimo = datos;
      bExportar.disabled = r.total === 0;
      if (r.total === 0) {
        zona.append(h('div', { clase: 'tarjeta vacio', texto: 'No hay lecturas en ese período. Prueba con otro rango de fechas.' }));
        pie.textContent = '';
        return;
      }
      const cuerpo = h('tbody', {}, r.filas.map(([id, n, v, valor, fecha]) => {
        const va = variable(v);
        return h('tr', {}, h('td', { texto: id }), h('td', { texto: nombreNodo(n) }), h('td', { texto: va ? va.nombre : v }),
          h('td', { clase: 'num', texto: numTxt(valor) }), h('td', { texto: va ? va.unidad : '' }), h('td', { texto: fecha }));
      }));
      zona.append(h('div', { clase: 'tarjeta envoltura-tabla' }, h('table', { clase: 'datos' },
        h('thead', {}, h('tr', {}, ['Id', 'Nodo', 'Variable', 'Valor', 'Unidad', 'Fecha y hora'].map((t, i) => h('th', { clase: i === 3 ? 'num' : '', texto: t })))), cuerpo)));
      pie.textContent = `${nEntero(r.total)} lecturas${r.truncado ? ' (se muestran las primeras 5.000; exporta el CSV para verlas todas)' : ''} · cargado en ${r.ms} ms`;
    } catch (e) {
      if (vigente() && e.estado !== 401) zona.append(aviso('error', e.message));
    } finally {
      bConsultar.disabled = false;
    }
  }
  bConsultar.addEventListener('click', consultar);
  bExportar.addEventListener('click', () => { if (ultimo) descargar('/api/lecturas.csv', ultimo); });
  cont.append(cabecera('Consultar lecturas', 'Pantalla C-01 · Lecturas guardadas por período, variable y nodo', [bExportar, bConsultar]),
    filtros.el, zona, pie);
  await consultar();
}

/* ---------------------------------------------------------------- reporte */

async function dibujarReporte(cont, vigente) {
  const filtros = crearFiltros('ninguna');
  const zona = h('div', {});
  const bExportar = h('button', { clase: 'btn secundario', type: 'button', disabled: true }, 'Exportar CSV');
  const bGenerar = h('button', { clase: 'btn primario', type: 'button' }, 'Generar reporte');
  let ultimo = null;

  async function generar() {
    zona.replaceChildren();
    let datos;
    try { datos = filtros.leer(); } catch (e) { zona.append(aviso('error', e.message)); return; }
    bGenerar.disabled = true;
    const t0 = performance.now();
    try {
      const r = await api('/api/reporte', { datos });
      if (!vigente()) return;
      ultimo = datos;
      bExportar.disabled = false;
      const fila = (f) => h('tr', {}, h('td', { texto: f.variable }), h('td', { texto: f.unidad }),
        h('td', { clase: 'num', texto: nEntero(f.lecturas) }),
        h('td', { clase: 'num', texto: f.minimo === null ? '—' : numTxt(f.minimo) }),
        h('td', { clase: 'num', texto: f.promedio === null ? '—' : numTxt(f.promedio) }),
        h('td', { clase: 'num', texto: f.maximo === null ? '—' : numTxt(f.maximo) }),
        h('td', { clase: 'num', texto: nEntero(f.alertas) }));
      zona.append(
        h('div', { clase: 'titulo-reporte', texto: `Reporte R-01 · ${r.nodo} · ${r.desde} a ${r.hasta}` }),
        h('div', { clase: 'tarjeta envoltura-tabla' }, h('table', { clase: 'datos' },
          h('thead', {}, h('tr', {}, ['Variable', 'Unidad', 'Lecturas', 'Mínimo', 'Promedio', 'Máximo', 'Alertas'].map((t, i) => h('th', { clase: i > 1 ? 'num' : '', texto: t })))),
          h('tbody', {}, r.filas.map(fila)))),
        h('div', { clase: 'pie-tabla', texto: `Total: ${nEntero(r.totalLecturas)} lecturas · ${nEntero(r.totalAlertas)} alertas · generado en ${Math.round(performance.now() - t0)} ms` }));
    } catch (e) {
      if (vigente() && e.estado !== 401) zona.append(aviso('error', e.message));
    } finally {
      bGenerar.disabled = false;
    }
  }
  bGenerar.addEventListener('click', generar);
  bExportar.addEventListener('click', () => { if (ultimo) descargar('/api/reporte.csv', ultimo); });
  cont.append(cabecera('Reporte', 'Reporte R-01 · Resumen por variable en un período', [bExportar, bGenerar]), filtros.el, zona);
  await generar();
}

/* ---------------------------------------------------------------- dashboard */

async function dibujarDashboard(cont, vigente) {
  const cat = estado.cat;
  const filtros = crearFiltros('obligatoria');
  const opcionesVar = () => cat.variables.map(v => h('option', { value: v.id, texto: v.nombre }));
  const ejeX = h('select', { clase: 'entrada' }, opcionesVar());
  const ejeY = h('select', { clase: 'entrada' }, opcionesVar());
  if (cat.variables.length > 1) ejeY.value = cat.variables[1].id;
  const boton = h('button', { clase: 'btn primario', type: 'button' }, 'Actualizar gráficos');
  const zona = h('div', {});
  const campo = (t, c) => h('div', { clase: 'campo' }, h('label', { texto: t }), c);
  const fila2 = h('div', { clase: 'tarjeta filtros' }, campo('Dispersión RD-05 · eje X', ejeX), campo('eje Y', ejeY), h('div', {}, boton));

  async function actualizar() {
    zona.replaceChildren();
    let datos;
    try { datos = filtros.leer(); } catch (e) { zona.append(aviso('error', e.message)); return; }
    boton.disabled = true;
    zona.classList.add('cargando');
    try {
      const d = await api('/api/dashboard', { datos: { ...datos, x: ejeX.value, y: ejeY.value } });
      if (!vigente()) return;
      zona.replaceChildren(armarGraficos(d, +datos.variable, +ejeX.value, +ejeY.value));
    } catch (e) {
      if (vigente() && e.estado !== 401) zona.replaceChildren(aviso('error', e.message));
    } finally {
      boton.disabled = false;
      zona.classList.remove('cargando');
    }
  }
  boton.addEventListener('click', actualizar);
  cont.append(cabecera('Dashboard', 'Gráficos RD-01 a RD-05 del período elegido'), filtros.el, fila2, zona);
  await actualizar();
}

function armarGraficos(d, idVar, idX, idY) {
  const v = variable(idVar), vx = variable(idX), vy = variable(idY);
  const tarjeta = (titulo, contenido, leyenda) => h('div', { clase: 'tarjeta grafico' }, h('h3', { texto: titulo }), contenido, leyenda || null);
  const vacio = t => h('div', { clase: 'vacio', texto: t });

  const barras = d.barras.length ? graficoBarras(d.barras, v) : vacio('Sin datos en el período');
  const lineas = Object.keys(d.series).length ? graficoLineas(d.series, v) : vacio('Sin datos en el período');
  const pastel = Object.keys(d.alertas).length ? graficoPastel(d.alertas) : vacio('Sin alertas en el período');
  const hist = d.histograma.length ? graficoHistograma(d.histograma, v) : vacio('Sin datos en el período');
  const disp = d.dispersion.length ? graficoDispersion(d.dispersion, vx, vy) : vacio('Sin datos en el período');

  const nodosSerie = [...new Set([...Object.keys(d.series).map(Number), ...d.dispersion.map(p => p[0])])].sort((a, b) => a - b);
  const leyendaNodos = ids => h('div', { clase: 'leyenda' }, ids.map(id =>
    h('span', {}, h('i', { style: `background:${colorNodo(id)}` }), nombreNodo(id))));

  const resumen = h('div', { clase: 'resumen-dash' },
    h('div', {}, h('b', { clase: 'n', texto: nEntero(d.totalLecturas) }), ' lecturas'),
    h('div', {}, h('b', { clase: 'n', texto: nEntero(d.totalAlertas) }), ' alertas'),
    h('div', { style: 'margin-top:10px' }, 'Período:'),
    h('div', { texto: `${d.desde} a ${d.hasta}` }),
    h('div', { style: 'margin-top:10px' }, 'Tiempo de carga: ', h('b', { texto: nLibre(d.ms) + ' ms' })));

  const leyendaPastel = Object.keys(d.alertas).length ? h('div', { clase: 'leyenda' }, Object.entries(d.alertas).map(([n, c]) =>
    h('span', {}, h('i', { style: `background:${colorVariablePorNombre(n)}` }), `${n} — ${c} (${Math.round(100 * c / Object.values(d.alertas).reduce((a, b) => a + b, 0))}%)`))) : null;

  return h('div', { clase: 'graficos' },
    tarjeta(`RD-01 · Promedio de ${v.nombre} por nodo`, barras),
    tarjeta(`RD-02 · ${v.nombre} por hora`, lineas, Object.keys(d.series).length ? leyendaNodos(Object.keys(d.series).map(Number).sort((a, b) => a - b)) : null),
    tarjeta('RD-03 · Alertas por variable', pastel, leyendaPastel),
    tarjeta(`RD-04 · Histograma de ${v.nombre}`, hist),
    tarjeta('RD-05 · Dispersión', disp, d.dispersion.length ? leyendaNodos(nodosSerie) : null),
    tarjeta('Resumen', resumen));
}

const colorNodo = id => NODO_COLORES[(id - 1 + NODO_COLORES.length * 10) % NODO_COLORES.length];
function colorVariablePorNombre(nombre) {
  const v = estado.cat.variables.find(x => x.nombre === nombre);
  return (v && VAR_COLORES[v.id]) || '#607D8B';
}

/* ---------------------------------------------------------------- gráficos SVG */

const W = 420, H = 256, M = { l: 48, r: 16, t: 26, b: 38 };

function escala(min, max, n = 5) {
  if (min === max) { min -= 1; max += 1; }
  const paso0 = (max - min) / n;
  const mag = 10 ** Math.floor(Math.log10(paso0));
  const norm = paso0 / mag;
  const paso = (norm <= 1 ? 1 : norm <= 2 ? 2 : norm <= 5 ? 5 : 10) * mag;
  return { a: Math.floor(min / paso + 1e-9) * paso, b: Math.ceil(max / paso - 1e-9) * paso, paso };
}

function marcas(e) {
  const lista = [];
  for (let x = e.a; x <= e.b + e.paso / 2; x += e.paso) lista.push(+x.toFixed(10));
  return lista;
}

function lienzo() {
  return s('svg', { viewBox: `0 0 ${W} ${H}`, role: 'img', preserveAspectRatio: 'xMidYMid meet' });
}

function ejes(svg, ey, ex, etiquetaY) {
  const alto = H - M.t - M.b;
  for (const t of marcas(ey)) {
    const y = M.t + alto - (t - ey.a) / (ey.b - ey.a) * alto;
    svg.append(s('line', { x1: M.l, x2: W - M.r, y1: y, y2: y, stroke: '#E5EAF0' }),
      s('text', { x: M.l - 6, y: y + 4, 'text-anchor': 'end', 'font-size': 11, fill: '#5A6577', texto: nLibre(t) }));
  }
  if (etiquetaY) svg.append(s('text', { x: M.l - 40, y: 11, 'font-size': 11, fill: '#5A6577', texto: etiquetaY }));
  svg.append(s('line', { x1: M.l, x2: W - M.r, y1: H - M.b, y2: H - M.b, stroke: '#94A3B8' }));
  if (ex) for (const [x, t, ancla] of ex) svg.append(s('text', { x, y: H - M.b + 16, 'text-anchor': ancla || 'middle', 'font-size': 11, fill: '#5A6577', texto: t }));
}

function graficoBarras(barras, v) {
  const svg = lienzo();
  const max = Math.max(...barras.map(b => b.promedio), 0);
  const ey = escala(0, max || 1);
  const ancho = W - M.l - M.r, alto = H - M.t - M.b;
  const banda = ancho / barras.length;
  const ex = barras.map((b, i) => [M.l + banda * (i + 0.5), nombreNodo(b.nodo)]);
  ejes(svg, ey, ex, v.unidad);
  barras.forEach((b, i) => {
    const hb = (b.promedio - ey.a) / (ey.b - ey.a) * alto;
    const bw = Math.min(banda * 0.62, 46);
    const x = M.l + banda * (i + 0.5) - bw / 2;
    svg.append(s('rect', { x, y: M.t + alto - hb, width: bw, height: hb, rx: 3, fill: colorNodo(b.nodo) }, s('title', { texto: `${nombreNodo(b.nodo)}: ${nf(b.promedio)} ${v.unidad} (${b.lecturas} lecturas)` })),
      s('text', { x: x + bw / 2, y: M.t + alto - hb - 5, 'text-anchor': 'middle', 'font-size': 11, 'font-weight': 600, fill: '#333', texto: nLibre(b.promedio) }));
  });
  return svg;
}

function graficoLineas(series, v) {
  const svg = lienzo();
  const todos = Object.values(series).flat().map(p => ({ t: aFecha(p[0]).getTime(), y: p[1] }));
  const t0 = Math.min(...todos.map(p => p.t)), t1 = Math.max(...todos.map(p => p.t));
  const ey = escala(Math.min(...todos.map(p => p.y)), Math.max(...todos.map(p => p.y)));
  const ancho = W - M.l - M.r - 12, alto = H - M.t - M.b;
  const px = t => M.l + 6 + (t1 === t0 ? ancho / 2 : (t - t0) / (t1 - t0) * ancho);
  const py = y => M.t + alto - (y - ey.a) / (ey.b - ey.a) * alto;
  const ticks = t1 === t0 ? [t0] : [t0, t0 + (t1 - t0) / 3, t0 + 2 * (t1 - t0) / 3, t1];
  const ex = ticks.map((t, i) => [px(t), corta(new Date(t)), ticks.length > 1 && i === 0 ? 'start' : ticks.length > 1 && i === ticks.length - 1 ? 'end' : 'middle']);
  ejes(svg, ey, ex, v.unidad);
  for (const [nodo, puntos] of Object.entries(series)) {
    const color = colorNodo(+nodo);
    const xy = puntos.map(p => [px(aFecha(p[0]).getTime()), py(p[1])]);
    if (xy.length > 1) svg.append(s('polyline', { points: xy.map(p => p.join(',')).join(' '), fill: 'none', stroke: color, 'stroke-width': 2, 'stroke-linejoin': 'round' }));
    puntos.forEach((p, i) => svg.append(s('circle', { cx: xy[i][0], cy: xy[i][1], r: 3.5, fill: color },
      s('title', { texto: `${nombreNodo(+nodo)} · ${p[0].slice(0, 16)}: ${nf(p[1])} ${v.unidad}` }))));
  }
  return svg;
}

function graficoPastel(alertas) {
  const svg = s('svg', { viewBox: '0 0 220 200', role: 'img', class: 'pastel' });
  const entradas = Object.entries(alertas);
  const total = entradas.reduce((a, [, c]) => a + c, 0);
  const cx = 110, cy = 100, r = 85;
  if (entradas.length === 1) {
    svg.append(s('circle', { cx, cy, r, fill: colorVariablePorNombre(entradas[0][0]) }, s('title', { texto: `${entradas[0][0]}: ${entradas[0][1]}` })));
    return svg;
  }
  let ang = -Math.PI / 2;
  for (const [nombre, c] of entradas) {
    const a2 = ang + c / total * 2 * Math.PI;
    const p = a => [cx + r * Math.cos(a), cy + r * Math.sin(a)];
    const [x1, y1] = p(ang), [x2, y2] = p(a2);
    svg.append(s('path', { d: `M${cx},${cy} L${x1},${y1} A${r},${r} 0 ${a2 - ang > Math.PI ? 1 : 0} 1 ${x2},${y2} Z`,
      fill: colorVariablePorNombre(nombre), stroke: '#fff', 'stroke-width': 2 }, s('title', { texto: `${nombre}: ${c}` })));
    ang = a2;
  }
  return svg;
}

function graficoHistograma(hist, v) {
  const svg = lienzo();
  const ey = escala(0, Math.max(...hist.map(i => i[2]), 1));
  const ancho = W - M.l - M.r, alto = H - M.t - M.b;
  const bw = ancho / hist.length;
  const ex = [];
  hist.forEach((iv, i) => { if (i % 3 === 0 && hist.length - i > 2) ex.push([M.l + bw * i, nLibre(iv[0])]); });
  ex.push([M.l + ancho, nLibre(hist[hist.length - 1][1])]);
  ejes(svg, ey, ex, 'lecturas');
  hist.forEach((iv, i) => {
    const hb = (iv[2] - ey.a) / (ey.b - ey.a) * alto;
    svg.append(s('rect', { x: M.l + bw * i + 1, y: M.t + alto - hb, width: bw - 2, height: hb, rx: 2, fill: '#1565C0' },
      s('title', { texto: `${nf(iv[0])} a ${nf(iv[1])} ${v.unidad}: ${iv[2]} lecturas` })));
    if (iv[2] > 0) svg.append(s('text', { x: M.l + bw * (i + 0.5), y: M.t + alto - hb - 4, 'text-anchor': 'middle', 'font-size': 10, fill: '#333', texto: iv[2] }));
  });
  return svg;
}

function graficoDispersion(puntos, vx, vy) {
  const svg = lienzo();
  const ex = escala(Math.min(...puntos.map(p => p[1])), Math.max(...puntos.map(p => p[1])));
  const ey = escala(Math.min(...puntos.map(p => p[2])), Math.max(...puntos.map(p => p[2])));
  const ancho = W - M.l - M.r, alto = H - M.t - M.b;
  const px = x => M.l + (x - ex.a) / (ex.b - ex.a) * ancho;
  const py = y => M.t + alto - (y - ey.a) / (ey.b - ey.a) * alto;
  const marcasX = marcas(ex).map(t => [px(t), nLibre(t)]);
  ejes(svg, ey, marcasX, vy.nombre + ' (' + vy.unidad + ')');
  svg.append(s('text', { x: M.l + ancho / 2, y: H - 4, 'text-anchor': 'middle', 'font-size': 11, fill: '#5A6577', texto: vx.nombre + ' (' + vx.unidad + ')' }));
  for (const p of puntos) {
    svg.append(s('circle', { cx: px(p[1]), cy: py(p[2]), r: 4, fill: colorNodo(p[0]), 'fill-opacity': 0.85 },
      s('title', { texto: `${nombreNodo(p[0])}: ${nf(p[1])} / ${nf(p[2])}` })));
  }
  return svg;
}

/* ---------------------------------------------------------------- arranque */

(async function iniciar() {
  try {
    const r = await api('/api/sesion');
    estado.usuario = r.usuario;
    await entrar();
  } catch (e) {
    pantallaLogin();
  }
})();
