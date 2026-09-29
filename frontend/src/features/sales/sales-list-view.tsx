"use client";

import { useQuery } from "@tanstack/react-query";
import { ArrowRight, Search } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { AdminCatalogGuard } from "@/features/catalog/admin-catalog-guard";
import { money } from "@/features/catalog/catalog-api";
import { localDay, shiftDay } from "@/features/reports/reports-api";
import { paymentLabels, saleNumber, salesApi } from "./sales-api";
import styles from "@/features/operations/operations.module.css";
import own from "./sales.module.css";

type Period = "today" | "yesterday" | "week" | "month" | "custom";

export function SalesListView() {
  const today=localDay();
  const [period,setPeriod]=useState<Period>("today");
  const [from,setFrom]=useState(today);
  const [to,setTo]=useState(today);
  const [search,setSearch]=useState("");
  const [method,setMethod]=useState("");
  const [status,setStatus]=useState("");
  const [page,setPage]=useState(0);
  const setPreset=(value:Period) => {
    setPeriod(value); setPage(0);
    if (value==="today") { setFrom(today); setTo(today); }
    if (value==="yesterday") { setFrom(shiftDay(today,-1)); setTo(shiftDay(today,-1)); }
    if (value==="week") { setFrom(shiftDay(today,-6)); setTo(today); }
    if (value==="month") { setFrom(shiftDay(today,-29)); setTo(today); }
  };
  const params=new URLSearchParams({ from,to,page:String(page),size:"20" });
  if (search.trim()) params.set("search",search.trim());
  if (method) params.set("method",method);
  if (status) params.set("status",status);
  const sales=useQuery({ queryKey:["sales",params.toString()],queryFn:()=>salesApi.list(params),enabled:Boolean(from&&to&&from<=to) });

  return <AdminCatalogGuard><div className={styles.page}>
    <header className={styles.heading}><div><h1>Vendas</h1><p>Encontre uma venda, confira os pagamentos e abra o comprovante.</p></div></header>
    <section className={own.filterPanel} aria-label="Filtros de vendas">
      <div className={own.presets}>{([ ["today","Hoje"],["yesterday","Ontem"],["week","7 dias"],["month","30 dias"],["custom","Personalizado"] ] as const).map(([value,label]) => <button className={period===value?own.presetActive:own.preset} key={value} onClick={()=>setPreset(value)}>{label}</button>)}</div>
      <div className={own.filterGrid}>
        <label className={styles.field}><span>De</span><input type="date" value={from} onChange={(event)=>{setFrom(event.target.value);setPeriod("custom");setPage(0);}} /></label>
        <label className={styles.field}><span>Até</span><input type="date" value={to} onChange={(event)=>{setTo(event.target.value);setPeriod("custom");setPage(0);}} /></label>
        <label className={styles.field}><span>Forma</span><select value={method} onChange={(event)=>{setMethod(event.target.value);setPage(0);}}><option value="">Todas</option>{Object.entries(paymentLabels).map(([value,label])=><option key={value} value={value}>{label}</option>)}</select></label>
        <label className={styles.field}><span>Estado</span><select value={status} onChange={(event)=>{setStatus(event.target.value);setPage(0);}}><option value="">Todas</option><option value="COMPLETED">Concluídas</option><option value="CANCELLED">Canceladas</option></select></label>
        <label className={`${styles.field} ${own.searchField}`}><span>Buscar</span><span className={styles.search}><Search size={17} /><input value={search} onChange={(event)=>{setSearch(event.target.value);setPage(0);}} placeholder="Venda, comanda, cliente ou funcionário" /></span></label>
      </div>
      {from>to && <p className={styles.error} role="alert">A data inicial deve ser anterior à final.</p>}
    </section>
    {sales.isLoading && <p className={styles.feedback}>Carregando vendas...</p>}
    {sales.isError && <div className={styles.empty}><h2>Não foi possível carregar vendas</h2><p>{sales.error.message}</p><button className={styles.secondary} onClick={()=>sales.refetch()}>Tentar novamente</button></div>}
    {sales.data && <><div className={styles.tableWrap}><table className={styles.table}><thead><tr><th>Venda</th><th>Contexto</th><th>Pagamento</th><th>Responsável</th><th>Valor</th><th>Estado</th><th></th></tr></thead><tbody>{sales.data.content.map((sale)=><tr key={sale.id}><td><strong>{saleNumber(sale.number)}</strong><small>{new Date(sale.createdAt).toLocaleString("pt-BR")}</small></td><td>{sale.tableNumber?`Mesa ${sale.tableNumber}`:"Balcão"}<small>Comanda #{sale.tabNumber} · {sale.customerName||"Sem cliente"}</small></td><td>{sale.paymentMethods.map((value)=>paymentLabels[value]).join(" + ")||"—"}</td><td>{sale.createdByName}</td><td className={styles.amount}><strong>{money(sale.total)}</strong></td><td><span className={sale.status==="COMPLETED"?styles.ok:styles.neutral}>{sale.status==="COMPLETED"?"Concluída":"Cancelada"}</span></td><td><Link className={own.rowLink} href={`/vendas/${sale.id}`} aria-label={`Detalhes da venda ${saleNumber(sale.number)}`}><ArrowRight size={19} /></Link></td></tr>)}</tbody></table>{sales.data.content.length===0 && <p className={styles.feedback}>Nenhuma venda encontrada neste período.</p>}</div><div className={styles.pagination}><span>{sales.data.totalElements} venda{sales.data.totalElements===1?"":"s"}</span><div><button className={styles.secondary} disabled={page===0} onClick={()=>setPage(page-1)}>Anterior</button><button className={styles.secondary} disabled={page+1>=sales.data.totalPages} onClick={()=>setPage(page+1)}>Próxima</button></div></div></>}
  </div></AdminCatalogGuard>;
}
