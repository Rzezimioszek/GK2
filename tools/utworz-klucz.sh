#!/usr/bin/env bash
# Tworzy klucz przesyłania (upload key) do Sklepu Play i plik keystore.properties.
# Hasło wpisuje użytkownik — nie trafia do historii powłoki ani do repozytorium.
set -euo pipefail

REPO="$(cd "$(dirname "$0")/.." && pwd)"
KEYDIR="${HOME}/klucze"
KEYSTORE="${KEYDIR}/gk2-upload.jks"
ALIAS="gk2-upload"
PROPS="${REPO}/keystore.properties"

# keytool: z JAVA_HOME, z PATH albo z JBR Android Studio (flatpak).
KEYTOOL=""
if [[ -n "${JAVA_HOME:-}" && -x "${JAVA_HOME}/bin/keytool" ]]; then KEYTOOL="${JAVA_HOME}/bin/keytool"
elif command -v keytool >/dev/null 2>&1; then KEYTOOL="$(command -v keytool)"
else KEYTOOL="$(ls -d /var/lib/flatpak/app/com.google.AndroidStudio/x86_64/stable/*/files/extra/jbr/bin/keytool 2>/dev/null | head -1)"
fi
[[ -x "${KEYTOOL}" ]] || { echo "Nie znaleziono programu keytool (ustaw JAVA_HOME)."; exit 1; }

if [[ -e "${KEYSTORE}" ]]; then
    echo "Klucz już istnieje: ${KEYSTORE} — nie nadpisuję."
    exit 1
fi

echo "Klucz przesyłania GK² do Sklepu Play"
echo "Plik klucza: ${KEYSTORE}"
read -r -p "Imię i nazwisko lub nazwa wydawcy (do certyfikatu): " NAME
[[ -n "${NAME}" ]] || { echo "Nazwa nie może być pusta."; exit 1; }

while true; do
    read -r -s -p "Hasło klucza (min. 12 znaków): " PASS1; echo
    read -r -s -p "Powtórz hasło: " PASS2; echo
    if [[ "${PASS1}" != "${PASS2}" ]]; then echo "Hasła są różne — spróbuj ponownie."; continue; fi
    if (( ${#PASS1} < 12 )); then echo "Za krótkie hasło."; continue; fi
    if [[ "${PASS1}" == *$'\n'* || "${PASS1}" == *'\'* ]]; then echo "Hasło nie może zawierać znaku \\."; continue; fi
    break
done

mkdir -p "${KEYDIR}"
chmod 700 "${KEYDIR}"
# Bezpieczne cytowanie nazwy w DN (przecinki itp.).
DNAME="CN=${NAME//,/\\,}"
GK2_STOREPASS="${PASS1}" "${KEYTOOL}" -genkeypair -keystore "${KEYSTORE}" -storetype PKCS12 \
    -alias "${ALIAS}" -keyalg RSA -keysize 4096 -validity 10000 -dname "${DNAME}" \
    -storepass:env GK2_STOREPASS -keypass:env GK2_STOREPASS
chmod 600 "${KEYSTORE}"

umask 077
{
    echo "# Klucz przesyłania do Sklepu Play — NIE dodawać do repozytorium (.gitignore)."
    echo "storeFile=${KEYSTORE}"
    echo "storePassword=${PASS1}"
    echo "keyAlias=${ALIAS}"
    echo "keyPassword=${PASS1}"
} > "${PROPS}"
unset PASS1 PASS2

echo
echo "Gotowe."
echo "  klucz:          ${KEYSTORE}"
echo "  konfiguracja:   ${PROPS} (tylko do odczytu dla Ciebie)"
echo
echo "WAŻNE: zapisz hasło w menedżerze haseł i zrób kopię pliku ${KEYSTORE}"
echo "(np. na nośniku zewnętrznym). Bez klucza nie wydasz aktualizacji."
