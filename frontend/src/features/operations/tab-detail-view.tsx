"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ArrowLeft, Minus, Plus, Printer, Search, ShoppingBag } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { useAuth } from "@/features/auth/auth-context";
import { catalogApi, money, type Product } from "@/features/catalog/catalog-api";
import { operationsApi, statusLabel, tabNumber, type ClosedSale, type DiscountType, type Tab, type TabItem } from "./operations-api";
import { CloseTabPanel } from "./close-tab-panel";
import { salesApi } from "@/features/sales/sales-api";
import styles from "./operations.module.css";

type Action =
  | { kind: "add"; productId: string; quantity: number; notes: string | null }
  | { kind: "update"; itemId: string; quantity: number; notes: string | null }
  | { kind: "cancelItem"; itemId: string; reason: string }
  | { kind: "discount"; type: DiscountType | null; value: number | null; reason: string | null }
  | { kind: "transfer"; tableId: string | null }
  | { kind: "wait" }
  | { kind: "reopen" }
  | { kind: "cancelTab"; reason: string };

const decimal = (value: string) => Number(value.replace(",", "."));

export function TabDetailView({ id }: { id: string }) {
  const { user } = useAuth();
  const queryClient = useQueryClient();
  const tab = useQuery({ queryKey: ["tab", id], queryFn: () => operationsApi.tab(id) });
  const completedSale = useQuery({ queryKey: ["sale-by-tab", id], queryFn: () => salesApi.byTab(id), enabled: tab.data?.status === "CLOSED" });
  const categories = useQuery({ queryKey: ["categories"], queryFn: catalogApi.categories });
  const tables = useQuery({ queryKey: ["tables"], queryFn: operationsApi.tables });
  const [search, setSearch] = useState("");
  const [categoryId, setCategoryId] = useState("");
  const [productPage, setProductPage] = useState(0);
  const [selected, setSelected] = useState<Product | null>(null);
  const [quantity, setQuantity] = useState("1");
  const [notes, setNotes] = useState("");
  const [editingItem, setEditingItem] = useState<TabItem | null>(null);
  const [editQuantity, setEditQuantity] = useState("");
  const [editNotes, setEditNotes] = useState("");
  const [cancellingItem, setCancellingItem] = useState<string | null>(null);
  const [cancelReason, setCancelReason] = useState("");
  const [transferOpen, setTransferOpen] = useState(false);
  const [destination, setDestination] = useState("");
  const [discountOpen, setDiscountOpen] = useState(false);
  const [discountType, setDiscountType] = useState<DiscountType>("FIXED");
  const [discountValue, setDiscountValue] = useState("");
  const [discountReason, setDiscountReason] = useState("");
  const [cancelTabOpen, setCancelTabOpen] = useState(false);
  const [tabCancelReason, setTabCancelReason] = useState("");
  const [closedSale, setClosedSale] = useState<ClosedSale | null>(null);

  const params = new URLSearchParams({ active: "true", page: String(productPage), size: "40" });
  if (search.trim()) params.set("search", search.trim());
  if (categoryId) params.set("categoryId", categoryId);
  const products = useQuery({ queryKey: ["products", params.toString()], queryFn: () => catalogApi.products(params), enabled: tab.data?.status === "OPEN" });

  const action = useMutation({
    mutationFn: (value: Action): Promise<Tab> => {
      switch (value.kind) {
        case "add": return operationsApi.addItem(id, { productId: value.productId, quantity: value.quantity, notes: value.notes });
        case "update": return operationsApi.updateItem(id, value.itemId, { quantity: value.quantity, notes: value.notes });
        case "cancelItem": return operationsApi.cancelItem(id, value.itemId, value.reason);
        case "discount": return operationsApi.discount(id, { type: value.type, value: value.value, reason: value.reason });
        case "transfer": return operationsApi.transfer(id, value.tableId);
        case "wait": return operationsApi.waitPayment(id);
        case "reopen": return operationsApi.reopenTab(id);
        case "cancelTab": return operationsApi.cancelTab(id, value.reason);
      }
    },
    onSuccess: (updated, value) => {
      queryClient.setQueryData(["tab", id], updated);
      queryClient.invalidateQueries({ queryKey: ["tabs"] });
      if (value.kind === "transfer" || value.kind === "cancelTab") queryClient.invalidateQueries({ queryKey: ["tables"] });
      if (value.kind === "add") { setSelected(null); setQuantity("1"); setNotes(""); }
      if (value.kind === "update") setEditingItem(null);
      if (value.kind === "cancelItem") { setCancellingItem(null); setCancelReason(""); }
      if (value.kind === "transfer") setTransferOpen(false);
      if (value.kind === "discount") setDiscountOpen(false);
      if (value.kind === "cancelTab") setCancelTabOpen(false);
    },
  });

  if (tab.isLoading) return <p className={styles.feedback}>Carregando comanda...</p>;
  if (tab.isError || !tab.data) return <div className={styles.empty}><h1>Comanda indisponível</h1><p>{tab.error?.message ?? "Não encontrada."}</p><Link href="/comandas">Voltar às comandas</Link></div>;
  const current = tab.data;
  const editable = current.status === "OPEN";
  const activeItems = current.items.filter((item) => item.status === "ACTIVE");
  const cancelledItems = current.items.filter((item) => item.status === "CANCELLED");

  return <div className={styles.page}>
    <Link className={styles.back} href="/comandas"><ArrowLeft size={17} /> Todas as comandas</Link>
    <header className={styles.heading}><div><h1>Comanda {tabNumber(current.number)}</h1><p>{current.tableNumber ? `Mesa ${current.tableNumber}` : "Balcão / sem mesa"} · {current.customerName || "Sem cliente"} · Aberta em {new Date(current.openedAt).toLocaleString("pt-BR", { dateStyle: "short", timeStyle: "short" })}</p></div><span className={current.status === "OPEN" ? styles.ok : current.status === "WAITING_PAYMENT" ? styles.warning : styles.neutral}>{statusLabel[current.status]}</span></header>
    {current.notes && <p className={styles.note}>Observações: {current.notes}</p>}
    {action.isError && <p className={styles.error} role="alert">{action.error.message}</p>}
    {current.status === "WAITING_PAYMENT" && <p className={styles.note}>Confira o valor e registre o pagamento para concluir a venda. Se o cliente pedir mais alguma coisa, reabra a comanda antes de adicionar o produto.</p>}
    <div className={styles.tabWorkspace}>
      <section className={styles.productArea} aria-label="Produtos do catálogo">
        <div className={styles.sectionHeading}><h2>Produtos</h2><span>Toque para adicionar</span></div>
        {editable ? <>
          <label className={styles.search}><Search size={18} /><span className={styles.srOnly}>Buscar produto</span><input value={search} onChange={(event) => { setSearch(event.target.value); setProductPage(0); }} placeholder="Buscar produto ou SKU" /></label>
          <div className={styles.categoryTabs}><button className={!categoryId ? styles.selectedChip : ""} onClick={() => { setCategoryId(""); setProductPage(0); }}>Todos</button>{categories.data?.filter((category) => category.active).map((category) => <button className={categoryId === category.id ? styles.selectedChip : ""} key={category.id} onClick={() => { setCategoryId(category.id); setProductPage(0); }}>{category.name}</button>)}</div>
          {products.isLoading && <p className={styles.feedback}>Carregando produtos...</p>}
          {products.isError && <p className={styles.error}>{products.error.message}</p>}
          {products.data && (products.data.content.length ? <div className={styles.productGrid}>{products.data.content.map((product) => <article className={styles.productTile} key={product.id}><div><strong>{product.name}</strong><small>{product.categoryName}</small></div><div className={styles.productTileBottom}><b>{money(product.salePrice)}</b><button className={styles.quickAdd} disabled={action.isPending} aria-label={`Adicionar uma unidade de ${product.name}`} onClick={() => action.mutate({ kind: "add", productId: product.id, quantity: 1, notes: null })}><Plus size={19} /></button></div><button className={styles.detailLink} onClick={() => { setSelected(product); setQuantity("1"); setNotes(""); }}>Quantidade ou observação</button></article>)}</div> : <div className={styles.empty}><ShoppingBag size={28} /><h3>Nenhum produto encontrado</h3><p>Cadastre produtos ativos ou altere a busca.</p></div>)}
          {products.data && products.data.totalPages > 1 && <div className={styles.pagination}><span>Página {productPage + 1} de {products.data.totalPages}</span><div><button className={styles.secondary} disabled={productPage === 0} onClick={() => setProductPage((value) => value - 1)}>Anterior</button><button className={styles.secondary} disabled={productPage + 1 >= products.data.totalPages} onClick={() => setProductPage((value) => value + 1)}>Próxima</button></div></div>}
          {selected && <form className={styles.composer} onSubmit={(event) => { event.preventDefault(); if (decimal(quantity) > 0) action.mutate({ kind: "add", productId: selected.id, quantity: decimal(quantity), notes: notes.trim() || null }); }}><div className={styles.sectionHeading}><h3>{selected.name}</h3><button type="button" onClick={() => setSelected(null)}>Fechar</button></div><div className={styles.fields}><label className={styles.field}><span>Quantidade</span><input autoFocus required min="0.001" max="999999999999" step="0.001" type="number" value={quantity} onChange={(event) => setQuantity(event.target.value)} /></label><label className={styles.field}><span>Observação</span><input maxLength={1000} value={notes} onChange={(event) => setNotes(event.target.value)} placeholder="Ex.: Sem cebola" /></label></div><button className={styles.primary} disabled={action.isPending || !(decimal(quantity) > 0)}>Adicionar à comanda</button></form>}
        </> : <p className={styles.feedback}>{current.status === "WAITING_PAYMENT" ? "Para adicionar ou editar produtos, reabra a comanda." : "A edição de itens está disponível apenas em comandas abertas."}</p>}
      </section>
      <aside className={styles.tabSummary} aria-label="Resumo da comanda"><div className={styles.sectionHeading}><h2>Itens da comanda</h2><span>{activeItems.length} {activeItems.length === 1 ? "item" : "itens"}</span></div>
        {activeItems.length ? <div className={styles.itemList}>{activeItems.map((item) => <div className={styles.itemRow} key={item.id}><div className={styles.itemLine}><strong>{item.quantity} × {item.productNameSnapshot}</strong><b>{money(item.subtotal)}</b></div>{item.notes && <small>{item.notes}</small>}<small>{money(item.unitPrice)} cada</small>{editable && <div className={styles.itemActions}><button onClick={() => { setEditingItem(item); setEditQuantity(String(item.quantity)); setEditNotes(item.notes ?? ""); setCancellingItem(null); }}>Editar</button><button onClick={() => { setCancellingItem(item.id); setCancelReason(""); setEditingItem(null); }}>Cancelar item</button></div>}
          {editingItem?.id === item.id && <form className={styles.itemEdit} onSubmit={(event) => { event.preventDefault(); if (decimal(editQuantity) > 0) action.mutate({ kind: "update", itemId: item.id, quantity: decimal(editQuantity), notes: editNotes.trim() || null }); }}><div className={styles.quantityControls}><button type="button" aria-label="Diminuir quantidade" onClick={() => setEditQuantity((value) => String(Math.max(0.001, decimal(value) - 1)))}><Minus size={16} /></button><input aria-label="Quantidade" required min="0.001" step="0.001" type="number" value={editQuantity} onChange={(event) => setEditQuantity(event.target.value)} /><button type="button" aria-label="Aumentar quantidade" onClick={() => setEditQuantity((value) => String(decimal(value) + 1))}><Plus size={16} /></button></div><input maxLength={1000} aria-label="Observação do item" value={editNotes} onChange={(event) => setEditNotes(event.target.value)} placeholder="Observação" /><div className={styles.inlineActions}><button type="button" onClick={() => setEditingItem(null)}>Voltar</button><button className={styles.primary} disabled={action.isPending || !(decimal(editQuantity) > 0)}>Salvar</button></div></form>}
          {cancellingItem === item.id && <form className={styles.itemEdit} onSubmit={(event) => { event.preventDefault(); if (cancelReason.trim()) action.mutate({ kind: "cancelItem", itemId: item.id, reason: cancelReason.trim() }); }}><label className={styles.field}><span>Motivo do cancelamento *</span><input autoFocus required maxLength={500} value={cancelReason} onChange={(event) => setCancelReason(event.target.value)} /></label><div className={styles.inlineActions}><button type="button" onClick={() => setCancellingItem(null)}>Voltar</button><button className={styles.secondary} disabled={action.isPending || !cancelReason.trim()}>Confirmar cancelamento</button></div></form>}
        </div>)}</div> : <div className={styles.itemEmpty}>Nenhum item adicionado.</div>}
        {cancelledItems.length > 0 && <details className={styles.history}><summary>{cancelledItems.length} item(ns) cancelado(s)</summary>{cancelledItems.map((item) => <p key={item.id}>{item.productNameSnapshot} · {item.cancelReason}</p>)}</details>}
        <div className={styles.totals}><div><span>Subtotal</span><strong>{money(current.subtotal)}</strong></div><div><span>Desconto</span><strong>− {money(current.discountAmount)}</strong></div><div className={styles.totalLine}><span>Total</span><strong>{money(current.total)}</strong></div></div>
        {activeItems.length > 0 && current.status !== "CANCELLED" && <div className={styles.printActions}><Link className={styles.secondary} href={`/comandas/${id}/print?mode=order`} target="_blank" rel="noopener noreferrer"><Printer size={16} /> Imprimir comanda</Link><Link className={styles.secondary} href={`/comandas/${id}/print?mode=partial`} target="_blank" rel="noopener noreferrer"><Printer size={16} /> Imprimir parcial</Link></div>}
        {editable && <div className={styles.tabCommands}>
          {user?.role === "ADMIN" && <button className={styles.secondary} onClick={() => { setDiscountOpen((value) => !value); setDiscountType(current.discountType ?? "FIXED"); setDiscountValue(String(current.discountValue ?? "")); setDiscountReason(current.discountReason ?? ""); }}>Desconto</button>}
          <button className={styles.secondary} onClick={() => { setTransferOpen((value) => !value); setDestination(current.tableId ?? ""); }}>Transferir mesa</button>
          <button className={styles.primary} disabled={action.isPending || !activeItems.length} onClick={() => action.mutate({ kind: "wait" })}>Fechar comanda</button>
          {user?.role === "ADMIN" && <button className={styles.dangerText} onClick={() => setCancelTabOpen((value) => !value)}>Cancelar comanda</button>}
        </div>}
        {current.status === "WAITING_PAYMENT" && <button className={styles.secondary} disabled={action.isPending} onClick={() => action.mutate({ kind: "reopen" })}>Reabrir comanda para adicionar produtos</button>}
        {discountOpen && editable && user?.role === "ADMIN" && <form className={styles.subform} onSubmit={(event) => { event.preventDefault(); if (discountValue && decimal(discountValue) >= 0) action.mutate({ kind: "discount", type: discountType, value: decimal(discountValue), reason: discountReason.trim() || null }); }}><h3>Aplicar desconto</h3><div className={styles.fields}><label className={styles.field}><span>Tipo</span><select value={discountType} onChange={(event) => setDiscountType(event.target.value as DiscountType)}><option value="FIXED">Valor (R$)</option><option value="PERCENTAGE">Porcentagem (%)</option></select></label><label className={styles.field}><span>Valor</span><input required inputMode="decimal" value={discountValue} onChange={(event) => setDiscountValue(event.target.value)} placeholder="0,00" /></label><label className={`${styles.field} ${styles.full}`}><span>Motivo</span><input maxLength={500} value={discountReason} onChange={(event) => setDiscountReason(event.target.value)} /></label></div><div className={styles.inlineActions}><button type="button" onClick={() => action.mutate({ kind: "discount", type: null, value: null, reason: null })}>Remover desconto</button><button className={styles.primary} disabled={action.isPending || !discountValue}>Aplicar</button></div></form>}
        {transferOpen && editable && <form className={styles.subform} onSubmit={(event) => { event.preventDefault(); action.mutate({ kind: "transfer", tableId: destination || null }); }}><h3>Transferir mesa</h3><label className={styles.field}><span>Destino</span><select value={destination} onChange={(event) => setDestination(event.target.value)}><option value="">Sem mesa / balcão</option>{tables.data?.filter((table) => table.status === "FREE" || table.id === current.tableId).map((table) => <option key={table.id} value={table.id}>Mesa {table.number}</option>)}</select></label><div className={styles.inlineActions}><button type="button" onClick={() => setTransferOpen(false)}>Voltar</button><button className={styles.primary} disabled={action.isPending}>Confirmar transferência</button></div></form>}
        {cancelTabOpen && editable && user?.role === "ADMIN" && <form className={styles.subform} onSubmit={(event) => { event.preventDefault(); if (tabCancelReason.trim()) action.mutate({ kind: "cancelTab", reason: tabCancelReason.trim() }); }}><h3>Cancelar comanda</h3><label className={styles.field}><span>Motivo obrigatório</span><input autoFocus required maxLength={500} value={tabCancelReason} onChange={(event) => setTabCancelReason(event.target.value)} /></label><div className={styles.inlineActions}><button type="button" onClick={() => setCancelTabOpen(false)}>Voltar</button><button className={styles.secondary} disabled={action.isPending || !tabCancelReason.trim()}>Confirmar cancelamento</button></div></form>}
        {closedSale ? <div className={styles.note} role="status"><strong>Venda #{String(closedSale.saleNumber).padStart(6, "0")} concluída</strong><p>Total recebido: {money(closedSale.total)}. Venda registrada no caixa, estoque atualizado e mesa liberada.</p><Link href={`/vendas/${closedSale.saleId}`}>Abrir comprovante não fiscal</Link></div> : current.status === "WAITING_PAYMENT" && activeItems.length > 0 && <CloseTabPanel tab={current} onClosed={setClosedSale} />}
        {!closedSale && current.status === "CLOSED" && completedSale.data && <Link className={styles.secondary} href={`/vendas/${completedSale.data.id}`}>Abrir comprovante não fiscal</Link>}
      </aside>
    </div>
  </div>;
}
