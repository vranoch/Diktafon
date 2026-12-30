# FR-TPL-003 — Zobrazení aktivní šablony a záznam její verze

**Stav:** PŘIJATO
**Vytvořeno:** 2026-11-12
**Změněno:** 2026-12-31
**Zdroje:**
- [PRODUCT_REQUIREMENTS_ARCHITECTURE (zdrojový dokument, 2026-11-12)](../source-materials/source-documents/20261112_PRODUCT_REQUIREMENTS_ARCHITECTURE.md) — FR-TPL-003
- Upřesnění uživatele v rámci revize, 2026-11-12 (tato konverzace) — zobrazení obsahu šablony před zpracováním je potvrzeně volitelné, ne povinný krok.
- [Chat-extract — Popisky polí spadly na technický klíč po odvození nové verze šablony, 2026-12-31](../source-materials/chat-extracts/2026-12-31-id-pole-misto-nadpisu-a-gmail-formatovani.md)
**Priorita:** MUST / MVP

## Popis

[POTVRZENO] Před zpracováním lze zobrazit aktivní šablonu, ale není to povinný krok workflow — hlavní kontrolní bod je až výsledný dokument (viz [UC-004](../use-cases/UC-004-strukturovat-text-podle-sablony.md)). Výsledný strukturovaný dokument vždy zaznamená ID a verzi šablony, podle které vznikl.

Záznam ID a verze (viz akceptační kritérium níže) není jen informativní údaj — používá se i k tomu,
aby se popisky polí v kontrole/exportu dohledaly podle **přesně té verze šablony, která
dokument zpracovala**, ne podle aktuálně poslední verze (ta může mít mezitím jinou sadu
technických klíčů polí, viz aktualizace 2026-12-31 níže).

## Akceptační kritéria

- [ ] Detail výsledného dokumentu obsahuje ID a verzi použité šablony (neměnné i při pozdější aktualizaci šablony).
- [ ] Zpracování lze spustit (potvrdit) bez nutnosti si předtím zobrazit obsah šablony.
- [ ] Popisky polí v kontrole/exportu dokumentu se dohledávají podle přesně té verze šablony,
      kterou byl dokument zpracován — ne podle aktuálně poslední verze v katalogu, pokud se liší.

## Aktualizace 2026-12-31

Uživatel nahlásil, že se mu „při odvození šablony z textu“ vrátil dříve opravený problém —
místo nadpisu pole (popisku) se ve výsledném textu objevuje technický klíč pole (ID). Příčina:
`ReviewViewModel.load()` a export (`DiktafonNavGraph.kt`) hledaly šablonu pro popisky polí jen
v `observeApprovedCatalog()` (vždy jen poslední verze každé šablony), **podle `templateId`, bez
ohledu na verzi**. Dokud má starší dokument stejnou sadu klíčů polí jako aktuálně poslední verze
té šablony, nerozdíl se nijak neprojeví. Jakmile ale uživatel šablonu znovu „odvodí z textu“
(vygeneruje nový návrh polí z nového vzorového textu) a uloží jako novou verzi, automaticky
generované technické klíče polí (`generateFieldKey()`, odvozené z popisku) se mezi verzemi
mohou lišit, i když jde koncepčně o „totéž“ pole — starší dokument pak odkazuje na klíče, které
v nejnovější verzi šablony vůbec neexistují, a popisek pro ně nejde dohledat (zobrazí se
fallback na technický klíč).

Opraveno: `ReviewViewModel` i exportní trasa teď nejdřív zkusí dohledat přesně tu verzi šablony,
kterou dokument zaznamenává (`document.templateVersion`, přes
`TemplateRepository.observeVersions()`), a teprve když už tato konkrétní verze neexistuje
(smazána), použijí se alespoň poslední dostupná data z katalogu. Pokud je smazaná celá šablona
(všechny verze), zobrazí se místo falešně předstíraného normálního názvu zřetelně označený
„Šablona (smazána)“ — popisky polí se v tom krajním případě skutečně nedají obnovit, protože
žádná data o nich už v aplikaci neexistují.

## Související

- Use-case: [UC-004](../use-cases/UC-004-strukturovat-text-podle-sablony.md)
- ADR: [ADR-006](../decisions/ADR-006-schema-sablony-je-kontrakt.md)
- Modul: (zatím žádný — moduly nejsou dosud definovány, viz poznámka v `documentation/modules/README.md`)
