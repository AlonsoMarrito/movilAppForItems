#!/bin/bash
# Conecta emulador Wear con teléfono para chat y Wear Data Layer.
# Uso: ./scripts/pair_emulators.sh

set -e

PHONE=$(adb devices | grep emulator | head -1 | awk '{print $1}')
WEAR=$(adb devices | grep emulator | tail -1 | awk '{print $1}')

if [ -z "$PHONE" ] || [ -z "$WEAR" ] || [ "$PHONE" = "$WEAR" ]; then
  echo "Necesitas 2 emuladores: teléfono (Pixel_9) y reloj (Wear_OS_Round)."
  adb devices -l
  exit 1
fi

echo "Teléfono: $PHONE"
echo "Reloj:    $WEAR"

PHONE_IP=$(adb -s "$PHONE" shell ip -4 addr show wlan0 2>/dev/null | awk '/inet / {print $2}' | cut -d/ -f1)
WEAR_IP=$(adb -s "$WEAR" shell ip -4 addr show wlan0 2>/dev/null | awk '/inet / {print $2}' | cut -d/ -f1)
PHONE_BT=$(grep bluetooth.address "$HOME/.android/avd/Pixel_9.avd/netsim.ini" 2>/dev/null | cut -d= -f2 | tr -d ' ')
WEAR_BT=$(grep bluetooth.address "$HOME/.android/avd/Wear_OS_Round.avd/netsim.ini" 2>/dev/null | cut -d= -f2 | tr -d ' ')

echo ""
echo "Red virtual Wi-Fi (Emulator 36.5+):"
echo "  Teléfono wlan0: ${PHONE_IP:-desconocida}"
echo "  Reloj wlan0:    ${WEAR_IP:-desconocida}"

if [ -n "$PHONE_IP" ] && [ -n "$WEAR_IP" ]; then
  adb -s "$PHONE" shell ping -c 1 -W 2 "$WEAR_IP" >/dev/null 2>&1 && PING_OK=1 || PING_OK=0
  if [ "$PING_OK" = "1" ]; then
    echo "  Ping teléfono → reloj: OK"
  else
    echo "  Ping teléfono → reloj: FALLO (reinicia ambos emuladores)"
  fi
fi

echo ""
echo "Bluetooth virtual (netsimd compartido):"
echo "  Teléfono BT: ${PHONE_BT:-?}"
echo "  Reloj BT:    ${WEAR_BT:-?}"
adb -s "$PHONE" shell cmd bluetooth_manager enable >/dev/null 2>&1 || true
adb -s "$WEAR" shell cmd bluetooth_manager enable >/dev/null 2>&1 || true

# Canal Wear OS clásico (Data Layer oficial)
adb -s "$PHONE" forward --remove tcp:5601 2>/dev/null || true
adb -s "$PHONE" forward tcp:5601 tcp:5601
adb -s "$WEAR" emu redir del tcp:5601 2>/dev/null || true
adb -s "$WEAR" emu redir add tcp:5601:5601 2>/dev/null || true

echo ""
echo "Forward Wear: adb -s $PHONE forward tcp:5601 tcp:5601"

HAS_WEAR_APP=$(adb -s "$PHONE" shell pm list packages 2>/dev/null | grep -c "com.google.android.apps.wearable" || true)
if [ "$HAS_WEAR_APP" = "0" ]; then
  echo ""
  echo "Wear Data Layer oficial requiere app Wear OS en el teléfono."
  echo "Tu Pixel_9 no tiene Play Store → el chat usa puente directo entre emuladores."
fi

PLAY_STORE=$(grep -m1 "PlayStore.enabled" "$HOME/.android/avd/Pixel_9.avd/config.ini" 2>/dev/null || true)
if echo "$PLAY_STORE" | grep -q "=no"; then
  echo ""
  echo "Pixel_9 sin Google Play ($PLAY_STORE)."
  echo "Para Wear Data Layer oficial: crea AVD con icono Play Store + Pair Wearable en Device Manager."
fi

echo ""
echo "Chat entre emuladores (automático si ambas apps están abiertas):"
echo "  1. ANDROID_SERIAL=$PHONE ./gradlew :app:installDebug"
echo "  2. ANDROID_SERIAL=$WEAR ./gradlew :wear:installDebug"
echo "  3. Abre chat en ambos → debe decir 'Conectado: Emulador $PHONE_IP ↔ $WEAR_IP'"
echo ""
echo "Opcional (Wear Data Layer + Bluetooth virtual):"
echo "  Device Manager → ⋮ Pixel_9 → Pair Wearable → Wear_OS_Round"
