# Checklist de testes manuais – Log Rota (APK debug)

**Celulares:** 1 = João (motorista) · 2 = Carlos (motorista) · 3 = Ana (supervisora) · 4 = Roberto (gerente)
Anote o modelo e a versão do Android de cada celular. Marque **OK**, **Falhou** (com print) ou **N/A**.

| Celular | Modelo | Android | Largura da tela |
|---|---|---|---|
| 1 | | | |
| 2 | | | |
| 3 | | | |
| 4 | | | |

## A. Instalação e login
| # | Teste | Celular | OK? |
|---|---|---|---|
| A1 | O APK instala e abre com a splash do logotipo | todos | |
| A2 | O app pede permissão de notificação (Android 13 ou mais novo) | todos | |
| A3 | Login com senha errada mostra "Usuário ou senha incorretos" | 1 | |
| A4 | `marcos.rocha` mostra "Usuário desativado…" | 1 | |
| A5 | O olho mostra e oculta a senha | 1 | |
| A6 | Os atalhos "Entrar como…" levam à tela inicial certa de cada perfil | todos | |
| A7 | Avatar → Sair volta ao login | todos | |

## 0. Versões (instale as duas no mesmo celular)
| # | Teste | OK? |
|---|---|---|
| V1 | **Log Rota** (gratuito): nenhum perfil vê lotação, aba Almoxarifado, alertas de lotação nem limites de lotação | |
| V2 | **Log Rota Pro**: selo "PRO" no login, aba **Almoxarifado**, entrada e saída de produtos, lotação dos armazéns | |
| V3 | Gratuito → Mais (gerente): aparece o cartão "Módulo Almoxarifado – disponível na versão Pro" | |

## B. Motorista (até 3 toques por ação)
| # | Teste | Celular | OK? |
|---|---|---|---|
| B1 | A próxima entrega aparece no topo, com o botão "Iniciar rota" visível sem rolar | 1 | |
| B2 | "Iniciar rota" → a faixa fica laranja e a etapa "Em rota" mostra o horário | 1 | |
| B3 | "Concluir entrega" só aparece com a entrega em rota e pede confirmação | 1 | |
| B4 | O motorista **não** vê ocupação de armazém: sem aba Estoque, sem percentual no detalhe nem no mapa | 1 | |
| B5 | Reportar ocorrência: "Enviar" só habilita depois de escolher o tipo; o contador vai até 200 | 1 | |
| B6 | Aba "Concluídas" lista as entregas concluídas | 1 | |
| B7 | O motorista não vê entregas de outros motoristas | 1 e 2 | |
| B7a | Ocorrência com **Tirar foto** (câmera) e com **Galeria**: a prévia aparece; "Trocar foto" e "Remover" funcionam | 1 | |
| B7b | A foto aparece para a supervisora e abre em tela cheia ao tocar | 1 → 3 | |
| B8 | Aba **Mapa**: mostra a rota da próxima entrega (origem → armazém), com previsão e distância | 1 | |
| B9 | Depois de "Iniciar rota", o mapa mostra o caminhão e o campo "Faltam" | 1 | |
| B10 | "Navegar" abre o Google Maps ou o Waze já com o destino | 1 | |
| B11 | "Ver rota no mapa" no detalhe da entrega abre o mapa daquela entrega | 1 | |

## C. Supervisor
| # | Teste | Celular | OK? |
|---|---|---|---|
| C1 | Os KPIs (pendentes, em rota, concluídas, crítico) abrem a lista filtrada | 3 | |
| C2 | Busca e filtro por motorista funcionam | 3 | |
| C3 | Reatribuir motorista e redirecionar armazém registram na linha do tempo | 3 | |
| C4 | Mapa: os 4 armazéns aparecem coloridos por nível; tocar no caminhão abre o cartão com "Ver entrega" | 3 | |
| C5 | Estoque: armazéns ordenados por criticidade; o toque abre o detalhe | 3 | |
| C6 | Alertas: "Ver entregas (N)" filtra pelo armazém; "Marcar como lido" tira o badge | 3 | |
| C7 | Ocorrências: "Marcar como tratada" move para a aba "Tratadas" | 3 | |
| C7b | Armazém → **Entrada** de 500 t: a ocupação e o histórico mudam na hora | 3 | |
| C7c | **Baixa** maior que o estoque daquele tipo é bloqueada; uma baixa válida reduz a ocupação | 3 | |
| C7d | Gerente abre o armazém: vê o histórico, mas não tem os botões Entrada e Baixa | 4 | |
| C8 | **Nova entrega**: "Lançar" sem preencher destaca os campos obrigatórios | 3 | |
| C9 | Nova entrega com 40 t para o João (caminhão de 35 t) é bloqueada por capacidade | 3 | |
| C10 | Lançar uma entrega válida → abre o detalhe com número novo e "Lançada e atribuída a…" | 3 | |

