package com.marcosbox.boxsentry.checks

import android.content.Context
import android.telephony.TelephonyManager
import com.marcosbox.boxsentry.R
import java.util.Locale

/**
 * Controllo di un numero di telefono (tutto sul telefono, niente rete): Paese dal prefisso,
 * numeri a pagamento, reti satellitari e Paesi da cui partono spesso le chiamate «a squillo» (wangiri).
 */
object PhoneCheck {

    enum class Kind { NORMAL, MOBILE, LANDLINE, FREE, SHARED_COST, PREMIUM, PREMIUM_SMS, SHORT }

    data class Info(
        /** Numero in formato internazionale (+39…), oppure le sole cifre se il Paese non è noto. */
        val display: String,
        /** Prefisso internazionale senza «+» (es. "39"). */
        val callingCode: String,
        /** Paese ISO (es. "IT"), null per le reti internazionali o se sconosciuto. */
        val region: String?,
        /** Numero nazionale come si compone nel Paese (es. "0612345678", "899123456"). */
        val national: String,
        val kind: Kind,
        /** Reti satellitari o internazionali (+870, +881, +882, +883, +979). */
        val intlNetwork: Boolean = false,
        /** Paese da cui partono spesso le chiamate truffa «a squillo». */
        val scamRegion: Boolean = false,
        /** Stati Uniti o Canada (+1 senza un prefisso caraibico). */
        val nanp: Boolean = false,
    )

    /** Prefissi internazionali → Paese. Il piano è «senza prefissi in comune», quindi basta cercare 3, 2 e 1 cifra. */
    private val CODES: Map<String, String> = (
        "1:US,20:EG,211:SS,212:MA,213:DZ,216:TN,218:LY,220:GM,221:SN,222:MR,223:ML,224:GN,225:CI,226:BF,227:NE,228:TG,229:BJ," +
            "230:MU,231:LR,232:SL,233:GH,234:NG,235:TD,236:CF,237:CM,238:CV,239:ST,240:GQ,241:GA,242:CG,243:CD,244:AO,245:GW," +
            "246:IO,248:SC,249:SD,250:RW,251:ET,252:SO,253:DJ,254:KE,255:TZ,256:UG,257:BI,258:MZ,260:ZM,261:MG,262:RE,263:ZW," +
            "264:NA,265:MW,266:LS,267:BW,268:SZ,269:KM,27:ZA,290:SH,291:ER,297:AW,298:FO,299:GL," +
            "30:GR,31:NL,32:BE,33:FR,34:ES,350:GI,351:PT,352:LU,353:IE,354:IS,355:AL,356:MT,357:CY,358:FI,359:BG,36:HU," +
            "370:LT,371:LV,372:EE,373:MD,374:AM,375:BY,376:AD,377:MC,378:SM,379:VA,380:UA,381:RS,382:ME,383:XK,385:HR," +
            "386:SI,387:BA,389:MK,39:IT,40:RO,41:CH,420:CZ,421:SK,423:LI,43:AT,44:GB,45:DK,46:SE,47:NO,48:PL,49:DE," +
            "500:FK,501:BZ,502:GT,503:SV,504:HN,505:NI,506:CR,507:PA,508:PM,509:HT,51:PE,52:MX,53:CU,54:AR,55:BR,56:CL," +
            "57:CO,58:VE,590:GP,591:BO,592:GY,593:EC,594:GF,595:PY,596:MQ,597:SR,598:UY,599:CW," +
            "60:MY,61:AU,62:ID,63:PH,64:NZ,65:SG,66:TH,670:TL,672:NF,673:BN,674:NR,675:PG,676:TO,677:SB,678:VU,679:FJ," +
            "680:PW,681:WF,682:CK,683:NU,685:WS,686:KI,687:NC,688:TV,689:PF,690:TK,691:FM,692:MH," +
            "7:RU,81:JP,82:KR,84:VN,850:KP,852:HK,853:MO,855:KH,856:LA,86:CN,880:BD,886:TW," +
            "90:TR,91:IN,92:PK,93:AF,94:LK,95:MM,960:MV,961:LB,962:JO,963:SY,964:IQ,965:KW,966:SA,967:YE,968:OM,970:PS," +
            "971:AE,972:IL,973:BH,974:QA,975:BT,976:MN,977:NP,98:IR,992:TJ,993:TM,994:AZ,995:GE,996:KG,998:UZ"
        ).split(',').associate { it.substringBefore(':') to it.substringAfter(':') }

