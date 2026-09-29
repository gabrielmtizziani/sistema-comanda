"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { AdminCatalogGuard } from "@/features/catalog/admin-catalog-guard";
import { money } from "@/features/catalog/catalog-api";
import { financeApi } from "./finance-api";
import styles from "@/features/operations/operations.module.css";

const movementLabel: Record<string, string> = { ENTRY: "Entrada", SALE: "Venda", ADJUSTMENT: "Ajuste" };
const decimal = (value: string) => Number(value.replace(",", "."));

export function InventoryView() {
  const client = useQueryClient();
  const [lowStock, setLowStock] = useState(false);
  const [page, setPage] = useState(0);
  const [historyPage, setHistoryPage] = useState(0);
  const [productId, setProductId] = useState("");
  const [productName, setProductName] = useState("");
  const [mode, setMode] = useState<"entry" | "adjustment">("entry");
  const [quantity, setQuantity] = useState("");
  const [cost, setCost] = useState("");
  const [reason, setReason] = useState("");
  const stock = useQuery({ queryKey: ["inventory", lowStock, page], queryFn: () => financeApi.stock(lowStock, page) });
  const movements = useQuery({ queryKey: ["inventory-movements", productId, historyPage], queryFn: () => financeApi.stockMovements(productId || null, historyPage) });
  const save = useMutation({
    mutationFn: () => mode === "entry"
      ? financeApi.entry({ productId, quantity: decimal(quantity), cost: cost ? decimal(cost) : null, reason: reason.trim() })
      : financeApi.adjustment({ productId, newQuantity: decimal(quantity), reason: reason.trim() }),
    onSuccess: () => { client.invalidateQueries({ queryKey: ["inventory"] }); client.invalidateQueries({ queryKey: ["inventory-movements"] }); setQuantity(""); setCost(""); setReason(""); },
  });
  const valid = productId && reason.trim() && quantity !== "" && Number.isFinite(decimal(quantity)) && (mode === "entry" ? decimal(quantity) > 0 : decimal(quantity) >= 0) && (!cost || decimal(cost) >= 0);

  return <AdminCatalogGuard><div className={styles.page}>
    <header className={styles.heading}><div><h1>Estoque</h1><p>Entradas, ajustes e saldos dos produtos com controle de estoque.</p></div></header>
    <section className={styles.panel}><h2>Registrar movimentação</h2><form onSubmit={(event) => { event.preventDefault(); if (valid) save.mutate(); }}>
      <div className={styles.fields}>
        <label className={styles.field}><span>Operação</span><select value={mode} onChange={(event) => { setMode(event.target.value as "entry" | "adjustment"); setQuantity(""); }}><option value="entry">Entrada de estoque</option><option value="adjustment">Ajuste de saldo</option></select></label>
        <label className={styles.field}><span>Produto</span><select required value={productId} onChange={(event) => { setProductId(event.target.value); setProductName(stock.data?.content.find((item) => item.productId === event.target.value)?.productName ?? ""); setHistoryPage(0); }}><option value="">Selecione</option>{productId && !stock.data?.content.some((item) => item.productId === productId) && <option value={productId}>{productName}</option>}{stock.data?.content.map((item) => <option key={item.productId} value={item.productId}>{item.productName} · saldo {item.stockQuantity}</option>)}</select></label>
        <label className={styles.field}><span>{mode === "entry" ? "Quantidade de entrada" : "Novo saldo"}</span><input required type="number" min={mode === "entry" ? "0.001" : "0"} step="0.001" value={quantity} onChange={(event) => setQuantity(event.target.value)} /></label>
        {mode === "entry" && <label className={styles.field}><span>Custo total (opcional)</span><input type="number" min="0" step="0.01" value={cost} onChange={(event) => setCost(event.target.value)} /></label>}
        <label className={`${styles.field} ${styles.full}`}><span>Motivo</span><input required maxLength={500} value={reason} onChange={(event) => setReason(event.target.value)} placeholder="Ex.: Compra de fornecedor ou contagem física" /></label>
      </div>
      <p className={styles.feedback}>{mode === "adjustment" ? "O ajuste substitui o saldo atual e fica registrado no histórico." : "A entrada soma a quantidade ao saldo atual."}</p>
      {save.isError && <p className={styles.error} role="alert">{save.error.message}</p>}
      {save.isSuccess && !save.isPending && <p className={styles.note} role="status">Movimentação registrada.</p>}
      <div className={styles.formActions}><button className={styles.primary} disabled={!valid || save.isPending}>{save.isPending ? "Salvando..." : "Registrar"}</button></div>
    </form></section>
    <section><div className={styles.sectionHeading}><h2>Saldos</h2><label className={styles.field}>Mostrar <select value={lowStock ? "low" : "all"} onChange={(event) => { setLowStock(event.target.value === "low"); setPage(0); }}><option value="all">Todos</option><option value="low">Estoque baixo</option></select></label></div>
      {stock.isLoading && <p className={styles.feedback}>Carregando estoque...</p>}{stock.isError && <p className={styles.error}>{stock.error.message}</p>}
      {stock.data && <><div className={styles.tableWrap}><table className={styles.table}><thead><tr><th>Produto</th><th>Saldo</th><th>Mínimo</th><th>Situação</th><th></th></tr></thead><tbody>{stock.data.content.map((item) => <tr key={item.productId}><td>{item.productName}<small>{item.sku || "Sem SKU"}</small></td><td>{item.stockQuantity}</td><td>{item.minimumStock}</td><td><span className={item.lowStock ? styles.warning : styles.ok}>{item.lowStock ? "Baixo" : "Regular"}</span></td><td><button className={styles.secondary} onClick={() => { setProductId(item.productId); setProductName(item.productName); setHistoryPage(0); }}>Selecionar</button></td></tr>)}</tbody></table>{!stock.data.content.length && <p className={styles.feedback}>Nenhum produto encontrado.</p>}</div><div className={styles.pagination}><span>{stock.data.totalElements} produtos</span><div><button className={styles.secondary} disabled={page === 0} onClick={() => setPage(page - 1)}>Anterior</button><button className={styles.secondary} disabled={page + 1 >= stock.data.totalPages} onClick={() => setPage(page + 1)}>Próxima</button></div></div></>}
    </section>
    <section><div className={styles.sectionHeading}><h2>Histórico de movimentações</h2><span>{productId ? productName || "Produto selecionado" : "Todos os produtos"}</span></div>
      {movements.isLoading && <p className={styles.feedback}>Carregando histórico...</p>}{movements.isError && <p className={styles.error}>{movements.error.message}</p>}
      {movements.data && <><div className={styles.tableWrap}><table className={styles.table}><thead><tr><th>Quando</th><th>Produto</th><th>Tipo</th><th>Quantidade</th><th>Saldo</th><th>Motivo / custo</th></tr></thead><tbody>{movements.data.content.map((item) => <tr key={item.id}><td>{new Date(item.createdAt).toLocaleString("pt-BR")}</td><td>{item.productName}</td><td>{movementLabel[item.type] || item.type}</td><td>{item.quantity}</td><td>{item.previousQuantity} → {item.newQuantity}</td><td>{item.reason || "—"}{item.costAmount != null && <small>{money(item.costAmount)}</small>}</td></tr>)}</tbody></table>{!movements.data.content.length && <p className={styles.feedback}>Nenhuma movimentação registrada.</p>}</div><div className={styles.pagination}><span>{movements.data.totalElements} movimentações</span><div><button className={styles.secondary} disabled={historyPage === 0} onClick={() => setHistoryPage(historyPage - 1)}>Anterior</button><button className={styles.secondary} disabled={historyPage + 1 >= movements.data.totalPages} onClick={() => setHistoryPage(historyPage + 1)}>Próxima</button></div></div></>}
    </section>
  </div></AdminCatalogGuard>;
}
