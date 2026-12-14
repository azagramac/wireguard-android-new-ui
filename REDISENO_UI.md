# Rediseño de la UI de wireguard-android (Compose · Material 3 Expressive · Móvil + TV)

Base: `wireguard-android 1.0.20260315`. El módulo `:tunnel` (libwg-go, GoBackend/VpnService, WgQuickBackend, `Config`, `Statistics`) **no se toca**. En `:ui` solo se añade una capa nueva y se cambian los puntos de entrada.

## 1. Arquitectura e integración

```
ui/src/main/java/com/wireguard/android/
├─ core/theme/        Theme.kt · Color.kt · UiPreferences.kt
├─ core/telemetry/    TunnelRepository.kt · TelemetryModels.kt · LatencyProber.kt · Formatters.kt
├─ core/components/   Sparkline.kt · Common.kt · TunnelActions.kt (permiso VPN, importación, export)
├─ core/autoconnect/  AutoConnectMonitor.kt (opcional, ver §5)
├─ ui/WireGuardViewModel.kt   (compartido móvil/TV)
├─ ui/mobile/         MobileActivity · MobileApp · TunnelsScreen · SettingsScreen · AddTunnelSheet
└─ ui/tv/             TvActivity · TvApp · TvFocus
```

Qué se reutiliza tal cual:

| Necesidad | Pieza upstream reutilizada |
|---|---|
| Lista y estado de túneles | `TunnelManager.getTunnels()` (ObservableList) + `ObservableTunnel` (BR.state/name/config) |
| Subir/bajar túnel | `ObservableTunnel.setStateAsync()` + `GoBackend.VpnService.prepare()` (mismo flujo que `BaseFragment`) |
| Estadísticas | `TunnelManager.getTunnelStatistics()` → `Statistics.totalRx/totalTx/peer().latestHandshakeEpochMillis` |
| Importar `.conf`/`.zip`/QR | `TunnelImporter` + `ScanContract` de zxing |
| Crear/editar, apps excluidas | `TunnelCreatorActivity` y `MainActivity` (detalle → editor) abiertas con `selected_tunnel` |
| Exportar | Misma lógica de `ZipExporterPreference` con `DownloadsFileSaver` |
| Logs, módulo kernel, herramientas | `LogViewerActivity`, `SettingsActivity` ("Ajustes avanzados") |
| TV sin selector de archivos | `TvMainActivity` (su navegador de archivos propio) como "Gestionar túneles" |

`TunnelRepository` es un puente: convierte callbacks de data binding en `Flow` **filtrando `BR.statistics`**, para que el sondeo de estadísticas no reemita la lista.

Cambios fuera de la carpeta nueva (todos mínimos): manifest (lanzadores), `styles.xml` (`ComposeTheme`), `Application.onCreate` (1 línea: `AutoConnectMonitor.start`), `QuickTileService`/`Updater` apuntan a `MobileActivity`.

## 2. Tema

