package app.diktafon.structuring.domain

// Rucne psany, zamerne minimalisticky prevod RTF -> nase MarkdownLite dialekt (**tucne**,
// *kurziva*) - zadna nova zavislost na RTF knihovne (viz AGENTS.md guardrails). Rozumi jen tomu,
// co je potreba pro vzorovy text sablony: skupiny v zavorkach {}, preskakovani neviditelnych
// "destination" skupin (fonttbl, colortbl, ...), tucne/kurziva, konec odstavce/radku, escapovane
// znaky (\'hh podle code page 1250 - CESKA diakritika - a moderni \uN unicode escape).
//
// ASSUMPTION: \'hh hex-escapy se dekoduji jako Windows-1250 (CP1250) bez ohledu na \ansicpg v
// hlavicce souboru - zjednoduseni pro cesky kontext teto aplikace. Modernejsi RTF generatory
// (Word, LibreOffice) pro ceskou diakritiku typicky pouzivaji primo \uN escape, ktery se
// dekoduje spravne vzdy bez ohledu na code page.
//
// Kombinaci tucne+kurziva soucasne nelze vyjadrit - MarkdownLite nepodporuje vnorene znacky
// (viz MarkdownLite.kt) - v takovem pripade vyhrava tucne.
object RtfToMarkdownLite {

    private data class FormatState(val bold: Boolean = false, val italic: Boolean = false)

    // Znama "destination" klicova slova, jejichz obsah neni vizualni text dokumentu - presne
    // jako by mela byt oznacena "\*", i kdyz to producent RTF nekdy neudela.
    private val SKIP_DESTINATIONS = setOf(
        "fonttbl", "colortbl", "stylesheet", "info", "generator", "pict", "object",
        "footnote", "header", "headerl", "headerr", "headerf",
        "footer", "footerl", "footerr", "footerf",
        "themedata", "colorschememapping", "latentstyles", "datastore", "xmlnstbl",
        "listtable", "listoverridetable", "revtbl", "rsidtbl",
    )

    fun convert(rtfBytes: ByteArray): String {
        // ISO-8859-1 mapuje kazdy bajt 1:1 na znak beze ztraty - RTF ridici struktura je vzdy
        // 7bitove ASCII, takze se tim nic nepokazi, a navic to umoznuje bezpecne projit cely
        // soubor jako Kotlin String.
        val raw = String(rtfBytes, Charsets.ISO_8859_1)
        val n = raw.length

        val output = StringBuilder()
        val pending = StringBuilder()
        val stack = ArrayDeque<FormatState>().apply { addLast(FormatState()) }
        var depth = 0
        var skipUntilDepth: Int? = null
        var atGroupStart = false
        var ucValue = 1
        var skipFallback = 0

        fun currentState() = stack.last()

        fun flushPending() {
            if (pending.isEmpty()) return
            val text = pending.toString()
            pending.clear()
            if (skipUntilDepth != null) return
            val state = currentState()
            when {
                state.bold -> output.append("**").append(text).append("**")
                state.italic -> output.append("*").append(text).append("*")
                else -> output.append(text)
            }
        }

        fun emitChar(c: Char) {
            if (skipFallback > 0) {
                skipFallback--
                return
            }
            if (skipUntilDepth != null) return
            pending.append(c)
        }

        fun emitNewline() {
            flushPending()
            if (skipUntilDepth == null) output.append('\n')
        }

        var i = 0
        while (i < n) {
            when (val c = raw[i]) {
                '{' -> {
                    flushPending()
                    depth++
                    stack.addLast(currentState())
                    atGroupStart = true
                    i++
                }
                '}' -> {
                    flushPending()
                    if (skipUntilDepth != null && depth <= skipUntilDepth!!) skipUntilDepth = null
                    if (stack.size > 1) stack.removeLast()
                    depth--
                    atGroupStart = false
                    i++
                }
                '\\' -> {
                    i++
                    if (i >= n) break
                    val wasGroupStart = atGroupStart
                    atGroupStart = false
                    val cc = raw[i]
                    if (cc.isLetter()) {
                        val nameStart = i
                        while (i < n && raw[i].isLetter()) i++
                        val name = raw.substring(nameStart, i)
                        var negative = false
                        if (i < n && raw[i] == '-') {
                            negative = true
                            i++
                        }
                        val digitsStart = i
                        while (i < n && raw[i].isDigit()) i++
                        val param = if (i > digitsStart) {
                            raw.substring(digitsStart, i).toInt().let { if (negative) -it else it }
                        } else {
                            null
                        }
                        // jeden oddelovaci mezerovy znak za ridicim slovem se nevypisuje
                        if (i < n && raw[i] == ' ') i++

                        if (skipUntilDepth == null && wasGroupStart && name in SKIP_DESTINATIONS) skipUntilDepth = depth

                        when (name) {
                            "b" -> {
                                flushPending()
                                stack[stack.lastIndex] = currentState().copy(bold = param != 0)
                            }
                            "i" -> {
                                flushPending()
                                stack[stack.lastIndex] = currentState().copy(italic = param != 0)
                            }
                            "par", "line", "page" -> emitNewline()
                            "tab" -> emitChar('\t')
                            "uc" -> ucValue = (param ?: 1).coerceAtLeast(0)
                            "u" -> {
                                val codeUnit = (param ?: 0).let { if (it < 0) it + 65536 else it }
                                emitChar(codeUnit.toChar())
                                skipFallback = ucValue
                            }
                            // ostatni ridici slova (font, velikost, okraje, jazyk, ...) - bez efektu
                        }
                    } else {
                        i++
                        when (cc) {
                            '*' -> if (skipUntilDepth == null && wasGroupStart) skipUntilDepth = depth
                            '\\', '{', '}' -> emitChar(cc)
                            '~' -> emitChar(' ')
                            '\'' -> {
                                if (i + 1 < n) {
                                    val hex = raw.substring(i, i + 2)
                                    i += 2
                                    hex.toIntOrNull(16)?.let { emitChar(decodeCp1250Byte(it)) }
                                }
                            }
                            // ostatni control symboly (\-, \_, \:, ...) - bez efektu
                        }
                    }
                }
                '\r', '\n' -> {
                    // Holy konec radku primo ve zdrojovem RTF textu je jen formatovani souboru
                    // samotneho, ne odstavec dokumentu (ten je vzdy explicitni \par/\line) -
                    // ignorovat, vcetne vlivu na detekci zacatku skupiny.
                    i++
                }
                else -> {
                    atGroupStart = false
                    emitChar(c)
                    i++
                }
            }
        }
        flushPending()

        return output.toString()
            .replace(Regex("\n{3,}"), "\n\n")
            .trim('\n', ' ', '\t')
    }

