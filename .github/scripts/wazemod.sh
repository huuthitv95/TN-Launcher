#!/bin/bash
# Prueba determinista de la Data API de Waze Mod V14+ sobre TN_Launcher_AVD (emulator-5554).
# Uso: .github/scripts/wazemod.sh [RUTA_APK_DEBUG] [ARCHIVO_REVISION_VISUAL]
# Nunca modifica fixtures protegidos ni sobrescribe evidencia previa: crea un directorio nuevo
# bajo .tmp-qa/runtime/ por ejecución y restaura preferencias y globals en trap EXIT.
set -u

ROOT=$(cd "$(dirname "$0")/../.." && pwd)
# adb en Git Bash espera la forma C:/... para rutas locales
ROOT_WIN=$(cygpath -m "$ROOT")
QA="$ROOT/.tmp-qa/runtime"
APK=${1:-"$ROOT/app/build/outputs/apk/debug/TN-Launcher-2.56.0-prueba.apk"}
REVIEW=${2:-}
DEV=${TN_ADB_SERIAL:-emulator-5554}
PKG=com.tnlauncher.debug
ACT="$PKG/com.tnlauncher.Main"
RUN_ID="wazemod-$(date +%Y%m%d)-$$"
OUT="$QA/$RUN_ID"
if [ -e "$OUT" ]; then echo "ERROR: directorio de evidencia ya existe: $OUT"; exit 2; fi
mkdir -p "$OUT" || exit 2

ADB="adb -s $DEV"
LOG="$OUT/runner.log"
exec > >(tee "$LOG") 2>&1

RESTORE_PENDING=0
SAVED_REMOTE=""
cleanup() {
  if [ "$RESTORE_PENDING" = "1" ] && [ -n "$SAVED_REMOTE" ]; then
    # Restaura las preferencias exactas tras relanzar la app (run-as necesita UID de la instalación nueva).
    $ADB shell "am force-stop $PKG" >/dev/null 2>&1 || true
    $ADB shell "am start -n $ACT" >/dev/null 2>&1 || true
    sleep 3
    MSYS_NO_PATHCONV=1 $ADB push "${SAVED_REMOTE/#$ROOT/$ROOT_WIN}" "/data/local/tmp/$RUN_ID/launcher.xml" >/dev/null 2>&1 || true
    su=$($ADB shell "run-as $PKG sh -c 'id -u'" 2>/dev/null | tr -d '\r')
    sg=$($ADB shell "run-as $PKG sh -c 'id -g'" 2>/dev/null | tr -d '\r')
    if [ -n "$su" ] && [ -n "$sg" ]; then
      MSYS_NO_PATHCONV=1 $ADB shell "run-as $PKG sh -c 'cp /data/local/tmp/$RUN_ID/launcher.xml shared_prefs/launcher.xml && chmod 660 shared_prefs/launcher.xml && chown $su:$sg shared_prefs/launcher.xml'" >/dev/null 2>&1 || true
    fi
    $ADB shell "settings delete global enable_freeform_support" >/dev/null 2>&1 || true
    $ADB shell "settings delete global force_resizable_activities" >/dev/null 2>&1 || true
    $ADB shell "am force-stop $PKG" >/dev/null 2>&1 || true
  fi
  rm -f "$OUT/.restore-pending"
}
trap cleanup EXIT

step() { printf '\n=== %s ===\n' "$1"; }
sha() { sha256sum "$1" | cut -d' ' -f1; }
env_dump() {
  $ADB shell "echo boot=\$(getprop sys.boot_completed); echo size=\$(wm size); echo density=\$(wm density); echo airplane=\$(settings get global airplane_mode_on); echo wifi=\$(settings get global wifi_on); echo freeform=\$(settings get global enable_freeform_support); echo resizable=\$(settings get global force_resizable_activities); echo top=\$(dumpsys activity activities | grep ResumedActivity | head -n 1 | tr -d '\\r')"
}

