#!/bin/bash
# Abre el chat en ambos emuladores y comprueba estado de conexión / envío.
# Uso: ./scripts/test_chat.sh

set -e

PHONE=$(adb devices | grep emulator | head -1 | awk '{print $1}')
WEAR=$(adb devices | grep emulator | tail -1 | awk '{print $1}')

if [ -z "$PHONE" ] || [ -z "$WEAR" ] || [ "$PHONE" = "$WEAR" ]; then
  echo "Necesitas teléfono y reloj emuladores activos."
  adb devices -l
  exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
"$SCRIPT_DIR/pair_emulators.sh" | tail -n +1

echo ""
echo "=== Instalando apps (un dispositivo cada vez) ==="
cd "$(dirname "$SCRIPT_DIR")"
export GRADLE_USER_HOME="${GRADLE_USER_HOME:-$HOME/.gradle}"
ANDROID_SERIAL="$PHONE" ./gradlew :app:installDebug -q
ANDROID_SERIAL="$WEAR" ./gradlew :wear:installDebug -q

echo ""
echo "=== Abriendo chat ==="
adb -s "$PHONE" shell am start -n com.universidad.moviles.proyectone/.MainActivity --ez open_chat true
adb -s "$WEAR" shell am start -n com.universidad.moviles.proyectone/.wear.MainActivity --ez open_chat true
sleep 3

echo ""
echo "=== Estado Wearable en reloj ==="
adb -s "$WEAR" shell dumpsys activity service com.google.android.gms/.wearable.service.WearableService 2>/dev/null \
  | grep -E "connected out of|Reachable Nodes|no reachable" | head -5 || true

PLAY=$(grep -m1 "PlayStore.enabled" "$HOME/.android/avd/Pixel_9.avd/config.ini" 2>/dev/null || echo "desconocido")
if echo "$PLAY" | grep -q "no"; then
  echo ""
  echo "⚠ Pixel_9 sin Google Play ($PLAY). Crea un AVD con Play Store para emparejar."
  echo "  Device Manager → Create Device → imagen con icono Play Store"
fi

echo ""
echo "=== Probando envío desde teléfono (logcat) ==="
adb -s "$PHONE" logcat -c
adb -s "$PHONE" shell input tap 540 2100 2>/dev/null || true
sleep 1
adb -s "$PHONE" shell input text "hola_reloj" 2>/dev/null || true
sleep 1
adb -s "$PHONE" shell input tap 950 2100 2>/dev/null || true
sleep 3

adb -s "$PHONE" logcat -d -s ProyectOneWear:D 2>/dev/null | tail -10

CONNECTED=$(adb -s "$WEAR" shell dumpsys activity service com.google.android.gms/.wearable.service.WearableService 2>/dev/null \
  | grep -o "[0-9]* connected out of [0-9]*" | head -1)

echo ""
if echo "$CONNECTED" | grep -qE "^[1-9] connected"; then
  echo "✓ Emuladores emparejados ($CONNECTED). Revisa burbujas en ambos chats."
else
  echo "✗ Sin emparejar ($CONNECTED). Pasos:"
  echo "  1. Android Studio → Device Manager → ⋮ Pixel_9 → Pair Wearable → Wear_OS_Round"
  echo "  2. En el teléfono: Wear OS → Pair with emulator (requiere AVD con Play Store)"
  echo "  3. Vuelve a ejecutar: ./scripts/test_chat.sh"
fi
