"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useRef, useState } from "react";
import { money } from "@/features/catalog/catalog-api";
import { financeApi } from "@/features/finance/finance-api";
import { settingsApi } from "@/features/settings/settings-api";
import { operationsApi, type ClosedSale, type PaymentMethod, type Tab, type Tender } from "./operations-api";
import styles from "./operations.module.css";

const methods: { value: PaymentMethod; label: string }[] = [
  { value: "CASH", label: "Dinheiro" }, { value: "PIX", label: "Pix" },
  { value: "DEBIT_CARD", label: "Débito" }, { value: "CREDIT_CARD", label: "Crédito" }, { value: "OTHER", label: "Outro" },
];
const cents = (value: string) => Math.round(Number(value.replace(",", ".")) * 100);
const price = (value: number) => (value / 100).toFixed(2);

export function CloseTabPanel({ tab, onClosed }: { tab: Tab; onClosed: (sale: ClosedSale) => void }) {
  const client = useQueryClient();
  const cash = useQuery({ queryKey: ["cash-register"], queryFn: financeApi.currentCash });
  const settings = useQuery({ queryKey: ["tenant-settings"], queryFn: settingsApi.get });
  const [rows, setRows] = useState<{ method: PaymentMethod; amount: string; received: string }[]>([{ method: "PIX", amount: tab.total.toFixed(2), received: "" }]);
  const [confirm, setConfirm] = useState(false);
  const key = useRef<string | null>(null);
  const target = Math.round(tab.total * 100);
  const allocated = rows.reduce((sum, row) => sum + (Number.isFinite(cents(row.amount)) ? cents(row.amount) : 0), 0);
  const remaining = target - allocated;
  const valid = (target === 0 ? rows.length === 0 : rows.length > 0) && remaining === 0 && rows.every((row) => Number.isFinite(cents(row.amount)) && cents(row.amount) > 0 && (row.method !== "CASH" || (row.received !== "" && Number.isFinite(cents(row.received)) && cents(row.received) >= cents(row.amount))));
  const change = rows.reduce((sum, row) => sum + (row.method === "CASH" && row.received ? Math.max(0, cents(row.received) - cents(row.amount)) : 0), 0);
  const hasCashPayment = rows.some((row) => row.method === "CASH");
  const canCloseWithoutCash = settings.data?.requireOpenCash === false && !hasCashPayment;
  const cashReady = Boolean(cash.data) || canCloseWithoutCash;
  const update = (index: number, patch: Partial<(typeof rows)[number]>) => { setRows((value) => value.map((row, position) => position === index ? { ...row, ...patch } : row)); key.current = null; setConfirm(false); };
  const close = useMutation({
    mutationFn: () => {
      if (!key.current) key.current = crypto.randomUUID();
      const payments: Tender[] = rows.map((row) => ({ method: row.method, amount: cents(row.amount) / 100, ...(row.method === "CASH" ? { receivedAmount: cents(row.received) / 100 } : {}) }));
      return operationsApi.closeTab(tab.id, payments, key.current);
    },
    onSuccess: (sale) => { for (const queryKey of [["tab", tab.id], ["tabs"], ["tables"], ["cash-register"], ["cash-history"], ["inventory"], ["dashboard"], ["sales"], ["reports"]]) client.invalidateQueries({ queryKey }); onClosed(sale); },
  });
  return <section className={styles.checkout}><div className={styles.sectionHeading}><h2>Fechamento</h2><strong>{money(tab.total)}</strong></div>
    {cash.isLoading && <p className={styles.feedback}>Conferindo caixa...</p>}
    {settings.isLoading && <p className={styles.feedback}>Conferindo configurações...</p>}
    {settings.isError && <p className={styles.error} role="alert">Não foi possível conferir as regras do caixa. <button type="button" onClick={() => settings.refetch()}>Tentar novamente</button></p>}
    {!cash.isLoading && !cash.data && !cash.isError && settings.data && !canCloseWithoutCash && <p className={styles.error} role="alert">Abra o caixa antes de fechar {hasCashPayment ? "com pagamento em dinheiro" : "a comanda"}.</p>}
    {cash.isError && !canCloseWithoutCash && <p className={styles.error} role="alert">Não foi possível conferir o caixa. <button type="button" onClick={() => cash.refetch()}>Tentar novamente</button></p>}
    {rows.map((row, index) => <div className={styles.paymentRow} key={index}>
      <label className={styles.field}><span>Forma</span><select value={row.method} onChange={(event) => update(index, { method: event.target.value as PaymentMethod, received: "" })}>{methods.map((method) => <option key={method.value} value={method.value}>{method.label}</option>)}</select></label>
      <label className={styles.field}><span>Valor aplicado</span><input required type="number" min="0.01" step="0.01" value={row.amount} onChange={(event) => update(index, { amount: event.target.value })} /></label>
      {row.method === "CASH" && <label className={styles.field}><span>Valor recebido</span><input required type="number" min="0.01" step="0.01" value={row.received} onChange={(event) => update(index, { received: event.target.value })} /></label>}
      <button className={styles.paymentRemove} type="button" onClick={() => { setRows((value) => value.filter((_, position) => position !== index)); key.current = null; setConfirm(false); }}>Remover</button>
    </div>)}
    <button className={styles.secondary} type="button" onClick={() => { setRows((value) => [...value, { method: "PIX", amount: price(Math.max(0, remaining)), received: "" }]); key.current = null; setConfirm(false); }}>Adicionar forma de pagamento</button>
    <div className={styles.totals}><div><span>Aplicado</span><strong>{money(allocated / 100)}</strong></div><div><span>{remaining >= 0 ? "Falta" : "Excesso"}</span><strong>{money(Math.abs(remaining) / 100)}</strong></div>{change > 0 && <div><span>Troco</span><strong>{money(change / 100)}</strong></div>}</div>
    {!valid && <p className={styles.feedback}>A soma dos pagamentos deve corresponder exatamente ao total. Para dinheiro, informe o valor recebido.</p>}
    {!confirm ? <button className={styles.primary} type="button" disabled={!valid || !cashReady || settings.isLoading || settings.isError || close.isPending} onClick={() => setConfirm(true)}>Revisar fechamento</button> : <div className={styles.subform}><p>Confirmar venda de {money(tab.total)}? Esta ação baixa o estoque, registra os pagamentos e libera a mesa.</p><div className={styles.inlineActions}><button type="button" onClick={() => setConfirm(false)}>Voltar</button><button className={styles.primary} type="button" disabled={close.isPending || !cashReady || settings.isError} onClick={() => close.mutate()}>{close.isPending ? "Fechando..." : "Confirmar e fechar"}</button></div></div>}
    {close.isError && <p className={styles.error} role="alert">{close.error.message} Se houve falha de conexão, tente novamente sem alterar os pagamentos.</p>}
  </section>;
}