## D. Gerente
| # | Teste | Celular | OK? |
|---|---|---|---|
| D1 | Painel: Hoje / Semana / Mês mudam os números | 4 | |
| D2 | Criar um usuário novo e entrar com ele em outro celular | 4 e 2 | |
| D3 | Editar um usuário (nome e perfil) | 4 | |
| D4 | Regras 80/90 → Colinas passa a "Normal" em todos os celulares | 4 e 3 | |
| D5 | Cadastrar um armazém e um veículo (testar placa ABC-1234 e ABC-1D23) | 4 | |
| D5b | Trocar a unidade (toneladas, pallets, m³ etc.): o rótulo e o exemplo do campo mudam, e a lista mostra a unidade certa | 4 | |
| D6 | Relatórios: 4 gráficos com frase de conclusão; "Exportar" mostra o aviso | 4 | |

## E. Tempo real entre os 4 celulares (somente com Firebase)
| # | Teste | Celulares | OK? |
|---|---|---|---|
| E1 | João inicia a #1024 → o KPI "Em rota" muda sozinho no celular 3 | 1 → 3 | |
| E2 | Carlos reporta "Atraso" na #1028 → a ocorrência aparece na hora no celular 3 | 2 → 3 | |
| E3 | Ana redireciona a #1031 para Guaraí → o novo destino aparece na hora no celular 2 | 3 → 2 | |
| E4 | Roberto desativa Carlos → o celular 2 volta ao login com a mensagem de desativado | 4 → 2 | |
| E5 | O mesmo usuário logado em 2 celulares, sem conflito | qualquer | |
| E5b | João reporta uma ocorrência → os celulares 3 e 4 recebem a **notificação** e, ao tocar, abrem Ocorrências | 1 → 3, 4 | |
| E5c | Regras de alerta → desligar "Supervisor" em Ocorrências → o celular 3 para de receber; o 4 continua | 4 → 3 | |
| E6 | Ana lança uma entrega para o João → ela aparece na hora no celular 1, como pendente | 3 → 1 | |
| E7 | Ana e Roberto lançam entregas quase juntos → os números não se repetem | 3 e 4 | |

## F. Push real (Firebase + relay publicado)
Para forçar um alerta: no celular 4, em Regras, coloque o crítico em **79%**. Depois o motorista conclui uma entrega para Colinas (78% → passa de 79%).

| # | Teste | Celulares | OK? |
|---|---|---|---|
| F1 | App **aberto**: aparece o banner no topo nos celulares 3 e 4 | 3, 4 | |
| F2 | App **em segundo plano**: chega a notificação | 3, 4 | |
| F3 | App **fechado** (removido dos recentes): chega a notificação | 3, 4 | |
| F4 | Tocar na notificação abre a central de alertas | 3 | |
| F5 | Desligar "Supervisor" nas Regras → o celular 3 para de receber | 4 → 3 | |
| F6 | Motoristas não recebem push | 1, 2 | |

## G. Responsividade (prioridade desta versão)
| # | Teste | Celular | OK? |
|---|---|---|---|
| G1 | Nenhum texto cortado, sobreposto ou fora da tela em todas as telas | todos | |
| G2 | Fonte do sistema em **130%** (Configurações → Tela → Tamanho da fonte): tudo legível e sem cortes | todos | |
| G3 | Navegação por **gestos** e por **3 botões**: a barra inferior do app não fica escondida | todos | |
| G4 | Teclado aberto (login, ocorrência, novo usuário, novo veículo): o campo e o botão continuam visíveis | todos | |
| G5 | Celular pequeno: "Iniciar rota" (T02) e "Concluir entrega" (T03) visíveis sem rolar | menor celular | |
| G6 | Celular gira? Em celular, o app fica travado em retrato | todos | |

## H. Sem internet
| # | Teste | Celular | OK? |
|---|---|---|---|
| H1 | Com o Firebase, desligar o Wi-Fi e os dados → aviso "Sem conexão – mostrando dados salvos" | 3 | |
| H2 | Mapa sem internet → aviso "Mapa sem conexão", com marcadores visíveis | 3 | |
| H3 | Modo demonstração ligado no login → tudo funciona em modo avião | 1 | |
