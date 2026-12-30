# Chat-extract — Zrušení návrhu vedlo na prázdnou obrazovku, duplicitní šablony obě v1, text v JSON uzávorkách (2026-12-30)

**Vytvořeno:** 2026-12-30
**Zdroje:** konverzace s uživatelem (Claude Code), tato relace

## Kontext

Uživatel při praktickém testování na zařízení BOOX Go 10.3 Gen II Lumi nahlásil jedním
požadavkem tři problémy:

> „kdyz mam prepis podle sablony a vyberu Zrusit tento navrh, tak se zobrazi prazdna obrazovka
> a nejde delat nic. pri prepisu se stale nabizeji 2 stejne sablony, obe v1. Mely by se nabizet
> jen cele sablony. V prepsanem textu se take najednou objevuje nejaky text uzavreny ve
> slozenych zavorkach. oprav to“

## Diagnóza a oprava — A: prázdná obrazovka po „Zrušit tento návrh“

V `DiktafonNavGraph.kt`, trasa `"review/{documentId}"`, byly navigační `LaunchedEffect`y
(reagující na `state.isApproved` / `state.isDiscarded`) vnořené uvnitř `if (document != null)`.
Zrušení návrhu (`ReviewViewModel.discardConversion()`) ale samo smaže `StructuredDocument`,
čímž reaktivně načítaný `document` (Room `Flow`) přejde na `null` — pokud k tomu dojde dřív, než
stihne proběhnout `LaunchedEffect(isDiscarded)` ve stejné podmínce, celý blok zmizí z kompozice
i s efektem, `popBackStack()` se nikdy nezavolá a trasa zůstane na zásobníku bez obsahu.
Opraveno přesunutím obou efektů mimo `if (document != null)`. Zdokumentováno ve
[FR-REV-001](../../requirements/FR-REV-001-kontrola-a-oprava-vysledneho-dokumentu.md).

Zpětně prošetřeno i to, co zůstává na zásobníku pod obrazovkou Kontroly: díky
`popUpTo("templateSuggestion/$recordingId") { inclusive = true }` při přechodu na Review se jak
`StructuringScreen`, tak `TemplateSuggestionScreen` z back-stacku odstraní dřív — teorie, že by
se opětovně spustilo strukturování po návratu na `StructuringScreen`, se nepotvrdila (ten tam v
době chyby vůbec není). Ověřeno i to, že `deleteStructuredDocumentsForRecording` maže jen
`StructuredDocument`, ne přepis ani nahrávku — `RecordingDetailScreen`, kam by se uživatel po
opravě navigace vrátil, zůstává funkční.

## Diagnóza a oprava — B: dvě šablony, stejný název, obě „v1“

Dřívější diagnóza duplicitních názvů šablon (viz
[chat-extract z téhož dne, dřívější nahlášení](2026-12-30-duplicitni-nazvy-sablon-ve-vyberu.md),
commit `4373ca7`) předpokládala omylem zvolené tlačítko „Uložit jako novou šablonu“ místo
„Uložit jako novou verzi“ při editaci existující šablony — to by ale typicky vedlo k **odlišným**
číslům verzí, ne ke dvěma nezávislým „v1“. Nové nahlášení (obě duplicity v1) tuto teorii
vyvrací a ukazuje na jinou příčinu.

Skutečná příčina: tlačítko „Uložit“ u **zcela nové** šablony (`editingTemplateId == null`, tedy
žádný z potvrzovacích dialogů se vůbec nezobrazuje) nemělo žádnou ochranu proti vícenásobnému
klepnutí — ani `enabled =` guard v UI, ani re-entrancy guard v
`TemplateCreationViewModel.saveAsNewVersion()`/`saveAsNewTemplate()`. Rychlé dvojí klepnutí
spustilo dvě nezávislé korutiny; `TemplateRepositoryImpl.saveNewVersion()` není `@Transaction`
(tři oddělené suspend DAO volání: `nextTemplateId()`, `maxVersion()`, `insert()`), takže obě
korutiny si nezávisle přidělily různý `templateId` (žádná z nich neviděla zápis té druhé) a
nezávisle spočítaly `maxVersion(svůj_templateId) + 1 = 1`, protože pro svůj nově přidělený
`templateId` viděly prázdnou historii verzí. Výsledek přesně odpovídá nahlášenému symptomu: dvě
odlišné šablony, stejný název, obě v1.

Opraveno přidáním příznaku `isSaving` do `TemplateCreationUiState`, nastavovaného **synchronně**
(mimo spuštěnou korutinu, tedy dřív, než stihne doběhnout druhé klepnutí) před
`overwriteExistingVersion()`, `saveAsNewVersion()` i `saveAsNewTemplate()`, a deaktivací všech
čtyř ukládacích tlačítek v `TemplateCreationScreen.kt` po dobu probíhajícího zápisu.
Zdokumentováno ve
[FR-TPL-001](../../requirements/FR-TPL-001-vyber-cilove-sablony.md).

**Vědomě nevyřešeno (zdůvodněný rozsah opravy):** atomicita na úrovni SQL transakce v
`TemplateRepositoryImpl.saveNewVersion()` (zabalení `nextTemplateId()` + `maxVersion()` +
`insert()` do jedné `@Transaction`) by byla odolnější i proti jiným potenciálním souběžným
zapisovatelům než jen UI dvojklik. Vzhledem k tomu, že jde o jednouživatelskou,
jednozařízeníovou aplikaci bez synchronizace mezi zařízeními (žádný jiný zapisovatel do tabulky
šablon v architektuře dnes neexistuje), byl rozsah opravy záměrně omezen na UI/ViewModel guard,
který reálně nahlášený scénář (rychlý dvojklik) plně řeší. `ASSUMPTION:` pokud by v budoucnu
přibyl další zdroj souběžného zápisu (např. [FR-SYNC-001](../../requirements/FR-SYNC-001-vlastni-cloudova-synchronizace.md),
dnes WON'T/MVP), je potřeba toto přehodnotit a doplnit transakční atomicitu.

## Diagnóza a oprava — C: text ve složených závorkách

`JsonSchemaDocumentValidator` měl pro hodnotu pole, která nebyla `JsonPrimitive` (tj. LLM vrátil
pro dané pole JSON seznam nebo vnořený JSON objekt místo řetězce — např. pole „účastníci“ jako
`["Jan","Petr"]`), fallback `element.toString()`. Ten vypsal syrovou JSON syntaxi přímo do
zobrazované/dál zpracovávané hodnoty pole (`["Jan","Petr"]`, `{"interni":"ano"}` apod.) —
přesně nahlášený jev.

Opraveno rekurzivní funkcí `flattenJsonToText()`: JSON seznam/objekt se zploští na hodnoty
spojené čárkou (`"Jan, Petr"`), prázdný seznam/objekt se vyhodnotí jako chybějící hodnota
(`null`, tedy spadá do `missingRequiredFields`, je-li pole povinné). Zdokumentováno ve
[FR-LLM-002](../../requirements/FR-LLM-002-strojove-zpracovatelny-vystup-dle-json-schema.md).

## Rozhodnutí

Všechny tři opravy implementovány a pokryty testy v jednom commitu, podle zavedeného postupu
(dokumentace → kontejnerizovaný build/test → commit → explicitní dotaz na push).
