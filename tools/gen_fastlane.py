#!/usr/bin/env python3
"""Genera i metadati per F-Droid (formato fastlane) dai README nelle 5 lingue.

fastlane/metadata/android/<lingua>/: title.txt, short_description.txt, full_description.txt,
images/icon.png e changelogs/<versionCode>.txt. Uso: python3 tools/gen_fastlane.py
"""
import os
import re
import shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "fastlane", "metadata", "android")

LOCALES = [("it-IT", "README.md"), ("en-US", "README.en.md"), ("fr-FR", "README.fr.md"), ("de-DE", "README.de.md"), ("es-ES", "README.es.md")]

SHORT = {
    "it-IT": "Sicurezza e privacy del telefono: truffe, link, QR code, furti di dati",
    "en-US": "Phone security and privacy: scams, links, QR codes, data breaches",
    "fr-FR": "Sécurité et vie privée du téléphone : arnaques, liens, QR codes, fuites",
    "de-DE": "Sicherheit und Datenschutz: Betrug, Links, QR-Codes, Datenlecks",
    "es-ES": "Seguridad y privacidad del móvil: estafas, enlaces, códigos QR, filtraciones",
}

# Note di versione brevi (massimo 500 caratteri) per versionCode.
CHANGELOGS = {
    5: {
        "it-IT": "• Controllo automatico ogni giorno con notifiche, anche per le email nei nuovi furti di dati\n• Scorciatoie dall'icona e riquadro nelle impostazioni rapide\n• Robustezza delle password con zxcvbn\n• Browser e WebView da aggiornare\n• Controllo del dominio email (SPF, DKIM, DMARC)\n• Router con UPnP e telecamere nella rete Wi-Fi\n• Report in PDF",
        "en-US": "• Daily automatic check with notifications, including emails in new data breaches\n• Icon shortcuts and a quick settings tile\n• Password strength with zxcvbn\n• Browsers and WebView that need updating\n• Email domain check (SPF, DKIM, DMARC)\n• Router UPnP and cameras on your Wi-Fi\n• PDF report",
        "fr-FR": "• Vérification automatique quotidienne avec notifications, y compris les e-mails dans de nouvelles fuites\n• Raccourcis de l'icône et tuile des réglages rapides\n• Robustesse des mots de passe avec zxcvbn\n• Navigateurs et WebView à mettre à jour\n• Vérification du domaine e-mail (SPF, DKIM, DMARC)\n• UPnP du routeur et caméras sur le Wi-Fi\n• Rapport PDF",
        "de-DE": "• Tägliche automatische Prüfung mit Benachrichtigungen, auch für E-Mails in neuen Datenlecks\n• Verknüpfungen am Symbol und Schnelleinstellungs-Kachel\n• Passwortstärke mit zxcvbn\n• Browser und WebView, die Updates brauchen\n• Prüfung der E-Mail-Domain (SPF, DKIM, DMARC)\n• UPnP am Router und Kameras im WLAN\n• PDF-Bericht",
        "es-ES": "• Comprobación automática diaria con notificaciones, también para correos en nuevas filtraciones\n• Accesos directos del icono y panel de ajustes rápidos\n• Robustez de contraseñas con zxcvbn\n• Navegadores y WebView por actualizar\n• Comprobación del dominio de correo (SPF, DKIM, DMARC)\n• UPnP del router y cámaras en la Wi-Fi\n• Informe en PDF",
    },
}


def plain(md):
    """Markdown del README → testo semplice per F-Droid."""
    t = re.sub(r"!\[[^\]]*\]\([^)]*\)", "", md)
    t = re.sub(r"\[([^\]]+)\]\([^)]*\)", r"\1", t)
    t = t.replace("**", "").replace("`", "")
    t = re.sub(r"^### (.+)$", r"\1:", t, flags=re.M)
    t = re.sub(r"^- ", "• ", t, flags=re.M)
    return re.sub(r"\n{3,}", "\n\n", t).strip()


def description(readme):
    md = open(os.path.join(ROOT, readme), encoding="utf-8").read()
    sections = re.split(r"^## ", md, flags=re.M)
    intro = sections[0].split("\n", 1)[1]  # senza il titolo «# BoxSentry…»
    intro = "\n".join(l for l in intro.splitlines() if not l.startswith(("[", "**Lingue", "**Languages", "**Langues", "**Sprachen", "**Idiomas", "<")))
    what = sections[1].split("\n", 1)[1]
    text = plain(intro) + "\n\n" + plain(what)
    # F-Droid accetta al massimo 4000 caratteri: si tolgono le righe finali intere.
    while len(text) > 4000:
        text = text.rsplit("\n", 1)[0]
    return text


for loc, readme in LOCALES:
    d = os.path.join(OUT, loc)
    os.makedirs(os.path.join(d, "images"), exist_ok=True)
    os.makedirs(os.path.join(d, "changelogs"), exist_ok=True)
    open(os.path.join(d, "title.txt"), "w", encoding="utf-8").write("BoxSentry\n")
    assert len(SHORT[loc]) <= 80, loc
    open(os.path.join(d, "short_description.txt"), "w", encoding="utf-8").write(SHORT[loc] + "\n")
    open(os.path.join(d, "full_description.txt"), "w", encoding="utf-8").write(description(readme) + "\n")
    shutil.copyfile(os.path.join(ROOT, "assets", "boxsentry-512.png"), os.path.join(d, "images", "icon.png"))
    for code, texts in CHANGELOGS.items():
        assert len(texts[loc]) <= 500, (loc, code, len(texts[loc]))
        open(os.path.join(d, "changelogs", f"{code}.txt"), "w", encoding="utf-8").write(texts[loc] + "\n")
    print(loc, len(open(os.path.join(d, "full_description.txt"), encoding="utf-8").read()), "caratteri")
