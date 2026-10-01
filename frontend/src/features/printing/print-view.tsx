"use client";
/* eslint-disable @next/next/no-img-element -- Business logos use customer-managed URLs and must print directly. */

import { useQuery } from "@tanstack/react-query";
import { ArrowLeft, Printer } from "lucide-react";
import Link from "next/link";
import { money } from "@/features/catalog/catalog-api";
import { operationsApi, tabNumber } from "@/features/operations/operations-api";
import { paymentLabels, saleNumber, salesApi } from "@/features/sales/sales-api";
import { settingsApi } from "@/features/settings/settings-api";
import styles from "./print.module.css";

type PrintProps = { kind: "tab"; id: string; mode: "order" | "partial" } | { kind: "sale"; id: string };

export function PrintView(props: PrintProps) {
  const settings = useQuery({ queryKey: ["tenant-settings"], queryFn: settingsApi.get });
  const tab = useQuery({ queryKey: ["tab", props.id], queryFn: () => operationsApi.tab(props.id), enabled: props.kind === "tab" });
  const sale = useQuery({ queryKey: ["sale", props.id], queryFn: () => salesApi.detail(props.id), enabled: props.kind === "sale" });
  const record = props.kind === "tab" ? tab : sale;
  const backPath = props.kind === "tab" ? `/comandas/${props.id}` : `/vendas/${props.id}`;

  if (settings.isLoading || record.isLoading || !settings.data && !settings.isError || !record.data && !record.isError) {
    return <main className={styles.state}>Preparando impressão...</main>;
  }
  if (settings.isError || record.isError || !settings.data || !record.data) {
    return <main className={styles.state} role="alert"><h1>Não foi possível preparar a impressão</h1><p>{settings.error?.message ?? record.error?.message ?? "Tente novamente."}</p><Link href={backPath}>Voltar</Link></main>;
  }

  const configuration = settings.data;
  const tabData = props.kind === "tab" ? tab.data : null;
  const saleData = props.kind === "sale" ? sale.data : null;
  const isPartial = props.kind === "tab" && props.mode === "partial";
  const title = saleData ? "Comprovante de venda" : isPartial ? "Pré-conta" : "Comanda";
  const number = saleData ? saleNumber(saleData.number) : tabNumber(tabData!.number);
  const date = saleData ? saleData.createdAt : tabData!.openedAt;
  const items = saleData
    ? saleData.items.map((item, index) => ({ id: `${item.productId}-${index}`, name: item.productName, quantity: item.quantity, unitPrice: item.unitPrice, subtotal: item.subtotal, notes: null as string | null }))
    : tabData!.items.filter((item) => item.status === "ACTIVE").map((item) => ({ id: item.id, name: item.productNameSnapshot, quantity: item.quantity, unitPrice: item.unitPrice, subtotal: item.subtotal, notes: item.notes }));
  const subtotal = saleData?.subtotal ?? tabData!.subtotal;
  const discount = saleData?.discountAmount ?? tabData!.discountAmount;
  const total = saleData?.total ?? tabData!.total;
  const change = saleData?.payments.reduce((sum, payment) => sum + payment.changeAmount, 0) ?? 0;

  return <main className={styles.page}>
    <nav className={styles.toolbar} aria-label="Ações de impressão"><Link href={backPath}><ArrowLeft size={17} /> Voltar</Link><button type="button" onClick={() => window.print()}><Printer size={17} /> Imprimir</button></nav>
    <article className={`${styles.ticket} ${configuration.printWidthMm === 58 ? styles.paper58 : styles.paper80}`}>
      <header className={styles.header}>
        {configuration.logoUrl && <img className={styles.logo} src={configuration.logoUrl} alt="" />}
        <strong className={styles.business}>{configuration.tradeName || configuration.name}</strong>
        {configuration.tradeName && configuration.tradeName !== configuration.name && <span>{configuration.name}</span>}
        {configuration.taxId && <span>CNPJ: {configuration.taxId}</span>}
        {configuration.address && <span>{configuration.address}</span>}
        {configuration.phone && <span>Tel.: {configuration.phone}</span>}
        <div className={styles.dashed} />
        <h1>{title}</h1>
        <strong>{number}</strong>
        <time dateTime={date}>{new Date(date).toLocaleString("pt-BR", { dateStyle: "short", timeStyle: "short" })}</time>
        <span>{saleData?.tableNumber || tabData?.tableNumber ? `Mesa ${saleData?.tableNumber ?? tabData?.tableNumber}` : "Balcão / sem mesa"}</span>
        {(saleData?.customerName || tabData?.customerName) && <span>Cliente: {saleData?.customerName ?? tabData?.customerName}</span>}
      </header>

      <section className={styles.items} aria-label="Itens">
        {items.length ? items.map((item) => <div className={styles.item} key={item.id}><div><strong>{item.quantity} × {item.name}</strong><strong>{money(item.subtotal)}</strong></div><small>{money(item.unitPrice)} cada</small>{item.notes && <small>Obs.: {item.notes}</small>}</div>) : <p>Sem itens ativos.</p>}
      </section>

      <section className={styles.totals} aria-label="Totais"><div><span>Subtotal</span><strong>{money(subtotal)}</strong></div><div><span>Desconto</span><strong>− {money(discount)}</strong></div><div className={styles.grandTotal}><span>Total</span><strong>{money(total)}</strong></div></section>

      {saleData && <section className={styles.payments} aria-label="Pagamentos"><h2>Pagamentos</h2>{saleData.payments.map((payment, index) => <div key={index}><span>{paymentLabels[payment.method]}</span><strong>{money(payment.amount)}</strong></div>)}{change > 0 && <div><span>Troco</span><strong>{money(change)}</strong></div>}</section>}
      {saleData?.status === "CANCELLED" && <p className={styles.cancelled}>VENDA CANCELADA</p>}
      <footer className={styles.footer}>{isPartial ? "Pré-conta sujeita a alterações. " : ""}Documento operacional não fiscal. Não substitui documento fiscal.</footer>
    </article>
  </main>;
}