`WireGuardTheme(prefs)`:
1. `prefs.dynamicColor && API ≥ 31` → `dynamicDarkColorScheme(LocalContext.current)`.
2. Si no → `FallbackDarkScheme` (tonos M3 derivados de **#167C80**).
3. `prefs.amoled` → `toAmoled()`: `background/surface/surfaceContainerLowest = #000000` y `surfaceContainerLow…Highest` como mezclas del 4,5 % al 14 % del `primary` sobre negro.
4. `MaterialExpressiveTheme` + `MotionScheme.expressive()` + formas amplias (20/28/36 dp).

Ningún componente usa colores fijos salvo el rojo del emblema en la insignia de TV: todo sale de `primary`, `primaryContainer`, `secondaryContainer`, `tertiary`, `outlineVariant`, etc. Las cifras usan `TextStyle.tabular` (`fontFeatureSettings = "tnum"`). El logo es el vector original de `ic_launcher_foreground.xml`, recortado a `ic_wireguard_logo.xml`.

## 3. Telemetría sin recomposiciones globales

- `tunnels` (StateFlow) cambia con estado/config → recompone la lista.
- `live` (StateFlow, 1 s) se pasa como `State<LiveStats>` **sin desenvolver**; solo lo leen hojas pequeñas (`LiveMbps`, `Totals`, `HandshakeLine`) y las sparklines lo leen **en la fase de dibujo** (`series: () -> Series`), así que cada tick solo invalida el Canvas.
- `latency` (20 s) solo afecta a los badges.
- Todo con `SharingStarted.WhileSubscribed(5000)`: el sondeo se para al salir de pantalla.
- Mbps = Δbytes × 8 / Δt; historial circular de 60 muestras.

## 4. Gradle y manifest

`gradle/libs.versions.toml`: `kotlin`, `composeBom`, `material3 = 1.5.0`, `lifecycle`, librerías Compose y plugins `kotlin-android` (solo fija KGP en el build raíz) y `kotlin-compose`.
`ui/build.gradle.kts`: plugin `kotlin.compose`, `buildFeatures.compose = true` y dependencias Compose/Activity/Lifecycle.

Manifest:
- `MobileActivity` → `MAIN/LAUNCHER` + `QS_TILE_PREFERENCES`.
- `TvActivity` → `MAIN/LEANBACK_LAUNCHER`, apaisada. Ya existían `android.software.leanback` y `android.hardware.touchscreen` con `required="false"` y el `banner`.
- `MainActivity` y `TvMainActivity` pasan a `exported="false"` (se usan internamente).
- Permisos nuevos: `ACCESS_NETWORK_STATE`, `ACCESS_FINE_LOCATION` (solo para leer el SSID en "Redes Wi-Fi de confianza").

## 5. Decisiones honestas sobre lo que WireGuard no expone

- **Latencia**: WireGuard no la mide. `LatencyProber` hace un ICMP echo al host del endpoint con `ping` del sistema. Si el servidor bloquea ICMP el badge se oculta.
- **"IP pública"**: no se consulta ningún servicio externo (sería una fuga de privacidad). Se muestra el endpoint del peer.
- **Tiempo activo**: el backend no da uptime; se cuenta desde que la UI ve el túnel subir.
- **Kill Switch**: en Android es "VPN siempre activa" + "Bloquear conexiones sin VPN" del sistema; la fila abre `Settings.ACTION_VPN_SETTINGS`.
- **Split tunneling**: es por túnel (`ExcludedApplications`); la fila abre el editor del túnel.
- **Exportación cifrada**: el `.zip` de upstream **no está cifrado** y así se conserva (compatible con importación). Si lo quieres cifrado, añade zip4j (AES-256) en `TunnelActions.exportZip` y pide la contraseña en un diálogo.
- **Conexión automática** (Wi-Fi no confiable / datos móviles): no existe en upstream. `AutoConnectMonitor` actúa solo en transiciones de red, sobre el último túnel usado, y no hace nada si falta el permiso de VPN o el SSID es desconocido.

## 5b. Revisión 2 — correcciones

- Borrado de túneles en móvil: pulsación larga → multiselección → confirmación (`deleteAsync`).
- Atrás desde detalle/editor vuelve a la UI Compose (`MainActivity` con `EXTRA_STANDALONE`).
- «Excluir aplicaciones» abre directamente el editor del túnel elegido (`EXTRA_OPEN_EDITOR`; selector si hay varios).
- Exportar `.zip` exige huella/PIN (`BiometricAuthenticator` con sobrecarga para Activity).
- Importar archivo con un QR en imagen se escanea como en el original.
- `restore_on_boot` solo aparece con backend de kernel.
- `Updater.state` conectado (`UpdaterEffect`: aviso, progreso, fallo con reintento y diálogo de app corrupta).
- Latencias reactivas a la lista (`flatMapLatest`), IPv6 sin corchetes, `ping` se destruye al cancelar.
- Hero, telemetría y TV usan el mismo túnel principal (`LiveStats.tunnelName`).
- `ActivityNotFoundException` controlada en todos los lanzamientos.
- Permisos: `ACCESS_COARSE/FINE/BACKGROUND_LOCATION`; el switch de Wi-Fi solo se activa si se concede ubicación precisa.
- Las pantallas XML heredadas pasan a modo oscuro fijo (`MODE_NIGHT_YES`) y se retira la opción «tema oscuro».
- Se elimina `kotlin-android` del build raíz. `kotlin = "2.2.10"` en el catálogo coincide con el KGP integrado de AGP 9.1.0.

Revisión 3: `MainActivity` dispara `onSelectedTunnelChanged` explícitamente (el setter de `BaseActivity` nunca lo hacía por `created == false`), así detalle/editor sí se abren; en tablet se oculta la lista XML, se muestra la flecha atrás y en modo `standalone` se oculta el menú duplicado de ajustes XML. `LatencyProber` usa `waitFor(timeout)` real y `ping6` (con fallback a `ping -6`). Limpiado el bloque `dark_theme` de `SettingsActivity`. Progreso de descarga en banner fijo (sin parpadeo). Hero clicable, «Seleccionar todo» y selección persistente al rotar.

Distribución en GitHub:
- Submódulos nativos (`tunnel/tools/elf-cleaner` y `tunnel/tools/wireguard-tools`) inicializados y sincronizados con upstream.
- `wireguardSelfUpdater=false` por defecto en `gradle.properties` (`BuildConfig.SELF_UPDATER`) y retirado `REQUEST_INSTALL_PACKAGES` del manifest: evita que las builds `release` consulten `download.wireguard.com`, intenten sobrescribir el fork con el APK oficial (fallando por firma distinta), bloqueen la app con `Progress.Corrupt` o fallen si cambias `wireguardPackageName` para instalarla en paralelo con la oficial.
- Workflow unificado con `music-app-android` en `.github/workflows/release.yml`: firma con `keystore.properties` (`KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`), tests unitarios de `:tunnel`, resumen de Android Lint, compilación de `:ui:assembleRelease` (`-PappVersionName`, `-PrequireReleaseSigning=true`), verificación `apksigner`/`aapt2`, publicación en GitHub Releases (estable o `-testing.N`) y envío opcional a Telegram (`TELEGRAM_BOT_TOKEN`, `TELEGRAM_CHAT_ID`).

Pendiente: detalle/editor/creación/logs siguen siendo pantallas XML (oscuras, pero sin M3 Expressive). Migrarlas es un trabajo aparte.

Nota de repositorio: `tunnel/tools/*` son submódulos git; copia el proyecto **con** su `.git`/submódulos (`git submodule update --init --recursive`). El `.gitignore` original va incluido en el zip.

## 6. Verificación paso a paso

1. **Compilar**: `./gradlew :ui:assembleDebug`. Si Gradle se queja de la versión del compilador de Compose, iguala `kotlin` en el catálogo a la versión de KGP que resuelva AGP 9.1. Si `material3:1.5.0` o el BOM no resuelven, usa las últimas publicadas en Google Maven.
2. **Color dinámico (Android 12+)**: emulador API 34 → cambia el fondo de pantalla → vuelve a la app: `primary` cambia. Apaga "Color dinámico del sistema" → verde azulado #167C80. En API 30 el switch aparece deshabilitado con el aviso.
3. **AMOLED**: con el modo activo, `adb shell screencap` y comprueba que el fondo sea `#000000`. Con el modo apagado vuelve el `surface` tonal.
4. **Tráfico en vivo**: conecta un túnel y genera carga, p. ej. `iperf3 -c <servidor> -t 60` contra un host tras el túnel, o una descarga grande desde el navegador. Las sparklines deben moverse cada segundo. En Layout Inspector → "Recomposition counts", solo `LiveMbps`/`Totals` deben subir.
5. **Permiso VPN**: en una instalación limpia, el primer switch abre el diálogo del sistema; al aceptar el túnel sube.
6. **Importación**: archivo `.conf`, `.zip` exportado y QR (`qrencode -t ansiutf8 < tunnel.conf`).
7. **Android TV**: emulador "Television 1080p" (API 34). Navega con `adb shell input keyevent KEYCODE_DPAD_LEFT|RIGHT|UP|DOWN|DPAD_CENTER`. Comprueba: foco inicial en el primer túnel; anillo `primary` de 3 dp + escala en cada parada; una sola parada por fila; el rail cambia de sección al enfocarlo y `focusRestorer` devuelve el foco a la sección activa.
8. **TV sin DocumentsUI**: en dispositivos con stubs, "Añadir túnel" abre el navegador de archivos de `TvMainActivity`.
9. **Regresión**: tile de ajustes rápidos, intents `SET_TUNNEL_UP/DOWN`, restaurar al arrancar y backend kernel (`wg-quick`) con root.

> Este código no se ha compilado aquí (el entorno no tiene Android SDK ni acceso a Google Maven). La integración con las APIs de upstream se ha revisado contra el código real del zip; revisa primero las versiones del paso 1.