    /** +1: prefissi di zona dei Caraibi, che sembrano numeri americani. */
    private val NANP_CARIBBEAN: Map<String, String> = (
        "242:BS,246:BB,264:AI,268:AG,284:VG,340:VI,345:KY,441:BM,473:GD,649:TC,658:JM,664:MS,670:MP,671:GU,684:AS," +
            "721:SX,758:LC,767:DM,784:VC,787:PR,809:DO,829:DO,849:DO,868:TT,869:KN,876:JM,939:PR"
        ).split(',').associate { it.substringBefore(':') to it.substringAfter(':') }

    /** Reti satellitari e internazionali, con tariffe altissime. */
    private val INTL_NETWORKS = setOf("870", "881", "882", "883", "979")

    /** Paesi da cui partono spesso le chiamate «a squillo» verso l'Europa (wangiri). */
    val SCAM_REGIONS = setOf(
        "TN", "MR", "ML", "GN", "CI", "SL", "LR", "CM", "CG", "CD", "SO", "BI", "MG", "KM", "ST", "GW",
        "PG", "SB", "VU", "CK", "NU", "TV", "TK", "NR", "KI", "WF",
        "AG", "VG", "GD", "TC", "DM", "DO", "JM", "KN", "LC", "VC", "MS", "AI", "BS", "BB", "KY", "BM", "TT", "SX",
    )

    /** Prefisso nazionale («0» in Francia e Germania). */
    private val TRUNK = mapOf("FR" to "0", "DE" to "0", "AT" to "0", "CH" to "0", "BE" to "0", "NL" to "0", "GB" to "0")

    /** Prefisso internazionale dei Paesi con regole nazionali. */
    private val HOME_CODES = mapOf("IT" to "39", "FR" to "33", "DE" to "49", "ES" to "34", "SM" to "378", "VA" to "379", "CH" to "41", "AT" to "43",
        "GB" to "44", "BE" to "32", "NL" to "31", "PT" to "351", "LU" to "352")

    /** Prefisso internazionale del Paese del telefono, vuoto se non lo conosciamo. */
    fun homeCode(home: String): String = HOME_CODES[home] ?: ""

    /**
     * Inizio di un numero nella stessa forma di [Info.display]: "02 12" → "+390212", "0044 20" → "+4420".
     * Null se non sono cifre.
     */
    fun prefix(input: String, home: String): String? {
        var s = input.trim().replace(Regex("[\\s().\\-/*]"), "")
        if (s.startsWith("00")) s = "+" + s.drop(2)
        if (!Regex("\\+?\\d{1,15}").matches(s)) return null
        if (s.startsWith("+")) return s
        val code = homeCode(home)
        return if (code.isEmpty()) s else "+$code${s.removePrefix(TRUNK[home] ?: "")}"
    }

    fun digits(s: String) = s.filter { it.isDigit() }

