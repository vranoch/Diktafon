# FR-REV-001 — Kontrola a oprava výsledného dokumentu

**Stav:** PŘIJATO
**Vytvořeno:** 2026-11-12
**Změněno:** 2026-12-30
**Zdroje:**
- [PRODUCT_REQUIREMENTS_ARCHITECTURE (zdrojový dokument, 2026-11-12)](../source-materials/source-documents/20261112_PRODUCT_REQUIREMENTS_ARCHITECTURE.md) — FR-REV-001
- Upřesnění uživatele v rámci revize, 2026-11-12 (tato konverzace) — editace musí jít provést perem nebo jakýmkoliv jiným vstupem, který zařízení umožní.
- [Chat-extract — Zrušení návrhu vedlo na prázdnou obrazovku, duplicitní šablony obě v1, text v JSON uzávorkách, 2026-12-30](../source-materials/chat-extracts/2026-12-30-zruseni-navrhu-duplicitni-sablony-v1-a-zavorky-v-textu.md)
**Priorita:** MUST / MVP

## Popis

[POTVRZENO] Uživatel může zkontrolovat a opravit výsledný strukturovaný dokument před jeho předáním/exportem. Stejně jako u [FR-STT-003](FR-STT-003-editovatelnost-prepisu.md) nesmí být oprava jednotlivých polí omezena jen na jeden vstupní způsob — aplikace musí umožnit opravu libovolným textovým vstupem, který dané zařízení nabízí, včetně pera/stylusu (OVĚŘIT konkrétní možnosti na cílovém BOOX zařízení, viz [NFR-UX-002](../requirements/NFR-UX-002-e-ink-optimalizace-ui.md)).

## Akceptační kritéria

- [ ] Z náhledu strukturovaného dokumentu lze přejít do editace jednotlivých polí.
- [ ] Editace pole je možná i perem/stylusem, pokud to platforma/zařízení podporuje (ne jen virtuální klávesnicí).
- [ ] Akce „Zrušit tento návrh“ vždy spolehlivě opustí obrazovku kontroly a vrátí uživatele na
      funkční obrazovku (detail nahrávky) — nikdy nesmí skončit na prázdné, nereagující
      obrazovce.

## Aktualizace 2026-12-30

Uživatel nahlásil, že po klepnutí na „Zrušit tento návrh“ se zobrazila prázdná obrazovka, na
které nešlo nic udělat. Příčina: v `DiktafonNavGraph.kt` (trasa `"review/{documentId}"`) byly
navigační efekty reagující na schválení/zrušení (`LaunchedEffect(state.isApproved)` a
`LaunchedEffect(state.isDiscarded)`) vnořené uvnitř `if (document != null) { ... }`. Samotné
zrušení návrhu ale smaže příslušný `StructuredDocument` (`discardConversion()` volá
`deleteStructuredDocumentsForRecording`), čímž se `document` dřív nebo později změní na `null`
— a pokud k tomu composable stihl dojít dřív, než se stihl spustit `LaunchedEffect(isDiscarded)`
uvnitř stejné podmínky, celý blok (včetně toho efektu) zmizel z kompozice, aniž by `popBackStack()`
vůbec proběhl. Trasa tak zůstala na vrcholu zásobníku navigace bez jakéhokoliv obsahu (žádná
hlavička, žádná tlačítka) — typická ukázka souběhu mezi stavem ViewModelu a reaktivně
načítaným Room/`Flow` dotazem ve stejném composable. Opraveno přesunutím obou `LaunchedEffect`
mimo `if (document != null)`, aby reagovaly na změnu stavu bez ohledu na to, zda `document`
právě existuje.

## Související

- Use-case: [UC-005](../use-cases/UC-005-opravit-a-schvalit-navrh-dokumentu.md)
- ADR: (žádný)
- Modul: (zatím žádný — moduly nejsou dosud definovány, viz poznámka v `documentation/modules/README.md`)
