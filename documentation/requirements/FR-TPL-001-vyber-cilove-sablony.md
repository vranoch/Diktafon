# FR-TPL-001 — Výběr cílové šablony

**Stav:** PŘIJATO
**Vytvořeno:** 2026-11-12
**Změněno:** 2026-12-30
**Zdroje:**
- [PRODUCT_REQUIREMENTS_ARCHITECTURE (zdrojový dokument, 2026-11-12)](../source-materials/source-documents/20261112_PRODUCT_REQUIREMENTS_ARCHITECTURE.md) — FR-TPL-001
- Upřesnění uživatele v rámci revize, 2026-11-12 (tato konverzace) — šablonu lze zvolit i nadiktováním v nahrávce; rozpoznaný návrh musí jít před zpracováním změnit.
- [Chat-extract — Výběr šablony nabízel dvě položky se stejným názvem, 2026-12-30](../source-materials/chat-extracts/2026-12-30-duplicitni-nazvy-sablon-ve-vyberu.md)
- [Chat-extract — Zrušení návrhu vedlo na prázdnou obrazovku, duplicitní šablony obě v1, text v JSON uzávorkách, 2026-12-30](../source-materials/chat-extracts/2026-12-30-zruseni-navrhu-duplicitni-sablony-v1-a-zavorky-v-textu.md)
**Priorita:** MUST / MVP

## Popis

[POTVRZENO] Uživatel vybere cílovou šablonu strukturovaného dokumentu, podle které bude přepis zpracován. Výběr může proběhnout dvěma způsoby: (a) přímým výběrem v UI, nebo (b) nadiktováním názvu šablony přímo v nahrávce — aplikace jej po přepisu rozpozná a nabídne jako navrženou šablonu (viz [FR-AUD-010](../requirements/FR-AUD-010-rozpoznani-nadiktovane-sablony.md), [UC-010](../use-cases/UC-010-zpracovat-audio-s-nadiktovanou-sablonou.md)). V obou případech musí mít uživatel před spuštěním samotného strukturování možnost navrženou/rozpoznanou šablonu změnit — nadiktovaná volba se nikdy nepoužije bez možnosti opravy.

Katalog nabízený k výběru obsahuje vždy jen poslední verzi každé šablony (viz
[FR-TPL-002](FR-TPL-002-struktura-sablony-id-verze-schema-instrukce.md)) — starší verze se v
tomto výběru nenabízejí. Dvě různé šablony mohou mít shodou okolností stejný název (žádná
kontrola unikátnosti názvu při zakládání šablony); aby šlo takové položky od sebe rozeznat, u
každé se zobrazuje i číslo verze.

Duplicitní položky se stejným názvem (a shodou okolností i stejnou zobrazenou verzí, typicky
„v1“) mohou vedle výše popsaného úmyslného založení druhé šablony vzniknout i neúmyslně —
rychlým opakovaným klepnutím na „Uložit“ dřív, než se stihne dokončit první zápis (viz
aktualizace 2026-12-30 níže). Aplikace tomu brání: tlačítko „Uložit“ (a odpovídající tlačítka
v potvrzovacím dialogu) se po klepnutí až do dokončení zápisu deaktivuje.

## Akceptační kritéria

- [ ] Výběr šablony je vyžadován před spuštěním strukturování (viz [UC-004](../use-cases/UC-004-strukturovat-text-podle-sablony.md)).
- [ ] Je-li šablona rozpoznána z diktátu v nahrávce, je před zpracováním zobrazena jako navržená a uživatel ji může před potvrzením změnit na jinou ze schváleného katalogu.
- [ ] U každé nabízené šablony se zobrazuje i číslo verze, aby šly od sebe rozeznat případné položky se stejným názvem.
- [ ] Opakované rychlé klepnutí na „Uložit“ při zakládání/ukládání šablony nevytvoří dvě
      samostatné položky — tlačítko je po dobu probíhajícího zápisu neaktivní.

## Aktualizace 2026-12-30

Uživatel nahlásil, že se při strukturování nabízely 2 shodně pojmenované šablony, **obě
hlášené jako verze 1** — to nesedí s dřívější diagnózou (viz výše, commit `4373ca7`), podle
které by duplicita vznikala omylem zvoleným tlačítkem „Uložit jako novou šablonu“ při editaci
už existující šablony (to by typicky vedlo k odlišným číslům verzí, ne ke dvěma nezávislým
„v1“). Skutečná příčina: tlačítko „Uložit“ u zcela nové šablony (`editingTemplateId == null`,
tedy žádný z potvrzovacích dialogů se nezobrazuje) nemělo žádnou ochranu proti vícenásobnému
klepnutí ani v UI, ani ve `TemplateCreationViewModel.saveAsNewVersion()`/`saveAsNewTemplate()` —
dvojí rychlé klepnutí spustilo dvě nezávislé korutiny, z nichž každá si nezávisle přidělila
nový `templateId` (přes `TemplateDao.nextTemplateId()`) a nezávisle spočítala
`maxVersion(svůj_templateId) + 1 = 1`, protože každá viděla pro svůj nově přidělený
`templateId` prázdnou historii verzí. Výsledek: dvě odlišné šablony, stejný název, obě v1 —
přesně nahlášený symptom. Opraveno přidáním příznaku `isSaving` do `TemplateCreationUiState`,
nastavovaného synchronně (mimo spuštěnou korutinu) před voláním `overwriteExistingVersion()`,
`saveAsNewVersion()` a `saveAsNewTemplate()`, a deaktivací všech čtyř ukládacích tlačítek
(`TemplateCreationScreen.kt`), dokud zápis neskončí. Řešeno jen na úrovni UI/ViewModel (reálná
jednouživatelská, jednozařízeníová aplikace bez souběžných zapisovatelů) — atomicita na úrovni
SQL transakce v `TemplateRepositoryImpl.saveNewVersion()` záměrně neřešena jako
nepřiměřené rozšíření rozsahu této opravy; `ASSUMPTION:` pokud by v budoucnu přibyl další zdroj
souběžného zápisu (např. synchronizace mezi zařízeními), je potřeba toto přehodnotit.

## Související

- Use-case: [UC-004](../use-cases/UC-004-strukturovat-text-podle-sablony.md)
- ADR: [ADR-006](../decisions/ADR-006-schema-sablony-je-kontrakt.md)
- Modul: (zatím žádný — moduly nejsou dosud definovány, viz poznámka v `documentation/modules/README.md`)