    /** Analizza il numero. [home] è il Paese del telefono, usato per i numeri senza prefisso internazionale. */
    fun parse(input: String, home: String = "IT"): Info? {
        var s = input.trim().removePrefix("tel:").removePrefix("TEL:").substringBefore('?').substringBefore(';')
        s = s.replace(Regex("[\\s().\\-/]"), "")
        if (s.startsWith("00")) s = "+" + s.drop(2)
        if (s.isEmpty() || !Regex("\\+?\\d+").matches(s)) return null
        val all = digits(s)
        if (all.length < 3 || all.length > 15) return null
        if (s.startsWith("+")) {
            if (all.length < 7) return null
            val code3 = all.take(3)
            if (code3 in INTL_NETWORKS) return Info("+$all", code3, null, all.drop(3), Kind.NORMAL, intlNetwork = true)
            val cc = listOf(3, 2, 1).map { all.take(it) }.firstOrNull { it in CODES } ?: return Info("+$all", "", null, all, Kind.NORMAL)
            val rest = all.drop(cc.length)
            var region = CODES.getValue(cc)
            var nanp = false
            if (cc == "1") {
                val car = NANP_CARIBBEAN[rest.take(3)]
                if (car != null) region = car else nanp = true
            }
            if (cc == "7" && (rest.startsWith("6") || rest.startsWith("7"))) region = "KZ"
            val national = (TRUNK[region] ?: "") + rest
            return Info("+$all", cc, region, national, kindOf(region, national), scamRegion = region in SCAM_REGIONS, nanp = nanp)
        }
        val code = HOME_CODES[home] ?: ""
        val trunk = TRUNK[home] ?: ""
        val shown = if (code.isNotEmpty() && all.length >= 6) "+$code${all.removePrefix(trunk)}" else all
        return Info(shown, code, home, all, kindOf(home, all))
    }

    fun kindOf(region: String?, n: String): Kind = when (region) {
        "IT", "SM", "VA" -> when {
            n.startsWith("899") || n.startsWith("892") || n.startsWith("893") || n.startsWith("894") || n.startsWith("895") ||
                n.startsWith("166") || n.startsWith("144") -> Kind.PREMIUM
            n.startsWith("4") && n.length in 5..8 -> Kind.PREMIUM_SMS
            n.startsWith("840") || n.startsWith("848") -> Kind.SHARED_COST
            n.startsWith("800") || n.startsWith("803") -> Kind.FREE
            n.startsWith("3") && n.length in 9..11 -> Kind.MOBILE
            n.startsWith("0") && n.length >= 6 -> Kind.LANDLINE
            n.length <= 5 -> Kind.SHORT
            else -> Kind.NORMAL
        }
        "FR" -> when {
            n.startsWith("089") -> Kind.PREMIUM
            n.startsWith("081") || n.startsWith("082") -> Kind.SHARED_COST
            n.startsWith("080") -> Kind.FREE
            n.startsWith("06") || n.startsWith("07") -> Kind.MOBILE
            n.length <= 5 -> Kind.SHORT
            else -> Kind.NORMAL
        }
        "DE" -> when {
            n.startsWith("0900") || n.startsWith("0137") -> Kind.PREMIUM
            n.startsWith("0180") -> Kind.SHARED_COST
            n.startsWith("0800") -> Kind.FREE
            n.startsWith("015") || n.startsWith("016") || n.startsWith("017") -> Kind.MOBILE
            n.length <= 5 -> Kind.SHORT
            else -> Kind.NORMAL
        }
        "ES" -> when {
            n.startsWith("803") || n.startsWith("806") || n.startsWith("807") || n.startsWith("905") -> Kind.PREMIUM
            n.startsWith("901") || n.startsWith("902") -> Kind.SHARED_COST
            n.startsWith("900") -> Kind.FREE
            (n.startsWith("6") || n.startsWith("7")) && n.length == 9 -> Kind.MOBILE
            n.length <= 5 -> Kind.SHORT
            else -> Kind.NORMAL
        }
        else -> Kind.NORMAL
    }

    /** Numeri di telefono scritti in un testo (internazionali, oppure nazionali che iniziano come i numeri veri). */
    fun find(text: String): List<String> {
        val re = Regex("(?<![\\w+])(?:(?:\\+|00)\\d[\\d .\\-/]{5,17}\\d|(?:0|3|4|8|9|1(?:44|66))[\\d .\\-]{4,12}\\d)(?![\\w])")
        return re.findAll(text).map { it.value.trim() }
            .filter { digits(it).length in 6..15 }
            .distinctBy { digits(it).removePrefix("00") }
            .take(5).toList()
    }

