import { Component, useEffect, useRef, useState, type ReactNode } from "react";
import {
  Compass, Search, Play, Pause, SkipForward, SkipBack, Music2, MapPin,
  MessageCircle, Youtube, Instagram, Facebook, Chrome, CloudSun, NotebookPen,
  Download, LocateFixed, Wind, Droplets, Thermometer,
  Flame, TreePine, Shield, Cross, Siren, PhoneCall, RefreshCw, Activity,
  ClipboardList, Navigation, Copy, X, Radio, Smartphone, Check,
  ChevronDown, Share, MoreVertical, Monitor,
} from "lucide-react";

/* ---------- Nota guardada (records API) ---------- */
type NotaRecord = { id: string; value: { texto?: string } };

async function cargarNota(): Promise<NotaRecord | null> {
  const res = await fetch("actions", {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ action: "records.list", args: { collection: "nota_rapida", limit: 1 } }),
  });
  const json = await res.json().catch(() => null);
  if (!res.ok || !json || json.error) throw new Error(json?.error || "No se pudo cargar la nota");
  const records = json.data?.records ?? [];
  return records[0] ?? null;
}

async function crearNota(texto: string, key: string): Promise<NotaRecord> {
  const res = await fetch("actions", {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({
      action: "records.create",
      args: { collection: "nota_rapida", value: { texto }, idempotency_key: key },
    }),
  });
  const json = await res.json().catch(() => null);
  if (!res.ok || !json || json.error) throw new Error(json?.error || "No se pudo guardar la nota");
  return json.data as NotaRecord;
}

async function reemplazarNota(id: string, texto: string): Promise<NotaRecord> {
  const res = await fetch("actions", {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({
      action: "records.replace",
      args: { collection: "nota_rapida", id, value: { texto } },
    }),
  });
  const json = await res.json().catch(() => null);
  if (!res.ok || !json || json.error) throw new Error(json?.error || "No se pudo guardar la nota");
  return json.data as NotaRecord;
}

/* ---------- Datos fijos de la interfaz ---------- */
const CIUDADES = ["Tomé", "Dichato", "Concepción", "Santiago"] as const;

const PISTAS = [
  { id: "marea", titulo: "Marea de neón", detalle: "Ambiente · acorde mayor", notas: [261.63, 329.63, 392.0, 523.25], tipo: "sine" as OscillatorType, duracion: 30 },
  { id: "corriente", titulo: "Corriente eléctrica", detalle: "Ambiente · pulso suave", notas: [220.0, 277.18, 329.63, 440.0], tipo: "triangle" as OscillatorType, duracion: 30 },
  { id: "gota", titulo: "Gota de cristal", detalle: "Ambiente · arpegio lento", notas: [293.66, 369.99, 440.0, 587.33], tipo: "sine" as OscillatorType, duracion: 30 },
  { id: "abismo", titulo: "Abismo azul", detalle: "Ambiente · grave y cálido", notas: [174.61, 220.0, 261.63, 349.23], tipo: "triangle" as OscillatorType, duracion: 30 },
];

const ACCESOS = [
  { nombre: "WhatsApp", href: "https://wa.me/", Icono: MessageCircle, color: "#2bff9a" },
  { nombre: "YouTube", href: "https://www.youtube.com/", Icono: Youtube, color: "#ff5d73" },
  { nombre: "Instagram", href: "https://www.instagram.com/", Icono: Instagram, color: "#ff8ae2" },
  { nombre: "Facebook", href: "https://www.facebook.com/", Icono: Facebook, color: "#22c8ff" },
  { nombre: "Chrome", href: "https://www.google.com/", Icono: Chrome, color: "#ffd166" },
  { nombre: "Maps", href: "https://maps.google.com/", Icono: MapPin, color: "#7CFFCB" },
];

/* ---------- Emergencias ---------- */
const EMERGENCIAS = [
  { numero: "132", nombre: "Bomberos", descripcion: "Incendios, rescates y emergencias de bomberos.", Icono: Flame, color: "#ff5d5d", fondo: "rgba(255,60,60,.22)" },
  { numero: "130", nombre: "CONAF", descripcion: "Incendios forestales y emergencias en zonas rurales.", Icono: TreePine, color: "#2bff9a", fondo: "rgba(43,255,154,.18)" },
  { numero: "133", nombre: "Carabineros", descripcion: "Emergencias policiales y seguridad pública.", Icono: Shield, color: "#22c8ff", fondo: "rgba(34,200,255,.20)" },
  { numero: "131", nombre: "SAMU", descripcion: "Ambulancias y emergencias médicas.", Icono: Cross, color: "#ff7a7a", fondo: "rgba(255,60,60,.22)" },
] as const;

const CUARTELES = [
  { id: "1ra", nombre: "1ra Compañía" },
  { id: "2da", nombre: "2da Compañía" },
  { id: "4ta-bellavista", nombre: "4ta Bellavista" },
  { id: "5ta-tome-alto", nombre: "5ta Tomé Alto" },
  { id: "6ta-menque", nombre: "6ta Menque" },
  { id: "7ma-dichato", nombre: "7ma Dichato" },
  { id: "8va-rafael", nombre: "8va Rafael" },
] as const;

const ESTADOS = ["Operativo", "En servicio", "Fuera de servicio"] as const;
type EstadoCuartel = (typeof ESTADOS)[number];
const COLOR_ESTADO: Record<EstadoCuartel, string> = {
  "Operativo": "#2bff9a",
  "En servicio": "#ffd166",
  "Fuera de servicio": "#ff5d5d",
};

const CLAVES = ["10-0", "10-1", "10-2", "10-3", "10-4", "10-6", "10-7", "10-8", "10-9", "10-10"] as const;

type ClaveRecord = {
  id: string;
  created_at?: string;
  value: { clave?: string; descripcion?: string; direccion?: string; horaISO?: string };
};
type CuartelRecord = { id: string; value: { cuartelId?: string; estado?: string } };

async function apiRecords(body: unknown) {
  const res = await fetch("actions", {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify(body),
  });
  const json = await res.json().catch(() => null);
  if (!res.ok || !json || json.error) throw new Error(json?.error || "Error de guardado");
  return json.data;
}

async function cargarCuarteles(): Promise<CuartelRecord[]> {
  const data = await apiRecords({ action: "records.list", args: { collection: "cuarteles_estado" } });
  return (data?.records ?? []) as CuartelRecord[];
}
async function crearCuartel(cuartelId: string, estado: EstadoCuartel): Promise<CuartelRecord> {
  return apiRecords({
    action: "records.create",
    args: { collection: "cuarteles_estado", value: { cuartelId, estado }, idempotency_key: `cuartel-${cuartelId}-${Date.now()}-${Math.random().toString(36).slice(2)}` },
  }) as Promise<CuartelRecord>;
}
async function reemplazarCuartel(id: string, cuartelId: string, estado: EstadoCuartel): Promise<CuartelRecord> {
  return apiRecords({
    action: "records.replace",
    args: { collection: "cuarteles_estado", id, value: { cuartelId, estado } },
  }) as Promise<CuartelRecord>;
}
async function cargarClaves(): Promise<ClaveRecord[]> {
  const data = await apiRecords({ action: "records.list", args: { collection: "claves_registro" } });
  return (data?.records ?? []) as ClaveRecord[];
}
async function crearClave(value: ClaveRecord["value"], key: string): Promise<ClaveRecord> {
  return apiRecords({
    action: "records.create",
    args: { collection: "claves_registro", value, idempotency_key: key },
  }) as Promise<ClaveRecord>;
}

function cardinal(grados: number) {
  const puntos = ["N", "NE", "E", "SE", "S", "SO", "O", "NO"];
  return puntos[Math.round(grados / 45) % 8];
}

function fmtTiempo(seg: number) {
  const m = Math.floor(seg / 60);
  const s = Math.floor(seg % 60);
  return `${m}:${String(s).padStart(2, "0")}`;
}

/* ---------- Límite de errores: la app nunca queda en blanco ---------- */
class ErrorBorde extends Component<{ children: ReactNode }, { error: string | null }> {
  state = { error: null as string | null };
  static getDerivedStateFromError(e: unknown) {
    return { error: e instanceof Error ? e.message : String(e) };
  }
  render() {
    if (this.state.error) {
      return (
        <div
          className="flex min-h-[100dvh] items-center justify-center px-4"
          style={{ boxSizing: "border-box", background: "linear-gradient(180deg,#04141c 0%,#031014 100%)" }}
        >
          <div className="glass w-full max-w-sm rounded-[2rem] p-6 text-center">
            <p className="text-xl font-extrabold">Liquid Theme Emergencias</p>
            <p className="mt-2 text-sm leading-relaxed text-[var(--muted)]">
              La pantalla tuvo un problema al cargar. Tus datos guardados no se pierden: recarga la app para intentarlo de nuevo.
            </p>
            <button
              type="button"
              onClick={() => window.location.reload()}
              className="mt-4 rounded-full bg-gradient-to-r from-[var(--neon)] to-[var(--electric)] px-6 py-3 text-sm font-extrabold text-[#03222b]"
            >
              Recargar la app
            </button>
          </div>
        </div>
      );
    }
    return this.props.children;
  }
}

/* ---------- Instalación PWA ---------- */
type Dispositivo = "android" | "iphone" | "escritorio";
type PromptInstalacion = Event & {
  prompt: () => Promise<void>;
  userChoice?: Promise<{ outcome: string }>;
};

