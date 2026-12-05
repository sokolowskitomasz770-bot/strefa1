# NemoStrefy (Paper 1.21.11)

Budowanie: `mvn package` -> `target/NemoStrefy.jar` do `plugins/`. Wymaga Javy 21.

## Jak działa
W zaznaczonej strefie gracze mogą stawiać bloki i niszczyć TYLKO te, które sami (lub inni gracze) postawili.
Oryginalna mapa jest chroniona. Postawione bloki są zapisywane (placed.yml), więc przetrwają restart.

## Komendy (nemostrefy.admin)
- `/astrefy wand` - różdżka (LPM = punkt 1, PPM = punkt 2)
- `/astrefy create <nazwa>` - tworzy strefę z zaznaczenia
- `/astrefy clear <nazwa>` - usuwa wszystkie bloki postawione przez graczy w strefie
- `/astrefy` - GUI: lista stref -> ustawienia strefy

## Ustawienia strefy (GUI)
stawianie bloków wł/wył, niszczenie (wszystkie postawione / tylko własne), drop, czas życia
postawionych bloków (auto-znikanie), auto-czyszczenie co X minut, ręczne wyczyszczenie postawionych bloków, usunięcie strefy.

## Uprawnienia
`nemostrefy.bypass` - omija ochronę, ale tylko w trybie kreatywnym (w survivalu admin jest traktowany jak gracz).

## Uwaga: WorldGuard
Nie nakładaj na ten sam obszar regionu WorldGuard z blokadą budowania - jedno zablokuje drugie.
Ta strefa zastępuje WorldGuarda w tym obszarze.

## Ograniczenia
Wiadra (woda/lawa) są w strefie wyłączone, tłoki nie ruszają bloków w strefie, ogień nie niszczy mapy,
eksplozje niszczą tylko bloki postawione przez graczy.

## Współpraca z NemoGeneratory
Jeśli obok działa NemoGeneratory, obszary generatorów są pomijane przez strefy: nie są chronione, nie śledzi się w nich
bloków i czyszczenie ich nie rusza. Generator może więc leżeć w środku strefy bez konfliktu.
