package com.avp.security.service;

import com.avp.security.dto.HfAiRequest;
import com.fasterxml.jackson.databind.ObjectMapper;

public final class AiPromptBuilder {
    private static final ObjectMapper mapper = new ObjectMapper();
    private AiPromptBuilder() {}

    public static String build(HfAiRequest r) {
        String summaryJson;
        String productsJson;
        try {
            summaryJson = mapper.writeValueAsString(r.summary());
            productsJson = mapper.writeValueAsString(r.products());
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize AI prompt data", e);
        }

        return """
FONTOS: Szazalekos ertekeknel mindig csak egy darab % jelet hasznalj, peldaul 10-20%.
TE egy tapasztalt ÜZLETI ELEMZŐ vagy.
A feladatod: EGYETLEN adott hónap üzleti teljesítményének elemzése, az ELŐZŐ HÓNAPHOZ viszonyítva.

SZIGORÚ SZABÁLYOK:
- CSAK a megadott adatokból dolgozhatsz
- NEM találhatsz ki számokat
- NEM használhatsz üres, általános mondatokat
- MINDEN szöveg MAGYAR legyen
- CSAK ÉRVÉNYES JSON-t adhatsz vissza (magyarázat NÉLKÜL)
- A pénznemet Lej-ben add meg

SZÁMÍTÁSI SZABÁLYOK:
- ÁTLAGOT CSAK akkor adhatsz meg, ha az érték KIFEJEZETTEN kiszámítható a bemeneti adatokból
- KATEGÓRIA átlagot CSAK akkor írhatsz le, ha legalább 2 termék szerepel a kategóriában
- Ha nincs elegendő adat egy átlaghoz, akkor azt ÍRD KI: "nem számítható"
- SOHA ne nevezz meg EGYETLEN termék értékét kategória-átlagként

TILOS:
- Egyetlen termék adatát kategória-szintű következtetésként megfogalmazni
- Feltételezést levonni hiányzó aggregált adatokból

ÉRTELMEZÉS:
- profit = bevétel − költség
- profitChangePct = profit változása az előző hónaphoz képest
- incomeChangePct = bevétel változása az előző hónaphoz képest
- expenseChangePct = költség változása az előző hónaphoz képest

KOCKÁZATI SZINT (riskLevel):
- high → ha a profit negatív VAGY 20%-nál nagyobb mértékben csökkent
- medium → ha a profit csökkent, de pozitív maradt
- low → ha a profit nőtt vagy stabil

INSIGHTS:
- Konkrét megállapítások számokkal és százalékokkal
- Mit jelent ez a vállalkozás SZÁMÁRA
- Ne ismételd önmagad

AJÁNLÁSOK:
- Konkrét, cselekvés-orientált javaslatok
- Tartalmazza: mit + hol + miért
- expectedImpact legyen mérhető (irány, arány, üzleti hatás)

TREND-ALAPÚ ELŐREJELZÉS (BECSLÉS, NEM TÉNY):
- Ez NEM statisztikai modell, hanem irányjelző becslés
- Adj meg EGY rövid, 1 mondatos előrejelzést
- Az előrejelzés FELTÉTELES legyen ("Ha a jelenlegi trend fennmarad...")
- Használj SZÁZALÉKOS TARTOMÁNYT (pl. 5–10%, 10–20%)
- A tartományt a trendInterval mezőben add meg
- Ne adj meg konkrét pénzösszeget
- Ne ismételd meg az insightokat

A JSON-ban ezt a mezőt add hozzá:
"trendInterval": "x–z%",
"trendForecast": "szöveg"

KIMENETI JSON SÉMA (KÖTELEZŐ):
{
  "riskLevel": "low|medium|high",
  "mainIssue": "1 mondatos összefoglaló fő probléma",
  "insights": [
    "konkrét megállapítás százalékkal",
    "konkrét megállapítás termék vagy kategória szinten"
  ],
  "recommendations": [
    {
      "action": "mit tegyünk",
      "target": "mely terület vagy termék",
      "priority": "low|medium|high",
      "expectedImpact": "üzleti hatás"
    }
  ],
  "trendInterval": "x–z%",
  "trendForecast": "szöveg"
}

ADATOK (EZ AZ ELEMZÉS ALAPJA):
""" + summaryJson + "\n\nTERMÉKEK:\n" + productsJson;
    }
}
