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
    20: {
        "it-IT": "• Blocca i numeri che vuoi: da Controllo numero o dalla notifica di una chiamata sospetta\n• Blocca un prefisso, utile con i call center che chiamano da numeri quasi uguali\n• La lista resta solo sul telefono e si cancella con un tocco",
        "en-US": "• Block the numbers you want: from Number check or from a suspicious call notification\n• Block a prefix, handy with call centres that ring from nearly identical numbers\n• The list stays on the phone only and can be deleted with one tap",
        "fr-FR": "• Bloquez les numéros de votre choix : depuis la vérification de numéro ou la notification d'un appel suspect\n• Bloquez un préfixe, utile contre les centres d'appels aux numéros presque identiques\n• La liste reste uniquement sur le téléphone et s'efface d'un geste",
        "de-DE": "• Blockiere beliebige Nummern: in der Nummernprüfung oder über die Benachrichtigung zu einem verdächtigen Anruf\n• Blockiere eine Vorwahl, praktisch bei Callcentern mit fast gleichen Nummern\n• Die Liste bleibt nur auf dem Telefon und lässt sich mit einem Tippen löschen",
        "es-ES": "• Bloquea los números que quieras: desde la comprobación de números o la notificación de una llamada sospechosa\n• Bloquea un prefijo, útil con los centros de llamadas que usan números casi iguales\n• La lista se queda solo en el teléfono y se borra con un toque",
    },
    19: {
        "it-IT": "• «La conosco»: smetti di ricevere avvisi sulle app di cui ti fidi, una per una, e riattivali quando vuoi\n• Novità dall'ultimo controllo: app nuove e app che hanno ottenuto permessi delicati\n• Nuovi controlli: tastiere aggiunte, app che possono comparire sopra le altre e app che possono installarne altre\n• Avviso per le nuove app installate fuori dagli store\n• Riconosciute meglio le app installate da un APK",
        "en-US": "• «I know it»: stop warnings about apps you trust, one by one, and restore them any time\n• New since the last check: new apps and apps that got sensitive permissions\n• New checks: added keyboards, apps that can appear over others and apps that can install other apps\n• Alert for new apps installed outside the stores\n• Better detection of apps installed from an APK",
        "fr-FR": "• « Je la connais » : plus d'alertes sur les applis de confiance, une par une, réactivables à tout moment\n• Nouveautés depuis la dernière vérification : nouvelles applis et nouvelles autorisations sensibles\n• Nouveaux contrôles : claviers ajoutés, applis par-dessus les autres et applis pouvant en installer d'autres\n• Alerte pour les nouvelles applis installées hors des stores\n• Meilleure détection des applis installées par APK",
        "de-DE": "• «Kenne ich»: keine Warnungen mehr zu Apps, denen du vertraust, einzeln und jederzeit reaktivierbar\n• Neu seit der letzten Prüfung: neue Apps und neue sensible Berechtigungen\n• Neue Prüfungen: zusätzliche Tastaturen, Apps über anderen Apps und Apps, die andere installieren können\n• Hinweis auf neue Apps, die außerhalb der Stores installiert wurden\n• Per APK installierte Apps besser erkannt",
        "es-ES": "• «La conozco»: deja de recibir avisos sobre apps de confianza, una a una, y reactívalos cuando quieras\n• Novedades desde la última comprobación: apps nuevas y nuevos permisos delicados\n• Nuevas comprobaciones: teclados añadidos, apps sobre las demás y apps que pueden instalar otras\n• Aviso de nuevas apps instaladas fuera de las tiendas\n• Mejor detección de apps instaladas con un APK",
    },
    11: {
        "it-IT": "Costruita per Android 16 (target API 36). Nuova informativa sulla privacy con l'elenco dei servizi esterni usati.",
        "en-US": "Built for Android 16 (target API 36). New privacy policy listing the external services used.",
        "fr-FR": "Compilée pour Android 16 (API cible 36). Nouvelle politique de confidentialité avec la liste des services externes utilisés.",
        "de-DE": "Für Android 16 gebaut (Ziel-API 36). Neue Datenschutzerklärung mit der Liste der genutzten externen Dienste.",
        "es-ES": "Compilada para Android 16 (API de destino 36). Nueva política de privacidad con la lista de servicios externos usados.",
    },
    10: {
        "it-IT": "Nuova sezione «Sostieni BoxSentry» in Informazioni, con il link a Ko-fi per le donazioni. Titoli lunghi nella barra in alto ora non vengono più tagliati a metà.",
        "en-US": "New «Support BoxSentry» section in About, with the Ko-fi link for donations. Long titles in the top bar are no longer cut off mid-word.",
        "fr-FR": "Nouvelle section « Soutenir BoxSentry » dans À propos, avec le lien Ko-fi pour les dons. Les titres longs de la barre du haut ne sont plus coupés.",
        "de-DE": "Neuer Abschnitt «BoxSentry unterstützen» in Info, mit dem Ko-fi-Link für Spenden. Lange Titel in der oberen Leiste werden nicht mehr abgeschnitten.",
        "es-ES": "Nueva sección «Apoya BoxSentry» en Información, con el enlace a Ko-fi para donaciones. Los títulos largos de la barra superior ya no se cortan.",
    },
    9: {
        "it-IT": "Nuova icona adattiva: logo più grande su sfondo scuro, con versione monocromatica per le icone a tema di Android 13+.",
        "en-US": "New adaptive icon: bigger logo on a dark background, with a monochrome version for Android 13+ themed icons.",
        "fr-FR": "Nouvelle icône adaptative : logo plus grand sur fond sombre, avec une version monochrome pour les icônes à thème d'Android 13+.",
        "de-DE": "Neues adaptives Symbol: größeres Logo auf dunklem Hintergrund, mit einfarbiger Version für Design-Symbole ab Android 13.",
        "es-ES": "Nuevo icono adaptable: logotipo más grande sobre fondo oscuro, con versión monocroma para los iconos temáticos de Android 13+.",
    },
    8: {
        "it-IT": "Tolto l'avviso sui messaggi truffa: l'accesso alle notifiche faceva bloccare l'app da Google Play Protect. Il controllo dei messaggi resta nella scheda Strumenti e dalla condivisione.",
        "en-US": "Removed scam message alerts: notification access made Google Play Protect block the app. Message checking is still in the Tools tab and via sharing.",
        "fr-FR": "Alerte sur les messages frauduleux retirée : l'accès aux notifications faisait bloquer l'appli par Google Play Protect. La vérification des messages reste dans l'onglet Outils et via le partage.",
        "de-DE": "Warnung bei Betrugsnachrichten entfernt: Der Zugriff auf Benachrichtigungen ließ Google Play Protect die App blockieren. Die Nachrichtenprüfung bleibt im Tab Werkzeuge und über Teilen.",
        "es-ES": "Eliminado el aviso de mensajes fraudulentos: el acceso a las notificaciones hacía que Google Play Protect bloqueara la app. La comprobación de mensajes sigue en la pestaña Herramientas y al compartir.",
    },
    7: {
        "it-IT": "• Guida «Mi hanno truffato: cosa faccio?», anche offline\n• App che possono usare microfono, fotocamera e posizione\n• Numero di telefono nei furti di dati\n• Andamento del punteggio, widget per la Home e tema scuro predefinito",
        "en-US": "• «I've been scammed: what now?» guide, works offline\n• Apps that can use microphone, camera and location\n• Phone number in data breaches\n• Score history, Home screen widget and dark theme by default",
        "fr-FR": "• Guide « Je me suis fait arnaquer : que faire ? », aussi hors ligne\n• Applis pouvant utiliser micro, appareil photo et position\n• Numéro de téléphone dans les fuites de données\n• Évolution du score, widget d'accueil et thème sombre par défaut",
        "de-DE": "• Anleitung «Ich wurde betrogen: Was tun?», auch offline\n• Apps mit Zugriff auf Mikrofon, Kamera und Standort\n• Telefonnummer in Datenlecks\n• Punkteverlauf, Startbildschirm-Widget und dunkles Design als Standard",
        "es-ES": "• Guía «Me han estafado: ¿qué hago?», también sin conexión\n• Apps que pueden usar micrófono, cámara y ubicación\n• Número de teléfono en filtraciones de datos\n• Evolución de la puntuación, widget de inicio y tema oscuro por defecto",
    },
    6: {
        "it-IT": "Nuova Protezione attiva nella Panoramica:\n• Controllo dei link in ingresso: BoxSentry come app per i link controlla ogni link prima di aprirlo nel browser e ferma quelli sospetti\n• Filtro chiamate truffa (Android 10+): avviso per numeri a pagamento, satellitari e chiamate «a squillo», con blocco a scelta\n• DNS che blocca i siti truffa: controllo e guida per Quad9",
        "en-US": "New Active protection on the Overview:\n• Incoming link check: as the link app, BoxSentry checks every link before opening it in your browser and stops suspicious ones\n• Scam call filter (Android 10+): warns about premium-rate, satellite and «one-ring» numbers, with optional blocking\n• DNS that blocks scam sites: check and Quad9 guide",
        "fr-FR": "Nouvelle Protection active dans l'Aperçu :\n• Vérification des liens entrants : comme appli pour les liens, BoxSentry vérifie chaque lien avant de l'ouvrir dans le navigateur et arrête les suspects\n• Filtre d'appels frauduleux (Android 10+) : alerte pour les numéros surtaxés, satellites et « à une sonnerie », blocage au choix\n• DNS qui bloque les sites frauduleux : vérification et guide Quad9",
        "de-DE": "Neuer Aktiver Schutz in der Übersicht:\n• Prüfung eingehender Links: Als Link-App prüft BoxSentry jeden Link vor dem Öffnen im Browser und stoppt verdächtige\n• Betrugsanruf-Filter (Android 10+): Warnung bei Premium-, Satelliten- und Ping-Anruf-Nummern, Sperre optional\n• DNS, das Betrugsseiten blockiert: Prüfung und Quad9-Anleitung",
        "es-ES": "Nueva Protección activa en el Resumen:\n• Comprobación de enlaces entrantes: como app para enlaces, BoxSentry comprueba cada enlace antes de abrirlo en el navegador y frena los sospechosos\n• Filtro de llamadas fraudulentas (Android 10+): aviso para números de pago, satélite y «de un toque», con bloqueo opcional\n• DNS que bloquea sitios fraudulentos: comprobación y guía de Quad9",
    },
    5: {
        "it-IT": "• Controllo automatico ogni giorno con notifiche, anche per le email nei nuovi furti di dati\n• Scorciatoie dall'icona e riquadro nelle impostazioni rapide\n• Robustezza delle password con zxcvbn\n• Browser e WebView da aggiornare\n• Controllo del dominio email (SPF, DKIM, DMARC)\n• Router con UPnP e telecamere nella rete Wi-Fi\n• Report in PDF",
        "en-US": "• Daily automatic check with notifications, including emails in new data breaches\n• Icon shortcuts and a quick settings tile\n• Password strength with zxcvbn\n• Browsers and WebView that need updating\n• Email domain check (SPF, DKIM, DMARC)\n• Router UPnP and cameras on your Wi-Fi\n• PDF report",
        "fr-FR": "• Vérification automatique quotidienne avec notifications, y compris les e-mails dans de nouvelles fuites\n• Raccourcis de l'icône et tuile des réglages rapides\n• Robustesse des mots de passe avec zxcvbn\n• Navigateurs et WebView à mettre à jour\n• Vérification du domaine e-mail (SPF, DKIM, DMARC)\n• UPnP du routeur et caméras sur le Wi-Fi\n• Rapport PDF",
        "de-DE": "• Tägliche automatische Prüfung mit Benachrichtigungen, auch für E-Mails in neuen Datenlecks\n• Verknüpfungen am Symbol und Schnelleinstellungs-Kachel\n• Passwortstärke mit zxcvbn\n• Browser und WebView, die Updates brauchen\n• Prüfung der E-Mail-Domain (SPF, DKIM, DMARC)\n• UPnP am Router und Kameras im WLAN\n• PDF-Bericht",
        "es-ES": "• Comprobación automática diaria con notificaciones, también para correos en nuevas filtraciones\n• Accesos directos del icono y panel de ajustes rápidos\n• Robustez de contraseñas con zxcvbn\n• Navegadores y WebView por actualizar\n• Comprobación del dominio de correo (SPF, DKIM, DMARC)\n• UPnP del router y cámaras en la Wi-Fi\n• Informe en PDF",
    },
}


# Inizio delle righe del README da non mettere nella descrizione per gli store (limite di 4000 caratteri).
DETAILS = (
    "- la gravità sale", "- severity goes up", "- la gravité augmente", "- la gravedad sube", "- die Schwere steigt",
    "- per i servizi coinvolti in", "- for the services involved", "- pour les services touchés", "- para los servicios afectad", "- für die von einem Datenlec",
    "- DNS che falsifica", "- DNS that forges",
    "- **avvisi ignorati**", "- **ignored warnings**", "- **alertes ignorées**", "- **avisos ignorados**", "- **ignorierte Warnungen**",
)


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
    # Dettagli che restano nel README: qui toglierebbero spazio agli strumenti contro le truffe.
    what = "\n".join(l for l in what.splitlines() if not l.startswith(DETAILS))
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
