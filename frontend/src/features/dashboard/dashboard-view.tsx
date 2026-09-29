"use client";

import { useQuery } from "@tanstack/react-query";
import { ArrowUpRight, PackageSearch, Plus, WalletCards } from "lucide-react";
import Link from "next/link";
import { useAuth } from "@/features/auth/auth-context";
import { money } from "@/features/catalog/catalog-api";
import { tabNumber } from "@/features/operations/operations-api";
import { reportsApi } from "@/features/reports/reports-api";
import { paymentLabels } from "@/features/sales/sales-api";
import type { PaymentMethod } from "@/features/operations/operations-api";
import styles from "./dashboard.module.css";

function greeting() {
  const hour=Number(new Intl.DateTimeFormat("en-US",{hour:"numeric",hourCycle:"h23",timeZone:"America/Sao_Paulo"}).format(new Date()));
  return hour<12?"Bom dia":hour<18?"Boa tarde":"Boa noite";
}

export function DashboardView() {
  const { user }=useAuth();
  const firstName=user?.name.split(" ")[0]??"";
  const dashboard=useQuery({queryKey:["dashboard"],queryFn:reportsApi.dashboard});
  const data=dashboard.data;
  const admin=user?.role==="ADMIN";
  const metrics=admin ? [
    {label:"Comandas abertas",value:String(data?.openTabs??0),detail:"Abertas ou aguardando pagamento"},
    {label:"Vendas hoje",value:money(data?.salesToday??0),detail:"Vendas concluídas"},
    {label:"Pedidos hoje",value:String(data?.ordersToday??0),detail:"Vendas concluídas"},
    {label:"Ticket médio",value:money(data?.averageTicket??0),detail:"Média de hoje"},
  ] : [{label:"Comandas em andamento",value:String(data?.openTabs??0),detail:"Abertas ou aguardando pagamento"}];
  const total=data?.salesToday??0;
  const methods:PaymentMethod[]=["PIX","CREDIT_CARD","DEBIT_CARD","CASH"];

  return <div className={styles.dashboard}>
    <section className={styles.welcome}><div><h1>{greeting()}, {firstName}</h1><p>Movimento do estabelecimento, atualizado a partir das comandas e vendas.</p></div><div className={styles.welcomeActions}><Link className={styles.primaryAction} href="/comandas?new=1"><Plus size={20} /> Nova comanda</Link></div></section>
    {dashboard.isLoading&&<p className={styles.summaryNote}>Carregando movimento...</p>}
    {dashboard.isError&&<div className={styles.panel}><p className={styles.summaryNote} role="alert">Não foi possível carregar o dashboard: {dashboard.error.message}</p><button onClick={()=>dashboard.refetch()}>Tentar novamente</button></div>}
    {data&&<>
      <section className={styles.metricStrip} style={!admin?{gridTemplateColumns:"1fr"}:undefined} aria-label="Resumo de hoje">{metrics.map((metric)=><div className={styles.metric} key={metric.label}><span>{metric.label}</span><strong>{metric.value}</strong><small>{metric.detail}</small></div>)}</section>
      <div className={styles.mainGrid}>
        <section className={styles.panel}><div className={styles.panelHeader}><div><h2>Comandas recentes</h2><p>Atendimentos em andamento.</p></div><Link href="/comandas">Ver todas <ArrowUpRight size={16} /></Link></div><div className={styles.tabsList}>{data.recentTabs.length?data.recentTabs.map((tab)=><Link className={styles.tabRow} href={`/comandas/${tab.id}`} key={tab.id}><span className={styles.tabNumber}>{tabNumber(tab.number)}</span><span className={styles.tabTable}>{tab.tableNumber?`Mesa ${tab.tableNumber}`:"Balcão"}{tab.customerName?` · ${tab.customerName}`:""}</span><span className={styles.tabTime}>{new Date(tab.openedAt).toLocaleTimeString("pt-BR",{hour:"2-digit",minute:"2-digit"})}</span><strong>{money(tab.total)}</strong><span className={tab.status==="OPEN"?styles.statusOpen:styles.statusWaiting}>{tab.status==="OPEN"?"Aberta":"Pagamento"}</span></Link>):<p className={styles.summaryNote}>Nenhuma comanda em andamento.</p>}</div></section>
        <section className={styles.panel}><div className={styles.panelHeader}><div><h2>Estoque baixo</h2><p>Produtos que pedem reposição.</p></div>{admin&&<Link href="/estoque">Ver estoque <ArrowUpRight size={16} /></Link>}</div><div className={styles.stockList}>{data.lowStockProducts.length?data.lowStockProducts.map((item)=><div className={styles.stockRow} key={item.productId}><div className={styles.stockIcon}><PackageSearch size={18} /></div><div className={styles.stockInfo}><div><strong>{item.name}</strong><span>{item.quantity} em estoque</span></div><div className={styles.stockTrack}><span style={{width:`${item.minimumStock>0?Math.max(3,Math.min(100,item.quantity/item.minimumStock*100)):0}%`}} /></div></div></div>):<p className={styles.summaryNote}>Nenhum produto com estoque baixo.</p>}</div></section>
      </div>
      {admin&&<section className={styles.summary}><div className={styles.summaryIntro}><div className={styles.summaryIcon}><WalletCards size={22} /></div><div><h2>Resumo diário</h2><p>Valores de vendas concluídas por forma de pagamento.</p></div><div className={styles.total}><span>Total vendido</span><strong>{money(total)}</strong></div></div><div className={styles.paymentGrid}>{methods.map((method)=>{const value=data.paymentSummary[method]??0;const percent=total>0?Math.round(value/total*100):0;return <div className={styles.payment} key={method}><div><span>{paymentLabels[method]}</span><strong>{money(value)}</strong></div><div className={styles.paymentTrack}><span style={{width:`${percent}%`}} /></div><small>{percent}% do total</small></div>;})}</div>{total===0&&<p className={styles.summaryNote}>Ainda não há vendas concluídas hoje.</p>}</section>}
    </>}
  </div>;
}