    private fun decodeCp1250Byte(byte: Int): Char = if (byte < 0x80) byte.toChar() else CP1250_HIGH_BYTES[byte - 0x80]

    // Windows-1250 (Central European) mapovani bajtu 0x80-0xFF na Unicode. Nedefinovane pozice
    // (0x81, 0x83, 0x88, 0x90, 0x98) mapovany na sebe sama jako neskodny fallback.
    private val CP1250_HIGH_BYTES = charArrayOf(
        '\u20AC', '\u0081', '\u201A', '\u0083', '\u201E', '\u2026', '\u2020', '\u2021',
        '\u0088', '\u2030', '\u0160', '\u2039', '\u015A', '\u0164', '\u017D', '\u0179',
        '\u0090', '\u2018', '\u2019', '\u201C', '\u201D', '\u2022', '\u2013', '\u2014',
        '\u0098', '\u2122', '\u0161', '\u203A', '\u015B', '\u0165', '\u017E', '\u017A',
        '\u00A0', '\u02C7', '\u02D8', '\u0141', '\u00A4', '\u0104', '\u00A6', '\u00A7',
        '\u00A8', '\u00A9', '\u015E', '\u00AB', '\u00AC', '\u00AD', '\u00AE', '\u017B',
        '\u00B0', '\u00B1', '\u02DB', '\u0142', '\u00B4', '\u00B5', '\u00B6', '\u00B7',
        '\u00B8', '\u0105', '\u015F', '\u00BB', '\u013D', '\u02DD', '\u013E', '\u017C',
        '\u0154', '\u00C1', '\u00C2', '\u0102', '\u00C4', '\u0139', '\u0106', '\u00C7',
        '\u010C', '\u00C9', '\u0118', '\u00CB', '\u011A', '\u00CD', '\u00CE', '\u010E',
        '\u0110', '\u0143', '\u0147', '\u00D3', '\u00D4', '\u0150', '\u00D6', '\u00D7',
        '\u0158', '\u016E', '\u00DA', '\u0170', '\u00DC', '\u00DD', '\u0162', '\u00DF',
        '\u0155', '\u00E1', '\u00E2', '\u0103', '\u00E4', '\u013A', '\u0107', '\u00E7',
        '\u010D', '\u00E9', '\u0119', '\u00EB', '\u011B', '\u00ED', '\u00EE', '\u010F',
        '\u0111', '\u0144', '\u0148', '\u00F3', '\u00F4', '\u0151', '\u00F6', '\u00F7',
        '\u0159', '\u016F', '\u00FA', '\u0171', '\u00FC', '\u00FD', '\u0163', '\u02D9',
    )
}
