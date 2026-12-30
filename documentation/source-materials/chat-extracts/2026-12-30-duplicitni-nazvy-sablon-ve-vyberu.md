# Chat-extract — Výběr šablony nabízel dvě položky se stejným názvem

**Datum:** 2026-12-30

## Kontext

Uživatel měl (dle svého očekávání) jednu šablonu ve 2 verzích, ale při výběru šablony pro
strukturování přepisu se mu nabízely dvě položky se stejným názvem, nerozlišitelné — a navrhl,
aby se vždy nabízela jen poslední verze existujících šablon, s nějakým dalším tlačítkem pro
volbu starší verze.

## Zjištění

Katalog šablon (`TemplateRepository.observeApprovedCatalog()` /
`TemplateDao.observeApprovedCatalog()`) už dnes vrací vždy jen jeden řádek na `templateId` (ten
s nejvyšší verzí) — ověřeno dotazem i existujícím testem. Dvě položky se stejným názvem tedy
nejsou dvě verze jedné šablony, ale **dvě odlišné šablony (různá `templateId`) se stejným
názvem**. Nejpravděpodobnější příčina: dialog uložení šablony (`TemplateCreationScreen.kt`)
nabízí tři tlačítka pod sebou — „Přepsat stávající verzi“, „Uložit jako novou verzi“ a „Uložit
jako novou šablonu“ — poslední dvě se liší jen slovem „verzi“/„šablonu“ na konci a jsou snadno
zaměnitelná; omylem kliknuté „Uložit jako novou šablonu“ založí druhou, zcela samostatnou
šablonu se stejným názvem beze změny viditelné hned při ukládání.

Výběr šablony (`TemplateSuggestionScreen.kt`) navíc zobrazoval jen název, bez čísla verze nebo
jakékoliv jiné odlišující informace, takže dvě stejně pojmenované položky byly k nerozeznání.

## Rozhodnutí

1. `TemplateSuggestionScreen` nově zobrazuje u každé položky i číslo verze ("Název (vN)") — stejný
   formát, jaký už používá `TemplateListScreen`.
2. `TemplateCreationScreen` při ukládání (ať už přes dialog "Uložit jako novou šablonu", nebo při
   zakládání úplně nové šablony) porovná zadaný název s názvy všech ostatních existujících
   šablon (case-insensitive) a při shodě nejdřív zobrazí potvrzovací dialog vysvětlující, že
   vznikne druhá, samostatná šablona se stejným názvem, s možností zrušit.
3. Explicitně zváženo a uživatelem zamítnuto: přidat do výběru šablony při strukturování i
   možnost ručně zvolit starší verzi téže šablony (ne jen poslední) — ponecháno beze změny,
   protože "verze" u dvou různých šablon se stejným názvem nejsou historie jedné šablony, takže
   by to danou záměnu jen dál matlo. Katalog pro strukturování zůstává vždy jen s poslední verzí
   každé šablony.

## Zdroje

- Tato konverzace, 2026-12-30.