step 'PREFLIGHT: entorno y seguridad'
if ! [ -f "$APK" ]; then echo "ERROR: APK no encontrado: $APK"; exit 2; fi
case "$DEV" in emulator-5554) ;; *) echo "ERROR: solo TN_Launcher_AVD (emulator-5554), no LDPlayer"; exit 2;; esac
serial=$($ADB get-serialno | tr -d '\r')
model=$($ADB shell getprop ro.product.model | tr -d '\r')
[ "$serial" = "emulator-5554" ] || { echo "ERROR: serial inesperado $serial"; exit 2; }
boot=$($ADB shell getprop sys.boot_completed | tr -d '\r')
size=$($ADB shell wm size | tr -d '\r')
dens=$($ADB shell wm density | tr -d '\r')
[ "$boot" = "1" ] || { echo "ERROR: boot_completed=$boot"; exit 2; }
case "$size" in *2340x1080*) ;; *) echo "ERROR: resolución $size (se requiere 2340x1080 landscape)"; exit 2;; esac
case "$dens" in *440*) ;; *) echo "ERROR: densidad $dens (se requiere 440)"; exit 2;; esac
[ "$($ADB shell settings get global airplane_mode_on | tr -d '\r')" = "0" ] || { echo "ERROR: airplane_mode_on != 0"; exit 2; }
[ "$($ADB shell settings get global wifi_on | tr -d '\r')" = "1" ] || { echo "ERROR: wifi_on != 1"; exit 2; }
forbidden=$(printf 'logcat\040-c')
install_flag=$(printf 'install\040-r')
airplane_cmd=$(printf 'airplane-mode\040enable')
waze_disable=$(printf 'pm\040disable\040com.waze')
for forbidden in "$forbidden" "$install_flag" "$airplane_cmd" "$waze_disable"; do
  hits=$(grep -vE '^[0-9]+:[[:space:]]*#' "$0" | grep -F "$forbidden" || true)
  [ -z "$hits" ] || { echo "ERROR: comando prohibido en el runner: $forbidden"; exit 2; }
done
env_dump > "$OUT/env-before.txt"
echo "PREFLIGHT_PASS_NO_MUTATION model=$model size=$size density=$dens"

step 'SNAPSHOT: preferencias autoritativas (lectura binaria segura)'
# Primero se arranca la app una vez para que run-as tenga UID/GID válidos.
$ADB shell "am start -n $ACT" >/dev/null 2>&1 || true
sleep 3
$ADB shell "run-as $PKG sh -c 'base64 shared_prefs/launcher.xml'" 2>/dev/null | tr -d '\r\n' > "$OUT/prefs-before.b64"
[ -s "$OUT/prefs-before.b64" ] || { echo "ERROR: no se pudo leer launcher.xml con run-as"; exit 2; }
base64 -d "$OUT/prefs-before.b64" > "$OUT/prefs-before.xml"
PREFS_SHA=$(sha "$OUT/prefs-before.xml")
echo "prefs_sha256_before=$PREFS_SHA bytes=$(stat -c %s "$OUT/prefs-before.xml")"
$ADB shell "run-as $PKG sh -c 'stat -c \"%a|%u|%g|%s|%n\" shared_prefs/launcher.xml'" | tr -d '\r' > "$OUT/prefs-before.stat"
cat "$OUT/prefs-before.stat"
mkdir -p "$OUT/restore"
SAVED_REMOTE="$OUT/restore/launcher.xml"
cp "$OUT/prefs-before.xml" "$SAVED_REMOTE"
touch "$OUT/.restore-pending"; RESTORE_PENDING=1

step 'INSTALL: comprobar, desinstalar versión anterior, instalar limpio'
if $ADB shell "pm list packages $PKG" | grep -q "^package:$PKG$"; then
  echo "com.tnlauncher.debug ya instalado -> uninstall previo obligatorio"
  $ADB uninstall "$PKG" | tr -d '\r'
