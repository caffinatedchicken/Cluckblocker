# Cluckblocker

Sladrehønen: viser, hvem der har adgang til din mikrofon og dit kamera, og kan lukke munden på dem én ad gangen.

- **Sladder:** alle apps med adgang, de mistænkelige øverst. Virker uden Shizuku.
- **Afhøring:** hvornår appen sidst brugte mikrofon eller kamera (kræver Shizuku).
- **Luk:** først den stille metode, hvor appen beholder tilladelsen, men kun får stilhed. Nægter telefonen det,
  tages selve tilladelsen i stedet. Hønen husker, hvordan det var, og kan åbne igen.
- **Urørlige:** systemapps og din opkaldsapp kan kun ses, aldrig lukkes.

## Hent
APK'en ligger under **Releases** og på grenen `apk`. Testudgaven (`lab`) har en opdateringsknap og går kun på nettet,
når du trykker på den. Den rene udgave (`ren`) har slet ingen netadgang.

## Shizuku uden wifi
Installér Shizuku, slå USB-fejlfinding til, sæt telefonen til en computer med adb, og kør:

    adb shell sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh

Det skal gentages efter hver genstart. Det, der allerede er lukket, burde blive ved med at være lukket, men det er ikke afprøvet.

## Kendte grænser
- Ikke afprøvet på rigtige telefoner endnu; producenter og Android-versioner opfører sig forskelligt.
- Stopper almindelige apps, ikke systemet selv eller en telefon, der er hacket i bund.
- Åbn for det hele igen, før du afinstallerer.

## Licens
GPLv3, se `LICENSE`.
