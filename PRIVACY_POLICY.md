# Privacy Policy — WindE6B

**Effective Date:** December 28, 2026  
**Developer:** Northfield Software LTD (Maani Singh)  
**Address:** 89 Queens Head Road, Birmingham, UK  
**Contact:** maanindersinghsidhu@gmail.com  

## 1. Offline-First Operation & Local Storage
WindE6B performs all E6B wind-triangle calculations, runway crosswind decomposition, ISA density/pressure altitude math, and ICAO METAR/TAF decoding 100% locally on your device. Aircraft profiles, navlog legs, and decoded METAR history are stored in a local Room database and DataStore preferences on your device.

## 2. Optional Cloud Sync & Google Sign-In
Signing in with Google is strictly optional. If you choose to sign in to sync aircraft profiles and navlogs across devices, WindE6B uses Google Credential Manager and Firebase Authentication (Identity Platform tenant `wind-e6b-arzxg`) to store only your synced flight planning records in your private owner-scoped Cloud Firestore path (`/users/{uid}/...`).

## 3. Optional AI Pre-Flight Briefer
When you trigger the Pro AI Pre-Flight Weather & Checkride Oral Briefer, your pasted METAR/TAF string and route summary are sent to Firebase AI Logic (`gemini-2.5-flash`) solely to generate your weather risk summary and oral prep questions. No personal identifiers or location telemetry are transmitted.

## 4. Permissions & Ads
WindE6B requests zero sensitive runtime permissions (no location, camera, microphone, or contacts access) and displays zero advertisements or third-party ad trackers.

## 5. Data Deletion
You may delete local legs and profiles anytime inside the app, sign out in Settings, or request deletion of synced cloud data by contacting `maanindersinghsidhu@gmail.com`.