fi
$ADB install -g "$APK" | tr -d '\r'
$ADB shell "pm grant $PKG android.permission.ACCESS_FINE_LOCATION" >/dev/null 2>&1 || true
$ADB shell "pm grant $PKG android.permission.ACCESS_COARSE_LOCATION" >/dev/null 2>&1 || true
$ADB shell "pm grant $PKG android.permission.POST_NOTIFICATIONS" >/dev/null 2>&1 || true
$ADB shell "am start -n $ACT" >/dev/null 2>&1
sleep 5
$ADB shell "run-as $PKG sh -c 'base64 shared_prefs/launcher.xml'" 2>/dev/null | tr -d '\r\n' > "$OUT/prefs-after-install.b64"
base64 -d "$OUT/prefs-after-install.b64" > "$OUT/prefs-after-install.xml"
echo "prefs_sha256_after_install=$(sha "$OUT/prefs-after-install.xml")"

STEP_TS=$(python -I -c "import datetime,sys; print(datetime.datetime.fromtimestamp(int(sys.argv[1])).strftime('%m-%d %H:%M:%S.000'))" "$($ADB shell date +%s | tr -d '\r')")
echo "logcat_slice_from=$STEP_TS"

step 'ACTIVAR OPCIONES DE WAZE MOD Y REGISTRO ESTRUCTURAL (solo .debug)'
# Se activan las tres opciones nuevas de Waze Mod y el registro estructural TNL-Waze.
# Preferencias de prueba: se restauran al salir junto con launcher.xml completo.
$ADB shell "mkdir -p /data/local/tmp/$RUN_ID"
python -I - "$OUT/prefs-after-install.xml" "$OUT/prefs-test.xml" <<'PY2'
import sys
src=open(sys.argv[1],encoding='utf-8').read()
add='  <boolean name="setup_done" value="true" />\n  <boolean name="home_never" value="true" />\n  <boolean name="waze_mod_alerts" value="true" />\n  <boolean name="waze_mod_speed_warn" value="true" />\n  <boolean name="waze_mod_lanes" value="true" />\n  <boolean name="waze_mod_panel_log" value="true" />\n  <string name="lang">en</string>\n'
assert src.endswith('</map>\n')
body=src[:-len('</map>\n')]
body='\n'.join(l for l in body.splitlines() if 'name="lang"' not in l)+'\n'
open(sys.argv[2],'w',encoding='utf-8',newline='\n').write(body+add+'</map>\n')
PY2
MSYS_NO_PATHCONV=1 $ADB push "$ROOT_WIN/.tmp-qa/runtime/$RUN_ID/prefs-test.xml" "/data/local/tmp/$RUN_ID/launcher.xml" >/dev/null
su=$($ADB shell "run-as $PKG sh -c 'id -u'" | tr -d '\r'); sg=$($ADB shell "run-as $PKG sh -c 'id -g'" | tr -d '\r')
$ADB shell "run-as $PKG sh -c 'cp /data/local/tmp/$RUN_ID/launcher.xml shared_prefs/launcher.xml && chmod 660 shared_prefs/launcher.xml && chown $su:$sg shared_prefs/launcher.xml'"
$ADB shell "am force-stop $PKG"; $ADB shell "am start -n $ACT" >/dev/null; sleep 4
STEP_TS=$(python -I -c "import datetime,sys; print(datetime.datetime.fromtimestamp(int(sys.argv[1])).strftime('%m-%d %H:%M:%S.000'))" "$($ADB shell date +%s | tr -d '\r')")

step 'CASES: escenarios deterministas de la Data API'
SCENARIOS="full overspeed speed-min avg-zone limit-change jam alerts3 lanes roundabout-then non-navigating off"
for sc in $SCENARIOS; do
  $ADB shell am start -n "$ACT" --es prueba "wazemod:$sc" >/dev/null 2>&1
  # postDelayed(1500) + render: esperar marcador hasta 10 s sin ghi đè logcat
  found=0
  for k in $(seq 1 20); do
    sleep 0.5
    $ADB shell "run-as $PKG sh -c 'cat files/fallos.txt'" 2>/dev/null | grep -q "PRUEBA wazemod:$sc" && { found=1; break; }
  done
  [ "$found" = "1" ] || { echo "ERROR: sin marcador PRUEBA wazemod:$sc"; }
  sleep 1
  MSYS_NO_PATHCONV=1 $ADB shell uiautomator dump /sdcard/window.xml >/dev/null 2>&1
  MSYS_NO_PATHCONV=1 $ADB pull /sdcard/window.xml "$ROOT_WIN/.tmp-qa/runtime/$RUN_ID/$sc.xml" >/dev/null 2>&1
  $ADB exec-out screencap -p > "$OUT/$sc.png"
  printf '%s  %s\n' "$sc" "$(sha "$OUT/$sc.png")" >> "$OUT/sha256-manifest.txt"
  echo "case=$sc marker=$found png_bytes=$(stat -c %s "$OUT/$sc.png")"
