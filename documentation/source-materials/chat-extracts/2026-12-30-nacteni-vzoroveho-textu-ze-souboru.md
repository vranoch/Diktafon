# Chat-extract — Načtení vzorového textu šablony ze souboru (TXT, RTF)

**Datum:** 2026-12-30

## Kontext

Uživatel zjistil, že při zadávání nové šablony není možné načíst připravený soubor místo
ručního psaní vzorového textu, a požádal o ověření, zda je to ve specifikaci — nebylo
([FR-TPL-004](../requirements/FR-TPL-004-vytvoreni-a-uprava-sablony-z-prikladu-s-testovanim.md)
počítala jen s ručním zadáním). Požadavek: podpora obecně dostupných textových formátů,
minimálně TXT, ale i RTF, odkud by se převzalo základní podporované formátování — tučné a
kurzíva (to je jediné formátování, které aplikace vlastním "MarkdownLite" dialektem vůbec umí
zobrazit, viz `MarkdownLite.kt`).

## Rozhodnutí

1. Doplněno do FR-TPL-004 a UC-012 (předtím chybělo).
2. Systémový výběr souboru používá `ACTION_GET_CONTENT` s filtrem `*/*` — stejné poučení jako u
   importu nahrávky (viz FR-AUD-002, chat-extracty z 2026-11-22): spoléhat na nahlášený MIME typ
   je nespolehlivé, formát souboru se místo toho pozná přímo z obsahu (magické `{\rtf` na
   začátku RTF souboru; cokoliv jiného se bere jako prostý text).
3. RTF → MarkdownLite převod je ručně psaný minimalistický parser (`RtfToMarkdownLite.kt`, bez
   nové závislosti na RTF knihovně, v souladu s guardrails v AGENTS.md) — rozumí jen tomu, co je
   pro vzorový text potřeba: skupinám v závorkách, přeskakování neviditelných "destination"
   skupin (fonttbl, colortbl, ...), tučnému/kurzívě, konci odstavce/řádku a escapovaným znakům
   (`\'hh` podle code page 1250 pro českou diakritiku, a moderní `\uN` unicode escape).
   - ASSUMPTION: `\'hh` hex-escapy se dekódují jako Windows-1250 bez ohledu na `\ansicpg`
     v hlavičce souboru — zjednodušení pro český kontext aplikace. Modernější generátory RTF
     (Word, LibreOffice) používají pro diakritiku primárně `\uN` escape, který se dekóduje
     správně vždy, bez ohledu na code page.
   - Současné tučné i kurzíva nelze vyjádřit zároveň — MarkdownLite nepodporuje vnořené značky
     — v takovém případě vyhrává tučné.
4. Nahrazuje celý dosavadní obsah pole vzorového textu (ne připojení k existujícímu obsahu).
5. Limit velikosti souboru 2 MB a kontrola, že dekódovaný text nevypadá jako binární data
   (poměr neplatných UTF-8 sekvencí), mirror stejného principu jako u importu nahrávky
   (`AudioFileImporterImpl`).

## Zdroje

- Tato konverzace, 2026-12-30.
