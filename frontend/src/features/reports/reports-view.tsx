"use client";

import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { AdminCatalogGuard } from "@/features/catalog/admin-catalog-guard";
import { money } from "@/features/catalog/catalog-api";
import { paymentLabels } from "@/features/sales/sales-api";
import type { PaymentMethod } from "@/features/operations/operations-api";
import { localDay, reportsApi, shiftDay } from "./reports-api";
import styles from "@/features/operations/operations.module.css";
import own from "./reports.module.css";

type Period="today"|"week"|"month"|"custom";

export function ReportsView() {
  const today=localDay();
  const [period,setPeriod]=useState<Period>("week");
  const [from,setFrom]=useState(shiftDay(today,-6));
  const [to,setTo]=useState(today);
  const preset=(value:Period)=>{setPeriod(value);if(value==="today")setFrom(today);if(value==="week")setFrom(shiftDay(today,-6));if(value==="month")setFrom(shiftDay(today,-29));if(value!=="custom")setTo(today);};
  const params=new URLSearchParams({from,to});
  const enabled=Boolean(from&&to&&from<=to);
  const summary=useQuery({queryKey:["reports","summary",params.toString()],queryFn:()=>reportsApi.salesSummary(params),enabled});
  const products=useQuery({queryKey:["reports","products",params.toString()],queryFn:()=>reportsApi.topProducts(params),enabled});
  const payments=useQuery({queryKey:["reports","payments",params.toString()],queryFn:()=>reportsApi.paymentMethods(params),enabled});
  const maxDay=Math.max(1,...(summary.data?.daily.map((day)=>day.revenue)??[]));
  const maxProduct=Math.max(1,...(products.data?.products.map((item)=>item.quantity)??[]));
  return <AdminCatalogGuard><div className={styles.page}>
    <header className={styles.heading}><div><h1>Relatórios</h1><p>Faturamento, produtos e formas de pagamento no período escolhido.</p></div></header>
    <section className={own.periodPanel}><div className={own.presets}>{([["today","Hoje"],["week","7 dias"],["month","30 dias"],["custom","Personalizado"]] as const).map(([value,label])=><button className={period===value?own.activePreset:own.preset} key={value} onClick={()=>preset(value)}>{label}</button>)}</div><div className={own.dateFields}><label className={styles.field}><span>De</span><input type="date" value={from} onChange={(event)=>{setFrom(event.target.value);setPeriod("custom");}} /></label><label className={styles.field}><span>Até</span><input type="date" value={to} onChange={(event)=>{setTo(event.target.value);setPeriod("custom");}} /></label></div>{from>to&&<p className={styles.error} role="alert">A data inicial deve ser anterior à final.</p>}</section>
    {(summary.isError||products.isError||payments.isError)&&<p className={styles.error} role="alert">Não foi possível carregar todos os relatórios. {summary.error?.message||products.error?.message||payments.error?.message}</p>}
    {(summary.isLoading||products.isLoading||payments.isLoading)&&<p className={styles.feedback}>Calculando relatórios...</p>}
    {summary.data&&<><section className={own.summaryBand} aria-label="Resumo do período"><div><span>Faturamento</span><strong>{money(summary.data.revenue)}</strong></div><div><span>Vendas</span><strong>{summary.data.orders}</strong></div><div><span>Ticket médio</span><strong>{money(summary.data.averageTicket)}</strong></div></section><section className={own.panel}><div className={own.panelHead}><h2>Vendas por dia</h2><span>{summary.data.from} a {summary.data.to}</span></div><div className={own.dailyList}>{summary.data.daily.map((day)=><div className={own.dailyRow} key={day.date}><time dateTime={day.date}>{new Date(`${day.date}T12:00:00Z`).toLocaleDateString("pt-BR",{day:"2-digit",month:"short",timeZone:"UTC"})}</time><div className={own.track}><span style={{width:`${day.revenue/maxDay*100}%`}} /></div><strong>{money(day.revenue)}</strong><small>{day.orders} venda{day.orders===1?"":"s"}</small></div>)}</div></section></>}
    <div className={own.reportGrid}>
      <section className={own.panel}><div className={own.panelHead}><h2>Produtos mais vendidos</h2><span>Por quantidade</span></div>{products.data?.products.length?<div className={own.rankedList}>{products.data.products.map((item,index)=><div className={own.rankRow} key={item.productId}><span className={own.rank}>{index+1}</span><div><strong>{item.name}</strong><div className={own.track}><span style={{width:`${item.quantity/maxProduct*100}%`}} /></div><small>{money(item.revenue)} antes dos descontos da venda</small></div><b>{item.quantity}</b></div>)}</div>:products.data&&<p className={own.empty}>Nenhum produto vendido neste período.</p>}</section>
      <section className={own.panel}><div className={own.panelHead}><h2>Formas de pagamento</h2><span>Participação no total</span></div>{payments.data?.methods.length?<div className={own.methodList}>{payments.data.methods.map((item)=><div className={own.methodRow} key={item.method}><div><strong>{paymentLabels[item.method as PaymentMethod]||item.method}</strong><span>{money(item.amount)} · {item.percentage}%</span></div><div className={own.track}><span style={{width:`${item.percentage}%`}} /></div></div>)}</div>:payments.data&&<p className={own.empty}>Nenhum pagamento registrado neste período.</p>}</section>
    </div>
  </div></AdminCatalogGuard>;
}
