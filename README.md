# Player Hider (Fabric 1.21.4)

Mod działający wyłącznie po stronie klienta: ukrywa innych graczy i blokuje ich atakowanie.

## Sterowanie
| Klawisz | Działanie |
|---|---|
| `Y` | Włącza / wyłącza ukrywanie graczy (komunikat nad paskiem ekwipunku) |
| `U` | Otwiera i zamyka menu moda (status, przycisk przełączania) |

Klawisze można zmienić w: Opcje → Sterowanie → Przypisania klawiszy.

## Co robi włączona funkcja
- nie renderuje innych graczy: modelu, nazwy, cienia ani hitboxów (`F3+B`),
- usuwa ich cząsteczki efektów, sprintu i jedzenia,
- anuluje atak na gracza (pakiet nie jest wysyłany).

Moby, zwierzęta, bloki i inne encje działają normalnie. Po restarcie gry funkcja jest wyłączona.

## Ograniczenia
- Obrażenia obszarowe liczy serwer: zamach mieczem w moba (sweep) lub uderzenie buzdyganem może trafić ukrytego gracza. Strzały i inne pociski też.
- Ukryty gracz nadal może zasłaniać celownik, wydawać dźwięki i mieć kolizję.
- Widoczne pozostają osobne encje i część cząsteczek (np. strzały, fajerwerki, totem).
- NPC, które są technicznie graczami, także zostaną ukryte.

## Budowanie
Wymagany JDK 21 i internet przy pierwszym budowaniu.

```bash
./gradlew build        # Linux / macOS
gradlew.bat build      # Windows
```

Gotowy plik: `build/libs/player-hider-1.0.0.jar` (nie ten z końcówką `-sources`).

## Instalacja
1. Zainstaluj Fabric Loader dla Minecrafta 1.21.4.
2. Wrzuć do folderu `.minecraft/mods` Fabric API dla 1.21.4 oraz zbudowany plik moda.
3. Uruchom profil Fabric.

## Uwaga
Używanie tego typu modów na serwerach wieloosobowych może naruszać ich regulamin i skutkować banem. Sprawdź zasady serwera przed użyciem.
