# Politique de Confidentialité — WindE6B

**Date d'entrée en vigueur :** 28 décembre 2026  
**Développeur :** Northfield Software LTD (Maani Singh)  
**Adresse :** 89 Queens Head Road, Birmingham, Royaume-Uni  
**Contact :** maanindersinghsidhu@gmail.com  

## 1. Fonctionnement Hors-ligne et Stockage Local
WindE6B effectue tous les calculs de triangle de vent E6B, la décomposition du vent de travers sur piste, les calculs de pression/densité ISA et le décodage ICAO METAR/TAF 100 % localement sur votre appareil. Les profils d'aéronefs, les étapes de navlog et l'historique des METAR décodés sont stockés dans une base de données locale Room et dans les préférences DataStore sur votre appareil.

## 2. Synchronisation Cloud et Connexion Google Optionnelles
La connexion avec Google est strictement facultative. Si vous choisissez de vous connecter pour synchroniser les profils d'aéronefs et les navlogs entre appareils, WindE6B utilise Google Credential Manager et Firebase Authentication (locataire Identity Platform `wind-e6b-arzxg`) pour stocker uniquement vos enregistrements de planification de vol synchronisés dans votre chemin Cloud Firestore privé (`/users/{uid}/...`).

## 3. Briefeur IA Pré-vol Optionnel
Lorsque vous déclenchez le Briefing Météo Oral & IA Pré-vol Pro, votre chaîne METAR/TAF collée et le résumé de votre route sont envoyés à Firebase AI Logic (`gemini-2.5-flash`) exclusivement pour générer votre résumé des risques météorologiques et vos questions de préparation orale. Aucun identifiant personnel ni télémétrie de localisation n'est transmis.

## 4. Autorisations et Publicités
WindE6B demande zéro autorisation sensible à l'exécution (pas d'accès à la localisation, à la caméra, au micro ou aux contacts) et n'affiche aucune publicité ni traqueur publicitaire tiers.

## 5. Suppression des Données
Vous pouvez supprimer des étapes et profils locaux à tout moment dans l'application, vous déconnecter dans les Paramètres ou demander la suppression des données cloud synchronisées en contactant `maanindersinghsidhu@gmail.com`.