function detectarDispositivo(): Dispositivo {
  const ua = navigator.userAgent || "";
  if (/iphone|ipad|ipod/i.test(ua)) return "iphone";
  if (/android/i.test(ua)) return "android";
  return "escritorio";
}

function esStandalone(): boolean {
  try {
    if (window.matchMedia("(display-mode: standalone)").matches) return true;
  } catch { /* sin matchMedia */ }
  return (navigator as Navigator & { standalone?: boolean }).standalone === true;
}

/* Icono de la app dibujado en la propia app (gota líquida verde/azul). */
function iconoPwa(size: number): string {
  try {
    const canvas = document.createElement("canvas");
    canvas.width = size;
    canvas.height = size;
    const ctx = canvas.getContext("2d");
    if (!ctx) return "";
    const fondo = ctx.createLinearGradient(0, 0, size, size);
    fondo.addColorStop(0, "#06303a");
    fondo.addColorStop(1, "#03141c");
    ctx.fillStyle = fondo;
    ctx.fillRect(0, 0, size, size);
    const gota = ctx.createLinearGradient(0, size * 0.12, 0, size * 0.85);
    gota.addColorStop(0, "#2bff9a");
    gota.addColorStop(1, "#22c8ff");
    ctx.fillStyle = gota;
    ctx.beginPath();
    ctx.moveTo(size * 0.5, size * 0.12);
    ctx.bezierCurveTo(size * 0.5, size * 0.12, size * 0.78, size * 0.46, size * 0.78, size * 0.62);
    ctx.bezierCurveTo(size * 0.78, size * 0.79, size * 0.65, size * 0.88, size * 0.5, size * 0.88);
    ctx.bezierCurveTo(size * 0.35, size * 0.88, size * 0.22, size * 0.79, size * 0.22, size * 0.62);
    ctx.bezierCurveTo(size * 0.22, size * 0.46, size * 0.5, size * 0.12, size * 0.5, size * 0.12);
    ctx.fill();
    ctx.fillStyle = "rgba(255,255,255,.75)";
    ctx.beginPath();
    ctx.ellipse(size * 0.4, size * 0.58, size * 0.055, size * 0.1, -0.4, 0, Math.PI * 2);
    ctx.fill();
    return canvas.toDataURL("image/png");
  } catch {
    return "";
  }
}

