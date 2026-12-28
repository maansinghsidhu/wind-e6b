# Informativa sulla Privacy — WindE6B

**Data di entrata in vigore:** 28 dicembre 2026  
**Sviluppatore:** Northfield Software LTD (Maani Singh)  
**Indirizzo:** 89 Queens Head Road, Birmingham, UK  
**Contatto:** maanindersinghsidhu@gmail.com  

## 1. Funzionamento Offline e Archiviazione Locale
WindE6B esegue tutti i calcoli del triangolo del vento E6B, la scomposizione del vento al traverso, la matematica di altitudine di densità/pressione ISA e la decodifica METAR/TAF ICAO al 100% in locale sul tuo dispositivo. I profili degli aeromobili, le tratte dei navlog e la cronologia METAR decodificata sono memorizzati in un database locale Room e preferenze DataStore sul dispositivo.

## 2. Sincronizzazione Cloud Facoltativa e Accesso Google
L'accesso con Google è rigorosamente facoltativo. Se scegli di accedere per sincronizzare i profili degli aeromobili e i navlog tra i dispositivi, WindE6B utilizza Google Credential Manager e Firebase Authentication (tenant Identity Platform `wind-e6b-arzxg`) per memorizzare esclusivamente i tuoi record di pianificazione di volo nel percorso Cloud Firestore privato di tua proprietà (`/users/{uid}/...`).

## 3. Assistente IA Pre-Volo Facoltativo
Quando attivi l'assistente IA Pro per il briefing meteo e domande orali per il checkride, la stringa METAR/TAF incollata e il riepilogo della rotta vengono inviati a Firebase AI Logic (`gemini-2.5-flash`) esclusivamente per generare il riepilogo dei rischi meteorologici e le domande di preparazione orale. Non vengono trasmessi identificatori personali o dati di geolocalizzazione.

## 4. Autorizzazioni e Pubblicità
WindE6B richiede zero autorizzazioni di runtime sensibili (nessun accesso a posizione, fotocamera, microfono o contatti) e non mostra alcuna pubblicità o tracker pubblicitari di terze parti.

## 5. Eliminazione dei Dati
Puoi eliminare le tratte e i profili locali in qualsiasi momento all'interno dell'app, disconnetterti nelle Impostazioni o richiedere l'eliminazione dei dati cloud sincronizzati contattando `maanindersinghsidhu@gmail.com`.
