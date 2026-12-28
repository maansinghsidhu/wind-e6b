# Politica de Privacidade — WindE6B

**Data de Vigência:** 28 de dezembro de 2026  
**Desenvolvedor:** Northfield Software LTD (Maani Singh)  
**Endereço:** 89 Queens Head Road, Birmingham, Reino Unido  
**Contato:** maanindersinghsidhu@gmail.com  

## 1. Operação Offline e Armazenamento Local
O WindE6B realiza todos os cálculos de triângulo de vento E6B, decomposição de vento cruzado em pista, matemática de pressão/densidade ISA e decodificação ICAO METAR/TAF 100% localmente no seu dispositivo. Perfis de aeronaves, trechos de navlog e histórico de METAR decodificado são armazenados em um banco de dados local Room e nas preferências DataStore do dispositivo.

## 2. Sincronização em Nuvem e Login com Google Opcionais
Fazer login com o Google é estritamente opcional. Se você optar por fazer login para sincronizar perfis de aeronaves e navlogs entre dispositivos, o WindE6B utiliza o Google Credential Manager e o Firebase Authentication (inquilino Identity Platform `wind-e6b-arzxg`) para armazenar apenas os seus registros de planejamento de voo sincronizados no seu caminho privado do Cloud Firestore (`/users/{uid}/...`).

## 3. Assistente de IA de Pré-Voo Opcional
Quando você aciona o Assistente Oral e Meteorológico de Pré-Voo Pro de IA, a string METAR/TAF colada e o resumo da rota são enviados para o Firebase AI Logic (`gemini-2.5-flash`) exclusivamente para gerar seu resumo de riscos meteorológicos e perguntas de preparação oral. Nenhum identificador pessoal ou telemetria de localização é transmitido.

## 4. Permissões e Anúncios
O WindE6B solicita zero permissões confidenciais em tempo de execução (sem acesso a localização, câmera, microfone ou contatos) e exibe zero anúncios ou rastreadores publicitários de terceiros.

## 5. Exclusão de Dados
Você pode excluir trechos e perfis locais a qualquer momento dentro do aplicativo, sair da conta nas Configurações ou solicitar a exclusão de dados sincronizados na nuvem entrando em contato com `maanindersinghsidhu@gmail.com`.