# FR-OUT-002 — Export jako formátovaný text a Android Share (JSON doplňkově)

**Stav:** PŘIJATO
**Vytvořeno:** 2026-11-12
**Změněno:** 2026-12-31
**Zdroje:**
- [PRODUCT_REQUIREMENTS_ARCHITECTURE (zdrojový dokument, 2026-11-12)](../source-materials/source-documents/20261112_PRODUCT_REQUIREMENTS_ARCHITECTURE.md) — FR-OUT-002
- Upřesnění uživatele v rámci revize, 2026-11-12 (tato konverzace) — copy/paste a sdílení do libovolného dostupného kanálu jsou závazné (MUST), ne jen volitelné.
- Upřesnění uživatele v rámci revize, 2026-11-12 (tato konverzace) — pokud je výsledkem formátovaný text (např. Markdown), musí jít přenést i ten; export technického JSON je podstatně méně důležitý.
- Doplněno na popud uživatele v rámci revize, 2026-11-13 (tato konverzace) — doplněn odkaz na [FR-OUT-004](FR-OUT-004-vyber-prijemce-ze-seznamu-pri-odeslani-emailem.md) (výběr příjemce ze seznamu adres při odeslání e-mailem).
- [Chat-extract — Formátování se ztrácelo při odeslání e-mailem, 2026-12-30](../source-materials/chat-extracts/2026-12-30-formatovani-se-ztraci-pri-odeslani-emailem.md)
- [Chat-extract — Formátování se po prvním pokusu o opravu stále neukazuje v e-mailu, 2026-12-31](../source-materials/chat-extracts/2026-12-31-formatovani-stale-ztracene-a-duplicitni-sablony.md)
**Priorita:** MUST / MVP

## Popis

[POTVRZENO] MVP nabízí export výsledku v podobě, v jaké je uživateli zobrazen — tedy jako čitelný formátovaný text (např. Markdown, pokud je výstup takto formátován), k dispozici přes zkopírování do schránky (copy/paste) a přes systémové Android Share (sdílení do libovolné aplikace dostupné na zařízení — e-mail, OneNote, Google Drive apod., bez nutnosti vlastní integrace s každou z nich). Konkrétní cílové aplikace nejsou pevně dané — závisí na tom, co uživatel na svém zařízení má nainstalované.

**Aktualizace 2026-12-30:** "zachování formátování" se dřív omezovalo jen na zobrazení uvnitř
appky (MarkdownLite render) — po odeslání/sdílení/zkopírování dostal cílový kanál jen prostý
text s doslovnými MarkdownLite znackami (`**tučně**`), které většina e-mailových klientů
nevykreslí jako formátování. Opraveno: Android Share Intent i schránka teď kromě prostého textu
(vyčištěného od značek jako fallback) nesou i HTML ekvivalent (`Intent.EXTRA_HTML_TEXT` /
`ClipData.newHtmlText`), který cílová aplikace může zobrazit se skutečným tučným/kurzívou, pokud
to podporuje.

**Aktualizace 2026-12-31:** uživatel po instalaci výše uvedené opravy nahlásil, že se do
e-mailu formátování stále nepřenáší. `Intent.EXTRA_HTML_TEXT` je sice oficiálně zdokumentovaný
mechanismus, ale v praxi ho čte jen menšina e-mailových klientů — typický, dlouhodobě hlášený
nedostatek Androidu. Opraveno přidáním druhé, spolehlivější cesty: `EXTRA_TEXT` teď kromě
prostého textu (když HTML varianta není k dispozici) nese přímo stylovaný (`Spanned`)
`CharSequence` vytvořený z HTML přes `HtmlCompat.fromHtml()` — appky, které `EXTRA_HTML_TEXT`
vůbec nezkoumají a jen vloží obsah `EXTRA_TEXT` do svého kompozičního pole (např. Gmail), tak
formátování převezmou i touto cestou. `EXTRA_HTML_TEXT` zůstává zachován pro tu menšinu klientů,
co ho čte. `ASSUMPTION:` jde o klient-závislé chování bez záruky 100% pokrytí všech
e-mailových aplikací — pokud by formátování nepřišlo ani takto, je potřeba zjistit konkrétní
cílovou aplikaci a ověřit, jak přesně čte sdílený text.

**Dodatek 2026-12-31 (po dalším testu uživatele):** i tato druhá oprava byla otestována a
formátování se do Gmail klienta stále nepřenáší. Rešerše (viz
[chat-extract](../source-materials/chat-extracts/2026-12-31-id-pole-misto-nadpisu-a-gmail-formatovani.md))
potvrzuje, že jde o reálně zdokumentovaný, dlouhodobě nekonzistentní problém — zprávy vývojářů
o chování Gmailu se `Spanned` textem v `EXTRA_TEXT` si navzájem odporují, jeden zdroj uvádí, že
„nový Gmail“ má vlastní editor kompozice, který formátovací spany ze sdíleného textu
nezachovává. Jde tedy o chování konkrétní verze Gmail klienta mimo kontrolu této aplikace —
Android nenabízí žádný garantovaný mechanismus, jak vynutit formátovaný text do těla e-mailu
přes `ACTION_SEND` nezávisle na konkrétní e-mailové appce. Stávající řešení zůstává jako
nejlepší dostupný postup (nejčastěji citovaný funkční vzor, jen s touto konkrétní verzí Gmailu
evidentně nefunguje). Jediná cesta ke garantovanému přenosu formátování by byl přiložený soubor
(např. `.html`), který by si příjemce otevřel zvlášť — to by ale změnilo UX (formátovaný text
by přestal být přímo v těle e-mailu) a vyžadovalo by `FileProvider`; zatím neimplementováno,
čeká na rozhodnutí uživatele, zda o to stojí (viz
[FR-OUT-003](FR-OUT-003-export-docx-pdf-nebo-adapter-do-ciloveho-systemu.md), dnes NEXT).

Export syrového strukturovaného JSON (technická reprezentace dat podle schématu šablony) je oproti tomu podstatně méně důležitý — má smysl spíše jako doplňková/technická možnost (ladění, strojové zpracování), ne jako hlavní způsob předání výsledku uživatelem.

## Akceptační kritéria

- [ ] Export ve formátu, v jakém je výsledek zobrazen uživateli (prostý nebo formátovaný text, např. Markdown), je dostupný z detailu dokumentu.
- [ ] Obsah dokumentu v tomto formátu lze zkopírovat do schránky (copy/paste).
- [ ] Tučné/kurzíva viditelné při zobrazení dokumentu v aplikaci se při sdílení/odeslání/kopírování nepřenáší jako doslovné textové značky — cílová aplikace (pokud to podporuje) dostane i skutečně formátovanou (HTML) verzi.
- [ ] Export přes Android Share Intent je dostupný a nabízí všechny aplikace na zařízení, které umí přijmout text/soubor (e-mail, OneNote, Google Drive apod.).
- [ ] Export syrového JSON může být nabídnut jako doplňková možnost, ale není podmínkou pro splnění tohoto požadavku.

## Související

- Use-case: [UC-006](../use-cases/UC-006-exportovat-predat-dokument.md)
- Požadavek: [FR-OUT-004](FR-OUT-004-vyber-prijemce-ze-seznamu-pri-odeslani-emailem.md)
- ADR: (žádný)
- Modul: (zatím žádný — moduly nejsou dosud definovány, viz poznámka v `documentation/modules/README.md`)