function LiquidApp() {
  /* Reloj */
  const [ahora, setAhora] = useState(() => new Date());
  useEffect(() => {
    const t = setInterval(() => setAhora(new Date()), 250);
    return () => clearInterval(t);
  }, []);

  /* Quita la pantalla de carga inicial en cuanto la app ya está visible. */
  useEffect(() => {
    document.documentElement.classList.add("booted");
  }, []);
  const hora = ahora.toLocaleTimeString("es-CL", { hour: "2-digit", minute: "2-digit", second: "2-digit", hour12: false });
  const fecha = ahora.toLocaleDateString("es-ES", { weekday: "long", day: "numeric", month: "long", year: "numeric" });

  /* Clima / ubicación */
  const [ciudad, setCiudad] = useState<string>("Tomé");
  const [ubicacionMsg, setUbicacionMsg] = useState<string>("");
  const [buscandoUbicacion, setBuscandoUbicacion] = useState(false);

  function usarUbicacion() {
    if (!("geolocation" in navigator)) {
      setUbicacionMsg("Este navegador no ofrece geolocalización. Elige una ciudad de la lista.");
      return;
    }
    setBuscandoUbicacion(true);
    setUbicacionMsg("Buscando tu ubicación…");
    navigator.geolocation.getCurrentPosition(
      () => {
        setBuscandoUbicacion(false);
        setUbicacionMsg("Ubicación detectada. El pronóstico en vivo no está disponible en esta versión; elige la ciudad más cercana.");
      },
      () => {
        setBuscandoUbicacion(false);
        setUbicacionMsg("Sin permiso de ubicación. Elige una ciudad de la lista.");
      },
      { timeout: 8000 },
    );
  }

  /* Brújula */
  const [rumbo, setRumbo] = useState<number | null>(null);
  const [brujulaMsg, setBrujulaMsg] = useState("Sensores apagados.");
  const [brujulaActiva, setBrujulaActiva] = useState(false);

  useEffect(() => {
    if (!brujulaActiva) return;
    const handler = (e: DeviceOrientationEvent) => {
      const anyE = e as DeviceOrientationEvent & { webkitCompassHeading?: number };
      let h: number | null = null;
      if (typeof anyE.webkitCompassHeading === "number") h = anyE.webkitCompassHeading;
      else if (typeof e.alpha === "number") h = (360 - e.alpha) % 360;
      if (h !== null && Number.isFinite(h)) {
        setRumbo(Math.round(h));
        setBrujulaMsg("Sensor activo. Gira el teléfono para ver la aguja moverse.");
      }
    };
    window.addEventListener("deviceorientationabsolute", handler as EventListener);
    window.addEventListener("deviceorientation", handler);
    return () => {
      window.removeEventListener("deviceorientationabsolute", handler as EventListener);
      window.removeEventListener("deviceorientation", handler);
    };
  }, [brujulaActiva]);

  async function activarBrujula() {
    if (brujulaActiva) {
      setBrujulaActiva(false);
      setRumbo(null);
      setBrujulaMsg("Sensores apagados.");
      return;
    }
    const DOE = window.DeviceOrientationEvent as unknown as
      | { requestPermission?: () => Promise<string> }
      | undefined;
    if (!DOE) {
      setBrujulaMsg("Este dispositivo no ofrece sensor de orientación.");
      return;
    }
    try {
      if (typeof DOE.requestPermission === "function") {
        const permiso = await DOE.requestPermission();
        if (permiso !== "granted") {
          setBrujulaMsg("Permiso de sensores denegado.");
          return;
        }
      }
      setBrujulaActiva(true);
      setBrujulaMsg("Esperando datos del sensor… En un computador puede no haber brújula.");
    } catch {
      setBrujulaMsg("No se pudo activar el sensor de orientación.");
    }
  }

  /* Música (tonos generados en el dispositivo) */
  const [pistaIdx, setPistaIdx] = useState(0);
  const [sonando, setSonando] = useState(false);
  const [progreso, setProgreso] = useState(0);
  const [volumen, setVolumen] = useState(0.6);
  const audioRef = useRef<{ ctx: AudioContext; gain: GainNode; oscs: OscillatorNode[]; timer: number } | null>(null);
  const pista = PISTAS[pistaIdx];

  function detenerAudio() {
    const a = audioRef.current;
    if (a) {
      window.clearInterval(a.timer);
      a.oscs.forEach((o) => { try { o.stop(); } catch { /* ya detenido */ } });
      void a.ctx.close().catch(() => undefined);
      audioRef.current = null;
    }
  }

  function reproducir(idx: number) {
    detenerAudio();
    const Ctx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
    const ctx = new Ctx();
    const gain = ctx.createGain();
    gain.gain.value = volumen * 0.16;
    gain.connect(ctx.destination);
    const oscs: OscillatorNode[] = [];
    let paso = 0;
    const tocarNota = () => {
      const p = PISTAS[idx];
      const osc = ctx.createOscillator();
      const g = ctx.createGain();
      osc.type = p.tipo;
      osc.frequency.value = p.notas[paso % p.notas.length];
      const t = ctx.currentTime;
      g.gain.setValueAtTime(0, t);
      g.gain.linearRampToValueAtTime(0.9, t + 0.35);
      g.gain.exponentialRampToValueAtTime(0.001, t + 2.4);
      osc.connect(g).connect(gain);
      osc.start(t);
      osc.stop(t + 2.6);
      oscs.push(osc);
      paso += 1;
    };
    tocarNota();
    const timer = window.setInterval(tocarNota, 1600);
    audioRef.current = { ctx, gain, oscs, timer };
    setSonando(true);
  }

  function alternarPlay() {
    if (sonando) {
      detenerAudio();
      setSonando(false);
    } else {
      reproducir(pistaIdx);
    }
  }

  function cambiarPista(idx: number) {
    const next = (idx + PISTAS.length) % PISTAS.length;
    setPistaIdx(next);
    setProgreso(0);
    if (sonando) reproducir(next);
  }

  useEffect(() => {
    if (!sonando) return;
    const t = setInterval(() => {
      setProgreso((p) => {
        if (p + 1 >= pista.duracion) {
          const next = (pistaIdx + 1) % PISTAS.length;
          setPistaIdx(next);
          reproducir(next);
          return 0;
        }
        return p + 1;
      });
    }, 1000);
    return () => clearInterval(t);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [sonando, pistaIdx]);

  useEffect(() => {
    if (audioRef.current) audioRef.current.gain.gain.value = volumen * 0.16;
  }, [volumen]);

  useEffect(() => detenerAudio, []);

  /* Nota rápida */
  const [notaId, setNotaId] = useState<string | null>(null);
  const [borrador, setBorrador] = useState("");
  const [notaGuardada, setNotaGuardada] = useState("");
  const [notaMsg, setNotaMsg] = useState("Cargando tu nota…");
  const [guardando, setGuardando] = useState(false);
  const idemRef = useRef<string>("");

  useEffect(() => {
    let vivo = true;
    const t = window.setTimeout(() => {
    cargarNota()
      .then((rec) => {
        if (!vivo) return;
        if (rec) {
          setNotaId(rec.id);
          setBorrador(rec.value?.texto ?? "");
          setNotaGuardada(rec.value?.texto ?? "");
          setNotaMsg("Nota cargada.");
        } else {
          setNotaMsg("Aún no hay nota guardada. Escribe algo y pulsa Guardar.");
        }
      })
      .catch(() => {
        if (vivo) setNotaMsg("No se pudo cargar la nota guardada. Puedes escribir y reintentar al guardar.");
      });
    }, 400);
    return () => { vivo = false; window.clearTimeout(t); };
  }, []);

  async function guardarNota() {
    setGuardando(true);
    setNotaMsg("Guardando…");
    try {
      let rec: NotaRecord;
      if (notaId) {
        rec = await reemplazarNota(notaId, borrador);
      } else {
        if (!idemRef.current) idemRef.current = `nota-${Date.now()}-${Math.random().toString(36).slice(2)}`;
        rec = await crearNota(borrador, idemRef.current);
        idemRef.current = "";
      }
      setNotaId(rec.id);
      setNotaGuardada(rec.value?.texto ?? borrador);
      setNotaMsg("Nota guardada.");
    } catch {
      setNotaMsg("No se pudo guardar. Revisa tu conexión e inténtalo de nuevo.");
    } finally {
      setGuardando(false);
    }
  }

  /* Emergencias: confirmación de llamada */
  const [llamadaPendiente, setLlamadaPendiente] = useState<(typeof EMERGENCIAS)[number] | null>(null);

  /* Sismo (USGS no alcanzable desde esta versión: sin datos inventados) */
  const [sismoMsg, setSismoMsg] = useState("Aún no se ha consultado el servicio de sismos.");
  const [sismoHora, setSismoHora] = useState<string>("");
  const [consultandoSismo, setConsultandoSismo] = useState(false);
  function consultarSismo() {
    setConsultandoSismo(true);
    setSismoMsg("Consultando sismos recientes en Chile (USGS)…");
    window.setTimeout(() => {
      setConsultandoSismo(false);
      setSismoHora(new Date().toLocaleTimeString("es-CL", { hour: "2-digit", minute: "2-digit", second: "2-digit", hour12: false }));
      setSismoMsg("No se pudo consultar la API de USGS desde esta versión, así que no mostramos sismos inventados. Vuelve a intentarlo con «Actualizar»; la consulta se repite sola cada 5 minutos.");
    }, 700);
  }
  useEffect(() => {
    const t0 = window.setTimeout(consultarSismo, 2500);
    const t = setInterval(consultarSismo, 5 * 60 * 1000);
    return () => { window.clearTimeout(t0); clearInterval(t); };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  /* GPS en vivo + SOS */
  const [gps, setGps] = useState<{ lat: number; lng: number; precision: number } | null>(null);
  const [gpsMsg, setGpsMsg] = useState("GPS apagado. Actívalo para ver tus coordenadas en vivo.");
  const [gpsActivo, setGpsActivo] = useState(false);
  const watchRef = useRef<number | null>(null);
  const copiaRef = useRef<HTMLTextAreaElement | null>(null);
  const [copiaMsg, setCopiaMsg] = useState("");

  function detenerGps() {
    if (watchRef.current !== null && "geolocation" in navigator) navigator.geolocation.clearWatch(watchRef.current);
    watchRef.current = null;
    setGpsActivo(false);
  }
  function alternarGps() {
    if (gpsActivo) {
      detenerGps();
      setGpsMsg("GPS apagado.");
      return;
    }
    if (!("geolocation" in navigator)) {
      setGpsMsg("Este navegador no ofrece geolocalización.");
      return;
    }
    setGpsMsg("Buscando señal GPS…");
    watchRef.current = navigator.geolocation.watchPosition(
      (pos) => {
        setGps({ lat: pos.coords.latitude, lng: pos.coords.longitude, precision: pos.coords.accuracy });
        setGpsActivo(true);
        setGpsMsg("GPS en vivo.");
      },
      () => {
        setGpsActivo(false);
        setGpsMsg("Sin permiso de ubicación. Actívalo en el navegador para ver tus coordenadas.");
      },
      { enableHighAccuracy: true, maximumAge: 5000, timeout: 15000 },
    );
    setGpsActivo(true);
  }
  useEffect(() => detenerGps, []);

  const textoUbicacion = gps
    ? `${gps.lat.toFixed(6)}, ${gps.lng.toFixed(6)} (precisión ±${Math.round(gps.precision)} m)`
    : "Sin ubicación GPS todavía";
  const textoSos = gps
    ? `SOS — Necesito ayuda. Mi ubicación: https://maps.google.com/?q=${gps.lat.toFixed(6)},${gps.lng.toFixed(6)} (precisión ±${Math.round(gps.precision)} m)`
    : "SOS — Necesito ayuda. Aún no tengo ubicación GPS; activa el GPS en la app y reenvía.";
  const urlSosWhats = `https://wa.me/?text=${encodeURIComponent(textoSos)}`;
  const urlSosSms = `sms:?&body=${encodeURIComponent(textoSos)}`;

  const [sosProgreso, setSosProgreso] = useState(0);
  const [sosListo, setSosListo] = useState(false);
  const sosTimerRef = useRef<number | null>(null);
  function iniciarSos() {
    if (sosTimerRef.current !== null) return;
    setSosListo(false);
    const inicio = Date.now();
    sosTimerRef.current = window.setInterval(() => {
      const p = Math.min(100, ((Date.now() - inicio) / 2000) * 100);
      setSosProgreso(p);
      if (p >= 100) {
        cancelarSos();
        setSosProgreso(100);
        setSosListo(true);
        if (!gps) alternarGps();
        window.open(urlSosWhats, "_blank", "noopener,noreferrer");
      }
    }, 50);
  }
  function cancelarSos() {
    if (sosTimerRef.current !== null) window.clearInterval(sosTimerRef.current);
    sosTimerRef.current = null;
  }
  function soltarSos() {
    if (sosProgreso < 100) {
      cancelarSos();
      setSosProgreso(0);
    }
  }
  useEffect(() => cancelarSos, []);

  function copiarUbicacion() {
    const el = copiaRef.current;
    if (!el) return;
    el.value = textoUbicacion;
    el.select();
    el.setSelectionRange(0, el.value.length);
    const ok = document.execCommand("copy");
    setCopiaMsg(ok ? "Ubicación copiada." : "No se pudo copiar; selecciona el texto y cópialo manualmente.");
  }

  /* Estado de cuarteles (persistente) */
  const [estados, setEstados] = useState<Record<string, EstadoCuartel>>(() =>
    Object.fromEntries(CUARTLES_FALLBACK()),
  );
  function CUARTLES_FALLBACK() {
    return CUARTELES.map((c) => [c.id, "Operativo" as EstadoCuartel]);
  }
  const cuartelRecRef = useRef<Record<string, string>>({});
  const [cuartelMsg, setCuartelMsg] = useState("Cargando estados guardados…");
  const [guardandoCuartel, setGuardandoCuartel] = useState<string>("");

  useEffect(() => {
    let vivo = true;
    const t = window.setTimeout(() => {
    cargarCuarteles()
      .then((recs) => {
        if (!vivo) return;
        const mapa: Record<string, EstadoCuartel> = {};
        recs.forEach((r) => {
          const cid = r.value?.cuartelId;
          const est = r.value?.estado;
          if (cid && est && (ESTADOS as readonly string[]).includes(est)) {
            mapa[cid] = est as EstadoCuartel;
            cuartelRecRef.current[cid] = r.id;
          }
        });
        if (Object.keys(mapa).length) setEstados((prev) => ({ ...prev, ...mapa }));
        setCuartelMsg("Toca un cuartel para cambiar su estado; se guarda automáticamente.");
      })
      .catch(() => {
        if (vivo) setCuartelMsg("No se pudieron cargar los estados guardados. Toca un cuartel para intentarlo de nuevo al guardar.");
      });
    }, 400);
    return () => { vivo = false; window.clearTimeout(t); };
  }, []);

  async function ciclarCuartel(id: string) {
    if (guardandoCuartel) return;
    const actual = estados[id] ?? "Operativo";
    const siguiente = ESTADOS[(ESTADOS.indexOf(actual) + 1) % ESTADOS.length];
    setEstados((prev) => ({ ...prev, [id]: siguiente }));
    setGuardandoCuartel(id);
    setCuartelMsg("Guardando estado…");
    try {
      const recId = cuartelRecRef.current[id];
      const rec = recId ? await reemplazarCuartel(recId, id, siguiente) : await crearCuartel(id, siguiente);
      cuartelRecRef.current[id] = rec.id;
      setCuartelMsg("Estado guardado.");
    } catch {
      setEstados((prev) => ({ ...prev, [id]: actual }));
      setCuartelMsg("No se pudo guardar el estado; se mantuvo el anterior. Revisa tu conexión.");
    } finally {
      setGuardandoCuartel("");
    }
  }

  /* Última clave (persistente) */
  const [claveSel, setClaveSel] = useState<string>("10-0");
  const [claveDesc, setClaveDesc] = useState("");
  const [claveDir, setClaveDir] = useState("");
  const [historial, setHistorial] = useState<ClaveRecord[]>([]);
  const [claveMsg, setClaveMsg] = useState("Cargando historial…");
  const [guardandoClave, setGuardandoClave] = useState(false);
  const claveIdemRef = useRef<string>("");

  useEffect(() => {
    let vivo = true;
    const t = window.setTimeout(() => {
    cargarClaves()
      .then((recs) => {
        if (!vivo) return;
        const orden = [...recs].sort((a, b) =>
          String(b.value?.horaISO ?? b.created_at ?? "").localeCompare(String(a.value?.horaISO ?? a.created_at ?? "")),
        );
        setHistorial(orden.slice(0, 8));
        setClaveMsg(orden.length ? "Historial cargado." : "Aún no hay claves registradas.");
      })
      .catch(() => {
        if (vivo) setClaveMsg("No se pudo cargar el historial de claves.");
      });
    }, 400);
    return () => { vivo = false; window.clearTimeout(t); };
  }, []);

  async function registrarClave() {
    if (guardandoClave) return;
    setGuardandoClave(true);
    setClaveMsg("Guardando clave…");
    const value = {
      clave: claveSel,
      descripcion: claveDesc.trim(),
      direccion: claveDir.trim(),
      horaISO: new Date().toISOString(),
    };
    try {
      if (!claveIdemRef.current) claveIdemRef.current = `clave-${Date.now()}-${Math.random().toString(36).slice(2)}`;
      const rec = await crearClave(value, claveIdemRef.current);
      claveIdemRef.current = "";
      setHistorial((prev) => [rec, ...prev].slice(0, 8));
      setClaveDesc("");
      setClaveDir("");
      setClaveMsg(`Clave ${value.clave} registrada a las ${new Date(value.horaISO).toLocaleTimeString("es-CL", { hour: "2-digit", minute: "2-digit", hour12: false })}.`);
    } catch {
      setClaveMsg("No se pudo guardar la clave. Revisa tu conexión e inténtalo de nuevo.");
    } finally {
      setGuardandoClave(false);
    }
  }

  /* Buscador */
  const [consulta, setConsulta] = useState("");
  const urlBusqueda = consulta.trim()
    ? `https://www.google.com/search?q=${encodeURIComponent(consulta.trim())}`
    : "https://www.google.com/";

  /* Instalación PWA */
  const [installEvent, setInstallEvent] = useState<PromptInstalacion | null>(null);
  const [installMsg, setInstallMsg] = useState("");
  const [instalada, setInstalada] = useState<boolean>(() => esStandalone());
  const [mostrarInstrucciones, setMostrarInstrucciones] = useState(false);
  const [dispositivo, setDispositivo] = useState<Dispositivo>(() => detectarDispositivo());

  /* Manifest PWA + meta tags móviles, generados en la propia app. */
  useEffect(() => {
    const iniciar = () => {
    try {
      const ponerMeta = (name: string, content: string) => {
        let meta = document.head.querySelector<HTMLMetaElement>(`meta[name="${name}"]`);
        if (!meta) {
          meta = document.createElement("meta");
          meta.name = name;
          document.head.appendChild(meta);
        }
        meta.content = content;
      };
      ponerMeta("theme-color", "#04222b");
      ponerMeta("mobile-web-app-capable", "yes");
      ponerMeta("apple-mobile-web-app-capable", "yes");
      ponerMeta("apple-mobile-web-app-status-bar-style", "black-translucent");
      ponerMeta("apple-mobile-web-app-title", "Liquid");

      const icono192 = iconoPwa(192);
      const icono512 = iconoPwa(512);
      const iconoApple = iconoPwa(180);
      if (iconoApple && !document.head.querySelector('link[rel="apple-touch-icon"]')) {
        const apple = document.createElement("link");
        apple.rel = "apple-touch-icon";
        apple.href = iconoApple;
        document.head.appendChild(apple);
      }
      const manifest = {
        name: "Liquid Theme Emergencias",
        short_name: "Liquid",
        lang: "es",
        display: "standalone",
        orientation: "portrait",
        start_url: ".",
        scope: ".",
        theme_color: "#04222b",
        background_color: "#031014",
        icons: [
          ...(icono192 ? [{ src: icono192, sizes: "192x192", type: "image/png", purpose: "any" }] : []),
          ...(icono512 ? [{ src: icono512, sizes: "512x512", type: "image/png", purpose: "any maskable" }] : []),
        ],
      };
      const url = URL.createObjectURL(new Blob([JSON.stringify(manifest)], { type: "application/manifest+json" }));
      let link = document.head.querySelector<HTMLLinkElement>('link[rel="manifest"]');
      if (!link) {
        link = document.createElement("link");
        link.rel = "manifest";
        document.head.appendChild(link);
      }
      link.href = url;
    } catch { /* el botón sigue ofreciendo las instrucciones manuales */ }
    };
    if ("requestIdleCallback" in window) {
      (window as unknown as { requestIdleCallback: (cb: () => void, opts?: { timeout: number }) => void }).requestIdleCallback(iniciar, { timeout: 3000 });
    } else {
      window.setTimeout(iniciar, 1200);
    }
  }, []);

  useEffect(() => {
    const handler = (e: Event) => { e.preventDefault(); setInstallEvent(e as PromptInstalacion); };
    const alInstalar = () => {
      setInstalada(true);
      setInstallEvent(null);
      setInstallMsg("¡Listo! Liquid quedó instalada en tu pantalla de inicio.");
    };
    window.addEventListener("beforeinstallprompt", handler);
    window.addEventListener("appinstalled", alInstalar);
    let mq: MediaQueryList | null = null;
    const alCambiarModo = () => setInstalada(esStandalone());
    try {
      mq = window.matchMedia("(display-mode: standalone)");
      mq.addEventListener?.("change", alCambiarModo);
    } catch { /* sin matchMedia */ }
    setInstalada(esStandalone());
    return () => {
      window.removeEventListener("beforeinstallprompt", handler);
      window.removeEventListener("appinstalled", alInstalar);
      mq?.removeEventListener?.("change", alCambiarModo);
    };
  }, []);

  async function instalar() {
    if (instalada) {
      setInstallMsg("Ya estás usando Liquid como app instalada en este dispositivo.");
      setMostrarInstrucciones((v) => !v);
      return;
    }
    if (installEvent) {
      try {
        await installEvent.prompt();
        const eleccion = installEvent.userChoice ? await installEvent.userChoice : null;
        setInstallEvent(null);
        if (eleccion?.outcome === "accepted") {
          setInstallMsg("Instalando… busca el icono «Liquid» en tu pantalla de inicio.");
        } else {
          setInstallMsg("Instalación cancelada. Puedes intentarlo de nuevo con estos pasos:");
          setMostrarInstrucciones(true);
        }
      } catch {
        setInstallEvent(null);
        setInstallMsg("El instalador no se pudo abrir. Sigue estos pasos:");
        setMostrarInstrucciones(true);
      }
    } else {
      setDispositivo(detectarDispositivo());
      setMostrarInstrucciones(true);
      setInstallMsg("");
    }
  }

  const sucia = borrador !== notaGuardada;

  return (
    <div
      data-safe-area-inset-root
      className="relative min-h-[100dvh] overflow-x-clip text-[var(--ink)]"
      style={{ boxSizing: "border-box", paddingTop: "var(--safe-area-inset-top)", background: "radial-gradient(120% 70% at 15% 0%, #0a4a3a 0%, transparent 55%), radial-gradient(110% 70% at 90% 10%, #073a63 0%, transparent 55%), linear-gradient(180deg,#04141c 0%,#031014 55%,#02181f 100%)" }}
    >
      {/* Olas líquidas */}
      <div aria-hidden className="pointer-events-none fixed inset-x-0 bottom-0 h-[46dvh] overflow-hidden opacity-70">
        <div className="wave-track absolute bottom-0 left-0 flex w-[200%]">
          {[0, 1].map((i) => (
            <svg key={i} viewBox="0 0 600 180" preserveAspectRatio="none" className="h-[38dvh] w-1/2 shrink-0">
              <path d="M0,90 C100,30 200,150 300,90 C400,30 500,150 600,90 L600,180 L0,180 Z" fill="rgba(34,200,255,.16)" />
            </svg>
          ))}
        </div>
        <div className="wave-track-slow absolute bottom-0 left-0 flex w-[200%]">
          {[0, 1].map((i) => (
            <svg key={i} viewBox="0 0 600 180" preserveAspectRatio="none" className="h-[28dvh] w-1/2 shrink-0">
              <path d="M0,110 C120,50 220,160 340,105 C450,55 520,140 600,100 L600,180 L0,180 Z" fill="rgba(43,255,154,.14)" />
            </svg>
          ))}
        </div>
      </div>
      {/* Gotas de cristal */}
      <div aria-hidden className="pointer-events-none fixed inset-0 overflow-hidden">
        {[
          "left-[8%] top-[16%] h-10 w-10", "left-[82%] top-[12%] h-14 w-14",
          "left-[70%] top-[46%] h-7 w-7", "left-[14%] top-[62%] h-8 w-8",
          "left-[88%] top-[74%] h-10 w-10", "left-[45%] top-[8%] h-6 w-6",
        ].map((pos, i) => (
          <span key={i} className={`droplet glass-soft absolute rounded-full ${pos}`} style={{ animationDelay: `${i * 0.9}s` }}>
            <span className="absolute left-[22%] top-[16%] h-[28%] w-[36%] rounded-full bg-white/70 blur-[2px]" />
          </span>
        ))}
      </div>

      <main className="relative mx-auto w-full max-w-md px-4 pb-12 pt-5 sm:max-w-2xl lg:max-w-4xl">
        <header className="flex flex-wrap items-center justify-between gap-3">
          <h1 className="min-w-0 text-xl font-extrabold leading-tight sm:text-2xl">Liquid Theme Emergencias</h1>
          <div className="flex shrink-0 flex-wrap items-center gap-2">
            {instalada && (
              <span className="glass-soft flex items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-bold text-[var(--neon)]">
                <Check size={14} /> App instalada
              </span>
            )}
            <button
              type="button"
              onClick={instalar}
              className="flex items-center gap-1.5 rounded-full bg-gradient-to-r from-[var(--neon)] to-[var(--electric)] px-4 py-2 text-sm font-extrabold text-[#03222b] shadow-[0_0_20px_rgba(43,255,154,.4)]"
            >
              <Download size={16} /> Instalar en el celular
            </button>
          </div>
        </header>

        {/* Instalar en el celular */}
        <section aria-label="Instalar en el celular" className="glass relative mt-4 overflow-hidden rounded-[2rem] p-5">
          <span aria-hidden className="pointer-events-none absolute -right-10 -top-14 h-36 w-36 rounded-full bg-[rgba(43,255,154,.30)] blur-3xl" />
          <span aria-hidden className="pointer-events-none absolute -bottom-16 -left-8 h-36 w-36 rounded-full bg-[rgba(34,200,255,.32)] blur-3xl" />
          <div className="relative flex flex-wrap items-center gap-4">
            <span className="flex h-16 w-16 shrink-0 items-center justify-center rounded-[1.4rem] bg-gradient-to-br from-[var(--neon)] to-[var(--electric)] text-[#03222b] shadow-[0_0_28px_rgba(43,255,154,.5)]">
              {instalada ? <Check size={34} /> : <Smartphone size={34} />}
            </span>
            <div className="min-w-[10rem] flex-1">
              <p className="text-xl font-extrabold leading-tight">
                {instalada ? "App instalada" : "Instalar en el celular"}
              </p>
              <p className="mt-1 text-sm leading-relaxed text-[var(--muted)]">
                {instalada
                  ? "Ya la estás usando como app en este dispositivo."
                  : installEvent
                    ? "Toca el botón y confirma en el instalador de tu navegador."
                    : "Agrégala a tu pantalla de inicio y ábrela como una app, sin tienda."}
              </p>
            </div>
          </div>
          <div className="relative mt-4 flex flex-wrap gap-2">
            <button
              type="button"
              onClick={instalar}
              className="flex items-center gap-2 rounded-full bg-gradient-to-r from-[var(--neon)] to-[var(--electric)] px-6 py-3 text-base font-extrabold text-[#03222b] shadow-[0_0_24px_rgba(43,255,154,.45)]"
            >
              {instalada ? <Check size={20} /> : <Download size={20} />}
              {instalada ? "App instalada" : "Instalar en el celular"}
            </button>
            <button
              type="button"
              onClick={() => setMostrarInstrucciones((v) => !v)}
              aria-expanded={mostrarInstrucciones}
              className="glass-soft flex items-center gap-1.5 rounded-full px-5 py-3 text-sm font-bold"
            >
              {mostrarInstrucciones ? "Ocultar instrucciones" : "Ver instrucciones"}
              <ChevronDown size={18} className={`transition-transform ${mostrarInstrucciones ? "rotate-180" : ""}`} />
            </button>
          </div>
          {installMsg && <p className="relative mt-3 text-sm text-[var(--muted)]" role="status">{installMsg}</p>}

          {mostrarInstrucciones && (
            <div className="relative mt-4">
              <div className="flex flex-wrap gap-2" role="group" aria-label="Elegir dispositivo">
                {([
                  { id: "android", nombre: "Android Chrome", Icono: Smartphone },
                  { id: "iphone", nombre: "iPhone Safari", Icono: Share },
                  { id: "escritorio", nombre: "Computador", Icono: Monitor },
                ] as const).map(({ id, nombre, Icono }) => (
                  <button
                    key={id}
                    type="button"
                    onClick={() => setDispositivo(id)}
                    aria-pressed={dispositivo === id}
                    className={`flex items-center gap-1.5 rounded-full px-3.5 py-2 text-sm font-bold ${dispositivo === id ? "bg-gradient-to-r from-[var(--neon)] to-[var(--electric)] text-[#03222b]" : "glass-soft text-[var(--ink)]"}`}
                  >
                    <Icono size={16} /> {nombre}
                  </button>
                ))}
              </div>

              {dispositivo === "android" && (
                <ol className="glass-soft mt-3 list-decimal space-y-2 rounded-3xl px-8 py-4 text-sm leading-relaxed">
                  <li>Abre esta página en <strong>Chrome</strong> en tu Android.</li>
                  <li>Toca el menú <MoreVertical size={15} className="inline align-[-2px]" aria-label="tres puntos" /> de arriba a la derecha.</li>
                  <li>Elige <strong>«Instalar aplicación»</strong> o <strong>«Agregar a pantalla principal»</strong>.</li>
                  <li>Confirma con <strong>«Instalar»</strong>. El icono «Liquid» quedará en tu pantalla de inicio.</li>
                </ol>
              )}
              {dispositivo === "iphone" && (
                <ol className="glass-soft mt-3 list-decimal space-y-2 rounded-3xl px-8 py-4 text-sm leading-relaxed">
                  <li>Abre esta página en <strong>Safari</strong> en tu iPhone.</li>
                  <li>Toca <strong>Compartir</strong> <Share size={15} className="inline align-[-2px]" aria-label="icono compartir" /> en la barra de abajo.</li>
                  <li>Desliza y elige <strong>«Agregar a pantalla de inicio»</strong>.</li>
                  <li>Toca <strong>«Agregar»</strong>. El icono «Liquid» quedará en tu pantalla de inicio.</li>
                </ol>
              )}
              {dispositivo === "escritorio" && (
                <ol className="glass-soft mt-3 list-decimal space-y-2 rounded-3xl px-8 py-4 text-sm leading-relaxed">
                  <li>Abre esta página en <strong>Chrome</strong> o <strong>Edge</strong> en tu computador.</li>
                  <li>Toca el icono de <strong>instalar</strong> a la derecha de la barra de direcciones (un monitor con una flecha), o abre el menú <MoreVertical size={15} className="inline align-[-2px]" aria-label="tres puntos" />.</li>
                  <li>Elige <strong>«Instalar Liquid Theme Emergencias…»</strong> y confirma con <strong>«Instalar»</strong>.</li>
                </ol>
              )}
            </div>
          )}
        </section>

        {/* Reloj */}
        <section className="glass relative mt-5 overflow-hidden rounded-[2rem] px-5 py-7 text-center">
          <span aria-hidden className="pointer-events-none absolute -left-10 -top-16 h-40 w-40 rounded-full bg-[rgba(43,255,154,.25)] blur-3xl" />
          <span aria-hidden className="pointer-events-none absolute -bottom-16 -right-8 h-40 w-40 rounded-full bg-[rgba(34,200,255,.30)] blur-3xl" />
          <p className="relative text-sm font-semibold capitalize tracking-wide text-[var(--muted)]">{fecha}</p>
          <p className="neon-text relative mt-1 font-extralight leading-none tabular-nums" style={{ fontSize: "clamp(3.4rem,17vw,6.5rem)" }}>
            {hora.slice(0, 5)}
            <span className="align-baseline text-[0.38em] font-light text-[var(--electric)]">:{hora.slice(6)}</span>
          </p>
          <p className="relative mt-2 text-sm text-[var(--muted)]">Hora local, actualizada cada segundo</p>
        </section>

        {/* Buscador */}
        <section aria-label="Buscador web" className="glass mt-4 flex items-center gap-2 rounded-full p-2 pl-4">
          <Search size={20} className="shrink-0 text-[var(--neon)]" />
          <input
            value={consulta}
            onChange={(e) => setConsulta(e.target.value)}
            placeholder="Buscar en la web…"
            aria-label="Buscar en la web"
            className="min-w-0 flex-1 bg-transparent text-base text-[var(--ink)] outline-none placeholder:text-[var(--muted)]"
          />
          <a
            href={urlBusqueda}
            target="_blank"
            rel="noopener noreferrer"
            className="shrink-0 rounded-full bg-gradient-to-r from-[var(--neon)] to-[var(--electric)] px-4 py-2 text-sm font-bold text-[#03222b]"
          >
            Buscar
          </a>
        </section>

        {/* Accesos rápidos */}
        <section aria-label="Accesos rápidos" className="mt-5">
          <h2 className="text-base font-bold">Accesos rápidos</h2>
          <div className="mt-3 grid grid-cols-3 gap-3 sm:grid-cols-6">
            {ACCESOS.map(({ nombre, href, Icono, color }) => (
              <a key={nombre} href={href} target="_blank" rel="noopener noreferrer" className="glass flex flex-col items-center gap-2 rounded-3xl px-2 py-4 text-center">
                <span className="glass-soft flex h-12 w-12 items-center justify-center rounded-2xl" style={{ color }}>
                  <Icono size={26} />
                </span>
                <span className="text-xs font-semibold [overflow-wrap:anywhere]">{nombre}</span>
              </a>
            ))}
          </div>
        </section>

        {/* Widget EMERGENCIAS 2x2 */}
        <section aria-label="Emergencias" className="glass mt-5 rounded-[2rem] p-5">
          <h2 className="flex items-center gap-2 text-base font-extrabold tracking-wide">
            <Siren size={20} className="text-[#ff5d5d]" /> EMERGENCIAS
          </h2>
          <div className="mt-3 grid grid-cols-2 gap-3">
            {EMERGENCIAS.map((e) => (
              <button
                key={e.numero}
                type="button"
                onClick={() => setLlamadaPendiente(e)}
                className="glass-soft flex flex-col items-center gap-1.5 rounded-3xl px-3 py-4 text-center"
                style={{ background: `linear-gradient(145deg, ${e.fondo}, rgba(255,255,255,.05))` }}
              >
                <span className="flex h-12 w-12 items-center justify-center rounded-2xl" style={{ color: e.color, background: e.fondo }}>
                  <e.Icono size={28} />
                </span>
                <span className="text-2xl font-extrabold tabular-nums" style={{ color: e.color }}>{e.numero}</span>
                <span className="text-sm font-bold">{e.nombre}</span>
              </button>
            ))}
          </div>
          <p className="mt-3 text-center text-xs text-[var(--muted)]">Al tocar un número te pediremos confirmación antes de llamar.</p>
        </section>

        <div className="mt-4 grid gap-4 md:grid-cols-2">
          {/* Clima */}
          <section aria-label="Clima" className="glass rounded-[2rem] p-5">
            <div className="flex items-start justify-between gap-3">
              <h2 className="flex items-center gap-2 text-base font-bold"><CloudSun size={20} className="text-[var(--electric)]" /> Clima</h2>
              <button type="button" onClick={usarUbicacion} disabled={buscandoUbicacion} className="glass-soft flex shrink-0 items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-semibold disabled:opacity-60">
                <LocateFixed size={14} /> Mi ubicación
              </button>
            </div>
            <p className="mt-3 text-2xl font-semibold">{ciudad}</p>
            <div className="mt-2 flex flex-wrap gap-2">
              {CIUDADES.map((c) => (
                <button
                  key={c}
                  type="button"
                  onClick={() => { setCiudad(c); setUbicacionMsg(""); }}
                  aria-pressed={ciudad === c}
                  className={`rounded-full px-3 py-1.5 text-sm font-semibold ${ciudad === c ? "bg-gradient-to-r from-[var(--neon)] to-[var(--electric)] text-[#03222b]" : "glass-soft text-[var(--ink)]"}`}
                >
                  {c}
                </button>
              ))}
            </div>
            <dl className="mt-4 grid grid-cols-3 gap-2 text-center">
              <div className="glass-soft rounded-2xl px-2 py-3">
                <Thermometer size={16} className="mx-auto text-[var(--neon)]" />
                <dt className="mt-1 text-[11px] text-[var(--muted)]">Temperatura</dt>
                <dd className="text-lg font-bold">—°</dd>
              </div>
              <div className="glass-soft rounded-2xl px-2 py-3">
                <Wind size={16} className="mx-auto text-[var(--electric)]" />
                <dt className="mt-1 text-[11px] text-[var(--muted)]">Condición</dt>
                <dd className="text-lg font-bold">—</dd>
              </div>
              <div className="glass-soft rounded-2xl px-2 py-3">
                <Droplets size={16} className="mx-auto text-[var(--neon)]" />
                <dt className="mt-1 text-[11px] text-[var(--muted)]">Máx / Mín</dt>
                <dd className="text-lg font-bold">— / —</dd>
              </div>
            </dl>
            <div className="mt-3 flex justify-between gap-1 text-center" aria-label="Pronóstico por horas">
              {["Ahora", "+1 h", "+2 h", "+3 h", "+4 h", "+5 h"].map((h) => (
                <div key={h} className="glass-soft min-w-0 flex-1 rounded-xl px-1 py-2">
                  <p className="text-[11px] text-[var(--muted)]">{h}</p>
                  <p className="text-sm font-bold">—°</p>
                </div>
              ))}
            </div>
            <p className="mt-3 text-sm leading-relaxed text-[var(--muted)]">
              {ubicacionMsg || "El pronóstico en vivo no está disponible en esta versión, así que no mostramos cifras inventadas. Puedes elegir tu ciudad o detectar tu ubicación."}
            </p>
            <button type="button" onClick={usarUbicacion} disabled={buscandoUbicacion} className="glass-soft mt-2 flex items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-semibold disabled:opacity-60">
              <RefreshCw size={14} /> Reintentar ubicación
            </button>
          </section>

          {/* Brújula */}
          <section aria-label="Brújula" className="glass rounded-[2rem] p-5">
            <h2 className="flex items-center gap-2 text-base font-bold"><Compass size={20} className="text-[var(--neon)]" /> Brújula</h2>
            <div className="relative mx-auto mt-4 h-44 w-44">
              <div className="glass-soft absolute inset-0 rounded-full" />
              {(["N", "E", "S", "O"] as const).map((p, i) => (
                <span
                  key={p}
                  className={`absolute text-sm font-extrabold ${p === "N" ? "text-[var(--neon)]" : "text-[var(--muted)]"}`}
                  style={{
                    left: "50%", top: "50%",
                    transform: `translate(-50%,-50%) rotate(${i * 90}deg) translateY(-70px) rotate(${-i * 90}deg)`,
                  }}
                >
                  {p}
                </span>
              ))}
              <div
                aria-hidden
                className="absolute inset-0 transition-transform duration-300 ease-out"
                style={{ transform: `rotate(${rumbo ?? 0}deg)` }}
              >
                <span className="absolute left-1/2 top-[14%] h-[36%] w-2 -translate-x-1/2 rounded-full bg-gradient-to-t from-transparent to-[var(--neon)] shadow-[0_0_14px_rgba(43,255,154,.8)]" />
                <span className="absolute bottom-[14%] left-1/2 h-[36%] w-2 -translate-x-1/2 rounded-full bg-gradient-to-b from-transparent to-[var(--electric)] opacity-70" />
              </div>
              <span className="glass-soft absolute left-1/2 top-1/2 flex h-14 w-14 -translate-x-1/2 -translate-y-1/2 items-center justify-center rounded-full text-sm font-extrabold">
                {rumbo !== null ? `${rumbo}°` : "—°"}
              </span>
            </div>
            <p className="mt-3 text-center text-lg font-bold">
              {rumbo !== null ? `Rumbo ${cardinal(rumbo)} · ${rumbo}°` : "Sin lectura todavía"}
            </p>
            <p className="mt-1 text-center text-sm text-[var(--muted)]">{brujulaMsg}</p>
            <button
              type="button"
              onClick={activarBrujula}
              className="mt-4 w-full rounded-full bg-gradient-to-r from-[var(--neon)] to-[var(--electric)] px-4 py-2.5 text-sm font-bold text-[#03222b]"
            >
              {brujulaActiva ? "Apagar sensores" : "Activar sensores"}
            </button>
          </section>

          {/* Música */}
          <section aria-label="Reproductor de música" className="glass rounded-[2rem] p-5">
            <h2 className="flex items-center gap-2 text-base font-bold"><Music2 size={20} className="text-[var(--electric)]" /> Música</h2>
            <p className="mt-3 text-xl font-bold [overflow-wrap:anywhere]">{pista.titulo}</p>
            <p className="text-sm text-[var(--muted)]">{pista.detalle} · tonos generados en tu dispositivo</p>
            <div className="mt-4 h-2 overflow-hidden rounded-full bg-white/10" role="progressbar" aria-valuenow={progreso} aria-valuemin={0} aria-valuemax={pista.duracion} aria-label="Progreso de la pista">
              <div className="h-full rounded-full bg-gradient-to-r from-[var(--neon)] to-[var(--electric)] transition-[width] duration-500" style={{ width: `${(progreso / pista.duracion) * 100}%` }} />
            </div>
            <p className="mt-1.5 flex justify-between text-xs tabular-nums text-[var(--muted)]">
              <span>{fmtTiempo(progreso)}</span><span>{fmtTiempo(pista.duracion)}</span>
            </p>
            <div className="mt-3 flex items-center justify-center gap-3">
              <button type="button" aria-label="Pista anterior" onClick={() => cambiarPista(pistaIdx - 1)} className="glass-soft flex h-11 w-11 items-center justify-center rounded-full">
                <SkipBack size={20} />
              </button>
              <button type="button" aria-label={sonando ? "Pausar" : "Reproducir"} onClick={alternarPlay} className="flex h-14 w-14 items-center justify-center rounded-full bg-gradient-to-br from-[var(--neon)] to-[var(--electric)] text-[#03222b] shadow-[0_0_24px_rgba(43,255,154,.45)]">
                {sonando ? <Pause size={26} /> : <Play size={26} className="ml-0.5" />}
              </button>
              <button type="button" aria-label="Pista siguiente" onClick={() => cambiarPista(pistaIdx + 1)} className="glass-soft flex h-11 w-11 items-center justify-center rounded-full">
                <SkipForward size={20} />
              </button>
            </div>
            <label className="mt-4 flex items-center gap-3 text-sm text-[var(--muted)]">
              Volumen
              <input
                type="range" min={0} max={1} step={0.05} value={volumen}
                onChange={(e) => setVolumen(Number(e.target.value))}
                aria-label="Volumen"
                className="min-w-0 flex-1 accent-[#2bff9a]"
              />
              <span className="tabular-nums">{Math.round(volumen * 100)}%</span>
            </label>
            <ul className="mt-4 space-y-2">
              {PISTAS.map((p, i) => (
                <li key={p.id}>
                  <button
                    type="button"
                    onClick={() => { setPistaIdx(i); setProgreso(0); reproducir(i); }}
                    aria-pressed={i === pistaIdx}
                    className={`flex w-full items-center gap-3 rounded-2xl px-3.5 py-2.5 text-left ${i === pistaIdx ? "bg-gradient-to-r from-[rgba(43,255,154,.28)] to-[rgba(34,200,255,.28)]" : "glass-soft"}`}
                  >
                    {i === pistaIdx && sonando ? <Pause size={16} className="shrink-0 text-[var(--neon)]" /> : <Play size={16} className="shrink-0 text-[var(--electric)]" />}
                    <span className="min-w-0">
                      <span className="block truncate text-sm font-bold">{p.titulo}</span>
                      <span className="block truncate text-xs text-[var(--muted)]">{p.detalle}</span>
                    </span>
                    <span className="ml-auto shrink-0 text-xs tabular-nums text-[var(--muted)]">{fmtTiempo(p.duracion)}</span>
                  </button>
                </li>
              ))}
            </ul>
            <p className="mt-3 text-sm text-[var(--muted)]">La carga de archivos de audio del dispositivo no está disponible en esta versión; la lista integrada sí suena.</p>
          </section>

          {/* Nota rápida */}
          <section aria-label="Nota rápida" className="glass rounded-[2rem] p-5">
            <h2 className="flex items-center gap-2 text-base font-bold"><NotebookPen size={20} className="text-[var(--neon)]" /> Nota rápida</h2>
            <textarea
              value={borrador}
              onChange={(e) => setBorrador(e.target.value)}
              rows={6}
              maxLength={4000}
              placeholder="Escribe algo para recordar…"
              aria-label="Texto de la nota"
              className="glass-soft mt-3 w-full resize-y rounded-3xl p-4 text-base leading-relaxed text-[var(--ink)] outline-none placeholder:text-[var(--muted)] [overflow-wrap:anywhere]"
            />
            <div className="mt-3 flex flex-wrap items-center gap-2">
              <button
                type="button"
                onClick={guardarNota}
                disabled={guardando || !sucia}
                className="rounded-full bg-gradient-to-r from-[var(--neon)] to-[var(--electric)] px-5 py-2.5 text-sm font-bold text-[#03222b] disabled:opacity-50"
              >
                {guardando ? "Guardando…" : "Guardar nota"}
              </button>
              <button
                type="button"
                onClick={() => { setBorrador(notaGuardada); setNotaMsg("Cambios descartados."); }}
                disabled={!sucia || guardando}
                className="glass-soft rounded-full px-4 py-2.5 text-sm font-semibold disabled:opacity-50"
              >
                Descartar
              </button>
              <span className="ml-auto text-xs tabular-nums text-[var(--muted)]">{borrador.length}/4000</span>
            </div>
            <p className="mt-3 text-sm text-[var(--muted)]" role="status">
              {sucia ? "Tienes cambios sin guardar." : notaMsg}
            </p>
          </section>

          {/* Panel de Emergencias completo */}
          <section aria-label="Panel de emergencias" className="glass rounded-[2rem] p-5">
            <h2 className="flex items-center gap-2 text-base font-bold"><PhoneCall size={20} className="text-[#ff5d5d]" /> Panel de Emergencias</h2>
            <ul className="mt-3 space-y-2">
              {EMERGENCIAS.map((e) => (
                <li key={e.numero} className="glass-soft flex items-center gap-3 rounded-3xl px-3.5 py-3">
                  <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-2xl" style={{ color: e.color, background: e.fondo }}>
                    <e.Icono size={24} />
                  </span>
                  <span className="min-w-0 flex-1">
                    <span className="block text-sm font-bold">{e.numero} · {e.nombre}</span>
                    <span className="block text-xs leading-relaxed text-[var(--muted)]">{e.descripcion}</span>
                  </span>
                  <button
                    type="button"
                    onClick={() => setLlamadaPendiente(e)}
                    className="shrink-0 rounded-full px-4 py-2 text-sm font-bold text-[#1a0505]"
                    style={{ background: e.color }}
                  >
                    Llamar
                  </button>
                </li>
              ))}
            </ul>
          </section>

          {/* Alerta de sismo */}
          <section aria-label="Alerta de sismo" className="glass rounded-[2rem] p-5">
            <div className="flex items-start justify-between gap-3">
              <h2 className="flex items-center gap-2 text-base font-bold"><Activity size={20} className="text-[#ffd166]" /> Alerta de sismo</h2>
              <button type="button" onClick={consultarSismo} disabled={consultandoSismo} className="glass-soft flex shrink-0 items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-semibold disabled:opacity-60">
                <RefreshCw size={14} className={consultandoSismo ? "animate-spin" : ""} /> Actualizar
              </button>
            </div>
            <dl className="mt-4 grid grid-cols-3 gap-2 text-center">
              <div className="glass-soft rounded-2xl px-2 py-3">
                <dt className="text-[11px] text-[var(--muted)]">Magnitud</dt>
                <dd className="text-lg font-bold">—</dd>
              </div>
              <div className="glass-soft rounded-2xl px-2 py-3">
                <dt className="text-[11px] text-[var(--muted)]">Profundidad</dt>
                <dd className="text-lg font-bold">— km</dd>
              </div>
              <div className="glass-soft rounded-2xl px-2 py-3">
                <dt className="text-[11px] text-[var(--muted)]">Hace</dt>
                <dd className="text-lg font-bold">—</dd>
              </div>
            </dl>
            <p className="mt-3 text-sm text-[var(--muted)]">Lugar: — (Chile / cerca de tu ubicación)</p>
            <p className="mt-2 text-sm leading-relaxed text-[var(--muted)]" role="status">{sismoMsg}</p>
            {sismoHora && <p className="mt-2 text-xs tabular-nums text-[var(--muted)]">Último intento: {sismoHora} · auto-refresco cada 5 minutos</p>}
          </section>

          {/* Estado de cuarteles */}
          <section aria-label="Estado de cuarteles" className="glass rounded-[2rem] p-5">
            <h2 className="flex items-center gap-2 text-base font-bold"><Flame size={20} className="text-[#ff5d5d]" /> Estado de cuarteles</h2>
            <ul className="mt-3 space-y-2">
              {CUARTELES.map((c) => {
                const est = estados[c.id] ?? "Operativo";
                return (
                  <li key={c.id}>
                    <button
                      type="button"
                      onClick={() => ciclarCuartel(c.id)}
                      disabled={guardandoCuartel === c.id}
                      aria-label={`${c.nombre}: ${est}. Tocar para cambiar estado`}
                      className="glass-soft flex w-full items-center gap-3 rounded-3xl px-3.5 py-3 text-left disabled:opacity-70"
                    >
                      <span aria-hidden className="h-3.5 w-3.5 shrink-0 rounded-full" style={{ background: COLOR_ESTADO[est], boxShadow: `0 0 12px ${COLOR_ESTADO[est]}` }} />
                      <span className="min-w-0 flex-1 text-sm font-bold [overflow-wrap:anywhere]">{c.nombre}</span>
                      <span className="shrink-0 rounded-full px-3 py-1 text-xs font-bold" style={{ color: COLOR_ESTADO[est], background: "rgba(0,0,0,.25)" }}>
                        {guardandoCuartel === c.id ? "Guardando…" : est}
                      </span>
                    </button>
                  </li>
                );
              })}
            </ul>
            <p className="mt-3 text-sm text-[var(--muted)]" role="status">{cuartelMsg}</p>
            <p className="mt-1 text-xs text-[var(--muted)]">Orden al tocar: Operativo → En servicio → Fuera de servicio.</p>
          </section>

          {/* Última clave */}
          <section aria-label="Última clave" className="glass rounded-[2rem] p-5">
            <h2 className="flex items-center gap-2 text-base font-bold"><Radio size={20} className="text-[var(--neon)]" /> Última clave</h2>
            {historial[0] ? (
              <div className="glass-soft mt-3 rounded-3xl px-4 py-3">
                <p className="text-2xl font-extrabold text-[var(--neon)]">{historial[0].value?.clave ?? "—"}</p>
                <p className="mt-1 text-sm [overflow-wrap:anywhere]">{historial[0].value?.descripcion || "Sin descripción"}</p>
                <p className="text-sm text-[var(--muted)] [overflow-wrap:anywhere]">{historial[0].value?.direccion || "Sin dirección"}</p>
                <p className="mt-1 text-xs tabular-nums text-[var(--muted)]">
                  {historial[0].value?.horaISO ? new Date(historial[0].value.horaISO).toLocaleString("es-CL", { day: "numeric", month: "short", hour: "2-digit", minute: "2-digit", hour12: false }) : ""}
                </p>
              </div>
            ) : (
              <p className="mt-3 text-sm text-[var(--muted)]">Sin clave registrada todavía.</p>
            )}
            <div className="mt-4 flex flex-wrap gap-2" role="group" aria-label="Elegir clave">
              {CLAVES.map((cl) => (
                <button
                  key={cl}
                  type="button"
                  onClick={() => setClaveSel(cl)}
                  aria-pressed={claveSel === cl}
                  className={`rounded-full px-3 py-1.5 text-sm font-bold tabular-nums ${claveSel === cl ? "bg-gradient-to-r from-[var(--neon)] to-[var(--electric)] text-[#03222b]" : "glass-soft text-[var(--ink)]"}`}
                >
                  {cl}
                </button>
              ))}
            </div>
            <input
              value={claveDesc}
              onChange={(e) => setClaveDesc(e.target.value)}
              maxLength={300}
              placeholder="Descripción (ej.: incendio estructural)"
              aria-label="Descripción de la clave"
              className="glass-soft mt-3 w-full rounded-2xl px-4 py-2.5 text-base text-[var(--ink)] outline-none placeholder:text-[var(--muted)]"
            />
            <input
              value={claveDir}
              onChange={(e) => setClaveDir(e.target.value)}
              maxLength={300}
              placeholder="Dirección"
              aria-label="Dirección de la clave"
              className="glass-soft mt-2 w-full rounded-2xl px-4 py-2.5 text-base text-[var(--ink)] outline-none placeholder:text-[var(--muted)]"
            />
            <div className="mt-3 flex flex-wrap items-center gap-3">
              <button
                type="button"
                onClick={registrarClave}
                disabled={guardandoClave}
                className="rounded-full bg-gradient-to-r from-[var(--neon)] to-[var(--electric)] px-5 py-2.5 text-sm font-bold text-[#03222b] disabled:opacity-50"
              >
                {guardandoClave ? "Guardando…" : `Registrar ${claveSel}`}
              </button>
              <span className="text-xs tabular-nums text-[var(--muted)]">
                Hora automática: {ahora.toLocaleTimeString("es-CL", { hour: "2-digit", minute: "2-digit", second: "2-digit", hour12: false })}
              </span>
            </div>
            <p className="mt-3 text-sm text-[var(--muted)]" role="status">{claveMsg}</p>
            {historial.length > 1 && (
              <>
                <h3 className="mt-4 flex items-center gap-2 text-sm font-bold"><ClipboardList size={16} className="text-[var(--electric)]" /> Historial</h3>
                <ul className="mt-2 space-y-2">
                  {historial.slice(1).map((h) => (
                    <li key={h.id} className="glass-soft rounded-2xl px-3.5 py-2.5 text-sm">
                      <span className="font-extrabold text-[var(--neon)]">{h.value?.clave ?? "—"}</span>{" "}
                      <span className="[overflow-wrap:anywhere]">{h.value?.descripcion || "Sin descripción"}</span>
                      <span className="block text-xs text-[var(--muted)] [overflow-wrap:anywhere]">
                        {h.value?.direccion || "Sin dirección"}
                        {h.value?.horaISO ? ` · ${new Date(h.value.horaISO).toLocaleString("es-CL", { day: "numeric", month: "short", hour: "2-digit", minute: "2-digit", hour12: false })}` : ""}
                      </span>
                    </li>
                  ))}
                </ul>
              </>
            )}
          </section>

          {/* SOS + GPS */}
          <section aria-label="SOS y ubicación GPS" className="glass rounded-[2rem] p-5 md:col-span-2">
            <div className="grid gap-5 sm:grid-cols-2">
              <div className="text-center">
                <h2 className="flex items-center justify-center gap-2 text-base font-bold"><Siren size={20} className="text-[#ff5d5d]" /> SOS</h2>
                <button
                  type="button"
                  aria-label="SOS: mantener presionado 2 segundos"
                  onPointerDown={iniciarSos}
                  onPointerUp={soltarSos}
                  onPointerLeave={soltarSos}
                  onPointerCancel={soltarSos}
                  onContextMenu={(e) => e.preventDefault()}
                  className="relative mx-auto mt-4 flex h-36 w-36 touch-none select-none items-center justify-center overflow-hidden rounded-full text-3xl font-extrabold tracking-widest text-white"
                  style={{
                    background: `conic-gradient(rgba(255,255,255,.55) ${sosProgreso}%, transparent ${sosProgreso}%), radial-gradient(circle at 35% 30%, #ff8a8a, #e01f1f 62%, #8f0f0f)`,
                    boxShadow: "0 0 36px rgba(255,45,45,.55), inset 0 2px 0 rgba(255,255,255,.6)",
                  }}
                >
                  SOS
                </button>
                <p className="mt-3 text-sm text-[var(--muted)]">
                  {sosListo
                    ? "SOS listo: se abrió WhatsApp con tu ubicación. Si no se abrió, usa los botones de abajo."
                    : sosProgreso > 0
                      ? `Mantén presionado… ${Math.round(sosProgreso)}%`
                      : "Mantén presionado 2 segundos para enviar tu ubicación por WhatsApp."}
                </p>
                <div className="mt-3 flex flex-wrap justify-center gap-2">
                  <a href={urlSosWhats} target="_blank" rel="noopener noreferrer" className="rounded-full bg-[#1faa55] px-4 py-2 text-sm font-bold text-white">
                    WhatsApp SOS
                  </a>
                  <a href={urlSosSms} className="glass-soft rounded-full px-4 py-2 text-sm font-bold">
                    SMS SOS
                  </a>
                </div>
              </div>
              <div>
                <h2 className="flex items-center gap-2 text-base font-bold"><Navigation size={20} className="text-[var(--electric)]" /> Ubicación GPS</h2>
                <dl className="mt-3 grid grid-cols-2 gap-2 text-center">
                  <div className="glass-soft rounded-2xl px-2 py-3">
                    <dt className="text-[11px] text-[var(--muted)]">Latitud</dt>
                    <dd className="text-base font-bold tabular-nums">{gps ? gps.lat.toFixed(6) : "—"}</dd>
                  </div>
                  <div className="glass-soft rounded-2xl px-2 py-3">
                    <dt className="text-[11px] text-[var(--muted)]">Longitud</dt>
                    <dd className="text-base font-bold tabular-nums">{gps ? gps.lng.toFixed(6) : "—"}</dd>
                  </div>
                </dl>
                <p className="mt-2 text-sm text-[var(--muted)]">
                  Precisión: {gps ? `±${Math.round(gps.precision)} m` : "—"} · {gpsMsg}
                </p>
                <textarea
                  ref={copiaRef}
                  readOnly
                  rows={2}
                  value={textoUbicacion}
                  aria-label="Coordenadas para copiar"
                  className="glass-soft mt-3 w-full resize-none rounded-2xl px-3.5 py-2.5 text-sm tabular-nums text-[var(--ink)] outline-none [overflow-wrap:anywhere]"
                />
                <div className="mt-3 flex flex-wrap gap-2">
                  <button
                    type="button"
                    onClick={alternarGps}
                    className={`flex items-center gap-1.5 rounded-full px-4 py-2 text-sm font-bold ${gpsActivo ? "glass-soft" : "bg-gradient-to-r from-[var(--neon)] to-[var(--electric)] text-[#03222b]"}`}
                  >
                    <LocateFixed size={16} /> {gpsActivo ? "Apagar GPS" : "Activar GPS"}
                  </button>
                  <button type="button" onClick={copiarUbicacion} className="glass-soft flex items-center gap-1.5 rounded-full px-4 py-2 text-sm font-semibold">
                    <Copy size={16} /> Copiar ubicación
                  </button>
                  {gps && (
                    <a
                      href={`https://maps.google.com/?q=${gps.lat.toFixed(6)},${gps.lng.toFixed(6)}`}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="glass-soft flex items-center gap-1.5 rounded-full px-4 py-2 text-sm font-semibold"
                    >
                      <MapPin size={16} /> Ver en Maps
                    </a>
                  )}
                </div>
                {copiaMsg && <p className="mt-2 text-sm text-[var(--muted)]" role="status">{copiaMsg}</p>}
              </div>
            </div>
          </section>
        </div>
      </main>

      {/* Confirmación de llamada */}
      {llamadaPendiente && (
        <div className="fixed inset-0 z-50 overflow-y-auto bg-black/60 px-4 pb-6 pt-[max(1rem,var(--safe-area-inset-top))] backdrop-blur-sm" role="dialog" aria-modal="true" aria-label={`Confirmar llamada al ${llamadaPendiente.numero}`}>
          <div className="flex min-h-full items-center justify-center">
            <div className="glass w-full max-w-sm rounded-[2rem] p-6 text-center">
              <span className="mx-auto flex h-16 w-16 items-center justify-center rounded-full" style={{ color: llamadaPendiente.color, background: llamadaPendiente.fondo }}>
                <llamadaPendiente.Icono size={34} />
              </span>
              <p className="mt-3 text-xl font-extrabold">
                ¿Llamar al {llamadaPendiente.numero}?
              </p>
              <p className="mt-1 text-sm text-[var(--muted)]">
                {llamadaPendiente.nombre} — {llamadaPendiente.descripcion}
              </p>
              <div className="mt-5 grid grid-cols-2 gap-3">
                <button
                  type="button"
                  onClick={() => setLlamadaPendiente(null)}
                  className="glass-soft flex items-center justify-center gap-1.5 rounded-full px-4 py-3 text-sm font-bold"
                >
                  <X size={16} /> Cancelar
                </button>
                <a
                  href={`tel:${llamadaPendiente.numero}`}
                  onClick={() => setLlamadaPendiente(null)}
                  className="flex items-center justify-center gap-1.5 rounded-full px-4 py-3 text-sm font-extrabold text-[#1a0505]"
                  style={{ background: llamadaPendiente.color }}
                >
                  <PhoneCall size={16} /> Llamar {llamadaPendiente.numero}
                </a>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

export default function App() {
  return (
    <ErrorBorde>
      <LiquidApp />
    </ErrorBorde>
  );
}
