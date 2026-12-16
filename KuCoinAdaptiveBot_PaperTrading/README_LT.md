# KuCoin Adaptive Bot – Paper Trading Android MVP

## Kas veikia šiame prototipe
- Android Kotlin / Jetpack Compose sąsaja.
- Viešų KuCoin Classic Futures kainų gavimas iš `/api/v1/allTickers`.
- Pasirinktos šešios poros: BTC, ETH, SOL, XRP, ADA, DOGE (BTC kontraktas KuCoin žymimas XBTUSDTM).
- Vietinis demonstracinis sandorių variklis: virtualus 1 000 USDT pradinis balansas, 3x sverto pozicijos dydžio modelis, 1 % rizikos modelis, iki 3 pozicijų, 3 % dienos nuostolio stabdis.
- Paprastas EMA kryžminimo ir momentum patvirtinimo signalas; SL 1.2 %, TP 2.4 %.
- Tikro pavedimo API nėra ir nėra įmanoma atidaryti realių pozicijų iš šios versijos.

## Paleidimas
1. Išarchyvuok projektą.
2. Atidaryk katalogą Android Studio.
3. Naudok JDK 17 ir Android SDK 35.
4. Atlik Gradle Sync, tada Run į Android telefoną arba emuliatorių.

## Svarbūs apribojimai
- Tai prototipas, ne investavimo rekomendacija ir ne pelningumo garantija.
- Signalų algoritmas yra demonstracinis, nėra patikrintas backtestu.
- Dabartinis demo variklis naudoja paskutinių stebėjimų kainų seką; pradėjus botą reikia sukaupti 30 stebėjimų, todėl pirmi signalai nebus generuojami iškart.
- Kainų apklausa vyksta kas 5 sekundes, bet tai nėra pilnas WebSocket realaus laiko srautas.
- Simuliacijoje nėra pilno funding, slippage, liquidation, contract multiplier / lot-size / tick-size modeliavimo; virtualaus PnL tikslumas ribotas.
- Dienos ribos atskaitos balansas kol kas yra paleidimo balansas, o ne automatiškai atstatomas pagal biržos dienos ribą.
- Ši versija neprašo API raktų ir jų nereikia įvesti.
- APK čia nesukompiliuotas; projektą reikia sukompiliuoti Android Studio aplinkoje.

## APK kompiliavimas per GitHub Actions

Projekte yra paruoštas workflow failas `.github/workflows/build-apk.yml`.

1. GitHub sukurk naują tuščią repository, pvz. `KuCoinAdaptiveBot`.
2. Įkelk visus šio projekto failus ir aplankus į repository (įskaitant paslėptą `.github` aplanką).
3. Atidaryk repository skiltį **Actions** ir pasirink **Build Android APK**.
4. Paspausk **Run workflow** (arba workflow automatiškai prasidės po įkėlimo į `main` / `master`).
5. Kai veiksmas baigsis žalia varnele, atsidaryk jo vykdymą ir apačioje **Artifacts** atsisiųsk `KuCoinAdaptiveBot-PaperTrading-debug-apk`.
6. Išskleisk ZIP archyvą telefone ir įdiek `app-debug.apk`. Android gali paprašyti leisti diegti programas iš šio šaltinio.

Tai yra **debug APK**, skirtas bandymams. Jis nėra pasirašytas Google Play leidimui. Šis workflow kompiliuoja tik Paper Trading versiją ir neturi KuCoin API raktų ar realių pavedimų funkcijos.
