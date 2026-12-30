# Chat-extract — Obrazovky nejdou odrolovat na ovládací tlačítka

**Datum:** 2026-12-30

## Kontext

Uživatel po pořízení nahrávky a provedení přepisu nahlásil: na obrazovce s výsledkem přepisu jde
odrolovat jen uvnitř textového pole s přepisem, ne celá obrazovka — tlačítka pod ním (Přijmout
přepis / Uložit úpravy) jsou nedosažitelná. Stejný problém se projevil i při editaci přepsaného
textu po skrytí klávesnicového panelu.

## Zjištění

Hlavní `Column` obrazovky Přepis (`TranscriptionScreen.kt`) neměla
`Modifier.verticalScroll(rememberScrollState())` — na rozdíl od většiny ostatních obrazovek v
aplikaci, které už tento vzor používají (např. `TemplateCreationScreen`, `ApiConfigScreen`,
`ReviewScreen`). Bez něj dostane `Column` od rodiče omezenou výšku (výšku displeje), a
víceřádkové textové pole s přepisem uvnitř ní tak zaplní celý dostupný prostor i s vlastním
vnitřním rolováním (BasicTextField uvnitř umí rolovat svůj vlastní přetékající obsah, pokud má
od rodiče omezenou, ne nekonečnou výšku) — zatímco cokoliv POD tímto polem (tlačítka) zůstává
mimo viditelnou i dosažitelnou oblast, protože samotná `Column` rolovat neumí.

Po kontrole stejným způsobem chybělo svislé rolování na hlavní `Column` celkem 13 z 19 obrazovek
aplikace (ImportScreen, FolderBrowserScreen, RecordingDetailScreen, TranscriptionScreen,
TemplateSuggestionScreen, ExportScreen, StructuringScreen, RecordingScreen, AdminScreen,
LanguagesScreen, RecoveryScreen, EmailRecipientsScreen, HomeScreen) — u některých (krátké,
pevné menu jako AdminScreen/HomeScreen) jde spíš o preventivní sjednocení, u jiných
(FolderBrowserScreen, ExportScreen, RecordingDetailScreen, EmailRecipientsScreen,
LanguagesScreen, RecoveryScreen) o reálné riziko přetečení s rostoucím počtem
položek/délkou textu.

## Rozhodnutí

Doplněno `Modifier.verticalScroll(rememberScrollState())` na hlavní `Column` všech 13 obrazovek,
stejným vzorem jako u obrazovek, které už ho měly. Zapsáno jako obecné pravidlo do ADR-015 a
NFR-UX-002, aby se stejná chyba neopakovala u budoucích nových obrazovek.

## Zdroje

- Tato konverzace, 2026-12-30.
