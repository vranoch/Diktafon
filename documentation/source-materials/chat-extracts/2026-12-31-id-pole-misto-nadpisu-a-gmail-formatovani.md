# Chat-extract — Popisky polí znovu spadly na technický klíč, formátování v Gmailu stále chybí (2026-12-31)

**Vytvořeno:** 2026-12-31
**Zdroje:** konverzace s uživatelem (Claude Code), tato relace, webová rešerše (viz zdroje u bodu B)

## Kontext

Po otestování předchozí dávky oprav uživatel nahlásil:

> „prenos textu do gmail klienta stale neprenese formatovani textu. Pri odvozeni sablony z
> textu se vratil drivejsi problem, ze ID pole se ve finale prepise do vysledneho textu misto
> Nadpisu daneho pole. To jsme uz drive resili. oprav to.“

## A: ID pole (technický klíč) místo Nadpisu (popisku) ve výsledném textu

Dřívější oprava (commit `907a758`, 2026-11-19) oddělila stabilní technický `key` pole od
volně editovatelného `label` a zajistila, že vykreslování (`MarkdownDocumentFormatter`) vždy
používá `label`. To zůstává funkční a nebylo touto relací dotčeno.

Nově nalezená, samostatná příčina téhož **symptomu** (ne stejný kód, ale stejný viditelný
projev): `ReviewViewModel.load()` a exportní trasa (`DiktafonNavGraph.kt`, route
`"export/{documentId}"`) hledaly šablonu pro popisky polí v `TemplateRepository.observeApprovedCatalog()`
(vrací vždy jen poslední verzi každé šablony), **podle `templateId`, bez ohledu na verzi**. To
dlouho nevadilo, protože pole si mezi verzemi typicky zachovávala stejné technické klíče.

Jakmile ale uživatel šablonu znovu „odvodí z textu“ (vygeneruje nový návrh polí z nového
vzorového textu přes `generateDraft()`) a uloží jako novou verzi, `generateFieldKey()` odvodí
technické klíče nově — ze zadaného popisku. I konceptuálně „totéž“ pole tak může mezi verzemi
dostat **jiný** technický klíč (např. „ucastnici_schuze“ → „seznam_ucastniku“, pokud se mezi
verzemi změnil i jen mírně formulovaný popisek, ze kterého se klíč odvozuje). Starší dokument,
zpracovaný starší verzí, pak odkazuje na klíče, které v nejnovější verzi šablony vůbec
neexistují — `fieldLabels`/popisek pro ně nejde dohledat, a UI (`ReviewScreen.kt`,
`state.fieldLabels[key] ?: key`) spadne na fallback: zobrazí přímo technický klíč.

Opraveno: `ReviewViewModel.load()` i exportní trasa teď nejdřív zkusí dohledat **přesně tu
verzi šablony**, kterou dokument zaznamenává (`document.templateVersion`, nová metoda
`PipelineLookupViewModel.templateVersion()` / přímo `TemplateRepository.observeVersions()`), a
teprve když tato konkrétní verze už neexistuje (smazána), použije se alespoň poslední dostupná
verze z katalogu. Pokud je smazaná úplně celá šablona (všechny verze), zobrazí se místo tiše
předstíraného normálního názvu zřetelně označené „Šablona (smazána)“ — v tom krajním případě
už žádná data o původních popiscích v aplikaci neexistují, takže technický klíč je jediná
dostupná informace.

Zdokumentováno v
[FR-TPL-003](../../requirements/FR-TPL-003-zobrazeni-aktivni-sablony-a-zaznam-jeji-verze.md).

## B: Formátování se do Gmailu stále nepřenáší

Včerejší oprava (`Spanned` text v `EXTRA_TEXT` + `EXTRA_HTML_TEXT`, viz
[chat-extract z 2026-12-31](2026-12-31-formatovani-stale-ztracene-a-duplicitni-sablony.md))
byla otestována a formátování se do uživatelova Gmail klienta stále nepřenáší.

Provedena webová rešerše (viz zdroje níže), s jednoznačným závěrem: **chování Gmailu v této
oblasti je dlouhodobě nekonzistentní a mezi vývojáři zdokumentovaně sporné** — některé zdroje
hlásí, že `Spanned` text v `EXTRA_TEXT` Gmail zobrazí formátovaně, jiné že ho Gmail zcela
ignoruje; jeden zdroj konkrétně uvádí, že „nový Gmail“ zavedl vlastní editor kompozice, který
formátovací spany ze sdíleného textu nezachovává. Jde tedy o chování konkrétní verze Gmail
klienta, které je mimo kontrolu této aplikace — Android nenabízí žádný garantovaný mechanismus,
jak vynutit formátovaný text do těla e-mailu přes `ACTION_SEND`/`EXTRA_TEXT` nezávisle na tom,
jak si to konkrétní e-mailová appka implementuje.

**Rozhodnutí:** stávající řešení (zdokumentovaný, nejčastěji citovaný funkční vzor) zůstává
beze změny — jde o nejlepší dostupný postup, jen s touto konkrétní verzí Gmailu evidentně
nefunguje. Jediná cesta ke garantovanému přenosu formátování nezávisle na chování cílové appky
by byla odeslat formátovaný obsah jako **přiložený soubor** (např. `.html`), který by si
příjemce otevřel zvlášť místo čtení přímo v těle e-mailu — to by ale změnilo UX a vyžadovalo by
`FileProvider` (manifest/XML). Toto zatím neimplementováno — čeká na rozhodnutí uživatele, zda
o takovou změnu UX stojí (viz [FR-OUT-003](../../requirements/FR-OUT-003-export-docx-pdf-nebo-adapter-do-ciloveho-systemu.md),
dnes NEXT). Jako okamžitě dostupnou alternativu lze zkusit „Kopírovat do schránky“ a formátovaný
text vložit do těla e-mailu ručně (vkládání z schránky může procházet jinou cestou než sdílecí
intent a chovat se jinak) — nebylo s uživatelem zatím ověřeno.

### Zdroje rešerše

- [kiwix.lema.org — android send email with styled html](https://kiwix.lema.org/stackoverflow.com_en_all_2023-11/questions/28768440/android-send-email-with-styled-html)
- [kiwix.lema.org — email body content not coming in bold](https://kiwix.lema.org/stackoverflow.com_en_all_2023-11/questions/22166428/email-body-content-not-coming-in-bold)
- [kaweah.freedombox.rocks — html fromhtml not working with bold text in body while share intent in email](https://kaweah.freedombox.rocks/kiwix/content/stackoverflow.com_en_all_2023-11/questions/53113165/html-fromhtml-not-working-with-bold-text-in-body-while-share-intent-in-email)
- [developer.android.com — Spans](https://developer.android.com/develop/ui/views/text-and-emoji/spans)

## Rozhodnutí

A opraveno (kód + testy). B vyhodnoceno jako platformní omezení mimo kontrolu aplikace,
zdokumentováno včetně zdrojů a navržené (ale zatím neimplementované) alternativy přes přílohu
souboru — čeká na rozhodnutí uživatele o dalším postupu.
