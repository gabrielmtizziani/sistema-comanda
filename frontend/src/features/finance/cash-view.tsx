"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Fragment, useState } from "react";
import { useAuth } from "@/features/auth/auth-context";
import { money } from "@/features/catalog/catalog-api";
import { financeApi, type CashPaymentSummary, type CashRegister } from "./finance-api";
import styles from "@/features/operations/operations.module.css";

const decimal = (value: string) => Number(value.replace(",", "."));
const movementLabel: Record<string, string> = { OPENING: "Abertura", SALE: "Venda", REFUND: "Estorno", SUPPLY: "Suprimento", WITHDRAWAL: "Sangria" };
const paymentMethods = [
  { key: "CASH", label: "Dinheiro" },
  { key: "PIX", label: "Pix" },
  { key: "DEBIT_CARD", label: "Débito" },
  { key: "CREDIT_CARD", label: "Crédito" },
  { key: "OTHER", label: "Outros" },
] as const;

const paymentLabel = (method: string) => paymentMethods.find((item) => item.key === method)?.label ?? method;

function PaymentBreakdown({ summary }: { summary: CashPaymentSummary }) {
  return <div className={styles.cashBreakdown}>
    <div className={styles.tableWrap}><table className={styles.table}>
      <thead><tr><th>Forma</th><th>Vendas</th><th>Estornos</th><th>Líquido</th></tr></thead>
      <tbody>{summary.methods.map((line) => <tr key={line.method}><th scope="row">{paymentLabel(line.method)}</th><td>{money(line.sales)}</td><td>{money(line.refunds)}</td><td><strong>{money(line.net)}</strong></td></tr>)}</tbody>
      <tfoot><tr><th scope="row">Total</th><td>{money(summary.sales)}</td><td>{money(summary.refunds)}</td><td><strong>{money(summary.net)}</strong></td></tr></tfoot>
    </table></div>
    <p className={styles.cashExplanation}>Valores registrados neste caixa. Confira Pix e cartões nos respectivos extratos; só o dinheiro é contado na gaveta.</p>
  </div>;
}