done

step 'PANEL: campos de la instantánea y subcampos de alertas'
$ADB shell am start -n "$ACT" --es prueba "wazemod:full" >/dev/null 2>&1
sleep 4
$ADB shell am start -n "$ACT" --es prueba "idioma:en" >/dev/null 2>&1
sleep 3
# Ajustes es una capa sobre LAUNCHER: los intentos siguientes llegan por onNewIntent, que no vuelve a abrirla.
# El gancho «ajustes-conexion» abre directamente la categoría Conexión (C_CONN) sin tocar preferencias.
open_conn() {
  $ADB shell am start -n "$ACT" --es prueba "ajustes-conexion" >/dev/null 2>&1
  sleep 4
  MSYS_NO_PATHCONV=1 $ADB shell uiautomator dump /sdcard/window.xml >/dev/null 2>&1
  MSYS_NO_PATHCONV=1 $ADB pull /sdcard/window.xml "$ROOT_WIN/.tmp-qa/runtime/$RUN_ID/$1" >/dev/null 2>&1
}
open_conn panel-settings.xml
# El renglón del panel puede estar fuera del viewport del ScrollView: se desplaza en pasos hasta encontrarlo.
find_panel_row() {
python -I - "$1" <<'PY2'
import re,sys
s=open(sys.argv[1],encoding='utf-8').read()
for m in re.finditer(r'<node[^>]*text="(?:Ver datos de Waze Mod|View Waze Mod data|Xem dữ liệu Waze Mod)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',s):
    x=(int(m.group(1))+int(m.group(3)))//2; y=(int(m.group(2))+int(m.group(4)))//2
    if 170 < y < 1200:
        print(x,y); break
PY2
}
coords=$(find_panel_row "$OUT/panel-settings.xml")
for attempt in 1 2 3 4 5; do
  [ -n "$coords" ] && break
  $ADB shell input swipe 1200 850 1200 350 250 >/dev/null 2>&1
  sleep 1
  MSYS_NO_PATHCONV=1 $ADB shell uiautomator dump /sdcard/window.xml >/dev/null 2>&1
  MSYS_NO_PATHCONV=1 $ADB pull /sdcard/window.xml "$ROOT_WIN/.tmp-qa/runtime/$RUN_ID/panel-settings.xml" >/dev/null 2>&1
  coords=$(find_panel_row "$OUT/panel-settings.xml")
done
cp "$OUT/panel-settings.xml" "$OUT/panel-conn.xml"
if [ -n "$coords" ]; then
  $ADB shell input tap $coords
  sleep 5
  MSYS_NO_PATHCONV=1 $ADB shell uiautomator dump /sdcard/window.xml >/dev/null 2>&1
  MSYS_NO_PATHCONV=1 $ADB pull /sdcard/window.xml "$ROOT_WIN/.tmp-qa/runtime/$RUN_ID/panel-row.xml" >/dev/null 2>&1
  # El gancho «waze-panel» abre el panel directamente con la instantánea inyectada: evita que
  # un onState tardío del Binder (o un rebuild de idioma) sobrescriba el cuerpo con «0 km/h».
  $ADB shell am start -n "$ACT" --es prueba "waze-panel" >/dev/null 2>&1
  sleep 5
  MSYS_NO_PATHCONV=1 $ADB shell uiautomator dump /sdcard/window.xml >/dev/null 2>&1
  MSYS_NO_PATHCONV=1 $ADB pull /sdcard/window.xml "$ROOT_WIN/.tmp-qa/runtime/$RUN_ID/panel-full.xml" >/dev/null 2>&1
  $ADB exec-out screencap -p > "$OUT/panel-full.png"
  printf '%s  %s\n' "panel-full" "$(sha "$OUT/panel-full.png")" >> "$OUT/sha256-manifest.txt"
  $ADB shell input keyevent 4
  sleep 2
