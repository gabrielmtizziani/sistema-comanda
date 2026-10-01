"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ArrowLeft, Printer } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { useAuth } from "@/features/auth/auth-context";
import { money } from "@/features/catalog/catalog-api";
import { paymentLabels, saleNumber, salesApi } from "./sales-api";
import styles from "@/features/operations/operations.module.css";
import own from "./sales.module.css";

export function SaleDetailView({ id }: { id: string }) {
  const { user }=useAuth();
  const client=useQueryClient();
  const sale=useQuery({queryKey:["sale",id],queryFn:()=>salesApi.detail(id)});
  const [cancelOpen,setCancelOpen]=useState(false);
  const [reason,setReason]=useState("");
  const cancel=useMutation({mutationFn:()=>salesApi.cancel(id,reason.trim()),onSuccess:(updated)=>{
    client.setQueryData(["sale",id],updated);
    for (const key of ["sales","dashboard","reports","inventory","inventory-movements","cash-register","cash-history"])
      client.invalidateQueries({queryKey:[key]});
    setCancelOpen(false);setReason("");
  }});
  if (sale.isLoading) return <p className={styles.feedback}>Carregando venda...</p>;
  if (sale.isError || !sale.data) return <div className={styles.empty}><h1>Venda indisponível</h1><p>{sale.error?.message??"Venda não encontrada."}</p><Link href="/dashboard">Voltar</Link></div>;
  const data=sale.data;
  const change=data.payments.reduce((sum,payment)=>sum+payment.changeAmount,0);
  return <div className={own.detailPage}>
    <div className={own.actionBar}><Link className={styles.back} href={user?.role==="ADMIN"?"/vendas":`/comandas/${data.tabId}`}><ArrowLeft size={17} /> {user?.role==="ADMIN"?"Todas as vendas":"Voltar à comanda"}</Link><Link className={styles.secondary} href={`/vendas/${id}/print`} target="_blank" rel="noopener noreferrer"><Printer size={18} /> Imprimir comprovante</Link></div>
    <article className={own.receipt} data-receipt>
      <header className={own.receiptHeader}><div><span className={own.brand}>GoUp Comandas</span><p>Comprovante operacional · não fiscal</p></div><div className={own.receiptNumber}><span>Venda</span><h1>{saleNumber(data.number)}</h1><time dateTime={data.createdAt}>{new Date(data.createdAt).toLocaleString("pt-BR")}</time></div></header>
      {data.status==="CANCELLED" && <div className={own.cancelledBanner}><strong>Venda cancelada</strong><span>{data.cancelReason} · {data.cancelledAt&&new Date(data.cancelledAt).toLocaleString("pt-BR")}</span></div>}
      <div className={own.contextRow}><div><span>Comanda</span><strong>#{String(data.tabNumber).padStart(6,"0")}</strong></div><div><span>Atendimento</span><strong>{data.tableNumber?`Mesa ${data.tableNumber}`:"Balcão"}</strong></div><div><span>Cliente</span><strong>{data.customerName||"Não informado"}</strong></div><div><span>Responsável</span><strong>{data.createdByName}</strong></div></div>
      <section className={own.receiptSection}><h2>Itens</h2><div className={own.receiptTable}><div className={own.receiptTableHead}><span>Descrição</span><span>Qtd.</span><span>Unitário</span><span>Subtotal</span></div>{data.items.map((item,index)=><div className={own.receiptTableRow} key={`${item.productId}-${index}`}><strong>{item.productName}</strong><span>{item.quantity}</span><span>{money(item.unitPrice)}</span><strong>{money(item.subtotal)}</strong></div>)}</div></section>
      <section className={own.receiptBottom}><div><h2>Pagamentos</h2><div className={own.paymentList}>{data.payments.length?data.payments.map((payment,index)=><div key={index}><span>{paymentLabels[payment.method]}</span><strong>{money(payment.amount)}</strong>{payment.method==="CASH"&&payment.receivedAmount!=null&&<small>Recebido: {money(payment.receivedAmount)}</small>}</div>):<p>Sem pagamento: venda integralmente descontada.</p>}</div>{change>0&&<div className={own.change}><span>Troco devolvido</span><strong>{money(change)}</strong></div>}</div><div className={own.receiptTotals}><div><span>Subtotal</span><strong>{money(data.subtotal)}</strong></div><div><span>Desconto</span><strong>− {money(data.discountAmount)}</strong></div><div className={own.grandTotal}><span>Total da venda</span><strong>{money(data.total)}</strong></div></div></section>
      <footer className={own.receiptFooter}>Este documento é um comprovante operacional não fiscal. Não substitui documento fiscal.</footer>
    </article>
    {user?.role==="ADMIN"&&data.status==="COMPLETED"&&<section className={own.cancelSection}><div><h2>Cancelar venda</h2><p>O cancelamento restaura o estoque e registra os estornos no caixa. A venda permanece no histórico.</p></div><button className={own.dangerButton} onClick={()=>setCancelOpen((value)=>!value)}>{cancelOpen?"Voltar":"Cancelar venda"}</button>{cancelOpen&&<form onSubmit={(event)=>{event.preventDefault();if(reason.trim())cancel.mutate();}}><label className={styles.field}><span>Motivo obrigatório</span><input required maxLength={500} value={reason} onChange={(event)=>setReason(event.target.value)} placeholder="Por que esta venda será cancelada?" /></label><p>É necessário um caixa aberto. O sistema registra o estorno, mas Pix e cartão devem ser devolvidos ao cliente fora do sistema antes de confirmar.</p>{cancel.isError&&<p className={styles.error} role="alert">{cancel.error.message}</p>}<button className={own.dangerButton} disabled={cancel.isPending||!reason.trim()}>{cancel.isPending?"Cancelando...":"Confirmar cancelamento"}</button></form>}</section>}
  </div>;
}
