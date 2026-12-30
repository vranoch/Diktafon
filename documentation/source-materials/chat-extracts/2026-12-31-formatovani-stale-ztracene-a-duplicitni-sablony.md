# Chat-extract — Formátování se po první opravě stále neukazuje v e-mailu, duplicitní šablony stále nabízené (2026-12-31)

**Vytvořeno:** 2026-12-31
**Zdroje:** konverzace s uživatelem (Claude Code), tato relace

## Kontext

Po nasazení a otestování oprav z 2026-12-30 (commit `1eb9689`) uživatel nahlásil, že dva z
dřívějších problémů přetrvávají:

> „pri prepisu stale nabizi 2 stejne sablony. Pri exportu do emailu stale neprenese
> formatovani. oprav to“

## A: Formátování stále chybí v e-mailu

Dřívější oprava (2026-12-30, viz
[chat-extract](2026-12-30-formatovani-se-ztraci-pri-odeslani-emailem.md)) přidala
`Intent.EXTRA_HTML_TEXT` vedle prostého `EXTRA_TEXT`. Problém: `EXTRA_HTML_TEXT` je sice
oficiálně zdokumentovaný Android mechanismus, ale v praxi ho čte jen menšina e-mailových
klientů — dlouhodobě známý a hlášený nedostatek (typicky zmiňováno i pro Gmail/Outlook).
Uživatelův e-mailový klient jej evidentně nečte.

Opraveno přidáním druhé, spolehlivější cesty: pokud je k dispozici HTML varianta obsahu,
`EXTRA_TEXT` teď nenese obyčejný `String`, ale stylovaný (`Spanned`) `CharSequence` vytvořený z
HTML přes `HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_LEGACY)` (z `androidx.core`, už
existující závislost — žádná nová knihovna). Důvod, proč to funguje šířeji než
`EXTRA_HTML_TEXT`: appky, které `EXTRA_HTML_TEXT` vůbec nezkoumají, typicky jen vezmou obsah
`EXTRA_TEXT` a vloží ho přímo do svého kompozičního pole (`EditText`/`TextView`), které už samo
o sobě umí zobrazit styly (`StyleSpan` pro tučně/kurzívu) nesené `Spanned` objektem — není
potřeba, aby appka HTML sama parsovala. Toto chování je známé a prakticky využívané appkami
jako Google Keep pro sdílení formátovaného textu a funguje mj. s Gmail.

`EXTRA_HTML_TEXT` zůstává zachován souběžně (nulová cena, pomůže té menšině klientů, co ho čte).

**Vědomé riziko (`ASSUMPTION`):** appka, která by `EXTRA_TEXT` četla výhradně přes
`getStringExtra()` (ne `getCharSequenceExtra()`), by na `Spanned` hodnotu dostala `null`
(Android `Bundle.getString()` vrací `null` při neshodě typu, ne pád) — tedy prázdné tělo
e-mailu místo prostého textu bez formátování. Vzhledem k tomu, že jde o široce používaný,
zdokumentovaný vzor (ne obskurní trik) a uživatelův klient dnes už formátování nevidí vůbec
(tedy nejhorší případ nemůže být o moc horší), byl tento kompromis vyhodnocen jako přijatelný.
Pokud by se po nasazení ukázalo, že konkrétní cílová appka text přestala zobrazovat úplně, je
potřeba zjistit, o jakou appku jde, a zvážit alternativu (např. rozhodování podle balíčku
cílové aplikace, které appka uživatel v chooseru zvolí — vyžadovalo by ale zachytávat výběr z
`Intent.createChooser`, což dnešní řešení nedělá).

Zdokumentováno v
[FR-OUT-002](../../requirements/FR-OUT-002-export-jako-text-json-a-android-share.md).

## B: Stále nabízené 2 duplicitní šablony

Ověřeno, že **nejde o novou chybu ani o selhání opravy z 2026-12-30** — ta (`isSaving` guard)
brání vzniku nových duplicit při dalším ukládání, ale nijak neodstraňuje záznamy, které v
lokální Room databázi vznikly už dřív (před instalací opravy). Instalace novější verze APK
(stejný `applicationId`, stejný debug keystore) data neresetuje, takže stará duplicita v
zařízení zůstává, dokud ji uživatel sám nesmaže.

Jde tedy o jednorázový úklid dat, ne o chybu v kódu. Existující funkce „Správa šablon“
(`TemplateListScreen`, viz [FR-TPL-006](../../requirements/FR-TPL-006-smazani-sablony.md)) už
dnes umožňuje smazat jednotlivou šablonu (nebo jen jednu její verzi) přes ikonu koše u každé
položky — uživatel potřebuje jen otevřít tuto obrazovku a smazat tu z dvojice duplicit, kterou
nechce zachovat (obě mají stejný název i verzi, takže je nejde rozlišit jinak než otevřením
„upravit“ a porovnáním obsahu polí).

Zdokumentováno v [FR-TPL-001](../../requirements/FR-TPL-001-vyber-cilove-sablony.md).

## Rozhodnutí

Opraveno A (kód + testy), B vysvětleno a zdokumentováno jako nutnost jednorázového ručního
úklidu existujících dat uživatelem (ne kódová změna). Postup stejný jako u předchozích oprav:
dokumentace → kontejnerizovaný build/test → commit → explicitní dotaz na push.
