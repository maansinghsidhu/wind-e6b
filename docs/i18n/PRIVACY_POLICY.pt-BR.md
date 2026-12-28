# Política de Privacidade — WindE6B

**Data de vigência:** 28 de dezembro de 2026  
**Desenvolvedor:** Northfield Software LTD (Maani Singh)  
**Endereço:** 89 Queens Head Road, Birmingham, Reino Unido  
**Contato:** maanindersinghsidhu@gmail.com  

## 1. Operação Offline e Armazenamento Local
O WindE6B realiza todos os cálculos de triângulo de vento E6B, componentes de vento cruzado na pista, altitude de pressão/densidade ISA e decodificação METAR/TAF 100% localmente no seu dispositivo. Perfis de aeronaves, pernas do navlog e históricos de METAR decodificados são armazenados localmente no banco Room e DataStore.

## 2. Sincronização na Nuvem e Login Google Opcionais
O login com o Google é totalmente opcional. Caso opte por entrar para sincronizar perfis de aeronaves e planos de voo entre dispositivos, o WindE6B utiliza o Google Credential Manager e o Firebase Authentication (locatário `wind-e6b-arzxg`) para salvar apenas os seus registros de planejamento no caminho privado do usuário no Cloud Firestore (`/users/{uid}/...`).

## 3. Resumo Meteorológico por IA Opcional
Ao acionar o recurso Pro de briefing pré-voo e preparação oral, o texto METAR/TAF inserido e o resumo da rota são enviados ao Firebase AI Logic (`gemini-2.5-flash`) exclusivamente para gerar a análise de risco e perguntas de verificação oral. Nenhum dado pessoal ou localização é enviado.

## 4. Permissões e Anúncios
O WindE6B não solicita permissões sensíveis de tempo de execução (sem localização, câmera, microfone ou contatos) e não exibe anúncios nem rastreadores de terceiros.

## 5. Exclusão de Dados
Você pode excluir planos locais e perfis a qualquer momento no aplicativo, sair da conta nas Configurações ou solicitar a exclusão dos dados sincronizados na nuvem pelo e-mail `maanindersinghsidhu@gmail.com`.
