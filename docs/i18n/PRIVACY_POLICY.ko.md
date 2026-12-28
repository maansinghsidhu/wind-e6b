# 개인정보 처리방침 — WindE6B

**발효일:** 2026년 12월 28일  
**개발사:** Northfield Software LTD (Maani Singh)  
**주소:** 89 Queens Head Road, Birmingham, UK  
**연락처:** maanindersinghsidhu@gmail.com  

## 1. 오프라인 우선 작동 및 로컬 저장소
WindE6B는 모든 E6B 바람 삼각형 계산, 활주로 측풍 분해, ISA 밀도/기압 고도 수학, ICAO METAR/TAF 디코딩을 기기에서 100% 로컬로 수행합니다. 항공기 프로필, 항법일지 구간 및 디코딩된 METAR 기록은 기기의 로컬 Room 데이터베이스 및 DataStore 기본 설정에 저장됩니다.

## 2. 선택적 클라우드 동기화 및 Google 로그인
Google 로그인은 엄격히 선택사항입니다. 기기 간에 항공기 프로필과 항법일지를 동기화하기 위해 로그인을 선택하면, WindE6B는 Google Credential Manager 및 Firebase Authentication(Identity Platform 테넌트 `wind-e6b-arzxg`)을 사용하여 사용자의 비공개 소유자 범위 Cloud Firestore 경로(`/users/{uid}/...`)에만 동기화된 비행 계획 기록을 저장합니다.

## 3. 선택적 AI 비행 전 브리퍼
Pro AI 비행 전 기상 및 체크라이드 구술 브리퍼를 실행하면, 붙여넣은 METAR/TAF 문자열과 경로 요약이 기상 위험 요약 및 구술 준비 질문을 생성할 목적으로만 Firebase AI Logic(`gemini-2.5-flash`)으로 전송됩니다. 개인 식별자나 위치 텔레메트리는 전송되지 않습니다.

## 4. 권한 및 광고
WindE6B는 민감한 런타임 권한을 전혀 요청하지 않으며(위치, 카메라, 마이크 또는 연락처 접근 없음), 광고나 제3자 광고 추적기를 전혀 표시하지 않습니다.

## 5. 데이터 삭제
앱 내에서 언제든지 로컬 구간과 프로필을 삭제하거나, 설정에서 로그아웃하거나, `maanindersinghsidhu@gmail.com`으로 연락하여 동기화된 클라우드 데이터 삭제를 요청할 수 있습니다.