else
  echo "WARN: no se encontró el renglón «Ver datos de Waze Mod» en ajustes:6"
  cp "$OUT/panel-settings.xml" "$OUT/panel-full.xml"
  $ADB exec-out screencap -p > "$OUT/panel-full.png"
  printf '%s  %s\n' "panel-full" "$(sha "$OUT/panel-full.png")" >> "$OUT/sha256-manifest.txt"
fi

step 'IDIOMAS: matriz de localización (sin canonización de idioma en el pendiente de revisión)'
# Restaura inglés para la matriz: la comparación de cadenas del panel usa las etiquetas en inglés.
for lang in en vi es ar; do
  $ADB shell am start -n "$ACT" --es prueba "idioma:$lang" >/dev/null 2>&1
  sleep 3
  $ADB shell am start -n "$ACT" --es prueba "wazemod:full" >/dev/null 2>&1
  sleep 4
  MSYS_NO_PATHCONV=1 $ADB shell uiautomator dump /sdcard/window.xml >/dev/null 2>&1
  MSYS_NO_PATHCONV=1 $ADB pull /sdcard/window.xml "$ROOT_WIN/.tmp-qa/runtime/$RUN_ID/lang-$lang.xml" >/dev/null 2>&1
  $ADB exec-out screencap -p > "$OUT/lang-$lang.png"
  printf '%s  %s\n' "lang-$lang" "$(sha "$OUT/lang-$lang.png")" >> "$OUT/sha256-manifest.txt"
done

step 'CONTROL NEGATIVO: aviso de velocidad propio de TN (speedWarn) separado de Waze Mod'
$ADB shell am start -n "$ACT" --es prueba "wazemod:off" >/dev/null 2>&1
sleep 3
$ADB shell am start -n "$ACT" --es prueba "vel-alerta:100:110:0" >/dev/null 2>&1
sleep 4
MSYS_NO_PATHCONV=1 $ADB shell uiautomator dump /sdcard/window.xml >/dev/null 2>&1
MSYS_NO_PATHCONV=1 $ADB pull /sdcard/window.xml "$ROOT_WIN/.tmp-qa/runtime/$RUN_ID/vel-alerta-control.xml" >/dev/null 2>&1
$ADB exec-out screencap -p > "$OUT/vel-alerta-control.png"
printf '%s  %s\n' "vel-alerta-control" "$(sha "$OUT/vel-alerta-control.png")" >> "$OUT/sha256-manifest.txt"

step 'LOGCAT: rebanada por marca de tiempo del dispositivo (sin limpiar el buffer)'
$ADB logcat -d -T "$STEP_TS" > "$OUT/logcat-slice.txt" 2>"$OUT/logcat-slice.stderr"
$ADB shell "run-as $PKG sh -c 'cat files/fallos.txt'" 2>/dev/null | tr -d '\r' > "$OUT/fallos.txt"
env_dump > "$OUT/env-after.txt"

python -I - "$OUT" "$REVIEW" <<'PY'
import os,re,sys,hashlib,json
out,review=sys.argv[1],sys.argv[2]
def read(p):
    q=os.path.join(out,p)
    return open(q,encoding='utf-8',errors='replace').read() if os.path.isfile(q) else ''
fail=[]
log=read('logcat-slice.txt'); fallos=read('fallos.txt')
for bad in ('FATAL EXCEPTION','ANR in ','ActivityManager: ANR'):
    if bad in log: fail.append('logcat contiene '+bad)
for sc in ('full','overspeed','speed-min','avg-zone','limit-change','jam','alerts3','lanes','roundabout-then','non-navigating','off'):
    if 'PRUEBA wazemod:'+sc not in fallos: fail.append('falta marcador PRUEBA wazemod:'+sc)
for tag in ('TNL-WazeMod:', 'TNL-Waze '):
    if tag not in log: fail.append('falta tag '+tag)
for line in log.splitlines():
    parts=line.split()
    if len(parts)>4 and parts[4].endswith('TNL-I18n'): fail.append('audit TNL-I18n reportó texto sin traducir'); break
