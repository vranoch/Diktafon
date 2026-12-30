# Chat-extract — Formátování se ztrácelo při odeslání e-mailem

**Datum:** 2026-12-30

## Kontext

Uživatel nahlásil, že tučné/kurzíva viditelné v náhledu výsledného dokumentu v appce se při
přenosu do e-mailového klienta (přes "Odeslat e-mailem") ztratí.

## Zjištění

Appka interně formátuje dokumenty vlastním lehkým "MarkdownLite" dialektem (`**tučně**`,
`*kurziva*`/`_kurziva_`, `# nadpis`) a uvnitř appky ho vykresluje skutečně (viz
`renderMarkdownLite` v `MarkdownLite.kt`). Při sdílení (`AndroidShareIntentFactory`) se ale
posílal jen `Intent.EXTRA_TEXT` s doslovným obsahem těchto značek — žádný e-mailový klient si
MarkdownLite dialekt nevykládá, takže uživatel v e-mailu viděl text s hvězdičkami místo
tučného/kurzívy. Stejný problém měla i volba "Kopírovat do schránky" (`ClipData.newPlainText`).

## Rozhodnutí

1. Nová čistě-Kotlinová funkce `markdownLiteToHtml` (`export/data/MarkdownLiteHtml.kt`) převádí
   MarkdownLite na HTML (`<b>`/`<i>`, escapované speciální znaky, `<br>` mezi řádky) - zadáno
   jako `Intent.EXTRA_HTML_TEXT` vedle `EXTRA_TEXT`. Většina e-mailových klientů (Gmail, Outlook,
   K-9 Mail aj.) `EXTRA_HTML_TEXT` čte a zobrazí skutečné formátování.
2. Druhá funkce `markdownLiteToPlainText` vytvoří čistý text bez značek jako fallback pro
   aplikace, které `EXTRA_HTML_TEXT` neumí — alespoň čitelný text bez cizích hvězdiček místo
   dřívějšího chování.
3. "Kopírovat do schránky" upraveno na `ClipData.newHtmlText` (nese prostý i HTML text zároveň) —
   aplikace s podporou rich-textu (např. vkládání do e-mailu) dostanou formátování i tudy.
4. Žádná nová závislost — jen regex nad stejným malým rozsahem značek jako `MarkdownLite.kt`
   (duplikováno záměrně, aby `export.data` nezávisel na Compose typech z `ui.components`).

## Zdroje

- Tato konverzace, 2026-12-30.
