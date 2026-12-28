# WindE6B (`wind-e6b`) — Bespoke Commercial Google Play Specification

- **Global Portfolio Number:** App #81 of 150 (Wave 3 · Position #21/30)
- **Package ID:** `com.northfield.winde6b`
- **Google Play Title (`<= 30` chars):** `WindE6B: Flight Computer E6B`
- **Cluster & Pillar:** `C1` — STEM, Licensing Exams, Chess, Aviation & Deep-Skill Mastery Studios (Pillar C — High-Habit Prosumer, Study, Mastery & Creator Workbenches)
- **Research Rubric Score:** **94/100**
- **Firebase Blaze Project:** `fleet-04-maani`
- **Identity Platform Auth Tenant ID (`FIREBASE_TENANT_ID`):** `wind-e6b-arzxg`
- **Named Cloud Firestore Database ID (`FIRESTORE_DATABASE_ID`):** `wind-e6b`
- **Privacy Policy URL:** `https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#wind-e6b`

---

## 1. Market Research & Competitor Gap Evidence
- **Value Proposition:** Offline E6B flight computer, crosswind rose & METAR decoder
- **Competitor Gap Verified:** Student pilots heavily criticize E6B apps for demanding recurring monthly subscriptions for offline cockpit tools, locking weight-and-balance or wind-vector calculators behind paywalls, and shipping rigid numeric inputs that break with aviation negatives/decimals.
- **Primary ASO Keyword:** `e6b flight computer offline`
- **Secondary ASO Keywords:** `crosswind runway calculator`, `metar taf decoder android`, `student pilot wind triangle`

## 2. Strictly Bespoke UX & Visual Identity (ZERO Starter Templates Allowed)
- **UX Navigation Paradigm (Build Ground-Up):** **Cockpit Rotary Bezel & Vector HUD**
- **Design Archetype:** Avionics Night-Cockpit Instrument
- **Verified Light/Dark Brand Palette (`>= 4.5:1` WCAG Contrast):**
  - Light Surface: `#F2F4F7` · Dark Surface: `#080C12`
  - Primary Accent: `#FF8F00` · Secondary Accent: `#00ACC1`
- **Typography Pairing:** Barlow Condensed + JetBrains Mono (use `fontFeatureSettings = "tnum"` on all numeric metrics/calculators).
- **Signature Custom Compose `Canvas` / Interactive Control:** Rotary touch E6B circular slide-rule bezel with live vector wind-triangle diagram and 360-degree runway crosswind compass rose
- **Native Android Superpower:** Glance 4x2 Cockpit Quick-Ref Widget showing last decoded METAR flight category & density altitude
- **Permissions Policy:** None (zero sensitive runtime permissions; use zero-permission Android Photo Picker where image import is needed)

## 3. Core Pure-Kotlin Domain Engine
Deterministic aviation trig solver computing true-airspeed/groundspeed wind triangles, density/pressure altitude via ISA equations, headwind/crosswind runway components, magnetic variation/deviation compass headings, and an offline ICAO regex/AST parser for raw METAR & TAF strings.

## 4. Two-Tier Commercial Value & Monetization (Google Play Billing Library v8)

### Generous Free Tier (100% Offline-Capable, Zero Forced Login, Zero Ads)
- 100% offline E6B wind-triangle, TAS, fuel-burn & density-altitude computer with zero login wall and zero ads
- Interactive 360-degree runway crosswind/headwind compass visualizer with aviation-friendly signed keypad
- Complete offline ICAO METAR & TAF raw-string decoder with VFR/MVFR/IFR/LIFR category badges
- Single-flight navlog plain-text & CSV leg summary share

### High-Converting Paid Pro Tier (`com.android.billingclient:billing-ktx:8.0.0`)
- **Play Billing Product IDs & Pricing:**
  - Monthly Subscription (`winde6b_pro_monthly`): `$4.99/mo`
  - Annual Subscription (`winde6b_pro_yearly`): `$34.99/yr` *(highlighted best-value plan)*
  - Lifetime One-Time Unlock (`winde6b_pro_lifetime`): `$59.99`
- **Pro Features:**
- Firebase AI Logic (gemini-2.5-flash) METAR/TAF route hazard synthesis & DPE checkride oral prep coach
- Multi-device aircraft performance profiles & navlog sync via Firebase Auth + Cloud Firestore
- Branded PDF cross-country E6B navlog & weight/performance briefing sheet export
- Unlimited multi-leg flight plans, custom aircraft POH climb/burn presets & comparison matrix
- **Firebase AI Logic (`com.google.firebase:firebase-ai` -> `gemini-2.5-flash`):**
  gemini-2.5-flash structured-JSON Pre-Flight Weather & Checkride Oral Briefer that converts pasted METAR/TAF chains + route inputs into plain-English icing/crosswind risk callouts and checkride oral Q&A prompts.
  *(Must support deterministic offline/CI preview fallback when `google-services.json` is absent in untrusted PR CI or device is offline, and live `Firebase.ai.generativeModel("gemini-2.5-flash")` when `google-services.json` is present!)*
- **Multi-Device Cloud Sync (Identity Platform Tenant + Named Firestore DB):**
  - Tenant-scoped `FirebaseAuth`: `FirebaseAuth.getInstance().apply { tenantId = BuildConfig.FIREBASE_TENANT_ID }` + Google Credential Manager sign-in (strictly optional in Settings/Sync — never block cold start!).
  - Named `FirebaseFirestore`: `FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)` syncing owner-scoped collections (`users/{uid}/aircraft_profiles`, `users/{uid}/navlog_legs`, `users/{uid}/decoded_briefings`) under `/users/{uid}/records/<collection>/items/{docId}`, `/users/{uid}/backups/{docId}`, `/users/{uid}/preferences/{docId}`, and `/users/{uid}/ai_history/{docId}`.

## 5. Required Skills for This App's Dedicated Builder Chat
- `android-design-craft`
- `ui-ux-craft`
- `firebase-ai-logic-basics`
- `firebase-auth-basics`
- `firestore-rules-author`
- `backend-resilience`
- `android-qa-testing`
- `marketplace-review-checklists`

## 6. Mandatory Maestro KVM E2E Flows
- `.maestro/01-solve-e6b-wind-triangle-offline.yaml`
- `.maestro/02-visualize-runway-crosswind-component.yaml`
- `.maestro/03-decode-raw-metar-taf-string.yaml`