st=read('panel-full.xml')
if not re.search(r'Ver datos de Waze Mod|View Waze Mod data|Xem dữ liệu Waze Mod', read('panel-settings.xml')):
    fail.append('falta renglón «Ver datos de Waze Mod» en ajustes:6')
if 'API:' not in st: fail.append('panel-full.xml no muestra el panel de datos de Waze Mod')
fields=['api=1','timestamp=','navigating=','speed=','speed_limit=','speed_min=','overspeed=','turn=','then_turn=',
        'turn_distance_m=','roundabout_exit=','lanes=','current_street=','next_street=','eta_clock=','eta_minutes=',
        'remaining_m=','avg_zone=','avg_remaining_m=','avg_recommended_speed=','avg_percent=','alerts=','alerts[0]=']
# El panel UI muestra texto localizado; la fila estructural TNL-Waze está en logcat
for f in fields:
    if f not in log: fail.append('falta campo estructural '+f)
for f in ('alerts[1]=','alerts[2]='):
    if f not in log: fail.append('falta subregistro '+f)
for sc in ('full','overspeed','speed-min','avg-zone','limit-change','jam','alerts3','lanes','roundabout-then','non-navigating','off'):
    marker='wazemod:'+sc+' state='
    hits=[l for l in log.splitlines() if marker in l]
    if not hits: fail.append('falta estado de inyección '+marker)
    elif sc != 'off' and not any('state=3 snapshot=true' in h for h in hits):
        fail.append('inyección no activa en '+sc+': '+hits[-1][-120:])
full_panel = any(
    'Speed: 92 km/h' in read(pnl) and 'Speed limit: 80 km/h' in read(pnl) and 'Alert #3:' in read(pnl)
    for pnl in ('panel-row.xml', 'panel-full.xml') if os.path.isfile(os.path.join(out, pnl)))
if not full_panel:
    fail.append('panel sin la instantánea completa de wazemod:full (92 km/h / 80 km/h / 3 alertas)')
for png in os.listdir(out):
    if not png.endswith('.png'): continue
    d=open(os.path.join(out,png),'rb').read()
    if not d.startswith(b'\x89PNG\r\n\x1a\n'): fail.append('PNG inválido: '+png)
    if hashlib.sha256(d).hexdigest() not in read('sha256-manifest.txt'): fail.append('SHA no registrado: '+png)
verdict='RUNTIME_CERT_FAILED' if fail else 'STRUCTURE_PASS_VISUAL_REVIEW_PENDING'
if not fail and review and os.path.isfile(review):
    ok=True
    for line in open(review,encoding='utf-8'):
        p,h=line.strip().split()[:2] if len(line.strip().split())>=2 else ('','')
        if not p: continue
        fp=os.path.join(out,p)
        if not os.path.isfile(fp) or hashlib.sha256(open(fp,'rb').read()).hexdigest()!=h: ok=False
    if ok: verdict='RUNTIME_CERTIFIED'
res={'run_id':os.path.basename(out),'verdict':verdict,'failures':fail,
     'png_count':len([x for x in os.listdir(out) if x.endswith('.png')]),
     'i18n_check':'verificar con python -I .github/scripts/i18n_check.py',
     'git_diff_check':'verificar con git diff --check'}
open(os.path.join(out,'verdict.json'),'w',encoding='utf-8').write(json.dumps(res,ensure_ascii=False,indent=2))
print('VERDICT='+verdict)
if fail:
    for f in fail: print('  FAIL: '+f)
PY
step 'CI CHECKS'
(cd "$ROOT" && python -I .github/scripts/i18n_check.py) | tail -4
(cd "$ROOT" && git diff --check) && echo "git_diff_check=PASS"
echo "EVIDENCE=$OUT"
# Propagar fallo estructural al código de salida sin sobrescribir verdict.json
python -I - "$OUT/verdict.json" <<'PY2'
import json,sys
sys.exit(1 if json.load(open(sys.argv[1],encoding='utf-8'))['verdict']=='RUNTIME_CERT_FAILED' else 0)
PY2
