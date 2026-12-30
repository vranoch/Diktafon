# FR-LLM-002 — Strojově zpracovatelný výstup dle JSON Schema

**Stav:** PŘIJATO
**Vytvořeno:** 2026-11-12
**Změněno:** 2026-12-30
**Zdroje:**
- [PRODUCT_REQUIREMENTS_ARCHITECTURE (zdrojový dokument, 2026-11-12)](../source-materials/source-documents/20261112_PRODUCT_REQUIREMENTS_ARCHITECTURE.md) — FR-LLM-002
- [Chat-extract — Zrušení návrhu vedlo na prázdnou obrazovku, duplicitní šablony obě v1, text v JSON uzávorkách, 2026-12-30](../source-materials/chat-extracts/2026-12-30-zruseni-navrhu-duplicitni-sablony-v1-a-zavorky-v-textu.md)
**Priorita:** MUST / MVP

## Popis

[NAVRŽENO] LLM musí vrátit strojově zpracovatelný výstup podle JSON Schema nebo kompatibilního mechanismu structured output.

Hodnota pole v tomto výstupu nemusí být vždy prostý text — LLM ji může (např. pro pole typu
seznam účastníků) vrátit jako JSON seznam nebo vnořený JSON objekt místo řetězce. Validátor
musí takovou hodnotu zploštit na čitelný text (hodnoty spojené čárkou), nikdy nesmí do
zobrazovaného/dál zpracovávaného textu propustit syrovou JSON syntaxi (složené/hranaté závorky,
uvozovky).

## Akceptační kritéria

- [ ] Výstup LLM je parsovatelný jako strukturovaná data odpovídající schématu šablony.
- [ ] Vrátí-li LLM hodnotu pole jako JSON seznam nebo objekt místo řetězce, zobrazí se jako
      čitelný text (hodnoty spojené čárkou), ne jako syrová JSON syntaxe.
- [ ] Prázdný JSON seznam/objekt se považuje za chybějící hodnotu pole (stejně jako `null`).

## Aktualizace 2026-12-30

Uživatel nahlásil, že se v přepsaném/strukturovaném textu najednou objevuje text uzavřený ve
složených závorkách. Příčina: `JsonSchemaDocumentValidator` měl pro hodnotu pole, která nebyla
`JsonPrimitive` (tedy JSON pole nebo vnořený objekt), fallback `element.toString()` — ten vypsal
syrovou JSON syntaxi (`["Jan","Petr"]`, `{"interni":"ano"}`) přímo do zobrazované hodnoty.
Opraveno rekurzivní funkcí `flattenJsonToText()`, která JSON pole/objekt zploští na hodnoty
spojené čárkou (`"Jan, Petr"`) a prázdný seznam/objekt vyhodnotí jako chybějící hodnotu (`null`,
tedy spadá do `missingRequiredFields` je-li pole povinné).

## Související

- Use-case: [UC-004](../use-cases/UC-004-strukturovat-text-podle-sablony.md)
- ADR: [ADR-006](../decisions/ADR-006-schema-sablony-je-kontrakt.md)
- Modul: (zatím žádný — moduly nejsou dosud definovány, viz poznámka v `documentation/modules/README.md`)