export function CashView() {
  const { user } = useAuth();
  const client = useQueryClient();
  const [historyPage, setHistoryPage] = useState(0);
  const [selectedHistoryId, setSelectedHistoryId] = useState<string | null>(null);
  const current = useQuery({ queryKey: ["cash-register"], queryFn: financeApi.currentCash, refetchOnMount: "always", refetchOnWindowFocus: true });
  const history = useQuery({ queryKey: ["cash-history", historyPage], queryFn: () => financeApi.cashHistory(historyPage) });
  const historyDetail = useQuery({ queryKey: ["cash-history-detail", selectedHistoryId], queryFn: () => financeApi.cashHistoryDetail(selectedHistoryId!), enabled: selectedHistoryId !== null });
  const [amount, setAmount] = useState("");
  const [reason, setReason] = useState("");
  const [mode, setMode] = useState<"supply" | "withdrawal">("supply");
  const [counted, setCounted] = useState("");
  const [confirmClose, setConfirmClose] = useState(false);
  const [lastClosed, setLastClosed] = useState<CashRegister | null>(null);
  const refresh = () => { client.invalidateQueries({ queryKey: ["cash-register"] }); client.invalidateQueries({ queryKey: ["cash-history"] }); };
  const open = useMutation({ mutationFn: () => financeApi.openCash(decimal(amount)), onSuccess: () => { setAmount(""); refresh(); } });
  const move = useMutation({ mutationFn: () => financeApi.cashMove(mode, decimal(amount), reason.trim()), onSuccess: () => { setAmount(""); setReason(""); refresh(); } });
  const close = useMutation({ mutationFn: () => financeApi.closeCash(decimal(counted)), onSuccess: (result) => { setLastClosed(result); setConfirmClose(false); setCounted(""); refresh(); } });
  const register = current.data;
  const summary = register?.paymentSummary;
  return <div className={styles.page}>
    <header className={styles.heading}><div><h1>Caixa</h1><p>Controle o dinheiro em caixa e acompanhe todas as formas de pagamento.</p></div><span className={register ? styles.ok : styles.neutral}>{register ? "Caixa aberto" : "Caixa fechado"}</span></header>
    {current.isLoading && <p className={styles.feedback}>Carregando caixa...</p>}{current.isError && <p className={styles.error}>{current.error.message}</p>}
    {lastClosed && <section className={styles.panel} aria-label="Resumo do último fechamento"><p className={styles.note} role="status">Caixa fechado. Dinheiro esperado: {money(lastClosed.expectedAmount)} · Contado: {money(lastClosed.countedAmount ?? 0)} · Diferença: {money(lastClosed.differenceAmount ?? 0)}.</p>{lastClosed.paymentSummary && <PaymentBreakdown summary={lastClosed.paymentSummary} />}</section>}
    {!current.isLoading && !register && <section className={styles.panel}><h2>Abrir caixa</h2><p className={styles.feedback}>Informe o valor inicial em dinheiro. Um caixa aberto é necessário para fechar comandas.</p><form onSubmit={(event) => { event.preventDefault(); if (decimal(amount) >= 0) open.mutate(); }}><div className={styles.fields}><label className={styles.field}><span>Valor inicial</span><input required type="number" min="0" step="0.01" value={amount} onChange={(event) => setAmount(event.target.value)} /></label></div>{open.isError && <p className={styles.error} role="alert">{open.error.message}</p>}<div className={styles.formActions}><button className={styles.primary} disabled={open.isPending || amount === "" || decimal(amount) < 0}>Abrir caixa</button></div></form></section>}
    {register && <>
      <section className={styles.panel}><div className={styles.sectionHeading}><h2>Caixa atual</h2><span>Aberto em {new Date(register.openedAt).toLocaleString("pt-BR")}</span></div><div className={styles.cashMetrics}><div><small>Vendas líquidas neste caixa</small><strong>{money(summary?.net ?? 0)}</strong></div><div><small>Dinheiro físico esperado</small><strong>{money(register.expectedAmount)}</strong></div></div><p className={styles.cashExplanation}>O dinheiro esperado inclui a abertura, as vendas em espécie, suprimentos e sangrias. Pix e cartões não aumentam o dinheiro físico.</p><div className={styles.cashPaymentGrid} aria-label="Vendas líquidas por forma de pagamento">{paymentMethods.map((method) => <div key={method.key}><span>{method.label}</span><strong>{money(summary?.methods.find((line) => line.method === method.key)?.net ?? 0)}</strong></div>)}</div></section>
      {user?.role === "ADMIN" && <section className={styles.panel}><h2>Movimentar dinheiro</h2><form onSubmit={(event) => { event.preventDefault(); if (reason.trim() && decimal(amount) > 0) move.mutate(); }}><div className={styles.fields}><label className={styles.field}><span>Tipo</span><select value={mode} onChange={(event) => setMode(event.target.value as "supply" | "withdrawal")}><option value="supply">Suprimento</option><option value="withdrawal">Sangria</option></select></label><label className={styles.field}><span>Valor</span><input required type="number" min="0.01" step="0.01" value={amount} onChange={(event) => setAmount(event.target.value)} /></label><label className={`${styles.field} ${styles.full}`}><span>Motivo</span><input required maxLength={500} value={reason} onChange={(event) => setReason(event.target.value)} /></label></div>{move.isError && <p className={styles.error} role="alert">{move.error.message}</p>}{move.isSuccess && <p className={styles.note} role="status">Movimentação registrada.</p>}<div className={styles.formActions}><button className={styles.primary} disabled={move.isPending || !reason.trim() || !(decimal(amount) > 0)}>Registrar {mode === "supply" ? "suprimento" : "sangria"}</button></div></form></section>}
      <section className={styles.panel}><div className={styles.sectionHeading}><h2>Fechar caixa</h2><button className={styles.secondary} type="button" onClick={() => setConfirmClose(!confirmClose)}>{confirmClose ? "Cancelar" : "Conferir e fechar"}</button></div>{confirmClose && <form onSubmit={(event) => { event.preventDefault(); if (decimal(counted) >= 0) close.mutate(); }}><p className={styles.feedback}>Confira as vendas e estornos por forma de pagamento antes de fechar.</p>{summary && <PaymentBreakdown summary={summary} />}<p className={styles.cashExplanation}>Dinheiro físico esperado: <strong>{money(register.expectedAmount)}</strong>. Conte o valor na gaveta; a diferença ficará registrada.</p><div className={styles.fields}><label className={styles.field}><span>Dinheiro contado</span><input required type="number" min="0" step="0.01" value={counted} onChange={(event) => setCounted(event.target.value)} /></label></div>{close.isError && <p className={styles.error} role="alert">{close.error.message}</p>}<div className={styles.formActions}><button className={styles.primary} disabled={close.isPending || counted === "" || decimal(counted) < 0}>Confirmar fechamento</button></div></form>}</section>
      <section><h2>Movimentações do caixa atual</h2><div className={styles.tableWrap}><table className={styles.table}><thead><tr><th>Quando</th><th>Tipo</th><th>Forma</th><th>Valor</th><th>Detalhe</th></tr></thead><tbody>{register.movements.map((item) => <tr key={item.id}><td>{new Date(item.createdAt).toLocaleString("pt-BR")}</td><td>{movementLabel[item.type] || item.type}</td><td>{paymentMethods.find((method) => method.key === item.paymentMethod)?.label ?? item.paymentMethod ?? "—"}</td><td>{money(item.type === "REFUND" || item.type === "WITHDRAWAL" ? -item.amount : item.amount)}</td><td>{item.reason || (item.saleId ? "Venda" : "—")}</td></tr>)}</tbody></table></div></section>
    </>}
    <section><h2>Caixas anteriores</h2>
      {history.isError && <p className={styles.error} role="alert">{history.error.message}</p>}
      {history.data && <>
        <div className={styles.tableWrap}><table className={styles.table}>
          <thead><tr><th>Abertura</th><th>Fechamento</th><th>Dinheiro esperado</th><th>Contado</th><th>Diferença</th><th>Resumo</th></tr></thead>
          <tbody>{history.data.content.map((item) => <Fragment key={item.id}>
            <tr><td>{new Date(item.openedAt).toLocaleString("pt-BR")}</td><td>{item.closedAt ? new Date(item.closedAt).toLocaleString("pt-BR") : "—"}</td><td>{money(item.expectedAmount)}</td><td>{money(item.countedAmount ?? 0)}</td><td>{money(item.differenceAmount ?? 0)}</td><td><button className={styles.secondary} type="button" aria-expanded={selectedHistoryId === item.id} aria-controls={selectedHistoryId === item.id ? `cash-summary-${item.id}` : undefined} onClick={() => setSelectedHistoryId(selectedHistoryId === item.id ? null : item.id)}>{selectedHistoryId === item.id ? "Ocultar" : "Ver resumo"}</button></td></tr>
            {selectedHistoryId === item.id && <tr className={styles.cashHistoryDetailRow}><td colSpan={6}><div className={styles.cashHistoryDetail} id={`cash-summary-${item.id}`}>
              <h3>Resumo do caixa fechado em {item.closedAt ? new Date(item.closedAt).toLocaleString("pt-BR") : "—"}</h3>
              {historyDetail.isLoading && <p className={styles.feedback}>Carregando resumo...</p>}
              {historyDetail.isError && <p className={styles.error} role="alert">Não foi possível carregar o resumo. {historyDetail.error.message} <button type="button" onClick={() => historyDetail.refetch()}>Tentar novamente</button></p>}
              {historyDetail.data?.id === item.id && <><div className={styles.cashMetrics}><div><small>Dinheiro esperado</small><strong>{money(historyDetail.data.expectedAmount)}</strong></div><div><small>Dinheiro contado</small><strong>{money(historyDetail.data.countedAmount ?? 0)}</strong></div><div><small>Diferença física</small><strong>{money(historyDetail.data.differenceAmount ?? 0)}</strong></div></div>{historyDetail.data.paymentSummary && <PaymentBreakdown summary={historyDetail.data.paymentSummary} />}</>}
            </div></td></tr>}
          </Fragment>)}</tbody>
        </table>{history.data.totalElements === 0 && <p className={styles.feedback}>Nenhum caixa fechado ainda.</p>}</div>
        {history.data.totalPages > 1 && <nav className={styles.formActions} aria-label="Páginas do histórico de caixa"><button className={styles.secondary} disabled={historyPage === 0} onClick={() => { setSelectedHistoryId(null); setHistoryPage(historyPage - 1); }}>Anterior</button><span>Página {historyPage + 1} de {history.data.totalPages}</span><button className={styles.secondary} disabled={historyPage + 1 >= history.data.totalPages} onClick={() => { setSelectedHistoryId(null); setHistoryPage(historyPage + 1); }}>Próxima</button></nav>}
      </>}
    </section>
  </div>;
}