    /** Paese del telefono: prima la SIM, poi la rete, poi la lingua. */
    fun homeRegion(ctx: Context): String {
        val tm = ctx.getSystemService(TelephonyManager::class.java)
        val iso = listOf(
            runCatching { tm?.simCountryIso }.getOrNull(),
            runCatching { tm?.networkCountryIso }.getOrNull(),
            Locale.getDefault().country,
        ).firstOrNull { !it.isNullOrBlank() && it.length == 2 }
        return iso?.uppercase(Locale.ROOT) ?: "IT"
    }

    fun countryName(region: String): String = Locale("", region).getDisplayCountry(Locale.getDefault()).ifBlank { region }

    fun check(ctx: Context, input: String, home: String = homeRegion(ctx)): List<Finding> {
        val i = parse(input, home) ?: return listOf(Finding(Area.TOOLS, Severity.INFO, ctx.getString(R.string.num_invalid)))
        val out = mutableListOf<Finding>()
        fun f(sev: Severity, title: String, detail: String = "", vararg advice: String) = out.add(Finding(Area.TOOLS, sev, title, detail, advice.toList()))
        val where = when {
            i.intlNetwork -> ctx.getString(R.string.num_intl_network_name)
            i.nanp -> ctx.getString(R.string.num_nanp)
            i.region != null -> countryName(i.region)
            else -> "?"
        }
        val shown = ctx.getString(R.string.num_shown, i.display, where)
        when {
            i.intlNetwork -> f(Severity.WARNING, ctx.getString(R.string.num_intl_network, i.callingCode), ctx.getString(R.string.num_intl_network_detail) + "\n\n" + shown,
                ctx.getString(R.string.num_a_dont_call), ctx.getString(R.string.num_a_block))
            i.scamRegion -> f(Severity.WARNING, ctx.getString(R.string.num_wangiri, where), ctx.getString(R.string.num_wangiri_detail) + "\n\n" + shown,
                ctx.getString(R.string.num_a_dont_call), ctx.getString(R.string.num_a_block))
            i.region == null -> f(Severity.INFO, ctx.getString(R.string.num_unknown_code), shown, ctx.getString(R.string.num_a_dont_call))
            i.region != home -> f(Severity.INFO, ctx.getString(R.string.num_foreign, where), ctx.getString(R.string.num_foreign_detail) + "\n\n" + shown, ctx.getString(R.string.num_a_dont_call))
            else -> f(Severity.OK, ctx.getString(R.string.num_home, where), shown)
        }
        when (i.kind) {
            Kind.PREMIUM -> f(Severity.WARNING, ctx.getString(R.string.num_premium), ctx.getString(R.string.num_premium_detail), ctx.getString(R.string.num_a_dont_call), ctx.getString(R.string.num_a_barring))
            Kind.PREMIUM_SMS -> f(Severity.WARNING, ctx.getString(R.string.num_premium_sms), ctx.getString(R.string.num_premium_sms_detail), ctx.getString(R.string.num_a_barring))
            Kind.SHARED_COST -> f(Severity.INFO, ctx.getString(R.string.num_shared), ctx.getString(R.string.num_shared_detail))
            Kind.FREE -> f(Severity.OK, ctx.getString(R.string.num_free))
            Kind.MOBILE -> f(Severity.INFO, ctx.getString(R.string.num_mobile))
            Kind.LANDLINE -> f(Severity.INFO, ctx.getString(R.string.num_landline))
            Kind.SHORT -> f(Severity.INFO, ctx.getString(R.string.num_short), ctx.getString(R.string.num_short_detail))
            Kind.NORMAL -> {}
        }
        if (out.none { it.severity >= Severity.WARNING }) {
            out += Finding(Area.TOOLS, Severity.INFO, ctx.getString(R.string.num_care), ctx.getString(R.string.num_care_detail), listOf(ctx.getString(R.string.num_a_callback)))
        }
        return out
    }
}
